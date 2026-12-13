package dev.yesandbox.ytmvault.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
enum class VaultArtworkCornerStyle(
    val label: String,
) {
    ROUNDED("Rounded"),
    SOFT("Soft"),
    ;

    val displayName: String get() = label
}

@Immutable
data class VaultThemePreferences(
    val scheme: VaultColorSchemeMode = VaultColorSchemeMode.SYSTEM,
    val palette: VaultPalette = VaultPalette.TABLYN,
    val accent: VaultBrandAccent = VaultBrandAccent.EMERALD,
    val solidSurfaces: Boolean = false,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val compactDensity: Boolean = false,
    val artworkCornerStyle: VaultArtworkCornerStyle = VaultArtworkCornerStyle.ROUNDED,
)

@Immutable
data class VaultThemeChromeConfig(
    val isDark: Boolean = true,
    val solidSurfaces: Boolean = false,
    val highContrast: Boolean = false,
    val reduceMotion: Boolean = false,
    val compactDensity: Boolean = false,
    val artworkCornerStyle: VaultArtworkCornerStyle = VaultArtworkCornerStyle.ROUNDED,
) {
    val borderWidth: Dp get() = if (highContrast) 2.dp else 1.dp
    val useFrostedChrome: Boolean get() = !solidSurfaces && !highContrast
    val artworkRadius: Dp
        get() =
            when (artworkCornerStyle) {
                VaultArtworkCornerStyle.ROUNDED -> VaultRadii.Medium
                VaultArtworkCornerStyle.SOFT -> VaultRadii.Small
            }
}

@Suppress("ktlint:compose:compositionlocal-allowlist")
val LocalVaultThemeChromeConfig = staticCompositionLocalOf { VaultThemeChromeConfig() }

interface VaultThemePreferencesStore {
    suspend fun load(): VaultThemePreferences

    suspend fun save(preferences: VaultThemePreferences)
}

class InMemoryVaultThemeStore(
    private var current: VaultThemePreferences = VaultThemePreferences(),
) : VaultThemePreferencesStore {
    override suspend fun load(): VaultThemePreferences = current

    override suspend fun save(preferences: VaultThemePreferences) {
        current = preferences
    }
}

class VaultThemeController(
    private val store: VaultThemePreferencesStore = InMemoryVaultThemeStore(),
    private val scope: CoroutineScope,
    initial: VaultThemePreferences = VaultThemePreferences(),
) {
    private val _state = MutableStateFlow(initial)
    val state: StateFlow<VaultThemePreferences> = _state.asStateFlow()

    init {
        scope.launch {
            runCatching { store.load() }.onSuccess { loaded -> _state.value = loaded }
        }
    }

    fun setScheme(mode: VaultColorSchemeMode) = mutate { copy(scheme = mode) }

    fun setPalette(palette: VaultPalette) = mutate { copy(palette = palette) }

    fun setAccent(accent: VaultBrandAccent) = mutate { copy(accent = accent) }

    fun setSolidSurfaces(enabled: Boolean) = mutate { copy(solidSurfaces = enabled) }

    fun setHighContrast(enabled: Boolean) = mutate { copy(highContrast = enabled) }

    fun setReduceMotion(enabled: Boolean) = mutate { copy(reduceMotion = enabled) }

    fun setCompactDensity(enabled: Boolean) = mutate { copy(compactDensity = enabled) }

    fun setArtworkCornerStyle(style: VaultArtworkCornerStyle) = mutate { copy(artworkCornerStyle = style) }

    fun resetToDefaults() = mutate { VaultThemePreferences() }

    private fun mutate(transform: VaultThemePreferences.() -> VaultThemePreferences) {
        var updated = _state.value
        _state.update { current ->
            updated = current.transform()
            updated
        }
        scope.launch { runCatching { store.save(updated) } }
    }
}

@Composable
fun VaultTheme(
    preferences: VaultThemePreferences = VaultThemePreferences(),
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark =
        when (preferences.scheme) {
            VaultColorSchemeMode.SYSTEM -> systemDark
            VaultColorSchemeMode.DARK -> true
            VaultColorSchemeMode.LIGHT -> false
        }
    // Dynamic color is intentionally disabled while Tablyn theme system is active.
    val colorScheme =
        buildVaultColorScheme(
            palette = preferences.palette,
            accent = preferences.accent,
            isDark = isDark,
            highContrast = preferences.highContrast,
        )
    val semanticColors =
        buildSemanticColors(
            isDark = isDark,
            accent = preferences.accent,
            highContrast = preferences.highContrast,
            colorblind = preferences.palette == VaultPalette.COLORBLIND,
        )
    val chromeConfig =
        VaultThemeChromeConfig(
            isDark = isDark,
            solidSurfaces = preferences.solidSurfaces,
            highContrast = preferences.highContrast,
            reduceMotion = preferences.reduceMotion,
            compactDensity = preferences.compactDensity,
            artworkCornerStyle = preferences.artworkCornerStyle,
        )

    CompositionLocalProvider(
        LocalVaultSemanticColors provides semanticColors,
        LocalVaultThemeChromeConfig provides chromeConfig,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = rememberVaultTypography(),
            shapes = VaultShapes,
            content = content,
        )
    }
}
