@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_cat_accounts_title
import ytm_vault.composeapp.generated.resources.settings_cat_appearance_title
import ytm_vault.composeapp.generated.resources.settings_cat_automation_title
import ytm_vault.composeapp.generated.resources.settings_cat_playback_title
import ytm_vault.composeapp.generated.resources.settings_cat_vault_title
import ytm_vault.composeapp.generated.resources.settings_hub_subtitle
import ytm_vault.composeapp.generated.resources.settings_hub_title

internal enum class SettingsCategory(
    val titleRes: StringResource,
    val glyph: VaultIconGlyph,
) {
    APPEARANCE(Res.string.settings_cat_appearance_title, VaultIconGlyph.SETTINGS),
    PLAYBACK(Res.string.settings_cat_playback_title, VaultIconGlyph.PLAY),
    AUTOMATION(Res.string.settings_cat_automation_title, VaultIconGlyph.SYNC),
    ACCOUNTS(Res.string.settings_cat_accounts_title, VaultIconGlyph.LINK),
    VAULT_ADVANCED(Res.string.settings_cat_vault_title, VaultIconGlyph.VAULT),
}

@Composable
internal fun SettingsCategoryList(
    uiState: VaultUiState,
    themePreferences: VaultThemePreferences,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.testTag("settings_category_list"),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "settings_hub_header", contentType = "header") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_hub_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.settings_hub_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(
            items = SettingsCategory.entries,
            key = { it.name },
            contentType = { "settings_category_row" },
        ) { category ->
            val summary = categorySummary(category, uiState, themePreferences)
            SettingsCategoryRow(
                category = category,
                summary = summary,
                isSelected = selectedCategory == category,
                onClick = { onSelectCategory(category) },
            )
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    category: SettingsCategory,
    summary: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = if (isSelected) cs.primaryContainer else cs.surfaceContainer,
        border =
            BorderStroke(
                width = chrome.borderWidth,
                color = if (isSelected) cs.primary else cs.outlineVariant,
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 64.dp)
                .semantics(mergeDescendants = true) { selected = isSelected }
                .testTag("settings_category_${category.name.lowercase()}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(VaultRadii.Small),
                color = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                modifier = Modifier.size(38.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultIcon(
                        glyph = category.glyph,
                        size = 18.dp,
                        tint = if (isSelected) cs.onPrimary else cs.primary,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isSelected) cs.onPrimaryContainer else cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isSelected) cs.onPrimaryContainer.copy(alpha = 0.8f) else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun categorySummary(
    category: SettingsCategory,
    uiState: VaultUiState,
    theme: VaultThemePreferences,
): String =
    when (category) {
        SettingsCategory.APPEARANCE -> appearanceSummary(theme)
        SettingsCategory.PLAYBACK -> playbackSummary(uiState)
        SettingsCategory.AUTOMATION -> automationSummary(uiState)
        SettingsCategory.ACCOUNTS -> accountsSummary(uiState)
        SettingsCategory.VAULT_ADVANCED ->
            "${uiState.health.downloadedTracks} offline · ${uiState.health.pendingJobs} queued"
    }

@Composable
private fun appearanceSummary(theme: VaultThemePreferences): String {
    val activePalette = if (theme.highContrast) "Contrast AAA" else paletteDisplayLabel(theme.palette)
    return "${theme.scheme.label} · $activePalette · ${theme.accent.label}"
}

private fun playbackSummary(uiState: VaultUiState): String {
    val prefs = uiState.userPreferences
    val activeFlags =
        buildList {
            if (prefs.autoOpenPlayerOnPlay) add("Auto-open player")
            if (prefs.showLyricsByDefault) add("Lyrics on")
            if (prefs.confirmLocalRemoval) add("Safe delete")
        }
    return if (activeFlags.isEmpty()) "Standard playback & library defaults" else activeFlags.joinToString(" · ")
}

private fun automationSummary(uiState: VaultUiState): String {
    val rules = uiState.automationRules
    val mode = if (rules.wifiOnly) "Wi-Fi only" else "Any network"
    val activeCount =
        listOf(
            rules.autoSync,
            rules.autoDownload,
            rules.autoEnrichMetadataAndLyrics,
            rules.silentAutoHeal,
        ).count { it }
    return "$activeCount/4 background tasks · $mode"
}

private fun accountsSummary(uiState: VaultUiState): String {
    val connected =
        buildList {
            if (uiState.isYouTubeAuthenticated) add("YouTube")
            if (uiState.isLastFmConnected) add("Last.fm")
            if (uiState.isListenBrainzConnected) add("ListenBrainz")
        }
    return if (connected.isEmpty()) "No accounts connected" else "Connected: ${connected.joinToString(", ")}"
}
