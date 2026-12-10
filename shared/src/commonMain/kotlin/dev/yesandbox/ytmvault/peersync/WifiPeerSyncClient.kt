package dev.yesandbox.ytmvault.peersync

import dev.yesandbox.ytmvault.domain.Playlist
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.repository.ImportedTrackEntry
import dev.yesandbox.ytmvault.repository.VaultRepository
import dev.yesandbox.ytmvault.util.VaultIds
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.collections.immutable.toImmutableList
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Client-side Wi-Fi P2P vault synchronization over LAN HTTP.
 * Pairs via QR URI or short-lived PIN, fetches chunked manifests (`<= 1,000` rows/chunk),
 * and transfers missing `.opus`/`.m4a` and cover files using HTTP `Range` requests with SHA-256 verification.
 */
@Suppress("TooManyFunctions")
class WifiPeerSyncClient(
    private val httpClient: HttpClient,
    private val repository: VaultRepository,
    private val blobStore: VaultBlobStore,
    private val json: Json,
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val idGenerator: () -> String = { VaultIds.newUuidV7(nowProvider()) },
) {
    suspend fun pairWithUri(
        pairingUri: String,
        clientDeviceName: String = "ytm-vault",
    ): PeerSession {
        val info = PeerPairingUri.decode(pairingUri)
        return pair(
            host = info.host,
            port = info.port,
            pin = info.pin,
            clientDeviceName = clientDeviceName,
        )
    }

    suspend fun pair(
        host: String,
        port: Int,
        pin: String,
        clientDeviceName: String = "ytm-vault",
    ): PeerSession {
        val url = "http://$host:$port/v1/pair"
        val response =
            httpClient.post(url) {
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(PeerPairRequest(pin = pin.trim(), clientDeviceName = clientDeviceName)))
            }
        val bodyText = response.bodyAsText()
        if (!response.status.isSuccess()) {
            val errorMsg =
                runCatching { json.decodeFromString<PeerErrorResponse>(bodyText).error }
                    .getOrNull() ?: "Pairing failed (${response.status.value})"
            error(errorMsg)
        }
        val pairResponse = json.decodeFromString<PeerPairResponse>(bodyText)
        return PeerSession(
            host = host,
            port = port,
            sessionToken = pairResponse.sessionToken,
            serverDeviceName = pairResponse.serverDeviceName,
            expiresAtEpochMs = pairResponse.expiresAtEpochMs,
        )
    }

    suspend fun pairAndSync(
        pairingUri: String,
        clientDeviceName: String = "ytm-vault",
        manifestChunkSize: Int = PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE,
        rangeChunkBytes: Int = PeerSyncProtocol.DEFAULT_RANGE_CHUNK_BYTES,
    ): PeerSyncReport {
        val session = pairWithUri(pairingUri = pairingUri, clientDeviceName = clientDeviceName)
        return syncFromPeer(
            session = session,
            manifestChunkSize = manifestChunkSize,
            rangeChunkBytes = rangeChunkBytes,
        )
    }

    suspend fun syncFromPeer(
        session: PeerSession,
        manifestChunkSize: Int = PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE,
        rangeChunkBytes: Int = PeerSyncProtocol.DEFAULT_RANGE_CHUNK_BYTES,
    ): PeerSyncReport {
        val chunkLimit = manifestChunkSize.coerceIn(1, PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE)
        val playlists = fetchAllPlaylists(session, chunkLimit)
        val tracks = fetchAllTracks(session, chunkLimit)
        val playlistItems = fetchAllPlaylistItems(session, chunkLimit)
        val nowIso = Instant.fromEpochMilliseconds(nowProvider()).toString()

        val tracksUpserted = syncPlaylistsFromManifest(playlists, tracks, playlistItems, nowIso)
        val transferResult = transferMissingMedia(session, tracks, rangeChunkBytes, nowIso)

        return PeerSyncReport(
            serverDeviceName = session.serverDeviceName,
            playlistsSynced = playlists.size,
            tracksUpserted = tracksUpserted,
            audioFilesTransferred = transferResult.audioCount,
            coverFilesTransferred = transferResult.coverCount,
            bytesTransferred = transferResult.bytesTransferred,
            sha256Failures = transferResult.sha256Failures,
        )
    }

    private suspend fun syncPlaylistsFromManifest(
        playlists: List<PeerPlaylistEntry>,
        tracks: List<PeerTrackEntry>,
        playlistItems: List<PeerPlaylistItemEntry>,
        nowIso: String,
    ): Int {
        val tracksById = tracks.associateBy { it.videoId }
        val itemsByPlaylist = playlistItems.groupBy { it.playlistId }
        var tracksUpserted = 0

        playlists.forEach { peerPlaylist ->
            val items = itemsByPlaylist[peerPlaylist.id].orEmpty().sortedBy { it.position }
            val importedEntries =
                items.mapNotNull { item ->
                    tracksById[item.videoId]?.toImportedEntry(item)
                }
            repository.saveImportedPlaylist(
                playlist = peerPlaylist.toDomainPlaylist(),
                tracks = importedEntries,
                nowIso = nowIso,
                idGenerator = idGenerator,
            )
            tracksUpserted += importedEntries.size
        }
        return tracksUpserted
    }

    private suspend fun fetchAllPlaylists(
        session: PeerSession,
        limit: Int,
    ): List<PeerPlaylistEntry> {
        val result = mutableListOf<PeerPlaylistEntry>()
        var offset = 0
        do {
            val chunk =
                getAuthorizedJson<PeerPlaylistManifestChunk>(
                    session = session,
                    path = "/v1/manifest/playlists?offset=$offset&limit=$limit",
                )
            result.addAll(chunk.playlists)
            offset += chunk.playlists.size
        } while (chunk.hasMore && chunk.playlists.isNotEmpty())
        return result
    }

    private suspend fun fetchAllTracks(
        session: PeerSession,
        limit: Int,
    ): List<PeerTrackEntry> {
        val result = mutableListOf<PeerTrackEntry>()
        var offset = 0
        do {
            val chunk =
                getAuthorizedJson<PeerTrackManifestChunk>(
                    session = session,
                    path = "/v1/manifest/tracks?offset=$offset&limit=$limit",
                )
            result.addAll(chunk.tracks)
            offset += chunk.tracks.size
        } while (chunk.hasMore && chunk.tracks.isNotEmpty())
        return result
    }

    private suspend fun fetchAllPlaylistItems(
        session: PeerSession,
        limit: Int,
    ): List<PeerPlaylistItemEntry> {
        val result = mutableListOf<PeerPlaylistItemEntry>()
        var offset = 0
        do {
            val chunk =
                getAuthorizedJson<PeerPlaylistItemManifestChunk>(
                    session = session,
                    path = "/v1/manifest/playlist-items?offset=$offset&limit=$limit",
                )
            result.addAll(chunk.items)
            offset += chunk.items.size
        } while (chunk.hasMore && chunk.items.isNotEmpty())
        return result
    }

    private suspend inline fun <reified T> getAuthorizedJson(
        session: PeerSession,
        path: String,
    ): T {
        val url = "http://${session.host}:${session.port}$path"
        val response =
            httpClient.get(url) {
                header(HttpHeaders.Authorization, "Bearer ${session.sessionToken}")
            }
        val text = response.bodyAsText()
        if (!response.status.isSuccess()) {
            error("Peer request failed (${response.status.value}) on $path: $text")
        }
        return json.decodeFromString(text)
    }

    private suspend fun transferMissingMedia(
        session: PeerSession,
        peerTracks: List<PeerTrackEntry>,
        rangeChunkBytes: Int,
        nowIso: String,
    ): MediaTransferAccum {
        var audioCount = 0
        var coverCount = 0
        var totalBytes = 0L
        val sha256Failures = mutableListOf<String>()
        val chunkSize = rangeChunkBytes.coerceAtLeast(1)

        for (peerTrack in peerTracks) {
            val trackOutcome = transferSingleTrackMedia(session, peerTrack, chunkSize, nowIso)
            totalBytes += trackOutcome.bytesTransferred
            if (trackOutcome.audioTransferred) audioCount += 1
            if (trackOutcome.coverTransferred) coverCount += 1
            if (trackOutcome.sha256Failed) sha256Failures.add(peerTrack.videoId)
        }

        return MediaTransferAccum(audioCount, coverCount, totalBytes, sha256Failures)
    }

    private suspend fun transferSingleTrackMedia(
        session: PeerSession,
        peerTrack: PeerTrackEntry,
        chunkSize: Int,
        nowIso: String,
    ): SingleTrackTransferOutcome {
        val localTrack = repository.getTrackByVideoId(peerTrack.videoId) ?: return SingleTrackTransferOutcome()
        val audioOutcome = transferAudioIfMissing(session, peerTrack, localTrack.localAudioPath, chunkSize)
        val coverOutcome = transferCoverIfMissing(session, peerTrack, localTrack.localCoverPath, chunkSize)
        val finalAudioPath = audioOutcome.transferredPath ?: localTrack.localAudioPath
        val finalCoverPath = coverOutcome.transferredPath ?: localTrack.localCoverPath
        val finalSha256 = audioOutcome.sha256 ?: localTrack.fileSha256
        val mediaChanged = audioOutcome.transferredPath != null || coverOutcome.transferredPath != null

        if (mediaChanged && finalAudioPath != null && finalSha256 != null) {
            repository.updateTrackLocalMedia(
                videoId = peerTrack.videoId,
                localAudioPath = finalAudioPath,
                localCoverPath = finalCoverPath,
                audioCodec = peerTrack.audioCodec ?: localTrack.audioCodec ?: "opus",
                bitrateKbps = peerTrack.bitrateKbps ?: localTrack.bitrateKbps ?: 128,
                fileSha256 = finalSha256,
                downloadedAtIso = peerTrack.downloadedAt ?: nowIso,
            )
        }
        return SingleTrackTransferOutcome(
            audioTransferred = audioOutcome.transferredPath != null,
            coverTransferred = coverOutcome.transferredPath != null,
            bytesTransferred = audioOutcome.bytesTransferred + coverOutcome.bytesTransferred,
            sha256Failed = audioOutcome.sha256Failed,
        )
    }

    private data class SingleTrackTransferOutcome(
        val audioTransferred: Boolean = false,
        val coverTransferred: Boolean = false,
        val bytesTransferred: Long = 0L,
        val sha256Failed: Boolean = false,
    )

    private suspend fun transferAudioIfMissing(
        session: PeerSession,
        peerTrack: PeerTrackEntry,
        existingAudioPath: String?,
        chunkSize: Int,
    ): AudioTransferOutcome {
        val sizeBytes = peerTrack.audioSizeBytes ?: 0L
        val missingLocally = existingAudioPath == null || !blobStore.exists(existingAudioPath)
        if (!peerTrack.hasAudio || sizeBytes <= 0L || !missingLocally) {
            return AudioTransferOutcome()
        }
        val downloaded =
            downloadFileInRanges(
                session = session,
                path = "/v1/files/audio/${peerTrack.videoId}",
                totalSize = sizeBytes,
                chunkSize = chunkSize,
            )
        val actualSha = blobStore.sha256Hex(downloaded.bytes)
        val expectedSha = peerTrack.fileSha256 ?: downloaded.headerSha256
        val shaMatches = expectedSha == null || actualSha.equals(expectedSha, ignoreCase = true)
        return if (!shaMatches) {
            AudioTransferOutcome(bytesTransferred = downloaded.bytes.size.toLong(), sha256Failed = true)
        } else {
            val savedPath =
                blobStore.writeAudio(
                    videoId = peerTrack.videoId,
                    extension = peerTrack.audioExtension ?: "opus",
                    bytes = downloaded.bytes,
                )
            AudioTransferOutcome(
                transferredPath = savedPath,
                sha256 = actualSha,
                bytesTransferred = downloaded.bytes.size.toLong(),
            )
        }
    }

    private suspend fun transferCoverIfMissing(
        session: PeerSession,
        peerTrack: PeerTrackEntry,
        existingCoverPath: String?,
        chunkSize: Int,
    ): CoverTransferOutcome {
        val sizeBytes = peerTrack.coverSizeBytes ?: 0L
        val missingLocally = existingCoverPath == null || !blobStore.exists(existingCoverPath)
        if (!peerTrack.hasCover || sizeBytes <= 0L || !missingLocally) {
            return CoverTransferOutcome()
        }
        val downloaded =
            downloadFileInRanges(
                session = session,
                path = "/v1/files/cover/${peerTrack.videoId}",
                totalSize = sizeBytes,
                chunkSize = chunkSize,
            )
        val actualSha = blobStore.sha256Hex(downloaded.bytes)
        val expectedSha = downloaded.headerSha256
        val shaMatches = expectedSha == null || actualSha.equals(expectedSha, ignoreCase = true)
        val savedPath =
            if (shaMatches) {
                blobStore.writeCover(
                    videoId = peerTrack.videoId,
                    extension = peerTrack.coverExtension ?: "jpg",
                    bytes = downloaded.bytes,
                )
            } else {
                null
            }
        return CoverTransferOutcome(
            transferredPath = savedPath,
            bytesTransferred = downloaded.bytes.size.toLong(),
        )
    }

    private suspend fun downloadFileInRanges(
        session: PeerSession,
        path: String,
        totalSize: Long,
        chunkSize: Int,
    ): DownloadedRangeFile {
        val url = "http://${session.host}:${session.port}$path"
        val assembled = ByteArray(totalSize.toInt())
        var offset = 0L
        var headerSha256: String? = null

        while (offset < totalSize) {
            val end = (offset + chunkSize - 1L).coerceAtMost(totalSize - 1L)
            val response: HttpResponse =
                httpClient.get(url) {
                    header(HttpHeaders.Authorization, "Bearer ${session.sessionToken}")
                    header(HttpHeaders.Range, "bytes=$offset-$end")
                }
            check(response.status.isSuccess()) {
                "Range transfer failed (${response.status.value}) on $path"
            }
            if (headerSha256 == null) {
                headerSha256 = response.headers[PeerSyncProtocol.HEADER_SHA256]
            }
            val chunkBytes = response.bodyAsBytes()
            check(chunkBytes.isNotEmpty()) {
                "Empty range response on $path at offset $offset"
            }
            val copyLen = chunkBytes.size.coerceAtMost((totalSize - offset).toInt())
            chunkBytes.copyInto(
                destination = assembled,
                destinationOffset = offset.toInt(),
                startIndex = 0,
                endIndex = copyLen,
            )
            offset += copyLen
        }

        return DownloadedRangeFile(bytes = assembled, headerSha256 = headerSha256)
    }

    private data class AudioTransferOutcome(
        val transferredPath: String? = null,
        val sha256: String? = null,
        val bytesTransferred: Long = 0L,
        val sha256Failed: Boolean = false,
    )

    private data class CoverTransferOutcome(
        val transferredPath: String? = null,
        val bytesTransferred: Long = 0L,
    )

    private data class DownloadedRangeFile(
        val bytes: ByteArray,
        val headerSha256: String?,
    )

    private data class MediaTransferAccum(
        val audioCount: Int,
        val coverCount: Int,
        val bytesTransferred: Long,
        val sha256Failures: List<String>,
    )
}

private fun PeerTrackEntry.toImportedEntry(item: PeerPlaylistItemEntry): ImportedTrackEntry =
    ImportedTrackEntry(
        position = item.position,
        videoId = videoId,
        replacementVideoId = replacementVideoId,
        title = title,
        artists = artists.toImmutableList(),
        album = album,
        durationSec = durationSec,
        remoteStatus = remoteStatus,
        removedFromRemoteAt = item.removedFromRemoteAt,
        localAudioPath = null,
        localCoverPath = null,
        audioCodec = audioCodec,
        bitrateKbps = bitrateKbps,
        fileSha256 = fileSha256,
        downloadedAt = downloadedAt,
    )

private fun PeerPlaylistEntry.toDomainPlaylist(): Playlist =
    Playlist(
        id = id,
        ytBrowseId = ytBrowseId,
        title = title,
        description = description,
        coverLocalPath = null,
        syncMode = syncMode,
        autoHealEnabled = autoHealEnabled,
        lastSyncedAt = lastSyncedAt,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )
