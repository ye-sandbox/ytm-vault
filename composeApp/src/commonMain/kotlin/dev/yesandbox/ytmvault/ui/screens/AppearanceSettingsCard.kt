package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_accent_heading
import ytm_vault.composeapp.generated.resources.settings_appearance_subtitle
import ytm_vault.composeapp.generated.resources.settings_appearance_title
import ytm_vault.composeapp.generated.resources.settings_palette_browse_all
import ytm_vault.composeapp.generated.resources.settings_palette_heading
import ytm_vault.composeapp.generated.resources.settings_scheme_heading
import ytm_vault.composeapp.generated.resources.settings_toggle_contrast_subtitle
import ytm_vault.composeapp.generated.resources.settings_toggle_contrast_title
import ytm_vault.composeapp.generated.resources.settings_toggle_solid_subtitle
import ytm_vault.composeapp.generated.resources.settings_toggle_solid_title

@Suppress("LongMethod", "LongParameterList")
@Composable
fun AppearanceSettingsCard(
    preferences: VaultThemePreferences,
    onSetScheme: (VaultColorSchemeMode) -> Unit,
    onSetPalette: (VaultPalette) -> Unit,
    onSetAccent: (VaultBrandAccent) -> Unit,
    onSetSolidSurfaces: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onOpenPaletteBrowser: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val featuredPalettes =
        remember(preferences.palette) {
            buildList {
                add(preferences.palette)
                listOf(
                    VaultPalette.TABLYN,
                    VaultPalette.NORD,
                    VaultPalette.DRACULA,
                    VaultPalette.CATPPUCCIN,
                    VaultPalette.FLEXOKI,
                    VaultPalette.PAPER,
                    VaultPalette.CONTRAST,
                ).forEach { if (it !in this) add(it) }
            }
        }

    VaultCard(
        modifier = modifier.fillMaxWidth().testTag("appearance_settings_card"),
        contentPadding = 16.dp,
    ) {
        Text(
            text = stringResource(Res.string.settings_appearance_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.settings_appearance_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(14.dp))
        LiveThemeMiniPreviewStrip(preferences = preferences)

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.settings_scheme_heading),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        ColorSchemeSegmentedRow(selectedScheme = preferences.scheme, onSetScheme = onSetScheme)

        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = stringResource(Res.string.settings_accent_heading),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp),
            modifier = Modifier.fillMaxWidth().testTag("accent_selector_row"),
        ) {
            items(items = VaultBrandAccent.entries, key = { it.name }) { accent ->
                AccentSwatchPill(
                    accent = accent,
                    isDark = chrome.isDark,
                    isSelected = preferences.accent == accent,
                    onClick = { onSetAccent(accent) },
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.settings_palette_heading),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text =
                    paletteDisplayLabel(
                        if (preferences.highContrast) VaultPalette.CONTRAST else preferences.palette,
                    ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(end = 4.dp),
            modifier = Modifier.fillMaxWidth().testTag("palette_quick_row"),
        ) {
            items(items = featuredPalettes, key = { it.name }) { palette ->
                PaletteThreeDotChip(
                    palette = palette,
                    accent = preferences.accent,
                    isDark = chrome.isDark,
                    isSelected = preferences.palette == palette,
                    onClick = { onSetPalette(palette) },
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        VaultSecondaryButton(
            onClick = onOpenPaletteBrowser,
            modifier = Modifier.fillMaxWidth().testTag("browse_all_palettes_btn"),
        ) {
            Text(stringResource(Res.string.settings_palette_browse_all))
        }

        Spacer(modifier = Modifier.height(12.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_toggle_solid_title),
            subtitle = stringResource(Res.string.settings_toggle_solid_subtitle),
            checked = preferences.solidSurfaces || preferences.highContrast,
            enabled = !preferences.highContrast,
            onCheckedChange = onSetSolidSurfaces,
            testTag = "toggle_solid_surfaces",
        )
        Spacer(modifier = Modifier.height(6.dp))
        SettingsSwitchRow(
            title = stringResource(Res.string.settings_toggle_contrast_title),
            subtitle = stringResource(Res.string.settings_toggle_contrast_subtitle),
            checked = preferences.highContrast,
            enabled = true,
            onCheckedChange = onSetHighContrast,
            testTag = "toggle_high_contrast",
        )
    }
}
