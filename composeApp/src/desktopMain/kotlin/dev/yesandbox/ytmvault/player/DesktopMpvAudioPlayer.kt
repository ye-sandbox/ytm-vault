package dev.yesandbox.ytmvault.player

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.net.StandardProtocolFamily
import java.net.UnixDomainSocketAddress
import java.nio.ByteBuffer
import java.nio.channels.SocketChannel
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val MPV_POLL_INTERVAL_MS = 500L
private const val MPV_STARTUP_WAIT_MS = 100L
private const val MPV_STARTUP_ATTEMPTS = 20
private const val MILLIS_PER_SECOND = 1_000.0

/**
 * Desktop JVM [AudioPlayer] driving `mpv --no-video --idle=yes` via JSON IPC.
 */
@Suppress("TooManyFunctions")
class DesktopMpvAudioPlayer(
    private val scope: CoroutineScope,
    private val mpvExecutable: String = "mpv",
) : AudioPlayer {
    private val _state = MutableStateFlow(AudioBackendState())
    override val state: StateFlow<AudioBackendState> = _state.asStateFlow()

    private val ipcMutex = Mutex()
    private var process: Process? = null
    private var ipcPath: String? = null
    private var pollJob: Job? = null
    private var hasActiveMedia: Boolean = false

    @Suppress("LongParameterList")
    override suspend fun playSource(
        source: String,
        title: String,
        artist: String,
        cacheKey: String?,
        album: String?,
        artworkUri: String?,
    ) {
        withContext(Dispatchers.IO) {
            if (!ensureMpvStarted()) return@withContext
            val escapedSource = escapeJsonString(source)
            val escapedTitle = escapeJsonString("$artist - $title")
            sendCommand("""{"command":["set_property","force-media-title","$escapedTitle"]}""")
            val response = sendCommand("""{"command":["loadfile","$escapedSource","replace"]}""")
            if (response != null && response.contains(""""error":"success"""")) {
                hasActiveMedia = true
                sendCommand("""{"command":["set_property","pause",false]}""")
                _state.update {
                    it.copy(
                        status = PlaybackStatus.PLAYING,
                        positionMs = 0L,
                        errorMessage = null,
                        isBackendAvailable = true,
                    )
                }
                startPolling()
            } else {
                _state.update {
                    it.copy(
                        status = PlaybackStatus.ERROR,
                        errorMessage = "mpv failed to load source.",
                    )
                }
            }
        }
    }

    override suspend fun pause() {
        withContext(Dispatchers.IO) {
            if (!hasActiveMedia) return@withContext
            sendCommand("""{"command":["set_property","pause",true]}""")
            _state.update { it.copy(status = PlaybackStatus.PAUSED) }
        }
    }

    override suspend fun resume() {
        withContext(Dispatchers.IO) {
            if (!hasActiveMedia) return@withContext
            sendCommand("""{"command":["set_property","pause",false]}""")
            _state.update { it.copy(status = PlaybackStatus.PLAYING) }
            startPolling()
        }
    }

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.IO) {
            if (!hasActiveMedia) return@withContext
            val seconds = positionMs.coerceAtLeast(0L) / MILLIS_PER_SECOND
            sendCommand("""{"command":["seek",$seconds,"absolute"]}""")
            _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
        }
    }

    override suspend fun stop() {
        withContext(Dispatchers.IO) {
            pollJob?.cancel()
            pollJob = null
            hasActiveMedia = false
            if (process?.isAlive == true) {
                sendCommand("""{"command":["stop"]}""")
            }
            _state.update {
                it.copy(
                    status = PlaybackStatus.IDLE,
                    positionMs = 0L,
                    errorMessage = null,
                )
            }
        }
    }

    override fun release() {
        pollJob?.cancel()
        pollJob = null
        hasActiveMedia = false
        process?.destroyForcibly()
        process = null
        cleanupSocketFile()
    }

    private suspend fun ensureMpvStarted(): Boolean {
        if (process?.isAlive == true && ipcPath != null) return true
        val ready =
            if (!isMpvAvailable()) {
                reportBackendUnavailable("mpv binary not found on PATH. Install mpv for Desktop audio playback.")
                false
            } else {
                launchMpvProcess()
            }
        return ready
    }

    private suspend fun launchMpvProcess(): Boolean {
        cleanupSocketFile()
        val socketPath = createIpcPath()
        ipcPath = socketPath
        val started =
            runCatching {
                ProcessBuilder(
                    mpvExecutable,
                    "--no-video",
                    "--idle=yes",
                    "--really-quiet",
                    "--input-ipc-server=$socketPath",
                ).redirectErrorStream(true).start()
            }.getOrNull()

        var connected = false
        if (started == null) {
            reportBackendUnavailable("Failed to launch mpv process.")
        } else {
            process = started
            connected = awaitMpvSocket()
            if (!connected) {
                reportBackendUnavailable("Timed out waiting for mpv IPC socket.")
            }
        }
        return connected
    }

    private suspend fun awaitMpvSocket(): Boolean {
        repeat(MPV_STARTUP_ATTEMPTS) {
            if (sendCommand("""{"command":["get_version"]}""") != null) {
                _state.update { it.copy(isBackendAvailable = true, errorMessage = null) }
                return true
            }
            delay(MPV_STARTUP_WAIT_MS)
        }
        return false
    }

    private fun reportBackendUnavailable(message: String) {
        _state.update {
            it.copy(
                status = PlaybackStatus.ERROR,
                errorMessage = message,
                isBackendAvailable = false,
            )
        }
    }

    private fun isMpvAvailable(): Boolean =
        runCatching {
            val check =
                ProcessBuilder(mpvExecutable, "--version")
                    .redirectErrorStream(true)
                    .start()
            check.waitFor(3, TimeUnit.SECONDS) && check.exitValue() == 0
        }.getOrDefault(false)

    private fun startPolling() {
        if (pollJob?.isActive == true) return
        pollJob =
            scope.launch(Dispatchers.IO) {
                while (hasActiveMedia && process?.isAlive == true) {
                    val timePosSec = queryDoubleProperty("time-pos")
                    val durationSec = queryDoubleProperty("duration")
                    val isPaused = queryBooleanProperty("pause")
                    val isIdleActive = queryBooleanProperty("idle-active")

                    if (isIdleActive == true) {
                        hasActiveMedia = false
                        _state.update {
                            it.copy(
                                status = PlaybackStatus.ENDED,
                                positionMs = it.durationMs,
                            )
                        }
                        break
                    }

                    val posMs = timePosSec?.let { (it * MILLIS_PER_SECOND).toLong().coerceAtLeast(0L) }
                    val durMs = durationSec?.let { (it * MILLIS_PER_SECOND).toLong().coerceAtLeast(0L) }
                    val newStatus =
                        when (isPaused) {
                            true -> PlaybackStatus.PAUSED
                            false -> PlaybackStatus.PLAYING
                            null -> _state.value.status
                        }

                    _state.update { current ->
                        current.copy(
                            status = newStatus,
                            positionMs = posMs ?: current.positionMs,
                            durationMs = durMs ?: current.durationMs,
                        )
                    }
                    delay(MPV_POLL_INTERVAL_MS)
                }
            }
    }

    private suspend fun queryDoubleProperty(property: String): Double? {
        val response = sendCommand("""{"command":["get_property","$property"]}""")
        return response?.let {
            DATA_NUMBER_REGEX
                .find(it)
                ?.groupValues
                ?.get(1)
                ?.toDoubleOrNull()
        }
    }

    private suspend fun queryBooleanProperty(property: String): Boolean? {
        val response = sendCommand("""{"command":["get_property","$property"]}""") ?: return null
        return when {
            response.contains(""""data":true""") -> true
            response.contains(""""data":false""") -> false
            else -> null
        }
    }

    private suspend fun sendCommand(payload: String): String? =
        ipcMutex.withLock {
            val path = ipcPath ?: return@withLock null
            runCatching {
                if (isWindows()) {
                    sendWindowsPipeCommand(path, payload)
                } else {
                    sendUnixSocketCommand(path, payload)
                }
            }.getOrNull()
        }

    private fun sendUnixSocketCommand(
        path: String,
        payload: String,
    ): String? {
        val address = UnixDomainSocketAddress.of(path)
        SocketChannel.open(StandardProtocolFamily.UNIX).use { channel ->
            channel.connect(address)
            val bytes = "$payload\n".toByteArray(StandardCharsets.UTF_8)
            channel.write(ByteBuffer.wrap(bytes))

            val buffer = ByteBuffer.allocate(IPC_BUFFER_BYTES)
            val builder = StringBuilder()
            while (channel.read(buffer) > 0) {
                buffer.flip()
                builder.append(StandardCharsets.UTF_8.decode(buffer).toString())
                buffer.clear()
                if (builder.contains('\n')) break
            }
            return builder.toString().lineSequence().firstOrNull { it.isNotBlank() }
        }
    }

    private fun sendWindowsPipeCommand(
        path: String,
        payload: String,
    ): String? {
        RandomAccessFile(path, "rw").use { pipe ->
            pipe.write("$payload\n".toByteArray(StandardCharsets.UTF_8))
            return pipe.readLine()
        }
    }

    private fun createIpcPath(): String {
        val token = UUID.randomUUID().toString().take(8)
        return if (isWindows()) {
            """\\.\pipe\ytm-vault-mpv-$token"""
        } else {
            File(System.getProperty("java.io.tmpdir"), "ytm-vault-mpv-$token.sock").absolutePath
        }
    }

    private fun cleanupSocketFile() {
        val path = ipcPath ?: return
        if (!isWindows()) {
            runCatching { File(path).delete() }
        }
        ipcPath = null
    }

    private fun isWindows(): Boolean =
        System
            .getProperty("os.name")
            .orEmpty()
            .lowercase()
            .contains("win")

    private fun escapeJsonString(value: String): String =
        buildString(value.length + 8) {
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }

    companion object {
        private const val IPC_BUFFER_BYTES = 4_096
        private val DATA_NUMBER_REGEX = Regex(""""data":(-?\d+(?:\.\d+)?)""")
    }
}
