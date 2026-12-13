package dev.yesandbox.ytmvault.media

import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import kotlinx.collections.immutable.ImmutableList

/**
 * Optional fallback resolver for audio stream URLs (e.g., Desktop `yt-dlp` binary)
 * when pure-Kotlin InnerTube `/player` resolution yields no usable stream.
 */
fun interface StreamFallbackResolver {
    suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream?
}

/**
 * [YouTubeMediaProvider] backed by [InnerTubeClient] with cookie-decoupled public stream
 * resolution first, optional authenticated retry, and pluggable [StreamFallbackResolver].
 */
class InnerTubeYouTubeMediaProvider(
    private val innerTubeClient: InnerTubeClient,
    private val fallbackResolver: StreamFallbackResolver? = null,
) : YouTubeMediaProvider {
    override suspend fun searchTracks(
        query: String,
        limit: Int,
    ): ImmutableList<RemoteTrack> = innerTubeClient.searchTracks(query = query, limit = limit)

    override suspend fun fetchAccountPlaylists() = innerTubeClient.fetchAccountPlaylists()

    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot {
        val snapshot = innerTubeClient.fetchPlaylist(browseId)
        return snapshot
    }

    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? {
        val publicStream =
            runCatching {
                innerTubeClient.resolveAudioStream(videoId = videoId, useAuth = false)
            }.getOrNull()

        val authStream =
            if (publicStream == null && allowAuthenticatedSession) {
                runCatching {
                    innerTubeClient.resolveAudioStream(videoId = videoId, useAuth = true)
                }.getOrNull()
            } else {
                null
            }

        return publicStream
            ?: authStream
            ?: fallbackResolver?.resolveAudioStream(
                videoId = videoId,
                allowAuthenticatedSession = allowAuthenticatedSession,
            )
    }
}
