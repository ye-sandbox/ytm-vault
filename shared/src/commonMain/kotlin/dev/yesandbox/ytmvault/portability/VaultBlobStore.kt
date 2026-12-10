package dev.yesandbox.ytmvault.portability

/**
 * Abstracts vault media file I/O, SHA-256 hashing, and `.ytvault.zip` archive operations.
 */
@Suppress("TooManyFunctions")
interface VaultBlobStore {
    suspend fun exists(path: String): Boolean

    suspend fun fileSizeBytes(path: String): Long? = if (exists(path)) readBytes(path).size.toLong() else null

    suspend fun readBytes(path: String): ByteArray

    suspend fun readBytesRange(
        path: String,
        startInclusive: Long,
        endInclusive: Long,
    ): ByteArray {
        val all = readBytes(path)
        val from = startInclusive.toInt().coerceAtLeast(0)
        val toExclusive = (endInclusive.toInt() + 1).coerceAtMost(all.size)
        if (from >= toExclusive) return ByteArray(0)
        return all.copyOfRange(from, toExclusive)
    }

    suspend fun writeAudio(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String

    suspend fun writeCover(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String

    suspend fun sha256Hex(bytes: ByteArray): String

    suspend fun writeZipArchive(
        destinationPath: String,
        entries: Map<String, ByteArray>,
    )

    suspend fun readZipArchive(sourcePath: String): Map<String, ByteArray>

    suspend fun writeText(
        destinationPath: String,
        content: String,
    )

    suspend fun readText(sourcePath: String): String
}

/**
 * Platform filesystem-backed [VaultBlobStore] writing audio and covers into `/vault/audio/`
 * and `/vault/covers/` under [vaultRootDir].
 */
@Suppress("TooManyFunctions")
expect class PlatformVaultBlobStore(
    vaultRootDir: String,
) : VaultBlobStore {
    override suspend fun exists(path: String): Boolean

    override suspend fun fileSizeBytes(path: String): Long?

    override suspend fun readBytes(path: String): ByteArray

    override suspend fun readBytesRange(
        path: String,
        startInclusive: Long,
        endInclusive: Long,
    ): ByteArray

    override suspend fun writeAudio(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String

    override suspend fun writeCover(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String

    override suspend fun sha256Hex(bytes: ByteArray): String

    override suspend fun writeZipArchive(
        destinationPath: String,
        entries: Map<String, ByteArray>,
    )

    override suspend fun readZipArchive(sourcePath: String): Map<String, ByteArray>

    override suspend fun writeText(
        destinationPath: String,
        content: String,
    )

    override suspend fun readText(sourcePath: String): String
}
