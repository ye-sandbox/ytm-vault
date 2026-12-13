@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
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
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_up_next_count

enum class CompactPlayerPane {
    STAGE,
    QUEUE,
    LYRICS,
}

@Composable
fun FullPlayerCompactLayout(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: PlayerActions,
    activePane: CompactPlayerPane,
    onSelectPane: (CompactPlayerPane) -> Unit,
    availableWidth: Dp,
    availableHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val current = playerState.currentItem ?: return
    val chrome = LocalVaultThemeChromeConfig.current
    val isShortViewport = availableHeight < 680.dp
    val showQueueChip = isShortViewport || activePane == CompactPlayerPane.QUEUE

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 10.dp)
                .testTag("full_player_compact_layout"),
    ) {
        FullPlayerHeader(
            currentItem = current,
            onClose = actions.onCloseFullPlayer,
            showLyricsChip = true,
            isLyricsSelected = activePane == CompactPlayerPane.LYRICS,
            onToggleLyrics = {
                onSelectPane(
                    if (activePane == CompactPlayerPane.LYRICS) {
                        CompactPlayerPane.STAGE
                    } else {
                        CompactPlayerPane.LYRICS
                    },
                )
            },
            showQueueChip = showQueueChip,
            queueCount = playerState.queue.size,
            isQueueSelected = activePane == CompactPlayerPane.QUEUE,
            onToggleQueue = {
                onSelectPane(
                    if (activePane == CompactPlayerPane.QUEUE) {
                        CompactPlayerPane.STAGE
                    } else {
                        CompactPlayerPane.QUEUE
                    },
                )
            },
        )

        Spacer(Modifier.height(10.dp))

        when (activePane) {
            CompactPlayerPane.STAGE -> {
                val maxByWidth = (availableWidth - 72.dp).coerceAtLeast(148.dp)
                val targetHeightRatio = if (isShortViewport) 0.30f else 0.25f
                val artworkSize =
                    minOf(maxByWidth, availableHeight * targetHeightRatio)
                        .coerceIn(148.dp, 264.dp)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    if (isShortViewport) {
                        Spacer(Modifier.weight(1f))
                    }

                    PlayerStageContent(
                        item = current,
                        errorMessage = playerState.errorMessage,
                        isBackendAvailable = playerState.isBackendAvailable,
                        artworkSize = artworkSize,
                    )

                    Spacer(Modifier.height(if (isShortViewport) 12.dp else 16.dp))

                    FullPlayerControls(
                        playerState = playerState,
                        actions = actions,
                        compact = isShortViewport,
                    )

                    if (isShortViewport) {
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.height(10.dp))
                        VaultSecondaryButton(
                            text = stringResource(Res.string.player_up_next_count, playerState.queue.size),
                            leadingGlyph = VaultIconGlyph.QUEUE,
                            onClick = { onSelectPane(CompactPlayerPane.QUEUE) },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .testTag("compact_stage_open_queue"),
                        )
                    } else {
                        Spacer(Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(VaultRadii.Large),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                        ) {
                            UpNextQueuePanel(
                                playerState = playerState,
                                onJumpTo = actions.onJumpToQueueIndex,
                                onRemoveAt = actions.onRemoveFromQueue,
                            )
                        }
                    }
                }
            }

            CompactPlayerPane.LYRICS -> {
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    LyricsPanel(
                        lyricsState = lyricsState,
                        positionMs = playerState.positionMs,
                        onSeekTo = actions.onSeekTo,
                        onRetry = actions.onRetryLyrics,
                    )
                }

                Spacer(Modifier.height(12.dp))
                DockedCompactTransport(playerState = playerState, actions = actions)
            }

            CompactPlayerPane.QUEUE -> {
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    UpNextQueuePanel(
                        playerState = playerState,
                        onJumpTo = actions.onJumpToQueueIndex,
                        onRemoveAt = actions.onRemoveFromQueue,
                    )
                }

                Spacer(Modifier.height(12.dp))
                DockedCompactTransport(playerState = playerState, actions = actions)
            }
        }
    }
}

@Composable
private fun DockedCompactTransport(
    playerState: PlayerUiState,
    actions: PlayerActions,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("compact_docked_transport"),
    ) {
        HorizontalDivider(
            thickness = chrome.borderWidth,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        Box(modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)) {
            PlayerTransportBar(
                status = playerState.status,
                shuffleEnabled = playerState.shuffleEnabled,
                repeatMode = playerState.repeatMode,
                actions = actions,
                compact = true,
            )
        }
    }
}
