package dev.yesandbox.ytmvault

import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.AudioStream
import dev.yesandbox.ytmvault.domain.DecadeStat
import dev.yesandbox.ytmvault.domain.DownloadJob
import dev.yesandbox.ytmvault.domain.DownloadStatus
import dev.yesandbox.ytmvault.domain.GenreStat
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningSummary
import dev.yesandbox.ytmvault.domain.ListeningTimestamp
import dev.yesandbox.ytmvault.domain.PendingScrobble
import dev.yesandbox.ytmvault.domain.PeriodicReport
import dev.yesandbox.ytmvault.domain.PeriodicReportType
import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.PlaylistItem
import dev.yesandbox.ytmvault.domain.RemoteAccountPlaylist
import dev.yesandbox.ytmvault.domain.RemotePlaylistSnapshot
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.domain.TrackLyrics
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.domain.YouTubeMediaProvider
import dev.yesandbox.ytmvault.player.AudioBackendState
import dev.yesandbox.ytmvault.player.AudioPlayer
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.repository.DeleteTrackResult
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.ScrobbleOutboxUpdate
import dev.yesandbox.ytmvault.repository.SyncPlaylistBatchResult
import dev.yesandbox.ytmvault.repository.VaultRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class FakeAudioPlayer : AudioPlayer {
    private val _state = MutableStateFlow(AudioBackendState())
    override val state: StateFlow<AudioBackendState> = _state.asStateFlow()

    val playedSources = mutableListOf<String>()

    @Suppress("LongParameterList")
    override suspend fun playSource(
        source: String,
        title: String,
        artist: String,
        cacheKey: String?,
        album: String?,
        artworkUri: String?,
    ) {
        playedSources += source
        _state.value =
            _state.value.copy(
                status = PlaybackStatus.PLAYING,
                positionMs = 0L,
                durationMs = 180_000L,
                errorMessage = null,
            )
    }

    override suspend fun pause() {
        _state.value = _state.value.copy(status = PlaybackStatus.PAUSED)
    }

    override suspend fun resume() {
        _state.value = _state.value.copy(status = PlaybackStatus.PLAYING)
    }

    override suspend fun seekTo(positionMs: Long) {
        _state.value = _state.value.copy(positionMs = positionMs)
    }

    override suspend fun stop() {
        _state.value = _state.value.copy(status = PlaybackStatus.IDLE, positionMs = 0L)
    }

    override fun release() = Unit

    fun emitProgress(
        positionMs: Long,
        durationMs: Long = 180_000L,
    ) {
        _state.value =
            _state.value.copy(
                status = PlaybackStatus.PLAYING,
                positionMs = positionMs,
                durationMs = durationMs,
            )
    }

    fun emitEnded() {
        _state.value = _state.value.copy(status = PlaybackStatus.ENDED)
    }
}

internal class FakeMediaProvider : YouTubeMediaProvider {
    var searchResults: ImmutableList<RemoteTrack> = persistentListOf()
    var accountPlaylists: ImmutableList<RemoteAccountPlaylist> = persistentListOf()
    var accountPlaylistsError: Throwable? = null
    var resolvedStream: AudioStream? = null
    var remoteSnapshot: RemotePlaylistSnapshot? = null

    override suspend fun searchTracks(
        query: String,
        limit: Int,
    ): ImmutableList<RemoteTrack> = searchResults

    override suspend fun fetchAccountPlaylists(): ImmutableList<RemoteAccountPlaylist> {
        accountPlaylistsError?.let { throw it }
        return accountPlaylists
    }

    override suspend fun fetchPlaylist(browseId: String): RemotePlaylistSnapshot =
        remoteSnapshot ?: RemotePlaylistSnapshot(
            browseId = browseId,
            title = "Fake Playlist",
            description = null,
            tracks = persistentListOf(),
        )

    override suspend fun resolveAudioStream(
        videoId: String,
        allowAuthenticatedSession: Boolean,
    ): AudioStream? = resolvedStream
}

internal class FakeVaultBlobStore : VaultBlobStore {
    val textFiles = mutableMapOf<String, String>()

    override suspend fun exists(path: String): Boolean = textFiles.containsKey(path)

