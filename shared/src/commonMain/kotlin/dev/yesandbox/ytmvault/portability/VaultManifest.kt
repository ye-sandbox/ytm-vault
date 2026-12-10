package dev.yesandbox.ytmvault.portability

import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.SyncMode
import kotlinx.collections.immutable.ImmutableList
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Supported playlist export/import formats.
 */
enum class PortabilityFormat {
    YTVAULT_JSON,
    YTVAULT_ZIP,
    M3U8,
    CSV,
}

/**
 * Portable `.ytvault.json` (v1) manifest schema.
 */
@Serializable
data class VaultManifest(
    @SerialName("schema_version")
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    @SerialName("exported_at")
    val exportedAt: String,
    val playlist: VaultManifestPlaylist,
    val tracks: List<VaultManifestTrack>,
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION: Int = 1
        const val ZIP_MANIFEST_ENTRY: String = "manifest.ytvault.json"
    }
}

/**
 * Playlist metadata section inside [VaultManifest].
 */
@Serializable
data class VaultManifestPlaylist(
    val id: String,
    @SerialName("yt_browse_id")
    val ytBrowseId: String? = null,
    val title: String,
    val description: String? = null,
    @SerialName("sync_mode")
    val syncMode: SyncMode = SyncMode.MANUAL,
)

/**
 * Ordered track entry inside [VaultManifest].
 */
@Serializable
data class VaultManifestTrack(
    val position: Int,
    @SerialName("video_id")
    val videoId: String,
    @SerialName("replacement_video_id")
    val replacementVideoId: String? = null,
    val title: String,
    val artists: List<String>,
    val album: String? = null,
    @SerialName("duration_sec")
    val durationSec: Int,
    @SerialName("remote_status")
    val remoteStatus: RemoteStatus = RemoteStatus.AVAILABLE,
    @SerialName("removed_from_remote_at")
    val removedFromRemoteAt: String? = null,
    @SerialName("bundled_audio_relpath")
    val bundledAudioRelpath: String? = null,
    @SerialName("bundled_cover_relpath")
    val bundledCoverRelpath: String? = null,
    @SerialName("file_sha256")
    val fileSha256: String? = null,
)

/**
 * Summary of an import operation across any supported portability format.
 */
data class ImportReport(
    val playlistId: String,
    val format: PortabilityFormat,
    val importedTrackCount: Int,
    val deduplicatedByVideoIdCount: Int,
    val deduplicatedBySha256Count: Int,
    val restoredFromZipCount: Int,
    val queuedForDownloadCount: Int,
    val queuedForAutoHealCount: Int,
    val queuedAutoHealVideoIds: ImmutableList<String>,
)
