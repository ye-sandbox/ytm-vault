package dev.yesandbox.ytmvault.ui.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.RepeatMode
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.isPlaying
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_action_buffering
import ytm_vault.composeapp.generated.resources.player_action_pause
import ytm_vault.composeapp.generated.resources.player_action_play
import ytm_vault.composeapp.generated.resources.player_action_repeat_all
import ytm_vault.composeapp.generated.resources.player_action_repeat_off
import ytm_vault.composeapp.generated.resources.player_action_repeat_one
import ytm_vault.composeapp.generated.resources.player_action_shuffle_disable
import ytm_vault.composeapp.generated.resources.player_action_shuffle_enable
import ytm_vault.composeapp.generated.resources.player_action_skip_next
import ytm_vault.composeapp.generated.resources.player_action_skip_previous

internal fun PlayerUiState.hasPreviousTrack(): Boolean =
    queue.isNotEmpty() && (currentIndex > 0 || positionMs > 4_000L || repeatMode == RepeatMode.ALL)

internal fun PlayerUiState.hasNextTrack(): Boolean {
    val hasUpcoming = currentIndex + 1 < queue.size || repeatMode != RepeatMode.OFF
    return queue.isNotEmpty() && hasUpcoming
}

@Composable
internal fun Modifier.playerTactileScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.94f,
    enabled: Boolean = true,
    reducedMotion: Boolean = false,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = tween(VaultMotion.DURATION_QUICK, easing = VaultMotion.TablynEaseOut),
        label = "player_tactile_scale",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Suppress("LongMethod")
@Composable
internal fun PlayerTransportBar(
    playerState: PlayerUiState,
    actions: FullPlayerActions,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val isBuffering = playerState.status == PlaybackStatus.BUFFERING
    val hasPrevious = playerState.hasPreviousTrack()
    val hasNext = playerState.hasNextTrack()
    val repeatActive = playerState.repeatMode != RepeatMode.OFF

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportModeButton(
            active = playerState.shuffleEnabled,
            glyph = VaultIconGlyph.SHUFFLE,
            contentDescription =
                stringResource(
                    if (playerState.shuffleEnabled) {
                        Res.string.player_action_shuffle_disable
                    } else {
                        Res.string.player_action_shuffle_enable
                    },
                ),
            onClick = actions.onToggleShuffle,
            reducedMotion = reducedMotion,
            modifier = Modifier.testTag("player_shuffle"),
        )
        TransportStepButton(
            glyph = VaultIconGlyph.SKIP_PREVIOUS,
            enabled = hasPrevious,
            contentDescription = stringResource(Res.string.player_action_skip_previous),
            onClick = actions.onSkipPrevious,
            reducedMotion = reducedMotion,
            modifier = Modifier.testTag("player_prev"),
        )
        val playInteraction = remember { MutableInteractionSource() }
        val playDesc =
            stringResource(
                when {
                    isBuffering -> Res.string.player_action_buffering
                    playerState.isPlaying -> Res.string.player_action_pause
                    else -> Res.string.player_action_play
                },
            )
        Surface(
            onClick = actions.onTogglePlayPause,
            interactionSource = playInteraction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            border =
                if (chrome.highContrast) {
                    BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.onPrimary)
                } else {
                    null
                },
            shadowElevation = if (chrome.highContrast) 0.dp else 4.dp,
            modifier =
                Modifier
                    .size(64.dp)
                    .playerTactileScale(playInteraction, pressedScale = 0.92f, reducedMotion = reducedMotion)
                    .semantics { contentDescription = playDesc }
                    .testTag("player_play_pause"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isBuffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(44.dp).testTag("player_buffering_ring"),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f),
                    )
                }
                VaultIcon(
                    glyph = if (playerState.isPlaying) VaultIconGlyph.PAUSE else VaultIconGlyph.PLAY,
                    size = if (isBuffering) 20.dp else 26.dp,
                    tint = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        TransportStepButton(
            glyph = VaultIconGlyph.SKIP_NEXT,
            enabled = hasNext,
            contentDescription = stringResource(Res.string.player_action_skip_next),
            onClick = actions.onSkipNext,
            reducedMotion = reducedMotion,
            modifier = Modifier.testTag("player_next"),
        )
        TransportModeButton(
            active = repeatActive,
            glyph = if (playerState.repeatMode == RepeatMode.ONE) VaultIconGlyph.REPEAT_ONE else VaultIconGlyph.REPEAT,
            contentDescription =
                stringResource(
                    when (playerState.repeatMode) {
                        RepeatMode.OFF -> Res.string.player_action_repeat_off
                        RepeatMode.ALL -> Res.string.player_action_repeat_all
                        RepeatMode.ONE -> Res.string.player_action_repeat_one
                    },
                ),
            onClick = actions.onCycleRepeat,
            reducedMotion = reducedMotion,
            modifier = Modifier.testTag("player_repeat"),
        )
    }
}

@Composable
private fun TransportStepButton(
    glyph: VaultIconGlyph,
    enabled: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border =
            BorderStroke(
                chrome.borderWidth,
                if (chrome.highContrast) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        modifier =
            modifier
                .size(size)
                .playerTactileScale(
                    interactionSource = interactionSource,
                    pressedScale = 0.92f,
                    enabled = enabled,
                    reducedMotion = reducedMotion,
                ).semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center) {
            VaultIcon(
                glyph = glyph,
                size = 24.dp,
                tint =
                    if (enabled) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                    },
            )
        }
    }
}

@Composable
private fun TransportModeButton(
    active: Boolean,
    glyph: VaultIconGlyph,
    contentDescription: String,
    onClick: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(VaultRadii.Medium)
    val border =
        when {
            active ->
                BorderStroke(
                    chrome.borderWidth,
                    MaterialTheme.colorScheme.primary.copy(alpha = if (chrome.highContrast) 1f else 0.45f),
                )
            chrome.highContrast -> BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant)
            else -> null
        }
    Surface(
        shape = shape,
        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        border = border,
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .playerTactileScale(interactionSource, pressedScale = 0.92f, reducedMotion = reducedMotion)
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { this.contentDescription = contentDescription },
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
            VaultIcon(
                glyph = glyph,
                size = 20.dp,
                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