    override suspend fun readBytes(path: String): ByteArray = byteArrayOf()

    override suspend fun writeAudio(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String = "/vault/audio/$videoId.$extension"

    override suspend fun writeCover(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String = "/vault/covers/$videoId.$extension"

    override suspend fun sha256Hex(bytes: ByteArray): String = "deadbeef"

    override suspend fun writeZipArchive(
        destinationPath: String,
        entries: Map<String, ByteArray>,
    ) = Unit

    override suspend fun readZipArchive(sourcePath: String): Map<String, ByteArray> = emptyMap()

    override suspend fun writeText(
        destinationPath: String,
        content: String,
    ) {
        textFiles[destinationPath] = content
    }

    override suspend fun readText(sourcePath: String): String = textFiles[sourcePath].orEmpty()
}

@Suppress("TooManyFunctions")
internal class InMemoryVaultRepository : VaultRepository {
    val playlists = mutableListOf<Playlist>()
    val tracks = mutableListOf<Track>()
    val downloadJobs = mutableListOf<DownloadJob>()
    val listeningEvents = mutableListOf<ListeningEvent>()
    val trackLyrics = mutableMapOf<String, TrackLyrics>()
    val periodicReports = mutableListOf<PeriodicReport>()

    override suspend fun getPlaylistById(id: String): Playlist? = playlists.firstOrNull { it.id == id }

    override suspend fun getPlaylistsBySyncMode(syncMode: SyncMode): ImmutableList<Playlist> =
        playlists.filter { it.syncMode == syncMode }.toImmutableList()

    override suspend fun updatePlaylistSyncMode(
        playlistId: String,
        syncMode: SyncMode,
        nowIso: String,
    ) {
        val index = playlists.indexOfFirst { it.id == playlistId }
        if (index >= 0) {
            playlists[index] = playlists[index].copy(syncMode = syncMode)
        }
    }

    override suspend fun getPlaylistTracks(playlistId: String): ImmutableList<Track> = tracks.toImmutableList()

    override suspend fun getPlaylistItems(
        playlistId: String,
        includeDeletedLocally: Boolean,
    ): ImmutableList<PlaylistItem> = persistentListOf()

    override suspend fun getTrackByVideoId(videoId: String): Track? = tracks.firstOrNull { it.videoId == videoId }

    override suspend fun getTrackByFileSha256(fileSha256: String): Track? =
        tracks
            .firstOrNull { it.fileSha256 == fileSha256 }

    override suspend fun searchTracks(query: String): ImmutableList<Track> =
        tracks
            .filter {
                it.title.contains(query, ignoreCase = true) ||
                    it.artists.any { artist -> artist.contains(query, ignoreCase = true) }
            }.toImmutableList()

    override suspend fun applyRemotePlaylistSnapshot(
        snapshot: RemotePlaylistSnapshot,
        syncedAtIso: String,
        idGenerator: () -> String,
    ): SyncPlaylistBatchResult =
        SyncPlaylistBatchResult(
            playlistId = idGenerator(),
            addedCount = snapshot.tracks.size,
            restoredCount = 0,
            tombstonedCount = 0,
            totalRemoteCount = snapshot.tracks.size,
        )

    override suspend fun saveImportedPlaylist(
        playlist: Playlist,
        tracks: List<ImportedTrackEntry>,
        nowIso: String,
        idGenerator: () -> String,
    ): String = playlist.id

    override suspend fun deleteTrackFromPlaylistLocally(
        playlistId: String,
        videoId: String,
    ): DeleteTrackResult = DeleteTrackResult(false, 0L, null)

    override suspend fun purgeUnreferencedTrack(videoId: String): Boolean = false

    override suspend fun enqueueDownloadJob(
        videoId: String,
        jobId: String,
        nowIso: String,
        priority: Int,
    ) {
        if (downloadJobs.any { it.videoId == videoId }) return
        downloadJobs +=
            DownloadJob(
                id = jobId,
                videoId = videoId,
                status = DownloadStatus.PENDING,
                priority = priority,
                attempts = 0,
                lastError = null,
                nextRetryAt = null,
                createdAt = nowIso,
                updatedAt = nowIso,
            )
    }

    override suspend fun getDownloadJobByVideoId(videoId: String): DownloadJob? =
        downloadJobs
            .firstOrNull { it.videoId == videoId }

    override suspend fun listDownloadJobs(): ImmutableList<DownloadJob> = downloadJobs.toImmutableList()

    override suspend fun claimNextDownloadJob(nowIso: String): DownloadJob? = null

    override suspend fun updateDownloadJobStatus(
        jobId: String,
        status: DownloadStatus,
        attempts: Int,
        lastError: String?,
        nextRetryAt: String?,
        updatedAtIso: String,
    ) = Unit

    override suspend fun pauseDownloadJob(
        jobId: String,
        nowIso: String,
    ) {
        val index = downloadJobs.indexOfFirst { it.id == jobId }
        if (index >= 0) {
            downloadJobs[index] = downloadJobs[index].copy(status = DownloadStatus.PAUSED, updatedAt = nowIso)
        }
    }

    override suspend fun resumeDownloadJob(
        jobId: String,
        nowIso: String,
    ) {
        val index = downloadJobs.indexOfFirst { it.id == jobId }
        if (index >= 0) {
            downloadJobs[index] = downloadJobs[index].copy(status = DownloadStatus.PENDING, updatedAt = nowIso)
        }
    }

    override suspend fun pauseAllDownloadJobs(nowIso: String) {
        downloadJobs.replaceAll {
            if (it.status == DownloadStatus.PENDING || it.status == DownloadStatus.FAILED) {
                it.copy(status = DownloadStatus.PAUSED, updatedAt = nowIso)
            } else {
                it
            }
        }
    }

    override suspend fun resumeAllDownloadJobs(nowIso: String) {
        downloadJobs.replaceAll {
            if (it.status == DownloadStatus.PAUSED) {
                it.copy(status = DownloadStatus.PENDING, updatedAt = nowIso)
            } else {
                it
            }
        }
    }

    override suspend fun resetStuckRunningJobs(nowIso: String) = Unit

    override suspend fun clearCompletedDownloadJobs() {
        downloadJobs.removeAll { it.status == DownloadStatus.DONE }
    }

    override suspend fun updateTrackDuration(
        videoId: String,
        durationSec: Int,
        updatedAtIso: String,
    ) {
        if (durationSec <= 0) return
        val index = tracks.indexOfFirst { it.videoId == videoId }
        if (index >= 0 && tracks[index].durationSec <= 0) {
            tracks[index] = tracks[index].copy(durationSec = durationSec, updatedAt = updatedAtIso)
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
    ) = Unit

    override suspend fun bindTrackReplacement(
        videoId: String,
        replacementVideoId: String,
        updatedAtIso: String,
    ) = Unit

    override suspend fun listAllPlaylists(): ImmutableList<Playlist> = playlists.toImmutableList()

    override suspend fun listAllTracks(): ImmutableList<Track> = tracks.toImmutableList()

    override suspend fun getVaultHealthSummary(): VaultHealthSummary =
        VaultHealthSummary(
            totalPlaylists = playlists.size,
            totalTracks = tracks.size,
            downloadedTracks = tracks.count { !it.localAudioPath.isNullOrBlank() },
            unavailableTracks = tracks.count { it.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT },
            pendingJobs =
                downloadJobs.count {
                    it.status == DownloadStatus.PENDING || it.status == DownloadStatus.RUNNING
                },
            failedJobs = downloadJobs.count { it.status == DownloadStatus.FAILED },
            pausedJobs = downloadJobs.count { it.status == DownloadStatus.PAUSED },
        )

    override suspend fun recordListeningEvent(
        event: ListeningEvent,
        createdAtIso: String,
    ) {
        listeningEvents += event
    }

    private fun findTrack(id: String?): Track? = id?.let { tracks.firstOrNull { t -> t.videoId == it } }

    override suspend fun getRecentListeningEvents(
        limit: Int,
        offset: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningEvent> =
        listeningEvents
            .filter { it.source in sourceFilter.includedSources() }
            .sortedByDescending { it.playedAt }
            .drop(offset)
            .take(limit)
            .toImmutableList()

    override suspend fun getListeningSummary(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ListeningSummary {
        val sources = sourceFilter.includedSources()
        val filtered = listeningEvents.filter { it.source in sources && it.playedAt in fromIso..toIso }
        return ListeningSummary(
            totalPlays = filtered.size.toLong(),
            uniqueArtists =
                filtered
                    .map { it.artistName }
                    .distinct()
                    .size
                    .toLong(),
            uniqueTracks =
                filtered
                    .map { it.trackTitle }
                    .distinct()
                    .size
                    .toLong(),
            totalDurationSec = filtered.sumOf { it.durationListenedSec.toLong() },
        )
    }

    override suspend fun getUniqueAlbumsCount(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Long {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .mapNotNull { it.albumTitle?.takeIf(String::isNotBlank) }
            .distinct()
            .size
            .toLong()
    }

    override suspend fun getTopArtists(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ArtistPlayStat> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .groupBy { it.artistName }
            .map { (artist, events) ->
                ArtistPlayStat(
                    artistName = artist,
                    playCount = events.size.toLong(),
                    totalDurationSec = events.sumOf { it.durationListenedSec.toLong() },
                    coverUrl =
                        events.firstNotNullOfOrNull { ev ->
                            findTrack(ev.videoId)?.let { it.hdCoverUrl ?: it.thumbnailUrl }
                        },
                )
            }.sortedByDescending { it.playCount }
            .take(limit)
            .toImmutableList()
    }

    override suspend fun getTopTracks(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<TrackPlayStat> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .groupBy { it.artistName to it.trackTitle }
            .map { (key, events) ->
                val vid = events.firstOrNull()?.videoId
                TrackPlayStat(
                    artistName = key.first,
                    trackTitle = key.second,
                    videoId = vid,
                    playCount = events.size.toLong(),
                    totalDurationSec = events.sumOf { it.durationListenedSec.toLong() },
                    coverUrl = findTrack(vid)?.let { it.hdCoverUrl ?: it.thumbnailUrl },
                )
            }.sortedByDescending { it.playCount }
            .take(limit)
            .toImmutableList()
    }

    override suspend fun getTopAlbums(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<AlbumPlayStat> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter {
                it.source in sources &&
                    it.playedAt in fromIso..toIso &&
                    !it.albumTitle.isNullOrBlank()
            }.groupBy { it.artistName to it.albumTitle!! }
            .map { (key, events) ->
                AlbumPlayStat(
                    artistName = key.first,
                    albumTitle = key.second,
                    playCount = events.size.toLong(),
                    totalDurationSec = events.sumOf { it.durationListenedSec.toLong() },
                    coverUrl =
                        events.firstNotNullOfOrNull { ev ->
                            findTrack(ev.videoId)?.let { it.hdCoverUrl ?: it.thumbnailUrl }
                        },
                )
            }.sortedByDescending { it.playCount }
            .take(limit)
            .toImmutableList()
    }

    override suspend fun getListeningTimestamps(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningTimestamp> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .map { ListeningTimestamp(it.playedAt, it.durationListenedSec) }
            .toImmutableList()
    }

    override suspend fun getListeningEventsBetween(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<ListeningEvent> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .sortedByDescending { it.playedAt }
            .toImmutableList()
    }

    override suspend fun getKnownArtistsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<String> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt < beforeIso }
            .map { it.artistName }
            .toSet()
    }

    override suspend fun getKnownAlbumsBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<Pair<String, String>> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt < beforeIso && !it.albumTitle.isNullOrBlank() }
            .map { it.artistName to it.albumTitle!! }
            .toSet()
    }

    override suspend fun getKnownTracksBefore(
        beforeIso: String,
        sourceFilter: InsightsSourceFilter,
    ): Set<Pair<String, String>> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt < beforeIso }
            .map { it.artistName to it.trackTitle }
            .toSet()
    }

