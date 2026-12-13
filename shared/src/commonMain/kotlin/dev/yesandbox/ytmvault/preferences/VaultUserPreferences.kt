package dev.yesandbox.ytmvault.preferences

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/**
 * User-configurable playback, library, and interaction preferences.
 */
@Serializable
data class VaultUserPreferences(
    val autoOpenPlayerOnPlay: Boolean = false,
    val showLyricsByDefault: Boolean = false,
    val confirmLocalRemoval: Boolean = true,
    val showUnavailableTracks: Boolean = true,
    val pinnedPlaylistIds: Set<String> = emptySet(),
)

/**
 * Persistence contract for [VaultUserPreferences].
 */
interface VaultUserPreferencesStore {
    fun load(): VaultUserPreferences

    fun save(preferences: VaultUserPreferences)
}

/**
 * Default in-memory [VaultUserPreferencesStore] for tests and non-persisted runtimes.
 */
class InMemoryVaultUserPreferencesStore(
    initial: VaultUserPreferences = VaultUserPreferences(),
) : VaultUserPreferencesStore {
    private val _preferences = MutableStateFlow(initial)
    val preferences: StateFlow<VaultUserPreferences> = _preferences.asStateFlow()

    override fun load(): VaultUserPreferences = _preferences.value

    override fun save(preferences: VaultUserPreferences) {
        _preferences.value = preferences
    }
}
