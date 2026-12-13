package dev.yesandbox.ytmvault.scrobbler

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable

/**
 * Persisted ListenBrainz user token credentials.
 * Stored exclusively in OS Keystore/Keychain via [ListenBrainzSessionStore], never in SQLite.
 */
@Serializable
data class ListenBrainzSession(
    val userToken: String,
    val updatedAtIso: String,
) {
    fun isValid(): Boolean = userToken.isNotBlank()
}

/**
 * Platform-backed secure store for [ListenBrainzSession].
 */
interface ListenBrainzSessionStore {
    suspend fun load(): ListenBrainzSession?

    suspend fun save(session: ListenBrainzSession)

    suspend fun clear()
}

/**
 * Platform-specific OS Keystore / Keychain implementation of [ListenBrainzSessionStore].
 */
expect class PlatformListenBrainzSessionStore : ListenBrainzSessionStore {
    override suspend fun load(): ListenBrainzSession?

    override suspend fun save(session: ListenBrainzSession)

    override suspend fun clear()
}

/**
 * Thread-safe in-memory + OS-backed vault for ListenBrainz user token credentials.
 */
class ListenBrainzSessionVault(
    private val store: ListenBrainzSessionStore,
) {
    private val mutex = Mutex()
    private var loaded = false
    private var cachedSession: ListenBrainzSession? = null

    suspend fun loadSession(): ListenBrainzSession? =
        mutex.withLock {
            if (!loaded) {
                cachedSession = store.load()?.takeIf { it.isValid() }
                loaded = true
            }
            cachedSession
        }

    suspend fun saveSession(session: ListenBrainzSession) {
        require(session.isValid()) { "ListenBrainzSession requires a non-blank userToken." }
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
