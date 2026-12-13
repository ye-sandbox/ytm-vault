package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.RepeatMode
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.formatDurationMs
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_buffering
import ytm_vault.composeapp.generated.resources.cd_next_track
import ytm_vault.composeapp.generated.resources.cd_pause
import ytm_vault.composeapp.generated.resources.cd_play
import ytm_vault.composeapp.generated.resources.cd_prev_track
import ytm_vault.composeapp.generated.resources.cd_repeat_all
import ytm_vault.composeapp.generated.resources.cd_repeat_off
import ytm_vault.composeapp.generated.resources.cd_repeat_one
import ytm_vault.composeapp.generated.resources.cd_seek_bar
import ytm_vault.composeapp.generated.resources.cd_shuffle_off
import ytm_vault.composeapp.generated.resources.cd_shuffle_on

@Composable
fun FullPlayerControls(
    playerState: PlayerUiState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        PlayerTimelineSlider(
            positionMs = playerState.positionMs,
            durationMs = playerState.durationMs,
            onSeekTo = actions.onSeekTo,
            inlineLabels = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(if (compact) 4.dp else 12.dp))
        PlayerTransportBar(
            status = playerState.status,
            shuffleEnabled = playerState.shuffleEnabled,
            repeatMode = playerState.repeatMode,
            actions = actions,
            compact = compact,
        )
    }
}

/**
 * Isolated timeline scrubber + tabular timestamps so 250ms playback ticks
 * do not trigger recomposition of sibling artwork, lyrics, or queue panes.
 */
@Composable
fun PlayerTimelineSlider(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
    inlineLabels: Boolean = false,
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragPositionMs by remember { mutableLongStateOf(positionMs) }
    val displayedPosition = (if (isDragging) dragPositionMs else positionMs).coerceIn(0L, safeDuration)

    val seekCd = stringResource(Res.string.cd_seek_bar)
    val sliderColors =
        SliderDefaults.colors(
            thumbColor = MaterialTheme.colorScheme.primary,
            activeTrackColor = MaterialTheme.colorScheme.primary,
            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        )
    val slider: @Composable (Modifier) -> Unit = { sliderMod ->
        Slider(
            value = displayedPosition.toFloat(),
            onValueChange = { value ->
                isDragging = true
                dragPositionMs = value.toLong().coerceIn(0L, safeDuration)
            },
            onValueChangeFinished = {
                onSeekTo(dragPositionMs)
                isDragging = false
            },
            valueRange = 0f..safeDuration.toFloat(),
            colors = sliderColors,
            modifier = sliderMod.semantics { contentDescription = seekCd },
        )
    }

    if (inlineLabels) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = modifier.fillMaxWidth(),
        ) {
            Text(
                text = formatDurationMs(displayedPosition),
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("player_elapsed_time"),
            )
            slider(Modifier.weight(1f).height(22.dp).testTag("expanded_player_scrubber"))
            Text(
                text = formatDurationMs(durationMs),
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("player_total_time"),
            )
        }
    } else {
        Column(modifier = modifier.fillMaxWidth()) {
            slider(Modifier.fillMaxWidth().testTag("full_player_scrubber"))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = formatDurationMs(displayedPosition),
                    style = vaultMetricNumberStyle(sizeSp = 12f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("player_elapsed_time"),
                )
                Text(
                    text = formatDurationMs(durationMs),
                    style = vaultMetricNumberStyle(sizeSp = 12f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("player_total_time"),
                )
            }
        }
    }
}

@Composable
@Suppress("CyclomaticComplexMethod")
fun PlayerTransportBar(
    status: PlaybackStatus,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val playInteraction = remember { MutableInteractionSource() }
    val primarySize = if (compact) 56.dp else 64.dp
    val skipIconSize = if (compact) 22.dp else 26.dp
    val primaryCd =
        when (status) {
            PlaybackStatus.BUFFERING -> stringResource(Res.string.cd_buffering)
            PlaybackStatus.PLAYING -> stringResource(Res.string.cd_pause)
            else -> stringResource(Res.string.cd_play)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = modifier.fillMaxWidth(),
    ) {
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.SHUFFLE,
            contentDescription =
                stringResource(if (shuffleEnabled) Res.string.cd_shuffle_on else Res.string.cd_shuffle_off),
            tint =
                if (shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            iconSize = 20.dp,
            onClick = actions.onToggleShuffle,
            testTag = "full_player_shuffle",
        )
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.PREVIOUS,
            contentDescription = stringResource(Res.string.cd_prev_track),
            tint = MaterialTheme.colorScheme.onSurface,
            iconSize = skipIconSize,
            onClick = actions.onSkipPrevious,
            testTag = "full_player_previous",
        )
        Surface(
            onClick = actions.onTogglePlayPause,
            interactionSource = playInteraction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier =
                Modifier
                    .size(primarySize)
                    .vaultTactilePress(playInteraction, reduceMotion = chrome.reduceMotion)
                    .semantics { contentDescription = primaryCd }
                    .testTag("full_player_play_pause"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (status == PlaybackStatus.BUFFERING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    VaultIcon(
                        glyph = if (status == PlaybackStatus.PLAYING) VaultIconGlyph.PAUSE else VaultIconGlyph.PLAY,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        size = if (compact) 24.dp else 28.dp,
                    )
                }
            }
        }
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.NEXT,
            contentDescription = stringResource(Res.string.cd_next_track),
            tint = MaterialTheme.colorScheme.onSurface,
            iconSize = skipIconSize,
            onClick = actions.onSkipNext,
            testTag = "full_player_next",
        )
        TactilePlayerIconButton(
            glyph = if (repeatMode == RepeatMode.ONE) VaultIconGlyph.REPEAT_ONE else VaultIconGlyph.REPEAT,
            contentDescription =
                stringResource(
                    when (repeatMode) {
                        RepeatMode.OFF -> Res.string.cd_repeat_off
                        RepeatMode.ALL -> Res.string.cd_repeat_all
                        RepeatMode.ONE -> Res.string.cd_repeat_one
                    },
                ),
            tint =
                if (repeatMode != RepeatMode.OFF) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            iconSize = 20.dp,
            onClick = actions.onCycleRepeat,
            testTag = "full_player_repeat",
        )
    }
}

@Composable
internal fun TactilePlayerIconButton(
    glyph: VaultIconGlyph,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 20.dp,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .testTag(testTag),
    ) {
        VaultIcon(
            glyph = glyph,
            contentDescription = contentDescription,
            tint = tint,
            size = iconSize,
        )
    }
}
