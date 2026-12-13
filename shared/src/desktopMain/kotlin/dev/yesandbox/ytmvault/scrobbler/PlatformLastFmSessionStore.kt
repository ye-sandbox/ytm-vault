package dev.yesandbox.ytmvault.scrobbler

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermission
import java.security.SecureRandom
import java.util.Base64
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private const val KEYRING_SERVICE = "dev.yesandbox.ytmvault"
private const val KEYRING_ACCOUNT = "lastfm_session"
private const val KEY_LENGTH_BYTES = 32
private const val GCM_IV_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val KEYRING_TIMEOUT_SEC = 5L
private const val TRANSFORMATION = "AES/GCM/NoPadding"

/**
 * Desktop JVM [LastFmSessionStore] using OS Keyring (`secret-tool` on Linux, `security` on macOS)
 * when available, with an owner-only AES-256-GCM encrypted file fallback under `~/.ytm-vault`.
 */
actual class PlatformLastFmSessionStore(
    private val vaultDir: File = File(System.getProperty("user.home"), ".ytm-vault"),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val enableOsKeyring: Boolean = true,
) : LastFmSessionStore {
    private val mutex = Mutex()
    private val encryptedSessionFile: File get() = File(vaultDir, "lastfm_session.enc")
    private val keyFile: File get() = File(vaultDir, ".lastfm_key")

    actual override suspend fun load(): LastFmSession? =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val rawJson =
                    (if (enableOsKeyring) loadFromOsKeyring() else null)
                        ?: loadFromEncryptedFile()
                        ?: return@withContext null
                runCatching { json.decodeFromString<LastFmSession>(rawJson) }.getOrNull()
            }
        }

    actual override suspend fun save(session: LastFmSession) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val encoded = json.encodeToString(session)
                val storedInKeyring = enableOsKeyring && saveToOsKeyring(encoded)
                if (!storedInKeyring) {
                    saveToEncryptedFile(encoded)
                } else if (encryptedSessionFile.exists()) {
                    encryptedSessionFile.delete()
                }
            }
        }
    }

    actual override suspend fun clear() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (enableOsKeyring) {
                    clearOsKeyring()
                }
                if (encryptedSessionFile.exists()) {
                    encryptedSessionFile.delete()
                }
            }
        }
    }

    private fun loadFromOsKeyring(): String? {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            os.contains("linux") ->
                runCommand(
                    listOf("secret-tool", "lookup", "service", KEYRING_SERVICE, "account", KEYRING_ACCOUNT),
                )?.takeIf { it.isNotBlank() }
            os.contains("mac") ->
                runCommand(
                    listOf("security", "find-generic-password", "-s", KEYRING_SERVICE, "-a", KEYRING_ACCOUNT, "-w"),
                )?.takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun saveToOsKeyring(payload: String): Boolean {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        return when {
            os.contains("linux") ->
                runCommand(
                    listOf(
                        "secret-tool",
                        "store",
                        "--label=ytm-vault Last.fm Session",
                        "service",
                        KEYRING_SERVICE,
                        "account",
                        KEYRING_ACCOUNT,
                    ),
                    stdin = payload,
                ) != null
            os.contains("mac") ->
                runCommand(
                    listOf(
                        "security",
                        "add-generic-password",
                        "-U",
                        "-s",
                        KEYRING_SERVICE,
                        "-a",
                        KEYRING_ACCOUNT,
                        "-w",
                        payload,
                    ),
                ) != null
            else -> false
        }
    }

    private fun clearOsKeyring() {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        when {
            os.contains("linux") ->
                runCommand(listOf("secret-tool", "clear", "service", KEYRING_SERVICE, "account", KEYRING_ACCOUNT))
            os.contains("mac") ->
                runCommand(listOf("security", "delete-generic-password", "-s", KEYRING_SERVICE, "-a", KEYRING_ACCOUNT))
        }
    }

    private fun saveToEncryptedFile(payload: String) {
        if (!vaultDir.exists()) {
            vaultDir.mkdirs()
        }
        val key = getOrCreateLocalKey()
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(payload.encodeToByteArray())
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        iv.copyInto(combined, destinationOffset = 1)
        ciphertext.copyInto(combined, destinationOffset = 1 + iv.size)
        encryptedSessionFile.writeBytes(combined)
        restrictOwnerPermissions(encryptedSessionFile)
    }

    private fun loadFromEncryptedFile(): String? {
        if (!encryptedSessionFile.exists() || !keyFile.exists()) return null
        return runCatching {
            val raw = encryptedSessionFile.readBytes()
            if (raw.size < 2) return@runCatching null
            val ivLength = raw[0].toInt() and 0xFF
            if (ivLength <= 0 || raw.size <= 1 + ivLength) return@runCatching null
            val iv = raw.copyOfRange(1, 1 + ivLength)
            val ciphertext = raw.copyOfRange(1 + ivLength, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateLocalKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext).decodeToString()
        }.getOrNull()
    }

    private fun getOrCreateLocalKey(): SecretKey {
        if (keyFile.exists()) {
            val raw = Base64.getDecoder().decode(keyFile.readText().trim())
            if (raw.size == KEY_LENGTH_BYTES) {
                return SecretKeySpec(raw, "AES")
            }
        }
        val bytes = ByteArray(KEY_LENGTH_BYTES).also { SecureRandom().nextBytes(it) }
        keyFile.writeText(Base64.getEncoder().encodeToString(bytes))
        restrictOwnerPermissions(keyFile)
        return SecretKeySpec(bytes, "AES")
    }
}

@Suppress("SwallowedException")
internal fun restrictOwnerPermissions(file: File) {
    try {
        val perms =
            setOf(
                PosixFilePermission.OWNER_READ,
                PosixFilePermission.OWNER_WRITE,
            )
        Files.setPosixFilePermissions(file.toPath(), perms)
    } catch (_: UnsupportedOperationException) {
        // Non-POSIX filesystem (e.g., Windows)
    }
}

internal fun runCommand(
    command: List<String>,
    stdin: String? = null,
): String? =
    runCatching {
        val process = ProcessBuilder(command).redirectErrorStream(false).start()
        if (stdin != null) {
            process.outputStream.bufferedWriter().use { writer ->
                writer.write(stdin)
            }
        }
        val finished = process.waitFor(KEYRING_TIMEOUT_SEC, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            return@runCatching null
        }
        if (process.exitValue() == 0) {
            process.inputStream
                .bufferedReader()
                .readText()
                .trim()
        } else {
            null
        }
    }.getOrNull()
