@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.automation.AutomationRules
import dev.yesandbox.ytmvault.domain.VaultHealthSummary
import dev.yesandbox.ytmvault.preferences.VaultUserPreferences
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultPalette
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.enabledTaskCount
import dev.yesandbox.ytmvault.ui.components.hasCustomPlaybackSettings
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.settings_cat_accounts
import ytm_vault.composeapp.generated.resources.settings_cat_appearance
import ytm_vault.composeapp.generated.resources.settings_cat_automation
import ytm_vault.composeapp.generated.resources.settings_cat_playback
import ytm_vault.composeapp.generated.resources.settings_cat_vault_advanced
import ytm_vault.composeapp.generated.resources.settings_hub_subtitle
import ytm_vault.composeapp.generated.resources.settings_title

enum class SettingsCategory(
    val titleRes: org.jetbrains.compose.resources.StringResource,
    val glyph: VaultIconGlyph,
    val tagKey: String,
) {
    APPEARANCE(Res.string.settings_cat_appearance, VaultIconGlyph.PALETTE, "appearance"),
    PLAYBACK(Res.string.settings_cat_playback, VaultIconGlyph.PLAY, "playback"),
    AUTOMATION(Res.string.settings_cat_automation, VaultIconGlyph.AUTOMATION, "automation"),
    ACCOUNTS(Res.string.settings_cat_accounts, VaultIconGlyph.PERSON, "accounts"),
    VAULT_ADVANCED(Res.string.settings_cat_vault_advanced, VaultIconGlyph.VAULT, "vault_advanced"),
}

@Suppress("LongParameterList", "CyclomaticComplexMethod")
fun buildSettingsCategorySummary(
    category: SettingsCategory,
    themePrefs: VaultThemePreferences,
    userPrefs: VaultUserPreferences,
    automationRules: AutomationRules,
    isYouTubeConnected: Boolean,
    isLastFmConnected: Boolean,
    isListenBrainzConnected: Boolean,
    health: VaultHealthSummary,
): String =
    when (category) {
        SettingsCategory.APPEARANCE -> {
            val paletteLabel =
                if (themePrefs.highContrast || themePrefs.palette == VaultPalette.CONTRAST) {
                    "Contrast AAA"
                } else {
                    themePrefs.palette.displayName
                }
            "${themePrefs.scheme.displayName} · $paletteLabel · ${themePrefs.accent.displayName}"
        }

        SettingsCategory.PLAYBACK -> {
            if (!userPrefs.hasCustomPlaybackSettings) {
                "Standard playback & library defaults"
            } else {
                buildList {
                    if (userPrefs.autoOpenPlayerOnPlay) add("Auto-open player")
                    if (userPrefs.showLyricsByDefault) add("Lyrics on")
                    add(if (userPrefs.confirmLocalRemoval) "Safe delete" else "Quick delete")
                    if (!userPrefs.showUnavailableTracks) add("Hide unavailable")
                }.joinToString(" · ")
            }
        }

        SettingsCategory.AUTOMATION -> {
            val netLabel = if (automationRules.wifiOnly) "Wi-Fi only" else "Any network"
            "${automationRules.enabledTaskCount}/4 background tasks · $netLabel"
        }

        SettingsCategory.ACCOUNTS -> {
            val connected =
                buildList {
                    if (isYouTubeConnected) add("YouTube")
                    if (isLastFmConnected) add("Last.fm")
                    if (isListenBrainzConnected) add("ListenBrainz")
                }
            if (connected.isEmpty()) {
                "No accounts connected"
            } else {
                "Connected: ${connected.joinToString(", ")}"
            }
        }

        SettingsCategory.VAULT_ADVANCED -> {
            "${health.downloadedTracks} offline · ${health.pendingJobs} queued"
        }
    }

@Composable
fun SettingsCategoryList(
    selectedCategory: SettingsCategory?,
    themePrefs: VaultThemePreferences,
    uiState: VaultUiState,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    onSelectCategory: (SettingsCategory) -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val spacing = if (chrome.compactDensity) 6.dp else 8.dp

    LazyColumn(
        contentPadding =
            PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 20.dp,
                bottom = bottomPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(spacing),
        modifier = modifier.fillMaxSize(),
    ) {
        item(key = "settings_list_header") {
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(bottom = 12.dp),
            ) {
                Text(
                    text = stringResource(Res.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.settings_hub_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(SettingsCategory.entries, key = { it.name }) { category ->
            val isSelected = isExpandedLayout && selectedCategory == category
            val summary =
                buildSettingsCategorySummary(
                    category = category,
                    themePrefs = themePrefs,
                    userPrefs = uiState.userPreferences,
                    automationRules = uiState.automationRules,
                    isYouTubeConnected = uiState.isYouTubeAuthenticated,
                    isLastFmConnected = uiState.isLastFmConnected,
                    isListenBrainzConnected = uiState.isListenBrainzConnected,
                    health = uiState.healthSummary,
                )
            SettingsCategoryRow(
                category = category,
                summary = summary,
                isSelected = isSelected,
                showChevron = !isExpandedLayout,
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
    showChevron: Boolean,
    onClick: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Large),
        color =
            if (isSelected) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        border =
            BorderStroke(
                chrome.borderWidth,
                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .semantics(mergeDescendants = true) { selected = isSelected }
                .testTag("settings_category_${category.tagKey}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ),
            ) {
                VaultIcon(
                    glyph = category.glyph,
                    contentDescription = null,
                    tint =
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    size = 20.dp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(category.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color =
                        if (isSelected) {
                            MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showChevron) {
                Spacer(Modifier.width(8.dp))
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_RIGHT,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 18.dp,
                )
            }
        }
    }
}
