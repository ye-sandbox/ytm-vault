package dev.yesandbox.ytmvault.peersync

import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import dev.yesandbox.ytmvault.domain.TrackOrigin
import kotlinx.serialization.Serializable

/**
 * Protocol constants for Wi-Fi P2P LAN vault synchronization.
 */
object PeerSyncProtocol {
    const val MAX_MANIFEST_CHUNK_SIZE: Int = 1_000
    const val DEFAULT_RANGE_CHUNK_BYTES: Int = 262_144
    const val DEFAULT_PAIRING_TTL_MS: Long = 300_000L
    const val DEFAULT_SESSION_TTL_MS: Long = 1_800_000L
    const val HEADER_SHA256: String = "X-Content-SHA256"
    const val PAIRING_URI_SCHEME: String = "ytmvault"
    const val PAIRING_URI_HOST: String = "pair"
}

/**
 * Ephemeral LAN pairing descriptor encoded into QR codes or entered manually via PIN.
 */
@Serializable
data class PeerPairingInfo(
    val host: String,
    val port: Int,
    val pin: String,
    val deviceName: String,
    val expiresAtEpochMs: Long,
)

/**
 * Encodes and decodes `ytmvault://pair?...` QR payloads for LAN peer pairing.
 */
object PeerPairingUri {
    fun encode(info: PeerPairingInfo): String {
        val params =
            listOf(
                "host" to encodeQueryComponent(info.host),
                "port" to info.port.toString(),
                "pin" to encodeQueryComponent(info.pin),
                "name" to encodeQueryComponent(info.deviceName),
                "exp" to info.expiresAtEpochMs.toString(),
            ).joinToString(separator = "&") { (k, v) -> "$k=$v" }
        return "${PeerSyncProtocol.PAIRING_URI_SCHEME}://${PeerSyncProtocol.PAIRING_URI_HOST}?$params"
    }

    fun decode(raw: String): PeerPairingInfo {
        val trimmed = raw.trim()
        val prefix = "${PeerSyncProtocol.PAIRING_URI_SCHEME}://${PeerSyncProtocol.PAIRING_URI_HOST}?"
        require(trimmed.startsWith(prefix)) { "Invalid pairing URI scheme or host" }
        val query = trimmed.removePrefix(prefix)
        val params =
            query
                .split('&')
                .mapNotNull { part ->
                    val idx = part.indexOf('=')
                    if (idx <= 0) null else part.substring(0, idx) to decodeQueryComponent(part.substring(idx + 1))
                }.toMap()
        val host = params["host"]?.takeIf { it.isNotBlank() } ?: error("Missing host in pairing URI")
        val port = params["port"]?.toIntOrNull()?.takeIf { it in 1..65_535 } ?: error("Invalid port in pairing URI")
        val pin = params["pin"]?.takeIf { it.isNotBlank() } ?: error("Missing PIN in pairing URI")
        val deviceName = params["name"]?.takeIf { it.isNotBlank() } ?: "ytm-vault peer"
        val expiresAt = params["exp"]?.toLongOrNull() ?: error("Missing expiry in pairing URI")
        return PeerPairingInfo(
            host = host,
            port = port,
            pin = pin,
            deviceName = deviceName,
            expiresAtEpochMs = expiresAt,
        )
    }

    private fun encodeQueryComponent(value: String): String =
        buildString(value.length) {
            value.encodeToByteArray().forEach { byte ->
                val unsigned = byte.toInt() and 0xFF
                val isSafe =
                    unsigned in 'a'.code..'z'.code ||
                        unsigned in 'A'.code..'Z'.code ||
                        unsigned in '0'.code..'9'.code ||
                        unsigned == '-'.code ||
                        unsigned == '.'.code ||
                        unsigned == '_'.code ||
                        unsigned == '~'.code
                if (isSafe) {
                    append(unsigned.toChar())
                } else {
                    append('%')
                    append(HEX_DIGITS[unsigned ushr 4])
                    append(HEX_DIGITS[unsigned and 0x0F])
                }
            }
        }

