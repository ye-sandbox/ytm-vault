package dev.yesandbox.ytmvault.scrobbler

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

/**
 * Persisted Last.fm Web/Desktop Auth session credentials.
 * Stored exclusively in OS Keystore/Keychain via [LastFmSessionStore], never in SQLite.
 */
@Serializable
data class LastFmSession(
    val username: String,
    val sessionKey: String,
    val apiKey: String,
    val apiSecret: String,
    val updatedAtIso: String,
) {
    fun isValid(): Boolean =
        username.isNotBlank() &&
            sessionKey.isNotBlank() &&
            apiKey.isNotBlank() &&
            apiSecret.isNotBlank()
}

/**
 * Platform-backed secure store for [LastFmSession].
 */
interface LastFmSessionStore {
    suspend fun load(): LastFmSession?

    suspend fun save(session: LastFmSession)

    suspend fun clear()
}

/**
 * Platform-specific OS Keystore / Keychain implementation of [LastFmSessionStore].
 */
expect class PlatformLastFmSessionStore : LastFmSessionStore {
    override suspend fun load(): LastFmSession?

    override suspend fun save(session: LastFmSession)

    override suspend fun clear()
}

/**
 * Thread-safe in-memory + OS-backed vault for Last.fm session credentials.
 */
class LastFmSessionVault(
    private val store: LastFmSessionStore,
) {
    private val mutex = Mutex()
    private var loaded = false
    private var cachedSession: LastFmSession? = null

    suspend fun loadSession(): LastFmSession? =
        mutex.withLock {
            if (!loaded) {
                cachedSession = store.load()?.takeIf { it.isValid() }
                loaded = true
            }
            cachedSession
        }

    suspend fun saveSession(session: LastFmSession) {
        require(session.isValid()) { "LastFmSession requires non-blank username, sessionKey, apiKey, and apiSecret." }
        mutex.withLock {
            store.save(session)
            cachedSession = session
            loaded = true
        }
    }

    suspend fun clearSession() {
        mutex.withLock {
            store.clear()
            cachedSession = null
            loaded = true
        }
    }

    suspend fun isConnected(): Boolean = loadSession() != null
}
