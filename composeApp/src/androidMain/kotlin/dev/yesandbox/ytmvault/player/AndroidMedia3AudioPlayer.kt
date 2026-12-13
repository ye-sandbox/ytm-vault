package dev.yesandbox.ytmvault.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private const val PROGRESS_POLL_MS = 500L

/**
 * Android [AudioPlayer] powered by Media3 [ExoPlayer].
 */
@OptIn(UnstableApi::class)
class AndroidMedia3AudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
    private val cacheDataSourceFactory: CacheDataSource.Factory? = null,
) : AudioPlayer {
    private val _state = MutableStateFlow(AudioBackendState())
    override val state: StateFlow<AudioBackendState> = _state.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var progressJob: Job? = null

    private fun getOrCreatePlayer(): ExoPlayer {
        val existing = exoPlayer
        if (existing != null) return existing
        val builder = ExoPlayer.Builder(context.applicationContext)
        if (cacheDataSourceFactory != null) {
            builder.setMediaSourceFactory(DefaultMediaSourceFactory(cacheDataSourceFactory))
        }
        return builder.build().apply {
            addListener(
                object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        syncFromPlayer(this@apply)
                    }

                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        syncFromPlayer(this@apply)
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
            exoPlayer = this
        }
    }

    override suspend fun playSource(
        source: String,
        title: String,
        artist: String,
        cacheKey: String?,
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
            val metadata =
                MediaMetadata
                    .Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .build()
            val mediaItemBuilder =
                MediaItem
                    .Builder()
                    .setUri(uri)
                    .setMediaMetadata(metadata)
            if (isRemote && !cacheKey.isNullOrBlank()) {
                mediaItemBuilder.setCustomCacheKey(cacheKey)
            }
            val mediaItem = mediaItemBuilder.build()

            player.setMediaItem(mediaItem)
            player.prepare()
            player.playWhenReady = true
            syncFromPlayer(player)
        }
    }

    override suspend fun pause() {
        withContext(Dispatchers.Main.immediate) {
            exoPlayer?.pause()
            exoPlayer?.let(::syncFromPlayer)
        }
    }

    override suspend fun resume() {
        withContext(Dispatchers.Main.immediate) {
            exoPlayer?.play()
            exoPlayer?.let(::syncFromPlayer)
        }
    }

    override suspend fun seekTo(positionMs: Long) {
        withContext(Dispatchers.Main.immediate) {
            val player = exoPlayer ?: return@withContext
            player.seekTo(positionMs.coerceAtLeast(0L))
            syncFromPlayer(player)
        }
    }

    override suspend fun stop() {
        withContext(Dispatchers.Main.immediate) {
            stopProgressPolling()
            exoPlayer?.stop()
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
        exoPlayer?.release()
        exoPlayer = null
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob =
            scope.launch(Dispatchers.Main.immediate) {
                var keepPolling = true
                while (keepPolling) {
                    val player = exoPlayer
                    if (player == null) {
                        keepPolling = false
                    } else {
                        syncFromPlayer(player)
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

    private fun syncFromPlayer(player: ExoPlayer) {
        val mappedStatus =
            when {
                player.playerError != null -> PlaybackStatus.ERROR
                player.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
                player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
                player.isPlaying -> PlaybackStatus.PLAYING
                player.playbackState == Player.STATE_READY && !player.playWhenReady -> PlaybackStatus.PAUSED
                else -> PlaybackStatus.IDLE
            }
        val duration = player.duration.takeIf { it > 0L } ?: 0L
        val position = player.currentPosition.coerceAtLeast(0L)
        _state.update {
            it.copy(
                status = mappedStatus,
                positionMs = position,
                durationMs = duration,
                errorMessage = player.playerError?.localizedMessage,
                isBackendAvailable = true,
            )
        }
    }
}