    private fun decodeQueryComponent(value: String): String {
        val bytes = ArrayList<Byte>(value.length)
        var index = 0
        while (index < value.length) {
            val ch = value[index]
            val decoded =
                if (ch == '%' && index + 2 < value.length) {
                    val hi = value[index + 1].digitToIntOrNull(16)
                    val lo = value[index + 2].digitToIntOrNull(16)
                    if (hi != null && lo != null) {
                        index += 3
                        ((hi shl 4) or lo).toByte()
                    } else {
                        index += 1
                        ch.code.toByte()
                    }
                } else {
                    index += 1
                    if (ch == '+') ' '.code.toByte() else ch.code.toByte()
                }
            bytes.add(decoded)
        }
        return bytes.toByteArray().decodeToString()
    }

    private const val HEX_DIGITS = "0123456789ABCDEF"
}

@Serializable
data class PeerPairRequest(
    val pin: String,
    val clientDeviceName: String,
)

@Serializable
data class PeerPairResponse(
    val sessionToken: String,
    val serverDeviceName: String,
    val expiresAtEpochMs: Long,
)

@Serializable
data class PeerErrorResponse(
    val error: String,
)

@Serializable
data class PeerManifestSummary(
    val deviceName: String,
    val totalPlaylists: Int,
    val totalTracks: Int,
    val maxChunkSize: Int = PeerSyncProtocol.MAX_MANIFEST_CHUNK_SIZE,
)

@Serializable
data class PeerPlaylistEntry(
    val id: String,
    val ytBrowseId: String? = null,
    val title: String,
    val description: String? = null,
    val syncMode: SyncMode = SyncMode.MANUAL,
    val autoHealEnabled: Boolean = true,
    val lastSyncedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class PeerPlaylistManifestChunk(
    val playlists: List<PeerPlaylistEntry>,
    val offset: Int,
    val limit: Int,
    val totalCount: Int,
    val hasMore: Boolean,
)

@Serializable
data class PeerTrackEntry(
    val videoId: String,
    val replacementVideoId: String? = null,
    val title: String,
    val artists: List<String>,
    val album: String? = null,
    val durationSec: Int,
    val thumbnailUrl: String? = null,
    val remoteStatus: RemoteStatus = RemoteStatus.AVAILABLE,
    val audioCodec: String? = null,
    val bitrateKbps: Int? = null,
    val fileSha256: String? = null,
    val hasAudio: Boolean = false,
    val audioExtension: String? = null,
    val audioSizeBytes: Long? = null,
    val hasCover: Boolean = false,
    val coverExtension: String? = null,
    val coverSizeBytes: Long? = null,
    val downloadedAt: String? = null,
    val createdAt: String,
    val updatedAt: String,
)

@Serializable
data class PeerTrackManifestChunk(
    val tracks: List<PeerTrackEntry>,
    val offset: Int,
    val limit: Int,
    val totalCount: Int,
    val hasMore: Boolean,
)

@Serializable
data class PeerPlaylistItemEntry(
    val playlistId: String,
    val videoId: String,
    val position: Int,
    val origin: TrackOrigin = TrackOrigin.REMOTE_SYNC,
    val addedAt: String,
    val removedFromRemoteAt: String? = null,
    val deletedByUserLocally: Boolean = false,
)

@Serializable
data class PeerPlaylistItemManifestChunk(
    val items: List<PeerPlaylistItemEntry>,
    val offset: Int,
    val limit: Int,
    val totalCount: Int,
    val hasMore: Boolean,
)

/**
 * Bound LAN server endpoint metadata.
 */
data class PeerEndpoint(
    val host: String,
    val port: Int,
)

/**
 * Active client-side pairing session returned after `POST /v1/pair`.
 */
data class PeerSession(
    val host: String,
    val port: Int,
    val sessionToken: String,
    val serverDeviceName: String,
    val expiresAtEpochMs: Long,
)

/**
 * Summary of a completed Wi-Fi P2P sync pass from a remote peer.
 */
data class PeerSyncReport(
    val serverDeviceName: String,
    val playlistsSynced: Int,
    val tracksUpserted: Int,
    val audioFilesTransferred: Int,
    val coverFilesTransferred: Int,
    val bytesTransferred: Long,
    val sha256Failures: List<String> = emptyList(),
)
