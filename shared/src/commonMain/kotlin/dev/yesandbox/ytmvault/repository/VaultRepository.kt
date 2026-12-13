package dev.yesandbox.ytmvault.repository

import dev.yesandbox.ytmvault.db.Playlist_items
import dev.yesandbox.ytmvault.db.VaultDatabaseQueries
import dev.yesandbox.ytmvault.db.VaultDatabaseSession
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.ListeningTimestamp
import dev.yesandbox.ytmvault.domain.PendingScrobble
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportSummaryPayload
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.PlaylistItem
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.ScrobbleOutboxStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.domain.TrackOrigin
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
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
 * Track payload persisted during playlist import after deduplication and archive restore.
 */
data class ImportedTrackEntry(
    val position: Int,
    val videoId: String,
    val replacementVideoId: String?,
    val title: String,
    val artists: ImmutableList<String>,
    val album: String?,
    val durationSec: Int,
    val remoteStatus: RemoteStatus,
    val removedFromRemoteAt: String?,
    val localAudioPath: String?,
    val localCoverPath: String?,
    val audioCodec: String?,
    val bitrateKbps: Int?,
    val fileSha256: String?,
    val downloadedAt: String?,
)

/**
 * Domain repository abstracting SQLite WAL persistence for playlists, tracks, and sync state.
 */
@Suppress("TooManyFunctions")
interface VaultRepository {
    suspend fun getPlaylistById(id: String): Playlist?

    suspend fun getPlaylistsBySyncMode(syncMode: SyncMode): ImmutableList<Playlist>

    suspend fun updatePlaylistSyncMode(
        playlistId: String,
        syncMode: SyncMode,
        nowIso: String,
    )

    suspend fun getPlaylistTracks(playlistId: String): ImmutableList<Track>

    suspend fun getPlaylistItems(
        playlistId: String,
        includeDeletedLocally: Boolean = false,
    ): ImmutableList<PlaylistItem>

    suspend fun getTrackByVideoId(videoId: String): Track?

    suspend fun getTrackByFileSha256(fileSha256: String): Track?

    suspend fun searchTracks(query: String): ImmutableList<Track>

    suspend fun applyRemotePlaylistSnapshot(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): SyncPlaylistBatchResult

    suspend fun saveImportedPlaylist(
        playlist: Playlist,
        tracks: List<ImportedTrackEntry>,
        nowIso: String,
        idGenerator: () -> String,
    ): String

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

    suspend fun getDownloadJobByVideoId(videoId: String): DownloadJob?

    suspend fun listDownloadJobs(): ImmutableList<DownloadJob>

    suspend fun claimNextDownloadJob(nowIso: String): DownloadJob?

    @Suppress("LongParameterList")
    suspend fun updateDownloadJobStatus(
        jobId: String,
        status: DownloadStatus,
        attempts: Int,
        lastError: String?,
        nextRetryAt: String?,
        updatedAtIso: String,
    )

    suspend fun pauseDownloadJob(
        jobId: String,
        nowIso: String,
    )

    suspend fun resumeDownloadJob(
        jobId: String,
        nowIso: String,
    )

    suspend fun pauseAllDownloadJobs(nowIso: String)

    suspend fun resumeAllDownloadJobs(nowIso: String)

    suspend fun resetStuckRunningJobs(nowIso: String)

    suspend fun clearCompletedDownloadJobs()

    @Suppress("LongParameterList")
    suspend fun updateTrackLocalMedia(
        videoId: String,
        localAudioPath: String,
        localCoverPath: String?,
        audioCodec: String,
        bitrateKbps: Int,
        fileSha256: String,
        downloadedAtIso: String,
    )

    suspend fun bindTrackReplacement(
        videoId: String,
        replacementVideoId: String,
        updatedAtIso: String,
    )

    suspend fun updateTrackDuration(
        videoId: String,
        durationSec: Int,
        updatedAtIso: String,
    )

    @Suppress("LongParameterList")
    suspend fun updateTrackEnrichedMetadata(
        videoId: String,
        album: String? = null,
        releaseYear: Int? = null,
        genre: String? = null,
        isrc: String? = null,
        mbid: String? = null,
        hdCoverUrl: String? = null,
        metadataSource: String,
        enrichedAtIso: String,
    ) {}

    suspend fun getTracksPendingEnrichment(limit: Int = 50): ImmutableList<Track> = persistentListOf()

