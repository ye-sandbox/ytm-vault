package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import dev.yesandbox.ytmvault.theme.VaultBrandAccent
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.palettePreviewFor
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_action_close
import ytm_vault.composeapp.generated.resources.settings_palette_contrast_aaa
import ytm_vault.composeapp.generated.resources.settings_palette_group_accessibility
import ytm_vault.composeapp.generated.resources.settings_palette_group_core
import ytm_vault.composeapp.generated.resources.settings_palette_group_editorial
import ytm_vault.composeapp.generated.resources.settings_palette_select_cd
import ytm_vault.composeapp.generated.resources.settings_palette_sheet_subtitle
import ytm_vault.composeapp.generated.resources.settings_palette_sheet_title

internal val CoreClassicsPalettes =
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
        VaultPalette.ROSEPINE,
    )

internal val EditorialReadingPalettes =
    listOf(
        VaultPalette.KANAGAWA,
        VaultPalette.EVERFOREST,
        VaultPalette.FLEXOKI,
        VaultPalette.AYU,
        VaultPalette.MONOKAI,
        VaultPalette.PAPER,
    )

internal val AccessibilityPalettes =
    listOf(
        VaultPalette.CONTRAST,
        VaultPalette.COLORBLIND,
    )

@Composable
internal fun paletteDisplayLabel(palette: VaultPalette): String =
    if (palette == VaultPalette.CONTRAST) {
        stringResource(Res.string.settings_palette_contrast_aaa)
    } else {
        palette.label
    }

@Suppress("LongMethod")
@Composable
internal fun PaletteThreeDotChip(
    palette: VaultPalette,
    accent: VaultBrandAccent,
    isDark: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val preview = palettePreviewFor(palette, accent, isDark)
    val label = paletteDisplayLabel(palette)
    val cd = stringResource(Res.string.settings_palette_select_cd, label)
    val dotBorder = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Small),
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
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .semantics(mergeDescendants = true) {
                    contentDescription = cd
                    selected = isSelected
                    role = Role.Button
                }.testTag("palette_${palette.name}"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(preview.canvas)
                    .border(0.75.dp, dotBorder, CircleShape),
            )
            Box(
                Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(preview.surface)
                    .border(0.75.dp, dotBorder, CircleShape),
            )
            Box(
                Modifier
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(preview.ink)
                    .border(0.75.dp, dotBorder, CircleShape),
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color =
                    if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
            )
            if (isSelected) {
                VaultIcon(
                    glyph = VaultIconGlyph.CHECK,
                    size = 13.dp,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Suppress("LongMethod")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PaletteBrowserSheet(
    selectedPalette: VaultPalette,
    accent: VaultBrandAccent,
    isExpandedLayout: Boolean,
    onSelectPalette: (VaultPalette) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val groups =
        listOf(
            stringResource(Res.string.settings_palette_group_core) to CoreClassicsPalettes,
            stringResource(Res.string.settings_palette_group_editorial) to EditorialReadingPalettes,
            stringResource(Res.string.settings_palette_group_accessibility) to AccessibilityPalettes,
        )

    val body: @Composable () -> Unit = {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("palette_browser_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(Res.string.settings_palette_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.settings_palette_sheet_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            groups.forEach { (groupTitle, palettes) ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        palettes.forEach { palette ->
                            PaletteThreeDotChip(
                                palette = palette,
                                accent = accent,
                                isDark = chrome.isDark,
                                isSelected = selectedPalette == palette,
                                onClick = {
                                    onSelectPalette(palette)
                                    onDismiss()
                                },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }

    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            confirmButton = {
                VaultSecondaryButton(onClick = onDismiss, modifier = Modifier.testTag("palette_sheet_close")) {
                    Text(stringResource(Res.string.player_action_close))
                }
            },
            text = { body() },
        )
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            modifier = modifier,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
        ) {
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                body()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
