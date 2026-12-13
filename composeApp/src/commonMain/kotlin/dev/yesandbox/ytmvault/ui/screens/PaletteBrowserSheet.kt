package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.buildVaultPaletteBundle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_dismiss_banner
import ytm_vault.composeapp.generated.resources.settings_palette_aaa_override
import ytm_vault.composeapp.generated.resources.settings_palette_group_accessibility
import ytm_vault.composeapp.generated.resources.settings_palette_group_core
import ytm_vault.composeapp.generated.resources.settings_palette_group_editorial
import ytm_vault.composeapp.generated.resources.settings_palette_sheet_title

private data class PaletteGroup(
    val titleRes: org.jetbrains.compose.resources.StringResource,
    val palettes: List<VaultPalette>,
)

private val PaletteGroups: List<PaletteGroup> =
    listOf(
        PaletteGroup(
            titleRes = Res.string.settings_palette_group_core,
            palettes =
                listOf(
                    VaultPalette.TABLYN,
                    VaultPalette.NORD,
                    VaultPalette.DRACULA,
                    VaultPalette.CATPPUCCIN,
                    VaultPalette.SOLARIZED,
                    VaultPalette.GRUVBOX,
                    VaultPalette.TOKYONIGHT,
                    VaultPalette.ONEDARK,
                    VaultPalette.GITHUB,
                    VaultPalette.MONOKAI,
                ),
        ),
        PaletteGroup(
            titleRes = Res.string.settings_palette_group_editorial,
            palettes =
                listOf(
                    VaultPalette.ROSEPINE,
                    VaultPalette.KANAGAWA,
                    VaultPalette.EVERFOREST,
                    VaultPalette.FLEXOKI,
                    VaultPalette.AYU,
                    VaultPalette.PAPER,
                ),
        ),
        PaletteGroup(
            titleRes = Res.string.settings_palette_group_accessibility,
            palettes =
                listOf(
                    VaultPalette.CONTRAST,
                    VaultPalette.COLORBLIND,
                ),
        ),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaletteBrowserSheet(
    currentPalette: VaultPalette,
    currentAccent: VaultBrandAccent,
    isDark: Boolean,
    isExpandedLayout: Boolean,
    onSelectPalette: (VaultPalette) -> Unit,
    highContrastOverride: Boolean = false,
    onDismiss: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    if (isExpandedLayout) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                shape = RoundedCornerShape(VaultRadii.Sheet),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .widthIn(max = 620.dp)
                        .testTag("palette_browser_dialog"),
            ) {
                PaletteBrowserContent(
                    currentPalette = currentPalette,
                    currentAccent = currentAccent,
                    isDark = isDark,
                    highContrastOverride = highContrastOverride,
                    showCloseButton = true,
                    onSelectPalette = { palette ->
                        onSelectPalette(palette)
                        onDismiss()
                    },
                    onDismiss = onDismiss,
                    modifier = Modifier.padding(20.dp),
                )
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.testTag("palette_browser_sheet"),
        ) {
            PaletteBrowserContent(
                currentPalette = currentPalette,
                currentAccent = currentAccent,
                isDark = isDark,
                highContrastOverride = highContrastOverride,
                showCloseButton = false,
                onSelectPalette = { palette ->
                    onSelectPalette(palette)
                    onDismiss()
                },
                onDismiss = onDismiss,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun PaletteBrowserContent(
    currentPalette: VaultPalette,
    currentAccent: VaultBrandAccent,
    isDark: Boolean,
    highContrastOverride: Boolean,
    showCloseButton: Boolean,
    onSelectPalette: (VaultPalette) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.settings_palette_sheet_title),
                style = MaterialTheme.typography.titleLarge,
            )
            if (showCloseButton) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("palette_browser_close"),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.CLOSE,
                        contentDescription = stringResource(Res.string.cd_dismiss_banner),
                        size = 18.dp,
                    )
                }
            }
        }

        if (highContrastOverride) {
            Spacer(Modifier.height(6.dp))
            VaultStatusBadge(
                label = stringResource(Res.string.settings_palette_aaa_override),
                tone = VaultBadgeTone.TOMBSTONED,
            )
        }

        Spacer(Modifier.height(12.dp))
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp),
        ) {
            PaletteGroups.forEach { group ->
                item(key = "group_${group.titleRes}") {
                    Text(
                        text = stringResource(group.titleRes),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                items(group.palettes, key = { it.name }) { palette ->
                    val isSelected = palette == currentPalette
                    val bundle =
                        remember(palette, currentAccent, isDark, highContrastOverride) {
                            buildVaultPaletteBundle(
                                palette = palette,
                                accent = currentAccent,
                                isDark = isDark,
                                highContrast = highContrastOverride || palette == VaultPalette.CONTRAST,
                            )
                        }
                    Surface(
                        onClick = { onSelectPalette(palette) },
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
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .semantics(mergeDescendants = true) { selected = isSelected }
                                .testTag("palette_option_${palette.name.lowercase()}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(palette.displayName, style = MaterialTheme.typography.titleSmall)
                                    if (palette == VaultPalette.CONTRAST) {
                                        VaultStatusBadge("AAA", VaultBadgeTone.TOMBSTONED)
                                    } else if (palette == VaultPalette.COLORBLIND) {
                                        VaultStatusBadge("Okabe-Ito", VaultBadgeTone.INFO)
                                    }
                                }
                                Text(
                                    text = palette.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                bundle.previewSwatches.forEach { color ->
                                    Box(
                                        modifier =
                                            Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(color),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
