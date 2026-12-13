package dev.yesandbox.ytmvault.ui.player

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_backend_unavailable
import ytm_vault.composeapp.generated.resources.player_tab_lyrics
import ytm_vault.composeapp.generated.resources.player_tab_queue
import ytm_vault.composeapp.generated.resources.player_up_next_header

private enum class CompactPlayerPane {
    STAGE,
    QUEUE,
    LYRICS,
}

private enum class ExpandedRightPane {
    QUEUE,
    LYRICS,
}

private val CompactWidthThreshold = 720.dp

fun fullPlayerEnterTransition(reducedMotion: Boolean = false): EnterTransition =
    if (reducedMotion) {
        fadeIn(tween(VaultMotion.DURATION_FAST))
    } else {
        slideInVertically(
            initialOffsetY = { it / 5 },
            animationSpec = tween(VaultMotion.DURATION_SLOW, easing = VaultMotion.TablynEaseDrawer),
        ) + fadeIn(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseDrawer))
    }

fun fullPlayerExitTransition(reducedMotion: Boolean = false): ExitTransition =
    if (reducedMotion) {
        fadeOut(tween(VaultMotion.DURATION_QUICK))
    } else {
        slideOutVertically(
            targetOffsetY = { it / 5 },
            animationSpec = tween(VaultMotion.DURATION_SLOW, easing = VaultMotion.TablynEaseDrawer),
        ) + fadeOut(tween(VaultMotion.DURATION_BASE, easing = VaultMotion.TablynEaseDrawer))
    }

@Suppress("LongMethod")
@Composable
fun FullPlayerSheet(
    playerState: PlayerUiState,
    actions: FullPlayerActions,
    modifier: Modifier = Modifier,
    lyricsState: LyricsUiState = LyricsUiState(),
    onClose: () -> Unit = actions.onClose,
    errorMessage: String? = playerState.errorMessage,
    isBackendAvailable: Boolean = playerState.isBackendAvailable,
    reducedMotion: Boolean = false,
) {
    PlatformBackHandler(onBack = onClose)
    val chrome = LocalVaultThemeChromeConfig.current
    val resolvedError =
        errorMessage ?: if (!isBackendAvailable) {
            stringResource(Res.string.player_backend_unavailable)
        } else {
            null
        }
    val backdropBrush =
        if (chrome.useFrostedChrome) {
            Brush.verticalGradient(
                colorStops =
                    arrayOf(
                        0.0f to MaterialTheme.colorScheme.primary.copy(alpha = if (chrome.isDark) 0.13f else 0.08f),
                        0.42f to Color.Transparent,
                    ),
            )
        } else {
            null
        }

    Surface(
        modifier = modifier.fillMaxSize().testTag("full_player_sheet"),
        color = MaterialTheme.colorScheme.background,
    ) {
        val contentModifier =
            if (backdropBrush != null) {
                Modifier
                    .fillMaxSize()
                    .background(backdropBrush)
                    .safeDrawingPadding()
            } else {
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            }
        BoxWithConstraints(modifier = contentModifier) {
            val active = playerState.currentItem
            when {
                active == null -> FullPlayerEmptyState(onClose = onClose, reducedMotion = reducedMotion)
                maxWidth >= CompactWidthThreshold ->
                    ExpandedFullPlayerLayout(
                        active = active,
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions,
                        resolvedError = resolvedError,
                        artworkSize = (maxHeight * 0.40f).coerceIn(220.dp, 280.dp),
                        onClose = onClose,
                        reducedMotion = reducedMotion,
                    )
                else ->
                    CompactFullPlayerLayout(
                        active = active,
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions,
                        resolvedError = resolvedError,
                        viewportHeight = maxHeight,
                        onClose = onClose,
                        reducedMotion = reducedMotion,
                    )
            }
        }
    }
}