    override suspend fun getGenreStats(
        fromIso: String,
        toIso: String,
        limit: Int,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<GenreStat> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .mapNotNull { ev ->
                val genre = findTrack(ev.videoId)?.genre?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                genre to ev.durationListenedSec.toLong()
            }.groupBy { it.first }
            .map { (genre, items) ->
                GenreStat(genre = genre, playCount = items.size.toLong(), totalDurationSec = items.sumOf { it.second })
            }.sortedByDescending { it.playCount }
            .take(limit)
            .toImmutableList()
    }

    override suspend fun getDecadeStats(
        fromIso: String,
        toIso: String,
        sourceFilter: InsightsSourceFilter,
    ): ImmutableList<DecadeStat> {
        val sources = sourceFilter.includedSources()
        return listeningEvents
            .filter { it.source in sources && it.playedAt in fromIso..toIso }
            .mapNotNull { ev ->
                val year = findTrack(ev.videoId)?.releaseYear?.takeIf { it > 0 } ?: return@mapNotNull null
                (year / 10) * 10
            }.groupBy { it }
            .map { (decadeStart, items) ->
                DecadeStat(
                    decadeLabel = "${decadeStart}s",
                    decadeStartYear = decadeStart,
                    playCount = items.size.toLong(),
                )
            }.sortedByDescending { it.decadeStartYear }
            .toImmutableList()
    }

