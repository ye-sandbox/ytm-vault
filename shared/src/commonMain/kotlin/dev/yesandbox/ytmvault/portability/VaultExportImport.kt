package dev.yesandbox.ytmvault.portability

import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Callback invoked when an imported track has a dead `video_id` (`UNAVAILABLE_ON_YT`)
 * and no local audio file, queueing it for metadata-based Auto-Heal resolution.
 */
fun interface AutoHealQueue {
    suspend fun enqueueAutoHeal(
        videoId: String,
        playlistId: String,
    )
}

/**
 * Exports and imports playlists across `.ytvault.json` (v1), `.ytvault.zip`, `.m3u8`, and `.csv`
 * with `video_id` and SHA-256 deduplication, offline `.zip` restore, and Auto-Heal queueing.
 */
@Suppress("TooManyFunctions")
class VaultExportImport(
    private val repository: VaultRepository,
    private val blobStore: VaultBlobStore,
    private val json: Json,
    private val autoHealQueue: AutoHealQueue = AutoHealQueue { _, _ -> },
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
) {
    private val isoTimestampFormatter: (Long) -> String = { millis ->
        Instant.fromEpochMilliseconds(millis).toString()
    }
    private val prettyJson: Json =
        Json(json) {
            prettyPrint = true
        }

    suspend fun exportJson(playlistId: String): String {
        val bundle = loadPlaylistBundle(playlistId)
        val manifest =
            buildManifest(
                playlist = bundle.playlist,
                tracks =
                    bundle.tracks.mapIndexed { index, track ->
                        track.toManifestTrack(
                            position = index,
                            removedFromRemoteAt = bundle.removedAtByVideoId[track.videoId],
                            bundledAudioRelpath = null,
                            bundledCoverRelpath = null,
                            fileSha256 = track.fileSha256,
                        )
                    },
            )
        return prettyJson.encodeToString(manifest)
    }

    suspend fun exportJsonToFile(
        playlistId: String,
        destinationPath: String,
    ) {
        blobStore.writeText(destinationPath, exportJson(playlistId))
    }

    suspend fun exportM3u8(playlistId: String): String {
        val bundle = loadPlaylistBundle(playlistId)
        return M3u8Codec.encode(bundle.playlist, bundle.tracks)
    }

    suspend fun exportM3u8ToFile(
        playlistId: String,
        destinationPath: String,
    ) {
        blobStore.writeText(destinationPath, exportM3u8(playlistId))
    }

    suspend fun exportCsv(playlistId: String): String {
        val bundle = loadPlaylistBundle(playlistId)
        return CsvCodec.encode(bundle.tracks, bundle.removedAtByVideoId)
    }

    suspend fun exportCsvToFile(
        playlistId: String,
        destinationPath: String,
    ) {
        blobStore.writeText(destinationPath, exportCsv(playlistId))
    }

    suspend fun exportZip(
        playlistId: String,
        destinationPath: String,
    ): VaultManifest {
        val bundle = loadPlaylistBundle(playlistId)
        val zipEntries = linkedMapOf<String, ByteArray>()
        val manifestTracks =
            bundle.tracks.mapIndexed { index, track ->
                var audioRelPath: String? = null
                var sha256 = track.fileSha256
                val localAudioPath = track.localAudioPath
                if (localAudioPath != null && blobStore.exists(localAudioPath)) {
                    val audioBytes = blobStore.readBytes(localAudioPath)
                    val audioExt = extensionOf(localAudioPath, default = "opus")
                    audioRelPath = "audio/${track.videoId}.$audioExt"
                    zipEntries[audioRelPath] = audioBytes
                    if (sha256 == null) {
                        sha256 = blobStore.sha256Hex(audioBytes)
                    }
                }

                var coverRelPath: String? = null
                val localCoverPath = track.localCoverPath
                if (localCoverPath != null && blobStore.exists(localCoverPath)) {
                    val coverBytes = blobStore.readBytes(localCoverPath)
                    val coverExt = extensionOf(localCoverPath, default = "jpg")
                    coverRelPath = "covers/${track.videoId}.$coverExt"
                    zipEntries[coverRelPath] = coverBytes
                }

                track.toManifestTrack(
                    position = index,
                    removedFromRemoteAt = bundle.removedAtByVideoId[track.videoId],
                    bundledAudioRelpath = audioRelPath,
                    bundledCoverRelpath = coverRelPath,
                    fileSha256 = sha256,
                )
            }

        val manifest = buildManifest(bundle.playlist, manifestTracks)
        zipEntries[VaultManifest.ZIP_MANIFEST_ENTRY] =
            prettyJson.encodeToString(manifest).encodeToByteArray()
        blobStore.writeZipArchive(destinationPath, zipEntries)
        return manifest
    }

    suspend fun importJson(
        jsonContent: String,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport {
        val manifest = json.decodeFromString<VaultManifest>(jsonContent)
        require(manifest.schemaVersion == VaultManifest.CURRENT_SCHEMA_VERSION) {
            "Unsupported manifest schema_version: ${manifest.schemaVersion}"
        }
        return importManifest(
            manifest = manifest,
            format = PortabilityFormat.YTVAULT_JSON,
            zipEntries = emptyMap(),
            enqueueMissingDownloads = enqueueMissingDownloads,
        )
    }

    suspend fun importJsonFile(
        sourcePath: String,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport = importJson(blobStore.readText(sourcePath), enqueueMissingDownloads)

    suspend fun importZip(
        sourcePath: String,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport {
        val entries = blobStore.readZipArchive(sourcePath)
        val manifestBytes =
            entries[VaultManifest.ZIP_MANIFEST_ENTRY]
                ?: throw IllegalArgumentException("Missing ${VaultManifest.ZIP_MANIFEST_ENTRY} in archive")
        val manifest = json.decodeFromString<VaultManifest>(manifestBytes.decodeToString())
        require(manifest.schemaVersion == VaultManifest.CURRENT_SCHEMA_VERSION) {
            "Unsupported manifest schema_version: ${manifest.schemaVersion}"
        }
        return importManifest(
            manifest = manifest,
            format = PortabilityFormat.YTVAULT_ZIP,
            zipEntries = entries,
            enqueueMissingDownloads = enqueueMissingDownloads,
        )
    }

    suspend fun importM3u8(
        content: String,
        playlistTitle: String? = null,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport {
        val parsed =
            M3u8Codec.decode(
                content = content,
                fallbackTitle = playlistTitle ?: "Imported M3U8 Playlist",
                idGenerator = idGenerator,
            )
        val finalTitle = playlistTitle ?: parsed.title
        val manifest = parsed.copy(title = finalTitle).toManifest()
        return importManifest(
            manifest = manifest,
            format = PortabilityFormat.M3U8,
            zipEntries = emptyMap(),
            enqueueMissingDownloads = enqueueMissingDownloads,
        )
    }

    suspend fun importM3u8File(
        sourcePath: String,
        playlistTitle: String? = null,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport = importM3u8(blobStore.readText(sourcePath), playlistTitle, enqueueMissingDownloads)

    suspend fun importCsv(
        content: String,
        playlistTitle: String? = null,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport {
        val parsed =
            CsvCodec.decode(
                content = content,
                playlistTitle = playlistTitle ?: "Imported CSV Playlist",
                idGenerator = idGenerator,
            )
        return importManifest(
            manifest = parsed.toManifest(),
            format = PortabilityFormat.CSV,
            zipEntries = emptyMap(),
            enqueueMissingDownloads = enqueueMissingDownloads,
        )
    }

    suspend fun importCsvFile(
        sourcePath: String,
        playlistTitle: String? = null,
        enqueueMissingDownloads: Boolean = true,
    ): ImportReport = importCsv(blobStore.readText(sourcePath), playlistTitle, enqueueMissingDownloads)

    private suspend fun importManifest(
        manifest: VaultManifest,
        format: PortabilityFormat,
        zipEntries: Map<String, ByteArray>,
        enqueueMissingDownloads: Boolean,
    ): ImportReport {
        val nowIso = isoTimestampFormatter(nowProvider())
        val resolved = resolveAllTracks(manifest.tracks, zipEntries, nowIso)
        val playlist =
            Playlist(
                id = manifest.playlist.id.ifBlank { idGenerator() },
                ytBrowseId = manifest.playlist.ytBrowseId,
                title = manifest.playlist.title,
                description = manifest.playlist.description,
                coverLocalPath = null,
                syncMode = manifest.playlist.syncMode,
                autoHealEnabled = true,
                lastSyncedAt = null,
                createdAt = nowIso,
                updatedAt = nowIso,
            )

        val savedPlaylistId =
            repository.saveImportedPlaylist(
                playlist = playlist,
                tracks = resolved.entries,
                nowIso = nowIso,
                idGenerator = idGenerator,
            )

        val queueCounts =
            queueMissingTracks(
                entries = resolved.entries,
                playlistId = savedPlaylistId,
                enqueueMissingDownloads = enqueueMissingDownloads,
                nowIso = nowIso,
            )

        return ImportReport(
            playlistId = savedPlaylistId,
            format = format,
            importedTrackCount = resolved.entries.size,
            deduplicatedByVideoIdCount = resolved.dedupVideoIdCount,
            deduplicatedBySha256Count = resolved.dedupSha256Count,
            restoredFromZipCount = resolved.restoredFromZipCount,
            queuedForDownloadCount = queueCounts.first,
            queuedForAutoHealCount = queueCounts.second.size,
            queuedAutoHealVideoIds = queueCounts.second.toImmutableList(),
        )
    }

    private suspend fun resolveAllTracks(
        tracks: List<VaultManifestTrack>,
        zipEntries: Map<String, ByteArray>,
        nowIso: String,
    ): ResolvedTrackBatch {
        var dedupVideoIdCount = 0
        var dedupSha256Count = 0
        var restoredFromZipCount = 0

        val entries =
            tracks.sortedBy { it.position }.map { manifestTrack ->
                val resolution = resolveTrackMedia(manifestTrack, zipEntries, nowIso)
                when (resolution.source) {
                    MediaResolutionSource.DEDUP_VIDEO_ID -> dedupVideoIdCount++
                    MediaResolutionSource.DEDUP_SHA256 -> dedupSha256Count++
                    MediaResolutionSource.RESTORED_FROM_ZIP -> restoredFromZipCount++
                    MediaResolutionSource.NONE -> Unit
                }
                manifestTrack.toImportedEntry(resolution)
            }

        return ResolvedTrackBatch(
            entries = entries,
            dedupVideoIdCount = dedupVideoIdCount,
            dedupSha256Count = dedupSha256Count,
            restoredFromZipCount = restoredFromZipCount,
        )
    }

    private suspend fun queueMissingTracks(
        entries: List<ImportedTrackEntry>,
        playlistId: String,
        enqueueMissingDownloads: Boolean,
        nowIso: String,
    ): Pair<Int, List<String>> {
        var queuedDownloadCount = 0
        val queuedAutoHealIds = mutableListOf<String>()
        entries.forEach { entry ->
            if (entry.localAudioPath == null) {
                if (entry.remoteStatus == RemoteStatus.UNAVAILABLE_ON_YT && entry.replacementVideoId == null) {
                    autoHealQueue.enqueueAutoHeal(entry.videoId, playlistId)
                    queuedAutoHealIds += entry.videoId
                } else if (enqueueMissingDownloads) {
                    repository.enqueueDownloadJob(
                        videoId = entry.videoId,
                        jobId = idGenerator(),
                        nowIso = nowIso,
                    )
                    queuedDownloadCount++
                }
            }
        }
        return queuedDownloadCount to queuedAutoHealIds
    }

    private suspend fun resolveTrackMedia(
        track: VaultManifestTrack,
        zipEntries: Map<String, ByteArray>,
        nowIso: String,
    ): MediaResolution =
        tryDeduplicateByVideoId(track.videoId)
            ?: tryDeduplicateBySha256(track.fileSha256)
            ?: tryRestoreFromZip(track, zipEntries, nowIso)
            ?: MediaResolution(source = MediaResolutionSource.NONE)

    private suspend fun tryDeduplicateByVideoId(videoId: String): MediaResolution? {
        val existing = repository.getTrackByVideoId(videoId)
        val audioPath = existing?.localAudioPath
        return if (existing != null && audioPath != null && blobStore.exists(audioPath)) {
            existing.toResolution(MediaResolutionSource.DEDUP_VIDEO_ID)
        } else {
            null
        }
    }

    private suspend fun tryDeduplicateBySha256(sha256: String?): MediaResolution? {
        if (sha256 == null) return null
        val existing = repository.getTrackByFileSha256(sha256)
        val audioPath = existing?.localAudioPath
        return if (existing != null && audioPath != null && blobStore.exists(audioPath)) {
            existing.toResolution(MediaResolutionSource.DEDUP_SHA256)
        } else {
            null
        }
    }

    private suspend fun tryRestoreFromZip(
        track: VaultManifestTrack,
        zipEntries: Map<String, ByteArray>,
        nowIso: String,
    ): MediaResolution? {
        val audioRelPath = track.bundledAudioRelpath?.trimStart('/')
        val audioBytes = audioRelPath?.let { zipEntries[it] }
        return if (audioRelPath != null && audioBytes != null) {
            val actualSha = blobStore.sha256Hex(audioBytes)
            val expectedSha = track.fileSha256
            if (expectedSha != null && !expectedSha.equals(actualSha, ignoreCase = true)) {
                error("SHA-256 mismatch for bundled audio $audioRelPath")
            }
            val audioExt = extensionOf(audioRelPath, default = "opus")
            val restoredAudioPath = blobStore.writeAudio(track.videoId, audioExt, audioBytes)
            val restoredCoverPath = restoreCoverFromZip(track, zipEntries)
            MediaResolution(
                source = MediaResolutionSource.RESTORED_FROM_ZIP,
                localAudioPath = restoredAudioPath,
                localCoverPath = restoredCoverPath,
                audioCodec = audioExt,
                bitrateKbps = null,
                fileSha256 = actualSha,
                downloadedAt = nowIso,
            )
        } else {
            null
        }
    }

    private suspend fun restoreCoverFromZip(
        track: VaultManifestTrack,
        zipEntries: Map<String, ByteArray>,
    ): String? {
        val coverRelPath = track.bundledCoverRelpath?.trimStart('/')
        val coverBytes = coverRelPath?.let { zipEntries[it] }
        return if (coverRelPath != null && coverBytes != null) {
            blobStore.writeCover(
                track.videoId,
                extensionOf(coverRelPath, default = "jpg"),
                coverBytes,
            )
        } else {
            null
        }
    }

    private fun Track.toResolution(source: MediaResolutionSource): MediaResolution =
        MediaResolution(
            source = source,
            localAudioPath = localAudioPath,
            localCoverPath = localCoverPath,
            audioCodec = audioCodec,
            bitrateKbps = bitrateKbps,
            fileSha256 = fileSha256,
            downloadedAt = downloadedAt,
        )

    private fun VaultManifestTrack.toImportedEntry(resolution: MediaResolution): ImportedTrackEntry =
        ImportedTrackEntry(
            position = position,
            videoId = videoId,
            replacementVideoId = replacementVideoId,
            title = title,
            artists = artists.toImmutableList(),
            album = album,
            durationSec = durationSec,
            remoteStatus = remoteStatus,
            removedFromRemoteAt = removedFromRemoteAt,
            localAudioPath = resolution.localAudioPath,
            localCoverPath = resolution.localCoverPath,
            audioCodec = resolution.audioCodec,
            bitrateKbps = resolution.bitrateKbps,
            fileSha256 = resolution.fileSha256 ?: fileSha256,
            downloadedAt = resolution.downloadedAt,
        )

    private suspend fun loadPlaylistBundle(playlistId: String): PlaylistExportBundle {
        val playlist =
            repository.getPlaylistById(playlistId)
                ?: throw IllegalArgumentException("Playlist not found: $playlistId")
        val tracks = repository.getPlaylistTracks(playlistId)
        val removedAtByVideoId =
            repository
                .getPlaylistItems(playlistId)
                .associate { it.videoId to it.removedFromRemoteAt }
        return PlaylistExportBundle(
            playlist = playlist,
            tracks = tracks,
            removedAtByVideoId = removedAtByVideoId,
        )
    }

    private fun buildManifest(
        playlist: Playlist,
        tracks: List<VaultManifestTrack>,
    ): VaultManifest =
        VaultManifest(
            schemaVersion = VaultManifest.CURRENT_SCHEMA_VERSION,
            exportedAt = isoTimestampFormatter(nowProvider()),
            playlist =
                VaultManifestPlaylist(
                    id = playlist.id,
                    ytBrowseId = playlist.ytBrowseId,
                    title = playlist.title,
                    description = playlist.description,
                    syncMode = playlist.syncMode,
                ),
            tracks = tracks,
        )

    private fun ParsedImportPlaylist.toManifest(): VaultManifest =
        VaultManifest(
            schemaVersion = VaultManifest.CURRENT_SCHEMA_VERSION,
            exportedAt = isoTimestampFormatter(nowProvider()),
            playlist =
                VaultManifestPlaylist(
                    id = idGenerator(),
                    ytBrowseId = null,
                    title = title,
                    description = null,
                    syncMode = SyncMode.MANUAL,
                ),
            tracks =
                tracks.map { track ->
                    VaultManifestTrack(
                        position = track.position,
                        videoId = track.videoId,
                        replacementVideoId = track.replacementVideoId,
                        title = track.title,
                        artists = track.artists,
                        album = track.album,
                        durationSec = track.durationSec,
                        remoteStatus = track.remoteStatus,
                        removedFromRemoteAt = track.removedFromRemoteAt,
                        fileSha256 = track.fileSha256,
                    )
                },
        )

    private fun Track.toManifestTrack(
        position: Int,
        removedFromRemoteAt: String?,
        bundledAudioRelpath: String?,
        bundledCoverRelpath: String?,
        fileSha256: String?,
    ): VaultManifestTrack =
        VaultManifestTrack(
            position = position,
            videoId = videoId,
            replacementVideoId = replacementVideoId,
            title = title,
            artists = artists,
            album = album,
            durationSec = durationSec,
            remoteStatus = remoteStatus,
            removedFromRemoteAt = removedFromRemoteAt,
            bundledAudioRelpath = bundledAudioRelpath,
            bundledCoverRelpath = bundledCoverRelpath,
            fileSha256 = fileSha256,
        )

    private fun extensionOf(
        path: String,
        default: String,
    ): String {
        val fileName = path.substringAfterLast('/').substringAfterLast('\\')
        val ext = fileName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return ext.ifBlank { default }
    }

    private enum class MediaResolutionSource {
        DEDUP_VIDEO_ID,
        DEDUP_SHA256,
        RESTORED_FROM_ZIP,
        NONE,
    }

    private data class ResolvedTrackBatch(
        val entries: List<ImportedTrackEntry>,
        val dedupVideoIdCount: Int,
        val dedupSha256Count: Int,
        val restoredFromZipCount: Int,
    )

    private data class PlaylistExportBundle(
        val playlist: Playlist,
        val tracks: List<Track>,
        val removedAtByVideoId: Map<String, String?>,
    )

    private data class MediaResolution(
        val source: MediaResolutionSource,
        val localAudioPath: String? = null,
        val localCoverPath: String? = null,
        val audioCodec: String? = null,
        val bitrateKbps: Int? = null,
        val fileSha256: String? = null,
        val downloadedAt: String? = null,
    )
}
