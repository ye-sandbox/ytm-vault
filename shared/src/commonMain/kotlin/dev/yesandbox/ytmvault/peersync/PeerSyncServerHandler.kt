package dev.yesandbox.ytmvault.peersync

import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.portability.VaultBlobStore
import dev.yesandbox.ytmvault.repository.VaultRepository
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.time.Clock

/**
 * Inbound HTTP request abstraction for the ephemeral LAN peer sync server.
 */
data class PeerHttpRequest(
    val method: String,
    val path: String,
    val queryParams: Map<String, String> = emptyMap(),
    val headers: Map<String, String> = emptyMap(),
    val body: ByteArray = ByteArray(0),
) {
    fun headerIgnoreCase(name: String): String? =
        headers.entries
            .firstOrNull { it.key.equals(name, ignoreCase = true) }
            ?.value
}

/**
 * Outbound HTTP response abstraction produced by [PeerSyncServerHandler].
 */
data class PeerHttpResponse(
    val statusCode: Int,
    val statusText: String,
    val headers: Map<String, String> = emptyMap(),
    val body: ByteArray = ByteArray(0),
)

/**
 * Handles pairing, chunked manifest diff (`<= 1,000` rows/chunk), and HTTP range file transfers
 * for `.opus`/`.m4a` audio and cover art with SHA-256 metadata.
 */
