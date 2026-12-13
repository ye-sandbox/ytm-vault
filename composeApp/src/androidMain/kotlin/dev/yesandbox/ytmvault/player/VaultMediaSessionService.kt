package dev.yesandbox.ytmvault.player

import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import org.koin.core.context.GlobalContext

/**
 * Media3 foreground [MediaSessionService] hosting [ExoPlayer] and exposing a [MediaSession]
 * for system lock-screen controls, notifications, Bluetooth, and external scrobblers.
 */
@OptIn(UnstableApi::class)
class VaultMediaSessionService : MediaSessionService() {
    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val cacheFactory =
            GlobalContext
                .getOrNull()
                ?.getOrNull<AndroidStreamMediaCache>()
                ?.cacheDataSourceFactory

        val audioAttributes =
            AudioAttributes
                .Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

        val builder =
            ExoPlayer
                .Builder(this)
                .setAudioAttributes(audioAttributes, true)
                .setHandleAudioBecomingNoisy(true)
        if (cacheFactory != null) {
            builder.setMediaSourceFactory(DefaultMediaSourceFactory(cacheFactory))
        }

        mediaSession = MediaSession.Builder(this, builder.build()).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}
