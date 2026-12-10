package dev.yesandbox.ytmvault.repository

import dev.yesandbox.ytmvault.db.Playlist_items
import dev.yesandbox.ytmvault.db.VaultDatabaseQueries
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.PlaylistItem
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackOrigin
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Result of an explicit user-triggered local deletion of a track from a playlist.
 */
data class DeleteTrackResult(
    val markedDeletedLocally: Boolean,
    val activeReferencesRemaining: Long,
    val localAudioPathToPurge: String?,
)

/**
 * Summary of an additive/tombstone-first remote playlist synchronization pass.
 */
data class SyncPlaylistBatchResult(
    val playlistId: String,
    val addedCount: Int,
    val restoredCount: Int,
    val tombstonedCount: Int,
    val totalRemoteCount: Int,
)

/**
 * Domain repository abstracting SQLite WAL persistence for playlists, tracks, and sync state.
 */
interface VaultRepository {
    suspend fun getPlaylistById(id: String): Playlist?

    suspend fun getPlaylistsBySyncMode(syncMode: SyncMode): ImmutableList<Playlist>

    suspend fun getPlaylistTracks(playlistId: String): ImmutableList<Track>

    suspend fun getPlaylistItems(
        playlistId: String,
        includeDeletedLocally: Boolean = false,
    ): ImmutableList<PlaylistItem>

    suspend fun getTrackByVideoId(videoId: String): Track?

    suspend fun searchTracks(query: String): ImmutableList<Track>

    suspend fun applyRemotePlaylistSnapshot(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): SyncPlaylistBatchResult

    suspend fun deleteTrackFromPlaylistLocally(
        playlistId: String,
        videoId: String,
    ): DeleteTrackResult

    suspend fun purgeUnreferencedTrack(videoId: String): Boolean

    suspend fun enqueueDownloadJob(
        videoId: String,
        jobId: String,
        nowIso: String,
        priority: Int = 0,
    )
}

/**
 * SQLDelight-backed [VaultRepository] enforcing `BEGIN IMMEDIATE` write transactions
 * and chunked batching (`<= 1,000` rows per transaction).
 */
class SqlDelightVaultRepository(
    private val session: VaultDatabaseSession,
    private val json: Json,
) : VaultRepository {
    private val queries: VaultDatabaseQueries
        get() = session.database.vaultDatabaseQueries

    private val syncBatchExecutor = VaultSyncBatchExecutor(session, json)

    override suspend fun getPlaylistById(id: String): Playlist? =
        queries
            .selectPlaylistById(id)
            .executeAsOneOrNull()
            ?.toDomain()

    override suspend fun getPlaylistsBySyncMode(syncMode: SyncMode): ImmutableList<Playlist> =
        queries
            .selectPlaylistsBySyncMode(syncMode.name)
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getPlaylistTracks(playlistId: String): ImmutableList<Track> =
        queries
            .selectTracksByPlaylistId(playlistId)
            .executeAsList()
            .map { it.toDomain(json) }
            .toImmutableList()

    override suspend fun getPlaylistItems(
        playlistId: String,
        includeDeletedLocally: Boolean,
    ): ImmutableList<PlaylistItem> {
        val rows =
            if (includeDeletedLocally) {
                queries.selectAllPlaylistItemsByPlaylistId(playlistId).executeAsList()
            } else {
                queries.selectActivePlaylistItemsByPlaylistId(playlistId).executeAsList()
            }
        return rows.map { it.toDomain() }.toImmutableList()
    }

    override suspend fun getTrackByVideoId(videoId: String): Track? =
        queries
            .selectTrackByVideoId(videoId)
            .executeAsOneOrNull()
            ?.toDomain(json)

    override suspend fun searchTracks(query: String): ImmutableList<Track> =
        queries
            .searchTracksFts(query)
            .executeAsList()
            .map { it.toDomain(json) }
            .toImmutableList()

    override suspend fun applyRemotePlaylistSnapshot(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): SyncPlaylistBatchResult =
        syncBatchExecutor.applySnapshot(
            snapshot = snapshot,
            syncedAtIso = syncedAtIso,
            idGenerator = idGenerator,
        )

    override suspend fun deleteTrackFromPlaylistLocally(
        playlistId: String,
        videoId: String,
    ): DeleteTrackResult =
        session.writeImmediate {
            markPlaylistItemDeletedLocally(playlist_id = playlistId, video_id = videoId)
            val remainingRefs = countActiveTrackReferences(videoId).executeAsOne()
            val track = selectTrackByVideoId(videoId).executeAsOneOrNull()
            DeleteTrackResult(
                markedDeletedLocally = true,
                activeReferencesRemaining = remainingRefs,
                localAudioPathToPurge = if (remainingRefs == 0L) track?.local_audio_path else null,
            )
        }

    override suspend fun purgeUnreferencedTrack(videoId: String): Boolean =
        session.writeImmediate {
            val remainingRefs = countActiveTrackReferences(videoId).executeAsOne()
            if (remainingRefs == 0L) {
                deleteTrackByVideoId(videoId)
                true
            } else {
                false
            }
        }

    override suspend fun enqueueDownloadJob(
        videoId: String,
        jobId: String,
        nowIso: String,
        priority: Int,
    ) {
        session.writeImmediate {
            enqueueDownloadJob(
                id = jobId,
                video_id = videoId,
                status = DownloadStatus.PENDING.name,
                priority = priority.toLong(),
                attempts = 0L,
                last_error = null,
                next_retry_at = null,
                created_at = nowIso,
                updated_at = nowIso,
            )
        }
    }

    companion object {
        const val MAX_BATCH_SIZE = 1_000
    }
}

