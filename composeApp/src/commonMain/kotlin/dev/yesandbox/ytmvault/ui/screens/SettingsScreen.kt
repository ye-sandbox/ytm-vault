package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultThemePreferences
import dev.yesandbox.ytmvault.ui.SettingsScreenActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_navigate_back
import ytm_vault.composeapp.generated.resources.settings_back_to_categories

@Composable
fun SettingsScreen(
    uiState: VaultUiState,
    themePrefs: VaultThemePreferences,
    isExpandedLayout: Boolean,
    bottomPadding: Dp,
    actions: SettingsScreenActions,
    modifier: Modifier = Modifier,
    initialCompactCategory: SettingsCategory? = null,
    initialExpandedCategory: SettingsCategory = SettingsCategory.APPEARANCE,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    var compactCategory by rememberSaveable { mutableStateOf(initialCompactCategory) }
    var expandedCategory by rememberSaveable { mutableStateOf(initialExpandedCategory) }

    if (isExpandedLayout) {
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = modifier.fillMaxSize(),
        ) {
            Row(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .widthIn(max = 1120.dp),
            ) {
                SettingsCategoryList(
                    selectedCategory = expandedCategory,
                    themePrefs = themePrefs,
                    uiState = uiState,
                    isExpandedLayout = true,
                    bottomPadding = bottomPadding,
                    onSelectCategory = { expandedCategory = it },
                    modifier =
                        Modifier
                            .width(300.dp)
                            .fillMaxHeight(),
                )
                VerticalDivider(
                    thickness = chrome.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                SettingsCategoryDetailPane(
                    category = expandedCategory,
                    uiState = uiState,
                    themePrefs = themePrefs,
                    bottomPadding = bottomPadding,
                    actions = actions,
                    showCompactBackBar = false,
                    onNavigateBack = {},
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                )
            }
        }
    } else {
        val activeCategory = compactCategory
        if (activeCategory == null) {
            SettingsCategoryList(
                selectedCategory = null,
                themePrefs = themePrefs,
                uiState = uiState,
                isExpandedLayout = false,
                bottomPadding = bottomPadding,
                onSelectCategory = { compactCategory = it },
                modifier = modifier.fillMaxSize(),
            )
        } else {
            PlatformBackHandler { compactCategory = null }
            SettingsCategoryDetailPane(
                category = activeCategory,
                uiState = uiState,
                themePrefs = themePrefs,
                bottomPadding = bottomPadding,
                actions = actions,
                showCompactBackBar = true,
                onNavigateBack = { compactCategory = null },
                modifier = modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SettingsCategoryDetailPane(
    category: SettingsCategory,
    uiState: VaultUiState,
    themePrefs: VaultThemePreferences,
    bottomPadding: Dp,
    actions: SettingsScreenActions,
    showCompactBackBar: Boolean,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val itemSpacing = if (chrome.compactDensity) 10.dp else 14.dp

    Column(modifier = modifier.fillMaxSize()) {
        if (showCompactBackBar) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable(onClick = onNavigateBack)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("settings_detail_back_bar"),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(VaultRadii.Small))
                            .padding(horizontal = 6.dp),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.BACK,
                        contentDescription = stringResource(Res.string.cd_navigate_back),
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 20.dp,
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.settings_back_to_categories),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(category.titleRes),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            HorizontalDivider(
                thickness = chrome.borderWidth,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }

        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 16.dp,
                    bottom = bottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(itemSpacing),
            modifier = Modifier.fillMaxSize(),
        ) {
            when (category) {
                SettingsCategory.APPEARANCE -> {
                    item(key = "detail_appearance") {
                        AppearanceSettingsCard(
                            preferences = themePrefs,
                            themeActions = actions.theme,
                            onOpenPaletteBrowser = actions.onOpenPaletteBrowser,
                        )
                    }
                }

                SettingsCategory.PLAYBACK -> {
                    item(key = "detail_playback") {
                        PlaybackSettingsCard(
                            preferences = uiState.userPreferences,
                            onSetAutoOpenPlayerOnPlay = actions.onSetAutoOpenPlayerOnPlay,
                            onSetShowLyricsByDefault = actions.onSetShowLyricsByDefault,
                            onSetConfirmLocalRemoval = actions.onSetConfirmLocalRemoval,
                            onSetShowUnavailableTracks = actions.onSetShowUnavailableTracks,
                            onResetDefaults = actions.onResetPlaybackDefaults,
                        )
                    }
                }

                SettingsCategory.AUTOMATION -> {
                    item(key = "detail_automation") {
                        AutomationSettingsCard(
                            rules = uiState.automationRules,
                            isRunningAutomation = uiState.isRunningAutomation,
                            automationStatusMessage = uiState.automationStatusMessage,
                            isGeneratingReport = uiState.isGeneratingReport,
                            periodicReports = uiState.periodicReports,
                            actions = actions,
                        )
                    }
                }

                SettingsCategory.ACCOUNTS -> {
                    item(key = "detail_account_youtube") {
                        YouTubeAccountSettingsCard(
                            isConnected = uiState.isYouTubeAuthenticated,
                            accountLabel = uiState.youTubeAuthUser,
                            onOpenLogin = actions.onOpenYouTubeLogin,
                            onSignOut = actions.onDisconnectYouTube,
                        )
                    }
                    item(key = "detail_account_lastfm") {
                        LastFmAccountSettingsCard(
                            isConnected = uiState.isLastFmConnected,
                            lastFmUsername = uiState.lastFmUsername,
                            isBusy = uiState.isLastFmBusy,
                            statusMessage = uiState.lastFmStatusMessage,
                            pendingToken = uiState.lastFmPendingToken,
                            approvalUrl = uiState.lastFmApprovalUrl,
                            importProgress = uiState.lastFmImportProgress,
                            onRequestToken = actions.onRequestLastFmToken,
                            onCompleteSession = actions.onCompleteLastFmSession,
                            onFlushScrobbles = actions.onFlushLastFmScrobbles,
                            onImportHistory = actions.onImportLastFmHistory,
                            onDisconnect = actions.onDisconnectLastFm,
                        )
                    }
                    item(key = "detail_account_listenbrainz") {
                        ListenBrainzAccountSettingsCard(
                            isConnected = uiState.isListenBrainzConnected,
                            isBusy = uiState.isListenBrainzBusy,
                            statusMessage = uiState.listenBrainzStatusMessage,
                            onSaveToken = actions.onSaveListenBrainzToken,
                            onDisconnect = actions.onDisconnectListenBrainz,
                        )
                    }
                }

                SettingsCategory.VAULT_ADVANCED -> {
                    item(key = "detail_vault_advanced_entry") {
                        VaultAdvancedEntryCard(
                            health = uiState.healthSummary,
                            onOpenVaultAdvancedHub = actions.onOpenVaultAdvancedHub,
                        )
                    }
                }
            }
        }
    }
}