    override suspend fun getTrackCoversByVideoIds(videoIds: Collection<String>): Map<String, String> =
        videoIds
            .mapNotNull { id ->
                val cover = findTrack(id)?.let { it.hdCoverUrl ?: it.thumbnailUrl }
                cover?.let { id to it }
            }.toMap()

    override suspend fun importListeningEventsBatch(
        events: List<ListeningEvent>,
        createdAtIso: String,
    ): Int {
        var inserted = 0
        events.forEach { event ->
            val exists =
                listeningEvents.any {
                    it.playedAt == event.playedAt &&
                        it.artistName == event.artistName &&
                        it.trackTitle == event.trackTitle
                }
            if (!exists) {
                listeningEvents += event
                inserted++
            }
        }
        return inserted
    }

    override suspend fun getPendingScrobbles(
        nowIso: String,
        limit: Int,
    ): ImmutableList<PendingScrobble> = persistentListOf()

    override suspend fun updateScrobbleOutboxStatus(update: ScrobbleOutboxUpdate) = Unit

    override suspend fun getTrackLyrics(videoId: String): TrackLyrics? = trackLyrics[videoId]

    override suspend fun upsertTrackLyrics(lyrics: TrackLyrics) {
        trackLyrics[lyrics.videoId] = lyrics
    }

