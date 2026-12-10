package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.AudioStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.concurrent.TimeUnit

private const val DEFAULT_YTDLP_TIMEOUT_SEC = 15L

/**
 * Desktop-only [StreamFallbackResolver] that invokes a locally installed `yt-dlp` binary
 * to extract an audio stream URL when pure-Kotlin InnerTube resolution is unavailable.
 */
class YtDlpFallbackResolver(
    private val json: Json,
    private val binaryPath: String = "yt-dlp",
    private val timeoutSeconds: Long = DEFAULT_YTDLP_TIMEOUT_SEC,
) : StreamFallbackResolver {
    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? =
        withContext(Dispatchers.IO) {
            runCatching {
                val targetUrl = "https://music.youtube.com/watch?v=$videoId"
                val command =
                    listOf(
                        binaryPath,
                        "--dump-single-json",
                        "--no-playlist",
                        "--no-warnings",
                        "-f",
                        "bestaudio[acodec=opus]/bestaudio",
                        targetUrl,
                    )
                val process = ProcessBuilder(command).redirectErrorStream(false).start()
                process.outputStream.close()
                val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    return@runCatching null
                }
                if (process.exitValue() != 0) {
                    return@runCatching null
                }
                val stdout = process.inputStream.bufferedReader().use { it.readText() }
                parseYtDlpJson(stdout = stdout, videoId = videoId)
            }.getOrNull()
        }

    internal fun parseYtDlpJson(
        stdout: String,
        videoId: String,
    ): AudioStream? {
        val obj = json.parseToJsonElement(stdout).jsonObject
        val streamUrl = obj["url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
        val acodec = obj["acodec"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val codec =
            when {
                acodec.contains("opus", ignoreCase = true) -> "opus"
                acodec.contains("mp4a", ignoreCase = true) -> "aac"
                else -> acodec.ifBlank { "audio" }
            }
        val abr = obj["abr"]?.jsonPrimitive?.doubleOrNull?.toInt() ?: 128
        return AudioStream(
            videoId = videoId,
            streamUrl = streamUrl,
            codec = codec,
            bitrateKbps = abr.coerceAtLeast(1),
            requiresAuthSession = false,
        )
    }
}
