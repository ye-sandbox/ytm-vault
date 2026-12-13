package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultArtworkCornerStyle
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultColorSchemeMode
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.theme.accentSwatchColor
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_accent_select_cd
import ytm_vault.composeapp.generated.resources.settings_preview_caption
import ytm_vault.composeapp.generated.resources.settings_preview_cta
import ytm_vault.composeapp.generated.resources.settings_preview_tombstoned
import ytm_vault.composeapp.generated.resources.settings_preview_vaulted

@Suppress("LongMethod")
@Composable
internal fun LiveThemeMiniPreviewStrip(preferences: VaultThemePreferences) {
    val chrome = LocalVaultThemeChromeConfig.current
    val cs = MaterialTheme.colorScheme
    val activePalette = if (preferences.highContrast) VaultPalette.CONTRAST else preferences.palette
    val ladderTiers =
        listOf(
            "LOW" to cs.surfaceContainerLow,
            "BASE" to cs.background,
            "CARD" to cs.surfaceContainer,
            "HIGH" to cs.surfaceContainerHigh,
        )
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = cs.background,
        border = BorderStroke(chrome.borderWidth, if (chrome.highContrast) cs.outline else cs.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag("live_theme_preview_strip"),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.settings_preview_caption),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                )
                Text(
                    text = "${paletteDisplayLabel(activePalette)} · ${preferences.accent.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurface,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ladderTiers.forEach { (tier, tone) ->
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(26.dp)
                                .clip(RoundedCornerShape(VaultRadii.Small))
                                .background(tone)
                                .border(
                                    width = 1.dp,
                                    color = cs.outlineVariant.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(VaultRadii.Small),
                                ),
                    ) {
                        Text(tier, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(shape = RoundedCornerShape(VaultRadii.Small), color = cs.primary, contentColor = cs.onPrimary) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        VaultIcon(glyph = VaultIconGlyph.PLAY, size = 11.dp, tint = cs.onPrimary)
                        Text(
                            text = stringResource(Res.string.settings_preview_cta),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                VaultStatusBadge(
                    label = stringResource(Res.string.settings_preview_vaulted),
                    tone = VaultBadgeTone.VAULTED,
                )
                VaultStatusBadge(
                    label = stringResource(Res.string.settings_preview_tombstoned),
                    tone = VaultBadgeTone.TOMBSTONED,
                )
            }
        }
    }
}

@Composable
internal fun ColorSchemeSegmentedRow(
    selectedScheme: VaultColorSchemeMode,
    onSetScheme: (VaultColorSchemeMode) -> Unit,
) {
    SegmentedOptionRow(
        entries = VaultColorSchemeMode.entries,
        selected = selectedScheme,
        label = { it.label },
        tagPrefix = "scheme",
        rowTestTag = "scheme_segmented_row",
        onSelect = onSetScheme,
    )
}

@Composable
internal fun ArtworkCornerStyleSegmentedRow(
    selectedStyle: VaultArtworkCornerStyle,
    onSetStyle: (VaultArtworkCornerStyle) -> Unit,
) {
    SegmentedOptionRow(
        entries = VaultArtworkCornerStyle.entries,
        selected = selectedStyle,
        label = { it.label },
        tagPrefix = "artwork_corner",
        rowTestTag = "artwork_corner_segmented_row",
        onSelect = onSetStyle,
    )
}

@Composable
private fun <T : Enum<T>> SegmentedOptionRow(
    entries: List<T>,
    selected: T,
    label: (T) -> String,
    tagPrefix: String,
    rowTestTag: String,
    onSelect: (T) -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().testTag(rowTestTag),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            entries.forEach { option ->
                val isSelected = selected == option
                Surface(
                    onClick = { onSelect(option) },
                    shape = RoundedCornerShape(VaultRadii.Small),
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    border =
                        if (isSelected) {
                            BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics {
                                this.selected = isSelected
                                role = Role.Tab
                            }.testTag("${tagPrefix}_${option.name}"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = label(option),
                            style = MaterialTheme.typography.labelLarge,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AccentSwatchPill(
    accent: VaultBrandAccent,
    isDark: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val swatchColor = accentSwatchColor(accent, isDark)
    val cd = stringResource(Res.string.settings_accent_select_cd, accent.label)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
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
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = cd
                    selected = isSelected
                    role = Role.Button
                }.testTag("accent_${accent.name}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(18.dp).clip(CircleShape).background(swatchColor),
            ) {
                if (isSelected) {
                    VaultIcon(glyph = VaultIconGlyph.CHECK, size = 11.dp, tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
            Text(
                text = accent.label,
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(VaultRadii.Small))
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                .padding(vertical = 6.dp)
                .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}