@Suppress("TooManyFunctions")
class PeerSyncServerHandler(
    private val repository: VaultRepository,
    private val blobStore: VaultBlobStore,
    private val json: Json,
    private val deviceName: String = "ytm-vault",
    private val nowProvider: () -> Long = { Clock.System.now().toEpochMilliseconds() },
    private val random: Random = Random.Default,
) {
    private val activePins = LinkedHashMap<String, PeerPairingInfo>()
    private val activeSessions = LinkedHashMap<String, Long>()

    fun createPairingSession(
        host: String,
        port: Int,
        ttlMs: Long = PeerSyncProtocol.DEFAULT_PAIRING_TTL_MS,
    ): PeerPairingInfo {
        val now = nowProvider()
        pruneExpired(now)
        val pin = random.nextInt(1_000_000).toString().padStart(6, '0')
        val info =
            PeerPairingInfo(
                host = host,
                port = port,
                pin = pin,
                deviceName = deviceName,
                expiresAtEpochMs = now + ttlMs,
            )
        activePins[pin] = info
        return info
    }

    fun revokeAllSessions() {
        activePins.clear()
        activeSessions.clear()
    }

    suspend fun handle(request: PeerHttpRequest): PeerHttpResponse {
        val method = request.method.uppercase()
        val path = request.path.trimEnd('/').ifEmpty { "/" }

        return when {
            method == "POST" && path == "/v1/pair" -> handlePair(request)
            !isAuthorized(request) -> jsonError(401, "Unauthorized", "Missing or expired peer session token")
            else -> routeAuthorized(method, path, request)
        }
    }

    private suspend fun routeAuthorized(
        method: String,
        path: String,
        request: PeerHttpRequest,
    ): PeerHttpResponse =
        when {
            method == "GET" && path == "/v1/manifest/summary" -> handleManifestSummary()
            method == "GET" && path == "/v1/manifest/playlists" -> handlePlaylistsChunk(request)
            method == "GET" && path == "/v1/manifest/tracks" -> handleTracksChunk(request)
            method == "GET" && path == "/v1/manifest/playlist-items" -> handlePlaylistItemsChunk(request)
            method == "GET" && path.startsWith("/v1/files/audio/") ->
                handleFileTransfer(request, videoId = path.removePrefix("/v1/files/audio/"), isAudio = true)
            method == "GET" && path.startsWith("/v1/files/cover/") ->
                handleFileTransfer(request, videoId = path.removePrefix("/v1/files/cover/"), isAudio = false)
            else -> jsonError(404, "Not Found", "Unknown endpoint: $method $path")
        }

    private fun handlePair(request: PeerHttpRequest): PeerHttpResponse {
        val pairRequest =
            runCatching {
                json.decodeFromString<PeerPairRequest>(request.body.decodeToString())
            }.getOrNull()

        val now = nowProvider()
        pruneExpired(now)
        val matchedPin =
            if (pairRequest != null) {
                activePins.keys.firstOrNull { candidate -> constantTimeEquals(candidate, pairRequest.pin.trim()) }
            } else {
                null
            }
        val pairingInfo = matchedPin?.let { activePins[it] }

        return when {
            pairRequest == null -> jsonError(400, "Bad Request", "Invalid pairing JSON payload")
            matchedPin == null -> jsonError(401, "Unauthorized", "Invalid or expired pairing PIN")
            pairingInfo == null || now > pairingInfo.expiresAtEpochMs -> {
                activePins.remove(matchedPin)
                jsonError(410, "Gone", "Pairing PIN expired")
            }
            else -> {
                val token = generateSessionToken()
                val sessionExpiry = now + PeerSyncProtocol.DEFAULT_SESSION_TTL_MS
                activeSessions[token] = sessionExpiry
                jsonResponse(
                    statusCode = 200,
                    statusText = "OK",
                    bodyText =
                        json.encodeToString(
                            PeerPairResponse(
                                sessionToken = token,
                                serverDeviceName = deviceName,
                                expiresAtEpochMs = sessionExpiry,
                            ),
                        ),
                )
            }
        }
    }

    private suspend fun handleManifestSummary(): PeerHttpResponse {
        val playlists = repository.listAllPlaylists()
        val tracks = repository.listAllTracks()
        val summary =
            PeerManifestSummary(
                deviceName = deviceName,
                totalPlaylists = playlists.size,
                totalTracks = tracks.size,
                maxChunkSize = PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE,
            )
        return jsonResponse(200, "OK", json.encodeToString(summary))
    }

    private suspend fun handlePlaylistsChunk(request: PeerHttpRequest): PeerHttpResponse {
        val (offset, limit) = parsePagination(request)
        val all = repository.listAllPlaylists()
        val slice = sliceList(all, offset, limit)
        val entries =
            slice.map { p ->
                PeerPlaylistEntry(
                    id = p.id,
                    ytBrowseId = p.ytBrowseId,
                    title = p.title,
                    description = p.description,
                    syncMode = p.syncMode,
                    autoHealEnabled = p.autoHealEnabled,
                    lastSyncedAt = p.lastSyncedAt,
                    createdAt = p.createdAt,
                    updatedAt = p.updatedAt,
                )
            }
        val chunk =
            PeerPlaylistManifestChunk(
                playlists = entries,
                offset = offset,
                limit = limit,
                totalCount = all.size,
                hasMore = offset + entries.size < all.size,
            )
        return jsonResponse(200, "OK", json.encodeToString(chunk))
    }

    private suspend fun handleTracksChunk(request: PeerHttpRequest): PeerHttpResponse {
        val (offset, limit) = parsePagination(request)
        val all = repository.listAllTracks()
        val slice = sliceList(all, offset, limit)
        val entries = slice.map { track -> track.toPeerTrackEntry() }
        val chunk =
            PeerTrackManifestChunk(
                tracks = entries,
                offset = offset,
                limit = limit,
                totalCount = all.size,
                hasMore = offset + entries.size < all.size,
            )
        return jsonResponse(200, "OK", json.encodeToString(chunk))
    }

    private suspend fun handlePlaylistItemsChunk(request: PeerHttpRequest): PeerHttpResponse {
        val (offset, limit) = parsePagination(request)
        val playlists = repository.listAllPlaylists()
        val allItems =
            playlists.flatMap { playlist ->
                repository.getPlaylistItems(playlist.id, includeDeletedLocally = true)
            }
        val slice = sliceList(allItems, offset, limit)
        val entries =
            slice.map { item ->
                PeerPlaylistItemEntry(
                    playlistId = item.playlistId,
                    videoId = item.videoId,
                    position = item.position,
                    origin = item.origin,
                    addedAt = item.addedAt,
                    removedFromRemoteAt = item.removedFromRemoteAt,
                    deletedByUserLocally = item.deletedByUserLocally,
                )
            }
        val chunk =
            PeerPlaylistItemManifestChunk(
                items = entries,
                offset = offset,
                limit = limit,
                totalCount = allItems.size,
                hasMore = offset + entries.size < allItems.size,
            )
        return jsonResponse(200, "OK", json.encodeToString(chunk))
    }

    private suspend fun Track.toPeerTrackEntry(): PeerTrackEntry {
        val audioSize = localAudioPath?.let { path -> blobStore.fileSizeBytes(path) }
        val coverSize = localCoverPath?.let { path -> blobStore.fileSizeBytes(path) }
        val audioExt = localAudioPath?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
        val coverExt = localCoverPath?.substringAfterLast('.', "")?.lowercase()?.takeIf { it.isNotBlank() }
        return PeerTrackEntry(
            videoId = videoId,
            replacementVideoId = replacementVideoId,
            title = title,
            artists = artists.toList(),
            album = album,
            durationSec = durationSec,
            thumbnailUrl = thumbnailUrl,
            remoteStatus = remoteStatus,
            audioCodec = audioCodec,
            bitrateKbps = bitrateKbps,
            fileSha256 = fileSha256,
            hasAudio = audioSize != null,
            audioExtension = audioExt,
            audioSizeBytes = audioSize,
            hasCover = coverSize != null,
            coverExtension = coverExt,
            coverSizeBytes = coverSize,
            downloadedAt = downloadedAt,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
    }

    private suspend fun handleFileTransfer(
        request: PeerHttpRequest,
        videoId: String,
        isAudio: Boolean,
    ): PeerHttpResponse {
        val track = repository.getTrackByVideoId(videoId)
        val filePath = if (isAudio) track?.localAudioPath else track?.localCoverPath
        val totalSize =
            if (!filePath.isNullOrBlank() && blobStore.exists(filePath)) {
                blobStore.fileSizeBytes(filePath)
            } else {
                null
            }

        return if (track == null) {
            jsonError(404, "Not Found", "Track not found: $videoId")
        } else if (filePath.isNullOrBlank() || totalSize == null) {
            jsonError(404, "Not Found", "Media file missing for track: $videoId")
        } else {
            val sha256 =
                if (isAudio && !track.fileSha256.isNullOrBlank()) {
                    track.fileSha256
                } else {
                    blobStore.sha256Hex(blobStore.readBytes(filePath))
                }
            buildFileResponse(
                request = request,
                filePath = filePath,
                totalSize = totalSize,
                sha256 = sha256,
                contentType = resolveContentType(filePath, isAudio),
            )
        }
    }

    private suspend fun buildFileResponse(
        request: PeerHttpRequest,
        filePath: String,
        totalSize: Long,
        sha256: String,
        contentType: String,
    ): PeerHttpResponse {
        val rangeHeader = request.headerIgnoreCase("Range")
        return if (rangeHeader == null) {
            val fullBytes = blobStore.readBytes(filePath)
            PeerHttpResponse(
                statusCode = 200,
                statusText = "OK",
                headers =
                    mapOf(
                        "Content-Type" to contentType,
                        "Accept-Ranges" to "bytes",
                        "Content-Length" to fullBytes.size.toString(),
                        PeerSyncProtocol.HEADER_SHA256 to sha256,
                    ),
                body = fullBytes,
            )
        } else {
            val parsedRange = parseByteRange(rangeHeader, totalSize)
            if (parsedRange == null) {
                PeerHttpResponse(
                    statusCode = 416,
                    statusText = "Range Not Satisfiable",
                    headers = mapOf("Content-Range" to "bytes */$totalSize", "Content-Length" to "0"),
                )
            } else {
                val slice = blobStore.readBytesRange(filePath, parsedRange.first, parsedRange.last)
                PeerHttpResponse(
                    statusCode = 206,
                    statusText = "Partial Content",
                    headers =
                        mapOf(
                            "Content-Type" to contentType,
                            "Accept-Ranges" to "bytes",
                            "Content-Range" to "bytes ${parsedRange.first}-${parsedRange.last}/$totalSize",
                            "Content-Length" to slice.size.toString(),
                            PeerSyncProtocol.HEADER_SHA256 to sha256,
                        ),
                    body = slice,
                )
            }
        }
    }

    private fun isAuthorized(request: PeerHttpRequest): Boolean {
        val auth = request.headerIgnoreCase("Authorization")
        val token =
            if (auth != null && auth.startsWith("Bearer ", ignoreCase = true)) {
                auth.substring(7).trim()
            } else {
                null
            }
        val now = nowProvider()
        pruneExpired(now)
        val expiry = token?.let { activeSessions[it] }
        return expiry != null && now <= expiry
    }

    private fun pruneExpired(now: Long) {
        activePins.entries.removeAll { (_, info) -> now > info.expiresAtEpochMs }
        activeSessions.entries.removeAll { (_, expiry) -> now > expiry }
    }

    private fun parsePagination(request: PeerHttpRequest): Pair<Int, Int> {
        val offset = request.queryParams["offset"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
        val rawLimit = request.queryParams["limit"]?.toIntOrNull() ?: PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE
        val limit = rawLimit.coerceIn(1, PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE)
        return offset to limit
    }

    private fun <T> sliceList(
        items: List<T>,
        offset: Int,
        limit: Int,
    ): List<T> {
        if (offset >= items.size) return emptyList()
        val endExclusive = (offset + limit).coerceAtMost(items.size)
        return items.subList(offset, endExclusive)
    }

    private fun generateSessionToken(): String {
        val bytes = ByteArray(24)
        random.nextBytes(bytes)
        return bytes.joinToString(separator = "") { b ->
            val u = b.toInt() and 0xFF
            "${HEX_CHARS[u ushr 4]}${HEX_CHARS[u and 0x0F]}"
        }
    }

    private fun jsonResponse(
        statusCode: Int,
        statusText: String,
        bodyText: String,
    ): PeerHttpResponse {
        val bytes = bodyText.encodeToByteArray()
        return PeerHttpResponse(
            statusCode = statusCode,
            statusText = statusText,
            headers =
                mapOf(
                    "Content-Type" to "application/json; charset=utf-8",
                    "Content-Length" to bytes.size.toString(),
                ),
            body = bytes,
        )
    }

    private fun jsonError(
        statusCode: Int,
        statusText: String,
        message: String,
    ): PeerHttpResponse = jsonResponse(statusCode, statusText, json.encodeToString(PeerErrorResponse(message)))

    companion object {
        private const val HEX_CHARS = "0123456789abcdef"

        internal fun parseByteRange(
            header: String,
            totalSize: Long,
        ): LongRange? {
            val trimmed = header.trim()
            val validSpec = totalSize > 0L && trimmed.startsWith("bytes=", ignoreCase = true)
            val spec = if (validSpec) trimmed.substring(6).substringBefore(',').trim() else ""
            val dashIdx = spec.indexOf('-')
            if (!validSpec || dashIdx < 0) return null

            val startStr = spec.substring(0, dashIdx).trim()
            val endStr = spec.substring(dashIdx + 1).trim()
            return if (startStr.isEmpty()) {
                val suffixLen = endStr.toLongOrNull()?.takeIf { it > 0L }
                suffixLen?.let { (totalSize - it).coerceAtLeast(0L) until totalSize }
            } else {
                val start = startStr.toLongOrNull()?.takeIf { it in 0L until totalSize }
                val end =
                    if (endStr.isEmpty()) {
                        totalSize - 1L
                    } else {
                        endStr.toLongOrNull()?.coerceAtMost(totalSize - 1L)
                    }
                if (start != null && end != null && end >= start) start..end else null
            }
        }

        private fun resolveContentType(
            filePath: String,
            isAudio: Boolean,
        ): String =
            when (filePath.substringAfterLast('.', "").lowercase()) {
                "opus" -> "audio/ogg"
                "m4a" -> "audio/mp4"
                "png" -> "image/png"
                "webp" -> "image/webp"
                "jpg", "jpeg" -> "image/jpeg"
                else -> if (isAudio) "application/octet-stream" else "image/jpeg"
            }

        private fun constantTimeEquals(
            a: String,
            b: String,
        ): Boolean {
            if (a.length != b.length) return false
            var diff = 0
            for (i in a.indices) {
                diff = diff or (a[i].code xor b[i].code)
            }
            return diff == 0
        }
    }
}
