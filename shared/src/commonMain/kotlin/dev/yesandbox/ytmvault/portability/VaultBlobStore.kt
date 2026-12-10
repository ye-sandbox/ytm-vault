package dev.yesandbox.ytmvault.portability

/**
 * Abstracts vault media file I/O, SHA-256 hashing, and `.ytvault.zip` archive operations.
 */
interface VaultBlobStore {
    suspend fun exists(path: String): Boolean

    suspend fun readBytes(path: String): ByteArray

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
expect class PlatformVaultBlobStore(
    vaultRootDir: String,
) : VaultBlobStore {
    override suspend fun exists(path: String): Boolean

    override suspend fun readBytes(path: String): ByteArray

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