private class VaultSyncBatchExecutor(
    private val session: VaultDatabaseSession,
    private val json: Json,
) {
    suspend fun applySnapshot(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): SyncPlaylistBatchResult {
        val playlistId = upsertSyncedPlaylist(snapshot, syncedAtIso, idGenerator)
        val existingByVideoId =
            session.database.vaultDatabaseQueries
                .selectAllPlaylistItemsByPlaylistId(playlistId)
                .executeAsList()
                .associateBy { it.video_id }

        var addedCount = 0
        var restoredCount = 0
        snapshot.tracks
            .withIndex()
            .chunked(SqlDelightVaultRepository.MAX_BATCH_SIZE)
            .forEach { chunk ->
                val (chunkAdded, chunkRestored) =
                    upsertRemoteTrackChunk(playlistId, chunk, existingByVideoId, syncedAtIso, idGenerator)
                addedCount += chunkAdded
                restoredCount += chunkRestored
            }

        val remoteVideoIds = snapshot.tracks.mapTo(HashSet(snapshot.tracks.size)) { it.videoId }
        val tombstonedCount =
            tombstoneMissingItems(
                playlistId = playlistId,
                existingItems = existingByVideoId.values,
                remoteVideoIds = remoteVideoIds,
                syncedAtIso = syncedAtIso,
            )

        return SyncPlaylistBatchResult(
            playlistId = playlistId,
            addedCount = addedCount,
            restoredCount = restoredCount,
            tombstonedCount = tombstonedCount,
            totalRemoteCount = snapshot.tracks.size,
        )
    }

    private suspend fun upsertSyncedPlaylist(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): String =
        session.writeImmediate {
            val existing = selectPlaylistByBrowseId(snapshot.browseId).executeAsOneOrNull()
            if (existing == null) {
                val newId = idGenerator()
                insertPlaylist(
                    id = newId,
                    yt_browse_id = snapshot.browseId,
                    title = snapshot.title,
                    description = snapshot.description,
                    cover_local_path = null,
                    sync_mode = SyncMode.AUTO_OFFLINE.name,
                    auto_heal_enabled = 1L,
                    last_synced_at = syncedAtIso,
                    created_at = syncedAtIso,
                    updated_at = syncedAtIso,
                )
                newId
            } else {
                updatePlaylistFromSync(
                    title = snapshot.title,
                    description = snapshot.description,
                    last_synced_at = syncedAtIso,
                    updated_at = syncedAtIso,
                    id = existing.id,
                )
                existing.id
            }
        }

    private suspend fun upsertRemoteTrackChunk(
        playlistId: String,
        chunk: List<IndexedValue<RemoteTrack>>,
        existingByVideoId: Map<String, Playlist_items>,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): Pair<Int, Int> {
        var added = 0
        var restored = 0
        session.writeImmediate {
            chunk.forEach { (position, remoteTrack) ->
                val existingTrack = selectTrackByVideoId(remoteTrack.videoId).executeAsOneOrNull()
                val targetStatus =
                    if (existingTrack?.remote_status == RemoteStatus.REPLACED.name) {
                        RemoteStatus.REPLACED.name
                    } else {
                        RemoteStatus.AVAILABLE.name
                    }
                upsertTrack(
                    video_id = remoteTrack.videoId,
                    replacement_video_id = existingTrack?.replacement_video_id,
                    title = remoteTrack.title,
                    artists_json = json.encodeToString(remoteTrack.artists.toList()),
                    album = remoteTrack.album,
                    duration_sec = remoteTrack.durationSec.toLong(),
                    thumbnail_url = remoteTrack.thumbnailUrl,
                    remote_status = targetStatus,
                    local_audio_path = existingTrack?.local_audio_path,
                    local_cover_path = existingTrack?.local_cover_path,
                    audio_codec = existingTrack?.audio_codec,
                    bitrate_kbps = existingTrack?.bitrate_kbps,
                    file_sha256 = existingTrack?.file_sha256,
                    downloaded_at = existingTrack?.downloaded_at,
                    created_at = existingTrack?.created_at ?: syncedAtIso,
                    updated_at = syncedAtIso,
                )

                val existingItem = existingByVideoId[remoteTrack.videoId]
                if (existingItem == null) {
                    added += 1
                } else if (existingItem.removed_from_remote_at != null) {
                    restored += 1
                }

                upsertPlaylistItem(
                    id = existingItem?.id ?: idGenerator(),
                    playlist_id = playlistId,
                    video_id = remoteTrack.videoId,
                    position = position.toLong(),
                    origin = existingItem?.origin ?: TrackOrigin.REMOTE_SYNC.name,
                    added_at = existingItem?.added_at ?: syncedAtIso,
                    removed_from_remote_at = null,
                    deleted_by_user_locally = existingItem?.deleted_by_user_locally ?: 0L,
                )
            }
        }
        return added to restored
    }

    private suspend fun tombstoneMissingItems(
        playlistId: String,
        existingItems: Collection<Playlist_items>,
        remoteVideoIds: Set<String>,
        syncedAtIso: String,
    ): Int {
        val missing =
            existingItems.filter { item ->
                item.origin == TrackOrigin.REMOTE_SYNC.name &&
                    item.video_id !in remoteVideoIds &&
                    item.removed_from_remote_at == null
            }

        missing.chunked(SqlDelightVaultRepository.MAX_BATCH_SIZE).forEach { chunk ->
            session.writeImmediate {
                chunk.forEach { item ->
                    markPlaylistItemRemovedFromRemote(
                        removed_from_remote_at = syncedAtIso,
                        playlist_id = playlistId,
                        video_id = item.video_id,
                    )
                    val track = selectTrackByVideoId(item.video_id).executeAsOneOrNull()
                    if (track != null && track.remote_status == RemoteStatus.AVAILABLE.name) {
                        updateTrackRemoteStatus(
                            remote_status = RemoteStatus.UNAVAILABLE_ON_YT.name,
                            updated_at = syncedAtIso,
                            video_id = item.video_id,
                        )
                    }
                }
            }
        }
        return missing.size
    }
}