    suspend fun listAllPlaylists(): ImmutableList<Playlist>

    suspend fun listAllTracks(): ImmutableList<Track>

    suspend fun getVaultHealthSummary(): VaultHealthSummary

    suspend fun recordListeningEvent(
        event: ListeningEvent,
        createdAtIso: String,
    )

    suspend fun getRecentListeningEvents(
        limit: Int,
        offset: Int = 0,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<ListeningEvent>

    suspend fun getListeningSummary(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ListeningSummary

    suspend fun getUniqueAlbumsCount(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): Long

    suspend fun getTopArtists(
        fromIso: String,
        toIso: String,
        limit: Int = 20,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<ArtistPlayStat>

    suspend fun getTopTracks(
        fromIso: String,
        toIso: String,
        limit: Int = 20,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<TrackPlayStat>

    suspend fun getTopAlbums(
        fromIso: String,
        toIso: String,
        limit: Int = 20,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<AlbumPlayStat>

    suspend fun getListeningTimestamps(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<ListeningTimestamp>

    suspend fun getListeningEventsBetween(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<ListeningEvent>

    suspend fun getKnownArtistsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): Set<String>

    suspend fun getKnownAlbumsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): Set<Pair<String, String>>

    suspend fun getKnownTracksBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): Set<Pair<String, String>>

    suspend fun getGenreStats(
        fromIso: String,
        toIso: String,
        limit: Int = 10,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<GenreStat>

    suspend fun getDecadeStats(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter = InsightsSourceFilter.ALL_SOURCES,
    ): ImmutableList<DecadeStat>

    suspend fun getTrackCoversByVideoIds(videoIds: Collection<String>): Map<String, String>

    suspend fun importListeningEventsBatch(
        events: List<ListeningEvent>,
        createdAtIso: String,
    ): Int

    suspend fun getPendingScrobbles(
        nowIso: String,
        limit: Int = 50,
    ): ImmutableList<PendingScrobble>

    suspend fun updateScrobbleOutboxStatus(update: ScrobbleOutboxUpdate)

    suspend fun getTrackLyrics(videoId: String): TrackLyrics?

    suspend fun upsertTrackLyrics(lyrics: TrackLyrics)

    suspend fun deleteTrackLyrics(videoId: String)

    suspend fun savePeriodicReport(report: PeriodicReport)

    suspend fun listPeriodicReports(limit: Int = 20): ImmutableList<PeriodicReport>

    suspend fun getPeriodicReportById(id: String): PeriodicReport?

    suspend fun getLatestPeriodicReportByType(reportType: PeriodicReportType): PeriodicReport?

    suspend fun hasPeriodicReportForWindow(
        reportType: PeriodicReportType,
        sourceFilter: InsightsSourceFilter,
        periodStart: String,
        periodEnd: String,
    ): Boolean

    suspend fun markPeriodicReportNotified(
        id: String,
        notifiedAtIso: String,
    )
}

/**
 * Parameter object for updating a row in `scrobble_outbox`.
 */
data class ScrobbleOutboxUpdate(
    val outboxId: String,
    val status: ScrobbleOutboxStatus,
    val attempts: Int,
    val lastError: String? = null,
    val nextRetryAtIso: String? = null,
    val sentAtIso: String? = null,
    val updatedAtIso: String,
)

/**
 * SQLDelight-backed [VaultRepository] enforcing `BEGIN IMMEDIATE` write transactions
 * and chunked batching (`<= 1,000` rows per transaction).
 */
@Suppress("TooManyFunctions", "LargeClass")
class SqlDelightVaultRepository(
    private val session: VaultDatabaseSession,
    private val json: Json,
) : VaultRepository {
    private val queries: VaultDatabaseQueries
        get() = session.database.vaultDatabaseQueries

    private val syncBatchExecutor = VaultSyncBatchExecutor(session, json)
    private val importBatchExecutor = VaultImportBatchExecutor(session, json)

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

    override suspend fun updatePlaylistSyncMode(
        playlistId: String,
        syncMode: SyncMode,
        nowIso: String,
    ) {
        session.writeImmediate {
            val existing = selectPlaylistById(playlistId).executeAsOneOrNull() ?: return@writeImmediate
            updatePlaylistSyncPolicy(
                sync_mode = syncMode.name,
                auto_heal_enabled = existing.auto_heal_enabled,
                updated_at = nowIso,
                id = playlistId,
            )
        }
    }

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

    override suspend fun getTrackByFileSha256(fileSha256: String): Track? =
        queries
            .selectTrackByFileSha256(fileSha256)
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

    override suspend fun saveImportedPlaylist(
        playlist: Playlist,
        tracks: List<ImportedTrackEntry>,
        nowIso: String,
        idGenerator: () -> String,
    ): String =
        importBatchExecutor.saveImported(
            playlist = playlist,
            tracks = tracks,
            nowIso = nowIso,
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

    override suspend fun getDownloadJobByVideoId(videoId: String): DownloadJob? =
        queries
            .selectDownloadJobByVideoId(videoId)
            .executeAsOneOrNull()
            ?.toDomain()

    override suspend fun listDownloadJobs(): ImmutableList<DownloadJob> =
        queries
            .selectAllDownloadJobs()
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun claimNextDownloadJob(nowIso: String): DownloadJob? =
        session.writeImmediate {
            val next = selectNextPendingDownloadJob(nowIso).executeAsOneOrNull() ?: return@writeImmediate null
            updateDownloadJobStatus(
                status = DownloadStatus.RUNNING.name,
                attempts = next.attempts,
                last_error = next.last_error,
                next_retry_at = next.next_retry_at,
                updated_at = nowIso,
                id = next.id,
            )
            selectDownloadJobById(next.id).executeAsOneOrNull()?.toDomain()
        }

    override suspend fun updateDownloadJobStatus(
        jobId: String,
        status: DownloadStatus,
        attempts: Int,
        lastError: String?,
        nextRetryAt: String?,
        updatedAtIso: String,
    ) {
        session.writeImmediate {
            updateDownloadJobStatus(
                status = status.name,
                attempts = attempts.toLong(),
                last_error = lastError,
                next_retry_at = nextRetryAt,
                updated_at = updatedAtIso,
                id = jobId,
            )
        }
    }

    override suspend fun pauseDownloadJob(
        jobId: String,
        nowIso: String,
    ) {
        session.writeImmediate {
            pauseDownloadJobById(updated_at = nowIso, id = jobId)
        }
    }

    override suspend fun resumeDownloadJob(
        jobId: String,
        nowIso: String,
    ) {
        session.writeImmediate {
            resumeDownloadJobById(updated_at = nowIso, id = jobId)
        }
    }

    override suspend fun pauseAllDownloadJobs(nowIso: String) {
        session.writeImmediate {
            pauseAllRunnableDownloadJobs(updated_at = nowIso)
        }
    }

    override suspend fun resumeAllDownloadJobs(nowIso: String) {
        session.writeImmediate {
            resumeAllPausedDownloadJobs(updated_at = nowIso)
        }
    }

    override suspend fun resetStuckRunningJobs(nowIso: String) {
        session.writeImmediate {
            resetRunningDownloadJobs(updated_at = nowIso)
        }
    }

    override suspend fun clearCompletedDownloadJobs() {
        session.writeImmediate {
            deleteCompletedDownloadJobs()
        }
    }

    override suspend fun updateTrackLocalMedia(
        videoId: String,
        localAudioPath: String,
        localCoverPath: String?,
        audioCodec: String,
        bitrateKbps: Int,
        fileSha256: String,
        downloadedAtIso: String,
    ) {
        session.writeImmediate {
            updateTrackLocalMedia(
                local_audio_path = localAudioPath,
                local_cover_path = localCoverPath,
                audio_codec = audioCodec,
                bitrate_kbps = bitrateKbps.toLong(),
                file_sha256 = fileSha256,
                downloaded_at = downloadedAtIso,
                updated_at = downloadedAtIso,
                video_id = videoId,
            )
        }
    }

    override suspend fun bindTrackReplacement(
        videoId: String,
        replacementVideoId: String,
        updatedAtIso: String,
    ) {
        session.writeImmediate {
            updateTrackReplacement(
                replacement_video_id = replacementVideoId,
                updated_at = updatedAtIso,
                video_id = videoId,
            )
        }
    }

    override suspend fun updateTrackDuration(
        videoId: String,
        durationSec: Int,
        updatedAtIso: String,
    ) {
        if (durationSec <= 0) return
        session.writeImmediate {
            updateTrackDuration(
                duration_sec = durationSec.toLong(),
                updated_at = updatedAtIso,
                video_id = videoId,
            )
        }
    }

    @Suppress("LongParameterList")
    override suspend fun updateTrackEnrichedMetadata(
        videoId: String,
        album: String?,
        releaseYear: Int?,
        genre: String?,
        isrc: String?,
        mbid: String?,
        hdCoverUrl: String?,
        metadataSource: String,
        enrichedAtIso: String,
    ) {
        session.writeImmediate {
            updateTrackEnrichedMetadata(
                album,
                releaseYear?.toLong(),
                genre,
                isrc,
                mbid,
                hdCoverUrl,
                metadataSource,
                enrichedAtIso,
                enrichedAtIso,
                videoId,
            )
        }
    }

    override suspend fun getTracksPendingEnrichment(limit: Int): ImmutableList<Track> =
        queries
            .selectTracksPendingEnrichment(limit.toLong())
            .executeAsList()
            .map { it.toDomain(json) }
            .toImmutableList()

    override suspend fun listAllPlaylists(): ImmutableList<Playlist> =
        queries
            .selectAllPlaylists()
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun listAllTracks(): ImmutableList<Track> =
        queries
            .selectAllTracks()
            .executeAsList()
            .map { it.toDomain(json) }
            .toImmutableList()

    override suspend fun getVaultHealthSummary(): VaultHealthSummary {
        val playlists = queries.selectAllPlaylists().executeAsList()
        val tracks = queries.selectAllTracks().executeAsList()
        val jobs = queries.selectAllDownloadJobs().executeAsList()
        return VaultHealthSummary(
            totalPlaylists = playlists.size,
            totalTracks = tracks.size,
            downloadedTracks = tracks.count { it.local_audio_path != null },
            unavailableTracks = tracks.count { it.remote_status == RemoteStatus.UNAVAILABLE_ON_YT.name },
            pendingJobs =
                jobs.count {
                    it.status == DownloadStatus.PENDING.name || it.status == DownloadStatus.RUNNING.name
                },
            failedJobs = jobs.count { it.status == DownloadStatus.FAILED.name },
            pausedJobs = jobs.count { it.status == DownloadStatus.PAUSED.name },
        )
    }

    override suspend fun recordListeningEvent(
        event: ListeningEvent,
        createdAtIso: String,
    ) {
        session.writeImmediate {
            insertListeningEvent(
                id = event.id,
                video_id = event.videoId,
                track_title = event.trackTitle,
                artist_name = event.artistName,
                album_title = event.albumTitle,
                duration_sec = event.durationSec?.toLong(),
                duration_listened_sec = event.durationListenedSec.toLong(),
                mbid = event.mbid,
                source = event.source.name,
                played_at = event.playedAt,
                created_at = createdAtIso,
            )
            if (event.source != ListeningEventSource.LASTFM_IMPORT &&
                event.source != ListeningEventSource.LISTENBRAINZ_IMPORT
            ) {
                enqueueScrobbleIfEventExists(
                    id = "scrobble_${event.id}",
                    listening_event_id = event.id,
                    status = ScrobbleOutboxStatus.PENDING.name,
                    attempts = 0L,
                    last_error = null,
                    next_retry_at = null,
                    sent_at = null,
                    created_at = createdAtIso,
                    updated_at = createdAtIso,
                    id_ = event.id,
                )
            }
        }
    }

    private fun InsightsSourceFilter.sqlNames(): List<String> = includedSources().map { it.name }

    override suspend fun getRecentListeningEvents(
        limit: Int,
        offset: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningEvent> =
        queries
            .selectRecentListeningEventsFiltered(sourceFilter.sqlNames(), limit.toLong(), offset.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getListeningSummary(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ListeningSummary =
        queries
            .selectListeningSummaryFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso)
            .executeAsOne()
            .toDomain()

    override suspend fun getUniqueAlbumsCount(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Long =
        queries
            .selectUniqueAlbumsCountFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso)
            .executeAsOne()

    override suspend fun getTopArtists(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ArtistPlayStat> =
        queries
            .selectTopArtistsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso, limit.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getTopTracks(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<TrackPlayStat> =
        queries
            .selectTopTracksFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso, limit.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getTopAlbums(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<AlbumPlayStat> =
        queries
            .selectTopAlbumsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso, limit.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getListeningTimestamps(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningTimestamp> =
        queries
            .selectListeningTimestampsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso)
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getListeningEventsBetween(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningEvent> =
        queries
            .selectListeningEventsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso)
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getKnownArtistsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<String> =
        queries
            .selectKnownArtistsBefore(sourceFilter.sqlNames(), beforeIso)
            .executeAsList()
            .toSet()

    override suspend fun getKnownAlbumsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<Pair<String, String>> =
        queries
            .selectKnownAlbumsBefore(sourceFilter.sqlNames(), beforeIso)
            .executeAsList()
            .map { row -> row.artist_name to row.album_title }
            .toSet()

    override suspend fun getKnownTracksBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<Pair<String, String>> =
        queries
            .selectKnownTracksBefore(sourceFilter.sqlNames(), beforeIso)
            .executeAsList()
            .map { it.artist_name to it.track_title }
            .toSet()

    override suspend fun getGenreStats(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<GenreStat> =
        queries
            .selectGenreStatsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso, limit.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun getDecadeStats(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<DecadeStat> =
        queries
            .selectDecadeStatsFilteredBetween(sourceFilter.sqlNames(), fromIso, toIso)
            .executeAsList()
            .mapNotNull { it.toDomain() }
            .toImmutableList()

    override suspend fun getTrackCoversByVideoIds(videoIds: Collection<String>): Map<String, String> {
        val ids = videoIds.distinct()
        if (ids.isEmpty()) return emptyMap()
        return ids
            .chunked(MAX_BATCH_SIZE)
            .flatMap { chunk ->
                queries.selectTrackCoversByVideoIds(chunk).executeAsList()
            }.mapNotNull { row ->
                row.cover_url?.let { row.video_id to it }
            }.toMap()
    }

    override suspend fun importListeningEventsBatch(
        events: List<ListeningEvent>,
        createdAtIso: String,
    ): Int {
        if (events.isEmpty()) return 0
        var insertedTotal = 0
        events.chunked(MAX_BATCH_SIZE).forEach { chunk ->
            insertedTotal +=
                session.writeImmediate {
                    val before =
                        selectListeningSummaryBetween(MIN_ISO_BOUND, MAX_ISO_BOUND)
                            .executeAsOne()
                            .total_plays
                    chunk.forEach { event ->
                        insertListeningEvent(
                            id = event.id,
                            video_id = event.videoId,
                            track_title = event.trackTitle,
                            artist_name = event.artistName,
                            album_title = event.albumTitle,
                            duration_sec = event.durationSec?.toLong(),
                            duration_listened_sec = event.durationListenedSec.toLong(),
                            mbid = event.mbid,
                            source = event.source.name,
                            played_at = event.playedAt,
                            created_at = createdAtIso,
                        )
                    }
                    val after =
                        selectListeningSummaryBetween(MIN_ISO_BOUND, MAX_ISO_BOUND)
                            .executeAsOne()
                            .total_plays
                    (after - before).toInt().coerceAtLeast(0)
                }
        }
        return insertedTotal
    }

    override suspend fun getPendingScrobbles(
        nowIso: String,
        limit: Int,
    ): ImmutableList<PendingScrobble> =
        queries
            .selectPendingScrobbles(nowIso, limit.toLong())
            .executeAsList()
            .map { it.toDomain() }
            .toImmutableList()

    override suspend fun updateScrobbleOutboxStatus(update: ScrobbleOutboxUpdate) {
        session.writeImmediate {
            updateScrobbleOutboxStatus(
                status = update.status.name,
                attempts = update.attempts.toLong(),
                last_error = update.lastError,
                next_retry_at = update.nextRetryAtIso,
                sent_at = update.sentAtIso,
                updated_at = update.updatedAtIso,
                id = update.outboxId,
            )
        }
    }

    override suspend fun getTrackLyrics(videoId: String): TrackLyrics? =
        queries
            .selectTrackLyricsByVideoId(videoId)
            .executeAsOneOrNull()
            ?.toDomain()

    override suspend fun upsertTrackLyrics(lyrics: TrackLyrics) {
        session.writeImmediate {
            upsertTrackLyrics(
                video_id = lyrics.videoId,
                synced_lrc = lyrics.syncedLrc,
                plain_lyrics = lyrics.plainLyrics,
                source = lyrics.source,
                language = lyrics.language,
                is_synced = if (lyrics.isSynced) 1L else 0L,
                fetched_at = lyrics.fetchedAt,
            )
        }
    }

    override suspend fun deleteTrackLyrics(videoId: String) {
        session.writeImmediate {
            deleteTrackLyricsByVideoId(videoId)
        }
    }

    override suspend fun savePeriodicReport(report: PeriodicReport) {
        val payloadJson = json.encodeToString(report.summary)
        session.writeImmediate {
            upsertPeriodicReport(
                id = report.id,
                report_type = report.reportType.name,
                source_filter = report.sourceFilter.name,
                period_start = report.periodStart,
                period_end = report.periodEnd,
                payload_json = payloadJson,
                generated_at = report.generatedAt,
                notified_at = report.notifiedAt,
            )
        }
    }

    override suspend fun listPeriodicReports(limit: Int): ImmutableList<PeriodicReport> =
        queries
            .selectPeriodicReports(limit.toLong())
            .executeAsList()
            .map { it.toPeriodicReport() }
            .toImmutableList()

    override suspend fun getPeriodicReportById(id: String): PeriodicReport? =
        queries
            .selectPeriodicReportById(id)
            .executeAsOneOrNull()
            ?.toPeriodicReport()

    override suspend fun getLatestPeriodicReportByType(reportType: PeriodicReportType): PeriodicReport? =
        queries
            .selectLatestPeriodicReportByType(reportType.name)
            .executeAsOneOrNull()
            ?.toPeriodicReport()

    override suspend fun hasPeriodicReportForWindow(
        reportType: PeriodicReportType,
        sourceFilter: InsightsSourceFilter,
        periodStart: String,
        periodEnd: String,
    ): Boolean =
        queries
            .selectPeriodicReportByWindow(
                reportType.name,
                sourceFilter.name,
                periodStart,
                periodEnd,
            ).executeAsOneOrNull() != null

    override suspend fun markPeriodicReportNotified(
        id: String,
        notifiedAtIso: String,
    ) {
        session.writeImmediate {
            markPeriodicReportNotified(notified_at = notifiedAtIso, id = id)
        }
    }

    private fun dev.yesandbox.ytmvault.db.Periodic_reports.toPeriodicReport(): PeriodicReport =
        PeriodicReport(
            id = id,
            reportType = PeriodicReportType.valueOf(report_type),
            sourceFilter = InsightsSourceFilter.valueOf(source_filter),
            periodStart = period_start,
            periodEnd = period_end,
            summary = json.decodeFromString<PeriodicReportSummaryPayload>(payload_json),
            generatedAt = generated_at,
            notifiedAt = notified_at,
        )

    companion object {
        const val MAX_BATCH_SIZE = 1_000
        private const val MIN_ISO_BOUND = "0000-01-01T00:00:00Z"
        private const val MAX_ISO_BOUND = "9999-12-31T23:59:59Z"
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

private class VaultImportBatchExecutor(
    private val session: VaultDatabaseSession,
    private val json: Json,
) {
    suspend fun saveImported(
        playlist: Playlist,
        tracks: List<ImportedTrackEntry>,
        nowIso: String,
        idGenerator: () -> String,
    ): String {
        val playlistId = upsertPlaylist(playlist, nowIso, idGenerator)
        val existingByVideoId =
            session.database.vaultDatabaseQueries
                .selectAllPlaylistItemsByPlaylistId(playlistId)
                .executeAsList()
                .associateBy { it.video_id }

        tracks.chunked(SqlDelightVaultRepository.MAX_BATCH_SIZE).forEach { chunk ->
            upsertImportedChunk(playlistId, chunk, existingByVideoId, nowIso, idGenerator)
        }
        return playlistId
    }

    private suspend fun upsertPlaylist(
        playlist: Playlist,
        nowIso: String,
        idGenerator: () -> String,
    ): String =
        session.writeImmediate {
            val byBrowseId = playlist.ytBrowseId?.let { selectPlaylistByBrowseId(it).executeAsOneOrNull() }
            val existing = byBrowseId ?: selectPlaylistById(playlist.id).executeAsOneOrNull()
            if (existing == null) {
                val targetId = playlist.id.ifBlank { idGenerator() }
                insertPlaylist(
                    id = targetId,
                    yt_browse_id = playlist.ytBrowseId,
                    title = playlist.title,
                    description = playlist.description,
                    cover_local_path = playlist.coverLocalPath,
                    sync_mode = playlist.syncMode.name,
                    auto_heal_enabled = if (playlist.autoHealEnabled) 1L else 0L,
                    last_synced_at = playlist.lastSyncedAt,
                    created_at = playlist.createdAt.ifBlank { nowIso },
                    updated_at = nowIso,
                )
                targetId
            } else {
                updatePlaylistFromSync(
                    title = playlist.title,
                    description = playlist.description ?: existing.description,
                    last_synced_at = existing.last_synced_at,
                    updated_at = nowIso,
                    id = existing.id,
                )
                existing.id
            }
        }

    private suspend fun upsertImportedChunk(
        playlistId: String,
        chunk: List<ImportedTrackEntry>,
        existingByVideoId: Map<String, Playlist_items>,
        nowIso: String,
        idGenerator: () -> String,
    ) {
        session.writeImmediate {
            chunk.forEach { entry ->
                upsertImportedTrack(entry, nowIso)
                upsertImportedPlaylistItem(playlistId, entry, existingByVideoId[entry.videoId], nowIso, idGenerator)
            }
        }
    }

    private fun VaultDatabaseQueries.upsertImportedTrack(
        entry: ImportedTrackEntry,
        nowIso: String,
    ) {
        val existingTrack = selectTrackByVideoId(entry.videoId).executeAsOneOrNull()
        val targetStatus =
            if (existingTrack?.remote_status == RemoteStatus.REPLACED.name) {
                RemoteStatus.REPLACED.name
            } else {
                entry.remoteStatus.name
            }
        upsertTrack(
            video_id = entry.videoId,
            replacement_video_id = existingTrack?.replacement_video_id ?: entry.replacementVideoId,
            title = entry.title,
            artists_json = json.encodeToString(entry.artists.toList()),
            album = entry.album,
            duration_sec = entry.durationSec.toLong(),
            thumbnail_url = existingTrack?.thumbnail_url,
            remote_status = targetStatus,
            local_audio_path = existingTrack?.local_audio_path ?: entry.localAudioPath,
            local_cover_path = existingTrack?.local_cover_path ?: entry.localCoverPath,
            audio_codec = existingTrack?.audio_codec ?: entry.audioCodec,
            bitrate_kbps = existingTrack?.bitrate_kbps ?: entry.bitrateKbps?.toLong(),
            file_sha256 = existingTrack?.file_sha256 ?: entry.fileSha256,
            downloaded_at = existingTrack?.downloaded_at ?: entry.downloadedAt,
            created_at = existingTrack?.created_at ?: nowIso,
            updated_at = nowIso,
        )
        syncLocalMediaAndReplacement(existingTrack, entry, nowIso)
    }

    private fun VaultDatabaseQueries.syncLocalMediaAndReplacement(
        existingTrack: dev.yesandbox.ytmvault.db.Tracks?,
        entry: ImportedTrackEntry,
        nowIso: String,
    ) {
        if (existingTrack?.local_audio_path == null && entry.localAudioPath != null) {
            updateTrackLocalMedia(
                local_audio_path = entry.localAudioPath,
                local_cover_path = entry.localCoverPath ?: existingTrack?.local_cover_path,
                audio_codec = entry.audioCodec ?: existingTrack?.audio_codec,
                bitrate_kbps = entry.bitrateKbps?.toLong() ?: existingTrack?.bitrate_kbps,
                file_sha256 = entry.fileSha256 ?: existingTrack?.file_sha256,
                downloaded_at = entry.downloadedAt ?: nowIso,
                updated_at = nowIso,
                video_id = entry.videoId,
            )
        }
        if (entry.replacementVideoId != null && existingTrack?.replacement_video_id == null) {
            updateTrackReplacement(
                replacement_video_id = entry.replacementVideoId,
                updated_at = nowIso,
                video_id = entry.videoId,
            )
        }
    }

    private fun VaultDatabaseQueries.upsertImportedPlaylistItem(
        playlistId: String,
        entry: ImportedTrackEntry,
        existingItem: Playlist_items?,
        nowIso: String,
        idGenerator: () -> String,
    ) {
        upsertPlaylistItem(
            id = existingItem?.id ?: idGenerator(),
            playlist_id = playlistId,
            video_id = entry.videoId,
            position = entry.position.toLong(),
            origin = existingItem?.origin ?: TrackOrigin.IMPORTED.name,
            added_at = existingItem?.added_at ?: nowIso,
            removed_from_remote_at = entry.removedFromRemoteAt,
            deleted_by_user_locally = 0L,
        )
    }
}
