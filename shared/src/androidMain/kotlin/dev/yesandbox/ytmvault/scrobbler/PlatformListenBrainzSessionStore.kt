package dev.yesandbox.ytmvault.scrobbler

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "ytm_vault_listenbrainz_session_v1"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128
private const val SESSION_FILE_NAME = "ytm_vault_listenbrainz_session.enc"

/**
 * Android KeyStore-backed [ListenBrainzSessionStore] encrypting ListenBrainz credentials with AES-256-GCM.
 */
actual class PlatformListenBrainzSessionStore(
    context: Context,
    private val json: Json = Json { ignoreUnknownKeys = true },
) : ListenBrainzSessionStore {
    private val sessionFile = File(context.filesDir, SESSION_FILE_NAME)
    private val mutex = Mutex()

    actual override suspend fun load(): ListenBrainzSession? =
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (!sessionFile.exists()) return@withContext null
                runCatching {
                    val raw = sessionFile.readBytes()
                    if (raw.size < 2) return@runCatching null
                    val ivLength = raw[0].toInt() and 0xFF
                    if (ivLength <= 0 || raw.size <= 1 + ivLength) return@runCatching null
                    val iv = raw.copyOfRange(1, 1 + ivLength)
                    val ciphertext = raw.copyOfRange(1 + ivLength, raw.size)
                    val cipher = Cipher.getInstance(TRANSFORMATION)
                    cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
                    val plaintext = cipher.doFinal(ciphertext).decodeToString()
                    json.decodeFromString<ListenBrainzSession>(plaintext)
                }.getOrNull()
            }
        }

    actual override suspend fun save(session: ListenBrainzSession) {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                val plaintext = json.encodeToString(session).encodeToByteArray()
                val cipher = Cipher.getInstance(TRANSFORMATION)
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
                val iv = cipher.iv
                val ciphertext = cipher.doFinal(plaintext)
                val payload = ByteArray(1 + iv.size + ciphertext.size)
                payload[0] = iv.size.toByte()
                iv.copyInto(payload, destinationOffset = 1)
                ciphertext.copyInto(payload, destinationOffset = 1 + iv.size)
                sessionFile.writeBytes(payload)
            }
        }
    }

    actual override suspend fun clear() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (sessionFile.exists()) {
                    sessionFile.delete()
                }
            }
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
            KeyGenParameterSpec
                .Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
