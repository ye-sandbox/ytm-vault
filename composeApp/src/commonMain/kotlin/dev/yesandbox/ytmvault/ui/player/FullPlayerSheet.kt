package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.player.PlatformBackHandler

@Composable
fun FullPlayerSheet(
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    defaultToLyrics: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val baseBackground = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val currentItem = playerState.currentItem

    var compactPane by remember(defaultToLyrics, currentItem != null) {
        mutableStateOf(
            if (defaultToLyrics && currentItem != null) {
                CompactPlayerPane.LYRICS
            } else {
                CompactPlayerPane.STAGE
            },
        )
    }

    PlatformBackHandler { actions.onCloseFullPlayer() }

    val tintBrush =
        remember(chrome.useFrostedChrome, chrome.isDark, primaryColor) {
            if (chrome.useFrostedChrome) {
                val topAlpha = if (chrome.isDark) 0.13f else 0.08f
                Brush.verticalGradient(
                    0.0f to primaryColor.copy(alpha = topAlpha),
                    0.42f to Color.Transparent,
                )
            } else {
                null
            }
        }

    val baseModifier =
        if (tintBrush != null) {
            modifier.fillMaxSize().background(baseBackground).background(tintBrush)
        } else {
            modifier.fillMaxSize().background(baseBackground)
        }

    Box(
        modifier =
            baseModifier
                .safeDrawingPadding()
                .testTag("full_player_sheet"),
    ) {
        if (currentItem == null) {
            FullPlayerEmptyState(onClose = actions.onCloseFullPlayer)
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                if (maxWidth >= 720.dp) {
                    FullPlayerExpandedLayout(
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions,
                        defaultToLyrics = defaultToLyrics,
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                    )
                } else {
                    FullPlayerCompactLayout(
                        playerState = playerState,
                        lyricsState = lyricsState,
                        actions = actions,
                        activePane = compactPane,
                        onSelectPane = { compactPane = it },
                        availableWidth = maxWidth,
                        availableHeight = maxHeight,
                    )
                }
            }
        }
    }
}
