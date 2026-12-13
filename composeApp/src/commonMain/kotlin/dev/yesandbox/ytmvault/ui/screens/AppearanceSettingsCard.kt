package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultArtworkCornerStyle
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.VaultThemeActions
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_accent_label
import ytm_vault.composeapp.generated.resources.settings_accessibility
import ytm_vault.composeapp.generated.resources.settings_accessibility_summary
import ytm_vault.composeapp.generated.resources.settings_appearance
import ytm_vault.composeapp.generated.resources.settings_artwork_corners
import ytm_vault.composeapp.generated.resources.settings_compact_density
import ytm_vault.composeapp.generated.resources.settings_compact_density_sub
import ytm_vault.composeapp.generated.resources.settings_high_contrast
import ytm_vault.composeapp.generated.resources.settings_high_contrast_sub
import ytm_vault.composeapp.generated.resources.settings_palette_browse
import ytm_vault.composeapp.generated.resources.settings_palette_featured
import ytm_vault.composeapp.generated.resources.settings_reduce_motion
import ytm_vault.composeapp.generated.resources.settings_reduce_motion_sub
import ytm_vault.composeapp.generated.resources.settings_reset_appearance
import ytm_vault.composeapp.generated.resources.settings_scheme_mode
import ytm_vault.composeapp.generated.resources.settings_solid_surfaces
import ytm_vault.composeapp.generated.resources.settings_solid_surfaces_sub

@Composable
fun AppearanceSettingsCard(
    preferences: VaultThemePreferences,
    themeActions: VaultThemeActions,
    onOpenPaletteBrowser: () -> Unit,
    modifier: Modifier = Modifier,
    initialAccessibilityExpanded: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    var accessibilityExpanded by rememberSaveable { mutableStateOf(initialAccessibilityExpanded) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        VaultCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(Res.string.settings_appearance),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(12.dp))

            LiveThemeMiniPreviewStrip(preferences = preferences)

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.settings_scheme_mode),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                VaultColorSchemeMode.entries.forEach { mode ->
                    VaultSectionChip(
                        label = mode.displayName,
                        selected = preferences.scheme == mode,
                        onClick = { themeActions.onSetScheme(mode) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("scheme_${mode.name.lowercase()}"),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = stringResource(Res.string.settings_accent_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            BrandAccentSwatchRow(
                selectedAccent = preferences.accent,
                onSelectAccent = themeActions.onSetAccent,
            )

            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(Res.string.settings_palette_featured),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = if (preferences.highContrast) "Contrast AAA" else preferences.palette.displayName,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.height(8.dp))
            FeaturedPalettesRow(
                selectedPalette = preferences.palette,
                currentAccent = preferences.accent,
                isDark = chrome.isDark,
                highContrastOverride = preferences.highContrast,
                onSelectPalette = themeActions.onSetPalette,
            )

            Spacer(Modifier.height(12.dp))
            VaultSecondaryButton(
                text = stringResource(Res.string.settings_palette_browse),
                leadingGlyph = VaultIconGlyph.PALETTE,
                onClick = onOpenPaletteBrowser,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .testTag("open_palette_browser"),
            )
        }

        // Collapsible Interface & Accessibility section
        VaultCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .clickable { accessibilityExpanded = !accessibilityExpanded }
                        .padding(vertical = 4.dp)
                        .testTag("toggle_accessibility_section"),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_accessibility),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(Res.string.settings_accessibility_summary),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_DOWN,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 20.dp,
                    modifier = Modifier.rotate(if (accessibilityExpanded) 180f else 0f),
                )
            }

            val enterAnim =
                if (chrome.reduceMotion) {
                    fadeIn(tween(VaultMotion.DURATION_QUICK))
                } else {
                    expandVertically(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseOut)) +
                        fadeIn(tween(VaultMotion.DURATION_FAST))
                }
            val exitAnim =
                if (chrome.reduceMotion) {
                    fadeOut(tween(VaultMotion.DURATION_QUICK))
                } else {
                    shrinkVertically(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseOut)) +
                        fadeOut(tween(VaultMotion.DURATION_QUICK))
                }

            AnimatedVisibility(
                visible = accessibilityExpanded,
                enter = enterAnim,
                exit = exitAnim,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_solid_surfaces),
                        subtitle = stringResource(Res.string.settings_solid_surfaces_sub),
                        checked = preferences.solidSurfaces,
                        onCheckedChange = themeActions.onSetSolidSurfaces,
                        testTag = "toggle_solid_surfaces",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_high_contrast),
                        subtitle = stringResource(Res.string.settings_high_contrast_sub),
                        checked = preferences.highContrast,
                        onCheckedChange = themeActions.onSetHighContrast,
                        testTag = "toggle_high_contrast",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_reduce_motion),
                        subtitle = stringResource(Res.string.settings_reduce_motion_sub),
                        checked = preferences.reduceMotion,
                        onCheckedChange = themeActions.onSetReduceMotion,
                        testTag = "toggle_reduce_motion",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsSwitchRow(
                        title = stringResource(Res.string.settings_compact_density),
                        subtitle = stringResource(Res.string.settings_compact_density_sub),
                        checked = preferences.compactDensity,
                        onCheckedChange = themeActions.onSetCompactDensity,
                        testTag = "toggle_compact_density",
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.settings_artwork_corners),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        VaultArtworkCornerStyle.entries.forEach { style ->
                            VaultSectionChip(
                                label = style.displayName,
                                selected = preferences.artworkCornerStyle == style,
                                onClick = { themeActions.onSetArtworkCornerStyle(style) },
                                modifier =
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("artwork_corner_${style.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    VaultSecondaryButton(
                        text = stringResource(Res.string.settings_reset_appearance),
                        onClick = themeActions.onResetDefaults,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .testTag("reset_appearance_button"),
                    )
                }
            }
        }
    }
}
