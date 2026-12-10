package dev.yesandbox.ytmvault.portability

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Desktop JVM filesystem-backed [VaultBlobStore].
 */
@Suppress("TooManyFunctions")
actual class PlatformVaultBlobStore actual constructor(
    private val vaultRootDir: String,
) : VaultBlobStore {
    private val audioDir: File
        get() = File(vaultRootDir, "audio").apply { mkdirs() }

    private val coversDir: File
        get() = File(vaultRootDir, "covers").apply { mkdirs() }

    actual override suspend fun exists(path: String): Boolean =
        withContext(Dispatchers.IO) {
            File(path).isFile
        }

    actual override suspend fun fileSizeBytes(path: String): Long? =
        withContext(Dispatchers.IO) {
            val file = File(path)
            if (file.isFile) file.length() else null
        }

    actual override suspend fun readBytes(path: String): ByteArray =
        withContext(Dispatchers.IO) {
            File(path).readBytes()
        }

    actual override suspend fun readBytesRange(
        path: String,
        startInclusive: Long,
        endInclusive: Long,
    ): ByteArray =
        withContext(Dispatchers.IO) {
            val file = File(path)
            require(file.isFile) { "File not found: $path" }
            val fileLength = file.length()
            if (fileLength <= 0L || startInclusive >= fileLength || endInclusive < startInclusive) {
                return@withContext ByteArray(0)
            }
            val clampedStart = startInclusive.coerceAtLeast(0L)
            val clampedEnd = endInclusive.coerceAtMost(fileLength - 1L)
            val length = (clampedEnd - clampedStart + 1L).toInt()
            val buffer = ByteArray(length)
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(clampedStart)
                raf.readFully(buffer)
            }
            buffer
        }

    actual override suspend fun writeAudio(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String =
        withContext(Dispatchers.IO) {
            val safeId = sanitizeSegment(videoId)
            val safeExt = sanitizeExtension(extension, default = "opus")
            val target = File(audioDir, "$safeId.$safeExt")
            target.writeBytes(bytes)
            target.absolutePath
        }

    actual override suspend fun writeCover(
        videoId: String,
        extension: String,
        bytes: ByteArray,
    ): String =
        withContext(Dispatchers.IO) {
            val safeId = sanitizeSegment(videoId)
            val safeExt = sanitizeExtension(extension, default = "jpg")
            val target = File(coversDir, "$safeId.$safeExt")
            target.writeBytes(bytes)
            target.absolutePath
        }

    actual override suspend fun sha256Hex(bytes: ByteArray): String =
        withContext(Dispatchers.Default) {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            digest.joinToString(separator = "") { byte ->
                "%02x".format(byte.toInt() and 0xFF)
            }
        }

    actual override suspend fun writeZipArchive(
        destinationPath: String,
        entries: Map<String, ByteArray>,
    ) {
        withContext(Dispatchers.IO) {
            val destFile = File(destinationPath)
            destFile.parentFile?.mkdirs()
            ZipOutputStream(destFile.outputStream().buffered()).use { zos ->
                entries.forEach { (name, data) ->
                    val normalized = normalizeZipEntryName(name)
                    zos.putNextEntry(ZipEntry(normalized))
                    zos.write(data)
                    zos.closeEntry()
                }
            }
        }
    }

    actual override suspend fun readZipArchive(sourcePath: String): Map<String, ByteArray> =
        withContext(Dispatchers.IO) {
            val result = linkedMapOf<String, ByteArray>()
            ZipInputStream(File(sourcePath).inputStream().buffered()).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val normalized = normalizeZipEntryName(entry.name)
                        val buffer = ByteArrayOutputStream()
                        zis.copyTo(buffer)
                        result[normalized] = buffer.toByteArray()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            result
        }

    actual override suspend fun writeText(
        destinationPath: String,
        content: String,
    ) {
        withContext(Dispatchers.IO) {
            val destFile = File(destinationPath)
            destFile.parentFile?.mkdirs()
            destFile.writeText(content, Charsets.UTF_8)
        }
    }

    actual override suspend fun readText(sourcePath: String): String =
        withContext(Dispatchers.IO) {
            File(sourcePath).readText(Charsets.UTF_8)
        }
}

private fun sanitizeSegment(raw: String): String = raw.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "track" }

private fun sanitizeExtension(
    raw: String,
    default: String,
): String {
    val cleaned = raw.trimStart('.').lowercase().replace(Regex("[^a-z0-9]"), "")
    return cleaned.ifBlank { default }
}

private fun normalizeZipEntryName(name: String): String {
    val normalized = name.replace('\\', '/').trimStart('/')
    require(!normalized.contains("..") && normalized.isNotBlank()) {
        "Unsafe ZIP entry path: $name"
    }
    return normalized
}
