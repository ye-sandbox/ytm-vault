package dev.yesandbox.ytmvault.auth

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
private const val KEYRING_ACCOUNT = "youtube_music_session"
private const val KEY_LENGTH_BYTES = 32
private const val GCM_IV_BYTES = 12
private const val GCM_TAG_BITS = 128
private const val KEYRING_TIMEOUT_SEC = 5L
private const val TRANSFORMATION = "AES/GCM/NoPadding"

/**
 * Desktop JVM [AuthSessionStore] that uses OS Keyring (`secret-tool` on Linux, `security` on macOS)
 * when available and falls back to an owner-only AES-256-GCM encrypted file under `~/.ytm-vault`.
 */
actual class PlatformAuthSessionStore(
    private val vaultDir: File = File(System.getProperty("user.home"), ".ytm-vault"),
    private val json: Json = Json { ignoreUnknownKeys = true },
    private val enableOsKeyring: Boolean = true,
) : AuthSessionStore {
    private val mutex = Mutex()
    private val encryptedSessionFile: File get() = File(vaultDir, "auth_session.enc")
    private val keyFile: File get() = File(vaultDir, ".vault_key")

    actual override suspend fun load(): YouTubeAuthSession? =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val rawJson =
                    (if (enableOsKeyring) loadFromOsKeyring() else null)
                        ?: loadFromEncryptedFile()
                        ?: return@withContext null

                runCatching { json.decodeFromString<YouTubeAuthSession>(rawJson) }.getOrNull()
            }
        }

    actual override suspend fun save(session: YouTubeAuthSession) {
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
                        "--label=ytm-vault YouTube Music Session",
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
                runCommand(
                    listOf("secret-tool", "clear", "service", KEYRING_SERVICE, "account", KEYRING_ACCOUNT),
                )
            os.contains("mac") ->
                runCommand(
                    listOf("security", "delete-generic-password", "-s", KEYRING_SERVICE, "-a", KEYRING_ACCOUNT),
                )
        }
    }

    private fun loadFromEncryptedFile(): String? {
        if (!encryptedSessionFile.exists() || !keyFile.exists()) return null
        return runCatching {
            val raw = encryptedSessionFile.readBytes()
            if (raw.size <= GCM_IV_BYTES) return@runCatching null
            val iv = raw.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = raw.copyOfRange(GCM_IV_BYTES, raw.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateLocalKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext).decodeToString()
        }.getOrNull()
    }

    private fun saveToEncryptedFile(payload: String) {
        vaultDir.mkdirs()
        val iv = ByteArray(GCM_IV_BYTES).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateLocalKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(payload.encodeToByteArray())
        val combined = ByteArray(iv.size + ciphertext.size)
        iv.copyInto(combined)
        ciphertext.copyInto(combined, destinationOffset = iv.size)
        encryptedSessionFile.writeBytes(combined)
        restrictOwnerPermissions(encryptedSessionFile)
    }

    private fun getOrCreateLocalKey(): SecretKey {
        vaultDir.mkdirs()
        val keyBytes =
            if (keyFile.exists()) {
                Base64.getDecoder().decode(keyFile.readText().trim())
            } else {
                ByteArray(KEY_LENGTH_BYTES).also { generated ->
                    SecureRandom().nextBytes(generated)
                    keyFile.writeText(Base64.getEncoder().encodeToString(generated))
                    restrictOwnerPermissions(keyFile)
                }
            }
        return SecretKeySpec(keyBytes, "AES")
    }
}

private fun restrictOwnerPermissions(file: File) {
    val perms =
        setOf(
            PosixFilePermission.OWNER_READ,
            PosixFilePermission.OWNER_WRITE,
        )
    runCatching {
        Files.setPosixFilePermissions(file.toPath(), perms)
    }.fold(onSuccess = {}, onFailure = {})
}

private fun runCommand(
    command: List<String>,
    stdin: String? = null,
): String? =
    runCatching {
        val process =
            ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
        if (stdin != null) {
            process.outputStream.bufferedWriter().use { writer ->
                writer.write(stdin)
            }
        } else {
            process.outputStream.close()
        }
        val finished = process.waitFor(KEYRING_TIMEOUT_SEC, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            return@runCatching null
        }
        if (process.exitValue() != 0) {
            return@runCatching null
        }
        process.inputStream.bufferedReader().use { it.readText() }
    }.getOrNull()
