package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.theme.buildVaultPaletteBundle
import dev.yesandbox.ytmvault.theme.oklch
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.VaultAppIcon
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_appearance_preview_title

val FeaturedVaultPalettes: List<VaultPalette> =
    listOf(
        VaultPalette.TABLYN,
        VaultPalette.NORD,
        VaultPalette.CATPPUCCIN,
        VaultPalette.GRUVBOX,
        VaultPalette.TOKYONIGHT,
        VaultPalette.ROSEPINE,
        VaultPalette.CONTRAST,
        VaultPalette.COLORBLIND,
    )

@Composable
fun LiveThemeMiniPreviewStrip(
    preferences: VaultThemePreferences,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val effectivePaletteLabel =
        if (preferences.highContrast || preferences.palette == VaultPalette.CONTRAST) {
            "Contrast AAA"
        } else {
            preferences.palette.displayName
        }

    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.background,
        border =
            if (chrome.highContrast) {
                BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant)
            } else {
                null
            },
        modifier = modifier.fillMaxWidth().testTag("live_theme_mini_preview"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    VaultAppIcon(
                        size = 42.dp,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        foregroundColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier =
                            Modifier.border(
                                chrome.borderWidth,
                                MaterialTheme.colorScheme.primary,
                                RoundedCornerShape(9.dp),
                            ),
                    )
                    Column {
                        Text(
                            stringResource(Res.string.settings_appearance_preview_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "$effectivePaletteLabel · ${preferences.accent.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                VaultStatusBadge(
                    label =
                        if (chrome.highContrast) {
                            "AAA 2dp"
                        } else if (chrome.useFrostedChrome) {
                            "Frosted"
                        } else {
                            "Solid"
                        },
                    tone = if (chrome.highContrast) VaultBadgeTone.TOMBSTONED else VaultBadgeTone.VAULTED,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                SurfaceTierSwatch(MaterialTheme.colorScheme.surfaceContainerLow, "L0", Modifier.weight(1f))
                SurfaceTierSwatch(MaterialTheme.colorScheme.surfaceContainer, "L1", Modifier.weight(1f))
                SurfaceTierSwatch(MaterialTheme.colorScheme.surfaceContainerHigh, "L2", Modifier.weight(1f))
                SurfaceTierSwatch(MaterialTheme.colorScheme.surfaceContainerHighest, "L3", Modifier.weight(1f))
                Box(
                    Modifier
                        .size(
                            28.dp,
                            22.dp,
                        ).clip(RoundedCornerShape(VaultRadii.Small))
                        .background(MaterialTheme.colorScheme.primary),
                )
                Box(Modifier.size(12.dp).clip(CircleShape).background(semantics.vaulted))
                Box(Modifier.size(12.dp).clip(CircleShape).background(semantics.tombstoned))
            }
        }
    }
}

@Composable
private fun SurfaceTierSwatch(
    color: Color,
    label: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .height(22.dp)
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(color)
                .then(
                    if (chrome.highContrast) {
                        Modifier.border(
                            chrome.borderWidth,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(VaultRadii.Small),
                        )
                    } else {
                        Modifier
                    },
                ),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun BrandAccentSwatchRow(
    selectedAccent: VaultBrandAccent,
    onSelectAccent: (VaultBrandAccent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding =
            PaddingValues(
                vertical = 2.dp,
            ),
        modifier = modifier.fillMaxWidth().testTag("brand_accent_lazy_row"),
    ) {
        items(VaultBrandAccent.entries, key = { it.name }) { accent ->
            val isSelected = selectedAccent == accent
            val interaction = remember { MutableInteractionSource() }
            val swatchColor = oklch(l = if (chrome.isDark) 0.72f else 0.50f, c = accent.chroma, hDeg = accent.hueDeg)
            Surface(
                onClick = { onSelectAccent(accent) },
                interactionSource = interaction,
                shape = RoundedCornerShape(VaultRadii.Medium),
                color =
                    if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                border =
                    BorderStroke(
                        chrome.borderWidth,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                        .semantics(mergeDescendants = true) { selected = isSelected }
                        .testTag("accent_${accent.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    if (isSelected) 1.5.dp else 0.dp,
                                    if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else swatchColor,
                                    CircleShape,
                                ),
                    )
                    Text(
                        text = accent.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun FeaturedPalettesRow(
    selectedPalette: VaultPalette,
    currentAccent: VaultBrandAccent,
    isDark: Boolean,
    highContrastOverride: Boolean,
    onSelectPalette: (VaultPalette) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
        modifier = modifier.fillMaxWidth().testTag("featured_palettes_row"),
    ) {
        items(FeaturedVaultPalettes, key = { it.name }) { palette ->
            val isSelected = selectedPalette == palette
            val bundle =
                remember(palette, currentAccent, isDark, highContrastOverride) {
                    buildVaultPaletteBundle(palette, currentAccent, isDark, highContrast = highContrastOverride)
                }
            val interaction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onSelectPalette(palette) },
                interactionSource = interaction,
                shape = RoundedCornerShape(VaultRadii.Medium),
                color =
                    if (isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                border =
                    BorderStroke(
                        chrome.borderWidth,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                modifier =
                    Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                        .semantics(mergeDescendants = true) { selected = isSelected }
                        .testTag("featured_palette_${palette.name.lowercase()}"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(
                            8.dp,
                        ),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        bundle.previewSwatches.take(3).forEach { color ->
                            Box(Modifier.size(10.dp).clip(CircleShape).background(color))
                        }
                    }
                    Text(
                        text = palette.displayName,
                        style = MaterialTheme.typography.labelMedium,
                        color =
                            if (isSelected) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                    )
                }
            }
        }
    }
}