@Suppress("LongMethod")
@Composable
private fun CompactFullPlayerLayout(
    active: PlayerQueueItem,
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: FullPlayerActions,
    resolvedError: String?,
    viewportHeight: Dp,
    onClose: () -> Unit,
    reducedMotion: Boolean,
) {
    val isShortViewport = viewportHeight < 680.dp
    var activePane by rememberSaveable { mutableStateOf(CompactPlayerPane.STAGE) }
    val artworkSize =
        when {
            isShortViewport -> (viewportHeight * 0.26f).coerceIn(148.dp, 220.dp)
            playerState.queue.isEmpty() -> (viewportHeight * 0.34f).coerceIn(220.dp, 280.dp)
            else -> (viewportHeight * 0.27f).coerceIn(220.dp, 260.dp)
        }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FullPlayerHeader(
            active = active,
            onClose = onClose,
            reducedMotion = reducedMotion,
            trailingAction = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    LyricsToggleChip(
                        expanded = activePane == CompactPlayerPane.LYRICS,
                        onToggle = {
                            activePane =
                                if (activePane == CompactPlayerPane.LYRICS) {
                                    CompactPlayerPane.STAGE
                                } else {
                                    CompactPlayerPane.LYRICS
                                }
                        },
                    )
                    if (playerState.queue.isNotEmpty() && (isShortViewport || activePane == CompactPlayerPane.QUEUE)) {
                        QueueToggleChip(
                            queueSize = playerState.queue.size,
                            expanded = activePane == CompactPlayerPane.QUEUE,
                            onToggle = {
                                activePane =
                                    if (activePane == CompactPlayerPane.QUEUE) {
                                        CompactPlayerPane.STAGE
                                    } else {
                                        CompactPlayerPane.QUEUE
                                    }
                            },
                        )
                    }
                }
            },
        )
        when (activePane) {
            CompactPlayerPane.LYRICS -> {
                Spacer(modifier = Modifier.height(10.dp))
                LyricsPanel(
                    lyricsState = lyricsState,
                    positionMs = playerState.positionMs,
                    onSeekTo = actions.onSeekTo,
                    onRetry = actions.onRetryLyrics,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                PlayerTransportBar(playerState = playerState, actions = actions, reducedMotion = reducedMotion)
            }
            CompactPlayerPane.QUEUE -> {
                Spacer(modifier = Modifier.height(10.dp))
                UpNextQueuePanel(
                    playerState = playerState,
                    onSelectQueueIndex = { idx ->
                        actions.onSelectQueueIndex(idx)
                        activePane = CompactPlayerPane.STAGE
                    },
                    reducedMotion = reducedMotion,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.height(8.dp))
                PlayerTransportBar(playerState = playerState, actions = actions, reducedMotion = reducedMotion)
            }
            CompactPlayerPane.STAGE -> {
                Spacer(modifier = Modifier.height(8.dp))
                PlayerStageContent(
                    active = active,
                    playerState = playerState,
                    actions = actions,
                    resolvedError = resolvedError,
                    artworkSize = artworkSize,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.widthIn(max = 520.dp),
                )
                if (playerState.queue.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    if (isShortViewport) {
                        VaultSecondaryButton(
                            onClick = { activePane = CompactPlayerPane.QUEUE },
                            modifier = Modifier.fillMaxWidth().testTag("player_expand_queue_button"),
                        ) {
                            VaultIcon(glyph = VaultIconGlyph.QUEUE, size = 18.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.player_up_next_header, playerState.queue.size))
                        }
                    } else {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(10.dp))
                        UpNextQueuePanel(
                            playerState = playerState,
                            onSelectQueueIndex = actions.onSelectQueueIndex,
                            reducedMotion = reducedMotion,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedFullPlayerLayout(
    active: PlayerQueueItem,
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: FullPlayerActions,
    resolvedError: String?,
    artworkSize: Dp,
    onClose: () -> Unit,
    reducedMotion: Boolean,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val dividerColor =
        if (chrome.highContrast) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
    var rightPane by rememberSaveable { mutableStateOf(ExpandedRightPane.QUEUE) }
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.weight(0.55f).fillMaxHeight().padding(horizontal = 28.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            FullPlayerHeader(active = active, onClose = onClose, reducedMotion = reducedMotion)
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                PlayerStageContent(
                    active = active,
                    playerState = playerState,
                    actions = actions,
                    resolvedError = resolvedError,
                    artworkSize = artworkSize,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.widthIn(max = 460.dp),
                )
            }
        }
        Box(modifier = Modifier.fillMaxHeight().width(chrome.borderWidth).background(dividerColor))
        Column(
            modifier =
                Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(horizontal = 20.dp, vertical = 20.dp),
        ) {
            ExpandedRightPaneSwitcher(
                selectedPane = rightPane,
                onSelectPane = { rightPane = it },
            )
            Spacer(modifier = Modifier.height(12.dp))
            when (rightPane) {
                ExpandedRightPane.QUEUE ->
                    UpNextQueuePanel(
                        playerState = playerState,
                        onSelectQueueIndex = actions.onSelectQueueIndex,
                        reducedMotion = reducedMotion,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
                ExpandedRightPane.LYRICS ->
                    LyricsPanel(
                        lyricsState = lyricsState,
                        positionMs = playerState.positionMs,
                        onSeekTo = actions.onSeekTo,
                        onRetry = actions.onRetryLyrics,
                        reducedMotion = reducedMotion,
                        showHeader = false,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                    )
            }
        }
    }
}

@Composable
private fun ExpandedRightPaneSwitcher(
    selectedPane: ExpandedRightPane,
    onSelectPane: (ExpandedRightPane) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ExpandedPaneTabButton(
            label = stringResource(Res.string.player_tab_queue),
            selected = selectedPane == ExpandedRightPane.QUEUE,
            onClick = { onSelectPane(ExpandedRightPane.QUEUE) },
            modifier = Modifier.weight(1f).testTag("player_tab_queue"),
        )
        ExpandedPaneTabButton(
            label = stringResource(Res.string.player_tab_lyrics),
            selected = selectedPane == ExpandedRightPane.LYRICS,
            onClick = { onSelectPane(ExpandedRightPane.LYRICS) },
            modifier = Modifier.weight(1f).testTag("player_tab_lyrics"),
        )
    }
}

@Composable
private fun ExpandedPaneTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        modifier = modifier.defaultMinSize(minHeight = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
