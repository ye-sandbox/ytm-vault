package dev.yesandbox.ytmvault.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val PROGRESS_POLL_MS = 500L

/**
 * Android [AudioPlayer] powered by Media3 [MediaController] connected to [VaultMediaSessionService],
 * with a safe local [ExoPlayer] fallback if service binding is unavailable.
 */
@OptIn(UnstableApi::class)
class AndroidMedia3AudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val cacheDataSourceFactory: CacheDataSource.Factory? = null,
) : AudioPlayer {
    private val _state = MutableStateFlow(AudioBackendState())
    override val state: StateFlow<AudioBackendState> = _state.asStateFlow()

    private var activePlayer: Player? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null

    @Suppress("TooGenericExceptionCaught")
    private suspend fun getOrCreatePlayer(): Player {
        val existing = activePlayer
        if (existing != null) return existing

        val appContext = context.applicationContext
        val connectedController =
            try {
                val sessionToken =
                    SessionToken(
                        appContext,
                        ComponentName(appContext, VaultMediaSessionService::class.java),
                    )
                val future = MediaController.Builder(appContext, sessionToken).buildAsync()
                controllerFuture = future
                awaitController(appContext, future)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                controllerFuture?.let { MediaController.releaseFuture(it) }
                controllerFuture = null
                null
            }

        val player: Player = connectedController ?: createFallbackExoPlayer(appContext, cacheDataSourceFactory)
        attachListener(player)
        activePlayer = player
        return player
    }

    private fun attachListener(player: Player) {
        player.addListener(
            object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    _state.value = player.toAudioBackendState()
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.value = player.toAudioBackendState()
                    if (isPlaying) startProgressPolling() else stopProgressPolling()
                }

                override fun onPlayerError(error: PlaybackException) {
                    stopProgressPolling()
                    _state.update {
                        it.copy(
                            status = PlaybackStatus.ERROR,
                            errorMessage = error.localizedMessage ?: "ExoPlayer error (${error.errorCodeName})",
                        )
                    }
                }
            },
        )
    }

    @Suppress("LongParameterList")
    override suspend fun playSource(
        source: String,
        title: String,
        artist: String,
        cacheKey: String?,
        album: String?,
        artworkUri: String?,
    ) {
        withContext(Dispatchers.Main.immediate) {
            val player = getOrCreatePlayer()
            val isRemote = source.startsWith("http://") || source.startsWith("https://")
            val uri =
                if (isRemote) {
                    Uri.parse(source)
                } else {
                    Uri.fromFile(File(source))
                }
            val metadataBuilder =
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setArtist(artist)
            if (!album.isNullOrBlank()) {
                metadataBuilder.setAlbumTitle(album)
            }
            if (!artworkUri.isNullOrBlank()) {
                val resolvedArtwork =
                    if (artworkUri.startsWith("http://") || artworkUri.startsWith("https://")) {
                        Uri.parse(artworkUri)
                    } else {
                        Uri.fromFile(File(artworkUri))
                    }
                metadataBuilder.setArtworkUri(resolvedArtwork)
            }
            val mediaItemBuilder =
                MediaItem
                    .Builder()
                    .setUri(uri)
                    .setMediaMetadata(metadataBuilder.build())
            if (isRemote && !cacheKey.isNullOrBlank()) {
                mediaItemBuilder.setCustomCacheKey(cacheKey)
            }
            val mediaItem = mediaItemBuilder.build()

            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
            _state.value = player.toAudioBackendState()
        }
    }

    override suspend fun pause() {
        withContext(Dispatchers.Main.immediate) {
            activePlayer?.pause()
            activePlayer?.let { _state.value = it.toAudioBackendState() }
        }
    }

    override suspend fun resume() {
        withContext(Dispatchers.Main.immediate) {
            activePlayer?.play()
            activePlayer?.let { _state.value = it.toAudioBackendState() }
        }
    }

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.Main.immediate) {
            val player = activePlayer ?: return@withContext
            player.seekTo(positionMs.coerceAtLeast(0L))
            _state.value = player.toAudioBackendState()
        }
    }

    override suspend fun stop() {
        withContext(Dispatchers.Main.immediate) {
            stopProgressPolling()
            activePlayer?.stop()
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
        stopProgressPolling()
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        activePlayer?.release()
        activePlayer = null
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob =
            scope.launch(Dispatchers.Main.immediate) {
                var keepPolling = true
                while (keepPolling) {
                    val player = activePlayer
                    if (player == null) {
                        keepPolling = false
                    } else {
                        _state.value = player.toAudioBackendState()
                        keepPolling = player.isPlaying
                    }
                    if (keepPolling) delay(PROGRESS_POLL_MS)
                }
            }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }
}

private fun Player.toAudioBackendState(): AudioBackendState {
    val mappedStatus =
        when {
            playerError != null -> PlaybackStatus.ERROR
            playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
            playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            isPlaying -> PlaybackStatus.PLAYING
            playbackState == Player.STATE_READY && !playWhenReady -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }
    return AudioBackendState(
        status = mappedStatus,
        positionMs = currentPosition.coerceAtLeast(0L),
        durationMs = duration.takeIf { it > 0L } ?: 0L,
        errorMessage = playerError?.localizedMessage,
        isBackendAvailable = true,
    )
}

@OptIn(UnstableApi::class)
private fun createFallbackExoPlayer(
    appContext: Context,
    cacheDataSourceFactory: CacheDataSource.Factory?,
): ExoPlayer {
    val builder = ExoPlayer.Builder(appContext)
    if (cacheDataSourceFactory != null) {
        builder.setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
    }
    return builder.build()
}

private suspend fun awaitController(
    appContext: Context,
    future: ListenableFuture<MediaController>,
): MediaController =
    suspendCancellableCoroutine { continuation ->
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { controller ->
                        if (continuation.isActive) {
                            continuation.resume(controller)
                        } else {
                            controller.release()
                        }
                    }.onFailure { error ->
                        if (continuation.isActive) {
                            continuation.resumeWithException(error)
                        }
                    }
            },
            ContextCompat.getMainExecutor(appContext),
        )
        continuation.invokeOnCancellation {
            MediaController.releaseFuture(future)
        }
    }
