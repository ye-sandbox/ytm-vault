package dev.yesandbox.ytmvault.repository

import dev.yesandbox.ytmvault.db.Download_jobs
import dev.yesandbox.ytmvault.db.Playlist_items
import dev.yesandbox.ytmvault.db.Playlists
import dev.yesandbox.ytmvault.db.SelectTrackByFileSha256
import dev.yesandbox.ytmvault.db.SelectTracksByPlaylistId
import dev.yesandbox.ytmvault.db.Track_lyrics
import dev.yesandbox.ytmvault.db.Tracks
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.PlaylistItem
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.domain.TrackOrigin
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.json.Json

internal fun Playlists.toDomain(): Playlist =
    Playlist(
        id = id,
        ytBrowseId = yt_browse_id,
        title = title,
        description = description,
        coverLocalPath = cover_local_path,
        syncMode = SyncMode.valueOf(sync_mode),
        autoHealEnabled = auto_heal_enabled != 0L,
        lastSyncedAt = last_synced_at,
        createdAt = created_at,
        updatedAt = updated_at,
    )

internal fun Tracks.toDomain(json: Json): Track =
    Track(
        videoId = video_id,
        replacementVideoId = replacement_video_id,
        title = title,
        artists = decodeArtists(json, artists_json),
        album = album,
        durationSec = duration_sec.toInt(),
        thumbnailUrl = thumbnail_url,
        remoteStatus = RemoteStatus.valueOf(remote_status),
        localAudioPath = local_audio_path,
        localCoverPath = local_cover_path,
        audioCodec = audio_codec,
        bitrateKbps = bitrate_kbps?.toInt(),
        fileSha256 = file_sha256,
        downloadedAt = downloaded_at,
        createdAt = created_at,
        updatedAt = updated_at,
        releaseYear = release_year?.toInt(),
        genre = genre,
        isrc = isrc,
        mbid = mbid,
        hdCoverUrl = hd_cover_url,
        metadataEnrichedAt = metadata_enriched_at,
        metadataSource = metadata_source,
    )

internal fun SelectTracksByPlaylistId.toDomain(json: Json): Track =
    Track(
        videoId = video_id,
        replacementVideoId = replacement_video_id,
        title = title,
        artists = decodeArtists(json, artists_json),
        album = album,
        durationSec = duration_sec.toInt(),
        thumbnailUrl = thumbnail_url,
        remoteStatus = RemoteStatus.valueOf(remote_status),
        localAudioPath = local_audio_path,
        localCoverPath = local_cover_path,
        audioCodec = audio_codec,
        bitrateKbps = bitrate_kbps?.toInt(),
        fileSha256 = file_sha256,
        downloadedAt = downloaded_at,
        createdAt = created_at,
        updatedAt = updated_at,
        releaseYear = release_year?.toInt(),
        genre = genre,
        isrc = isrc,
        mbid = mbid,
        hdCoverUrl = hd_cover_url,
        metadataEnrichedAt = metadata_enriched_at,
        metadataSource = metadata_source,
    )

internal fun SelectTrackByFileSha256.toDomain(json: Json): Track =
    Track(
        videoId = video_id,
        replacementVideoId = replacement_video_id,
        title = title,
        artists = decodeArtists(json, artists_json),
        album = album,
        durationSec = duration_sec.toInt(),
        thumbnailUrl = thumbnail_url,
        remoteStatus = RemoteStatus.valueOf(remote_status),
        localAudioPath = local_audio_path,
        localCoverPath = local_cover_path,
        audioCodec = audio_codec,
        bitrateKbps = bitrate_kbps?.toInt(),
        fileSha256 = file_sha256,
        downloadedAt = downloaded_at,
        createdAt = created_at,
        updatedAt = updated_at,
        releaseYear = release_year?.toInt(),
        genre = genre,
        isrc = isrc,
        mbid = mbid,
        hdCoverUrl = hd_cover_url,
        metadataEnrichedAt = metadata_enriched_at,
        metadataSource = metadata_source,
    )

internal fun Playlist_items.toDomain(): PlaylistItem =
    PlaylistItem(
        id = id,
        playlistId = playlist_id,
        videoId = video_id,
        position = position.toInt(),
        origin = TrackOrigin.valueOf(origin),
        addedAt = added_at,
        removedFromRemoteAt = removed_from_remote_at,
        deletedByUserLocally = deleted_by_user_locally != 0L,
    )

internal fun Download_jobs.toDomain(): DownloadJob =
    DownloadJob(
        id = id,
        videoId = video_id,
        status = DownloadStatus.valueOf(status),
        priority = priority.toInt(),
        attempts = attempts.toInt(),
        lastError = last_error,
        nextRetryAt = next_retry_at,
        createdAt = created_at,
        updatedAt = updated_at,
    )

internal fun Track_lyrics.toDomain(): TrackLyrics =
    TrackLyrics(
        videoId = video_id,
        syncedLrc = synced_lrc,
        plainLyrics = plain_lyrics,
        source = source,
        language = language,
        isSynced = is_synced != 0L,
        fetchedAt = fetched_at,
    )

private fun decodeArtists(
    json: Json,
    artistsJson: String,
): ImmutableList<String> = json.decodeFromString<List<String>>(artistsJson).toImmutableList()