    override suspend fun deleteTrackLyrics(videoId: String) {
        trackLyrics.remove(videoId)
    }

    override suspend fun savePeriodicReport(report: PeriodicReport) {
        periodicReports.removeAll {
            it.reportType == report.reportType &&
                it.sourceFilter == report.sourceFilter &&
                it.periodStart == report.periodStart &&
                it.periodEnd == report.periodEnd
        }
        periodicReports += report
    }

    override suspend fun listPeriodicReports(limit: Int): ImmutableList<PeriodicReport> =
        periodicReports.sortedByDescending { it.generatedAt }.take(limit).toImmutableList()

    override suspend fun getPeriodicReportById(id: String): PeriodicReport? = periodicReports.find { it.id == id }

    override suspend fun getLatestPeriodicReportByType(reportType: PeriodicReportType): PeriodicReport? =
        periodicReports.filter { it.reportType == reportType }.maxByOrNull { it.periodEnd }

    override suspend fun hasPeriodicReportForWindow(
        reportType: PeriodicReportType,
        sourceFilter: InsightsSourceFilter,
        periodStart: String,
        periodEnd: String,
    ): Boolean =
        periodicReports.any {
            it.reportType == reportType &&
                it.sourceFilter == sourceFilter &&
                it.periodStart == periodStart &&
                it.periodEnd == periodEnd
        }

    override suspend fun markPeriodicReportNotified(
        id: String,
        notifiedAtIso: String,
    ) {
        val idx = periodicReports.indexOfFirst { it.id == id }
        if (idx >= 0) {
            periodicReports[idx] = periodicReports[idx].copy(notifiedAt = notifiedAtIso)
        }
    }
}
