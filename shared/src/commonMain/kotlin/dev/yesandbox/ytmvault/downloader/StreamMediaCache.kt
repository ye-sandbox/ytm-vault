package dev.yesandbox.ytmvault.downloader

/**
 * Complete audio bytes read from a local streaming cache (e.g., Media3 [SimpleCache])
 * so [LazyDownloadQueue] can promote streamed tracks into the Vault without a second
 * network request.
 */
data class CachedStreamMedia(
    val bytes: ByteArray,
    val codec: String,
    val bitrateKbps: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is CachedStreamMedia) return false
        return bytes.contentEquals(other.bytes) && codec == other.codec && bitrateKbps == other.bitrateKbps
    }

    override fun hashCode(): Int {
        var result = bytes.contentHashCode()
        result = 31 * result + codec.hashCode()
        result = 31 * result + bitrateKbps
        return result
    }
}

/**
 * Platform bridge exposing completely cached stream media keyed by `videoId`.
 */
interface StreamMediaCache {
    suspend fun readCompleteAudio(videoId: String): CachedStreamMedia?
}

/**
 * Default no-op [StreamMediaCache] for platforms or tests without streaming disk cache.
 */
data object NoOpStreamMediaCache : StreamMediaCache {
    override suspend fun readCompleteAudio(videoId: String): CachedStreamMedia? = null
}

/**
 * Infers `"opus"` vs `"m4a"` from container magic bytes when promoting raw cached stream bytes.
 */
fun detectAudioCodec(bytes: ByteArray): String {
    val isFtypMp4 =
        bytes.size >= 8 &&
            bytes[4] == 'f'.code.toByte() &&
            bytes[5] == 't'.code.toByte() &&
            bytes[6] == 'y'.code.toByte() &&
            bytes[7] == 'p'.code.toByte()
    return if (isFtypMp4) "m4a" else "opus"
}
