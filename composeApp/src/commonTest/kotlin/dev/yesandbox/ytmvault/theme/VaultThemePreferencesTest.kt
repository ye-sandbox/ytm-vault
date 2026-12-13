package dev.yesandbox.ytmvault.theme

import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VaultThemePreferencesTest {
    @Test
    fun `codec round-trips all theme customization fields`() {
        val original =
            VaultThemePreferences(
                scheme = VaultColorSchemeMode.LIGHT,
                palette = VaultPalette.NORD,
                accent = VaultBrandAccent.ROSE,
                solidSurfaces = true,
                highContrast = true,
                reduceMotion = true,
                compactDensity = true,
                artworkCornerStyle = VaultArtworkCornerStyle.SOFT,
            )

        val encoded = VaultThemePreferencesCodec.encode(original)
        val decoded = VaultThemePreferencesCodec.decode(encoded)

        assertEquals(original, decoded)
    }

    @Test
    fun `codec falls back to defaults on malformed json`() {
        val decoded = VaultThemePreferencesCodec.decode("{not-valid-json")
        assertEquals(VaultThemePreferences(), decoded)
    }

    @Test
    fun `controller mutates new customization flags and resets to defaults`() =
        runTest {
            val dispatcher = StandardTestDispatcher(testScheduler)
            val store = InMemoryVaultThemeStore()
            val controller = VaultThemeController(store = store, scope = TestScope(dispatcher))
            advanceUntilIdle()

            controller.setReduceMotion(true)
            controller.setCompactDensity(true)
            controller.setArtworkCornerStyle(VaultArtworkCornerStyle.SOFT)
            advanceUntilIdle()

            assertTrue(controller.state.value.reduceMotion)
            assertTrue(controller.state.value.compactDensity)
            assertEquals(VaultArtworkCornerStyle.SOFT, controller.state.value.artworkCornerStyle)
            assertEquals(controller.state.value, store.load())

            controller.resetToDefaults()
            advanceUntilIdle()

            assertEquals(VaultThemePreferences(), controller.state.value)
            assertFalse(controller.state.value.reduceMotion)
            assertEquals(VaultThemePreferences(), store.load())
        }
}
