package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.components.VaultSectionChip
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_tab_lyrics
import ytm_vault.composeapp.generated.resources.player_up_next_count

@Composable
fun FullPlayerExpandedLayout(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: PlayerActions,
    defaultToLyrics: Boolean,
    availableWidth: Dp,
    availableHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val current = playerState.currentItem ?: return
    val chrome = LocalVaultThemeChromeConfig.current
    var selectedTab by remember(defaultToLyrics) {
        mutableIntStateOf(if (defaultToLyrics) 0 else 1)
    }

    val maxArtByHeight = (availableHeight * 0.42f).coerceIn(168.dp, 280.dp)
    val maxArtByWidth = (availableWidth * 0.30f).coerceIn(168.dp, 280.dp)
    val artworkSize = minOf(maxArtByHeight, maxArtByWidth)

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .testTag("full_player_expanded_layout"),
    ) {
        FullPlayerHeader(
            currentItem = current,
            onClose = actions.onCloseFullPlayer,
        )

        Spacer(Modifier.height(16.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(24.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier =
                    Modifier
                        .weight(0.55f)
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp),
            ) {
                PlayerStageContent(
                    item = current,
                    errorMessage = playerState.errorMessage,
                    isBackendAvailable = playerState.isBackendAvailable,
                    artworkSize = artworkSize,
                )
                Spacer(Modifier.height(24.dp))
                FullPlayerControls(
                    playerState = playerState,
                    actions = actions,
                )
            }

            Surface(
                shape = RoundedCornerShape(VaultRadii.Large),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                modifier =
                    Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
            ) {
                PlayerSidePanel(
                    playerState = playerState,
                    lyricsState = lyricsState,
                    selectedTab = selectedTab,
                    onSelectTab = { selectedTab = it },
                    actions = actions,
                )
            }
        }
    }
}

/**
 * Collapsible docked Right Side Panel (320dp-360dp, surfaceContainer) used in ExpandedVaultShell
 * and inside the right pane of FullPlayerExpandedLayout.
 */
@Composable
fun PlayerSidePanel(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .testTag("player_side_panel"),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            VaultSectionChip(
                label = stringResource(Res.string.player_tab_lyrics),
                selected = selectedTab == 0,
                onClick = { onSelectTab(0) },
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("panel_tab_lyrics"),
            )
            VaultSectionChip(
                label = stringResource(Res.string.player_up_next_count, playerState.queue.size),
                selected = selectedTab == 1,
                onClick = { onSelectTab(1) },
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("panel_tab_up_next"),
            )
        }
        HorizontalDivider(
            thickness = chrome.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        if (selectedTab == 0) {
            LyricsPanel(
                lyricsState = lyricsState,
                positionMs = playerState.positionMs,
                onSeekTo = actions.onSeekTo,
                onRetry = actions.onRetryLyrics,
                modifier = Modifier.weight(1f),
            )
        } else {
            UpNextQueuePanel(
                playerState = playerState,
                onJumpTo = actions.onJumpToQueueIndex,
                onRemoveAt = actions.onRemoveFromQueue,
                showHeader = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}
