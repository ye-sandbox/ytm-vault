package dev.yesandbox.ytmvault.ui.player
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.RepeatMode
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultFrostedChrome
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_buffering
import ytm_vault.composeapp.generated.resources.cd_expand_player
import ytm_vault.composeapp.generated.resources.cd_next_track
import ytm_vault.composeapp.generated.resources.cd_pause
import ytm_vault.composeapp.generated.resources.cd_play
import ytm_vault.composeapp.generated.resources.cd_prev_track
import ytm_vault.composeapp.generated.resources.cd_repeat_all
import ytm_vault.composeapp.generated.resources.cd_repeat_off
import ytm_vault.composeapp.generated.resources.cd_repeat_one
import ytm_vault.composeapp.generated.resources.cd_shuffle_off
import ytm_vault.composeapp.generated.resources.cd_shuffle_on
import ytm_vault.composeapp.generated.resources.cd_toggle_lyrics
import ytm_vault.composeapp.generated.resources.cd_toggle_queue

@Composable
fun ExpandedPlayerBar(
    playerState: PlayerUiState,
    isSidePanelOpen: Boolean,
    selectedSidePanelTab: Int,
    onSelectSidePanelTab: (Int) -> Unit,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val current = playerState.currentItem ?: return
    val chrome = LocalVaultThemeChromeConfig.current
    val artworkInteraction = remember { MutableInteractionSource() }
    val artworkModel =
        remember(current.localCoverPath, current.thumbnailUrl) {
            current.localCoverPath?.takeIf { it.isNotBlank() } ?: current.thumbnailUrl
        }

    VaultFrostedChrome(
        topBorder = true,
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("expanded_player_bar"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 76.dp)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .weight(0.28f)
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(VaultRadii.Small))
                        .vaultTactilePress(artworkInteraction, reduceMotion = chrome.reduceMotion)
                        .clickable(
                            interactionSource = artworkInteraction,
                            indication = ripple(),
                            onClick = actions.onOpenFullPlayer,
                        ).padding(horizontal = 4.dp, vertical = 4.dp)
                        .testTag("expanded_player_track_info"),
            ) {
                TrackArtworkThumb(
                    coverResKey = current.coverResKey,
                    thumbnailUrl = artworkModel,
                    size = 48.dp,
                    contentDescription = null,
                    cornerRadius = chrome.artworkRadius,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = current.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        PlayerSourceBadge(item = current)
                    }
                    Text(
                        text = current.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(0.48f),
            ) {
                ExpandedTransportRow(
                    status = playerState.status,
                    shuffleEnabled = playerState.shuffleEnabled,
                    repeatMode = playerState.repeatMode,
                    actions = actions,
                )
                PlayerTimelineSlider(
                    positionMs = playerState.positionMs,
                    durationMs = playerState.durationMs,
                    onSeekTo = actions.onSeekTo,
                    inlineLabels = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                modifier = Modifier.weight(0.24f),
            ) {
                val lyricsActive = isSidePanelOpen && selectedSidePanelTab == 0
                val queueActive = isSidePanelOpen && selectedSidePanelTab == 1
                TactilePlayerIconButton(
                    glyph = VaultIconGlyph.LYRICS,
                    contentDescription = stringResource(Res.string.cd_toggle_lyrics),
                    tint =
                        if (lyricsActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    onClick = { onSelectSidePanelTab(0) },
                    testTag = "expanded_bar_lyrics_toggle",
                )
                TactilePlayerIconButton(
                    glyph = VaultIconGlyph.QUEUE,
                    contentDescription = stringResource(Res.string.cd_toggle_queue),
                    tint =
                        if (queueActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    onClick = { onSelectSidePanelTab(1) },
                    testTag = "expanded_bar_queue_toggle",
                )
                TactilePlayerIconButton(
                    glyph = VaultIconGlyph.VAULT,
                    contentDescription = stringResource(Res.string.cd_expand_player),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = actions.onOpenFullPlayer,
                    testTag = "expanded_bar_stage_toggle",
                )
            }
        }
    }
}

@Composable
private fun ExpandedTransportRow(
    status: PlaybackStatus,
    shuffleEnabled: Boolean,
    repeatMode: RepeatMode,
    actions: PlayerActions,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val playInteraction = remember { MutableInteractionSource() }
    val primaryCd =
        when (status) {
            PlaybackStatus.BUFFERING -> stringResource(Res.string.cd_buffering)
            PlaybackStatus.PLAYING -> stringResource(Res.string.cd_pause)
            else -> stringResource(Res.string.cd_play)
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.SHUFFLE,
            contentDescription =
                stringResource(if (shuffleEnabled) Res.string.cd_shuffle_on else Res.string.cd_shuffle_off),
            tint =
                if (shuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            iconSize = 18.dp,
            onClick = actions.onToggleShuffle,
            testTag = "expanded_bar_shuffle",
        )
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.PREVIOUS,
            contentDescription = stringResource(Res.string.cd_prev_track),
            tint = MaterialTheme.colorScheme.onSurface,
            iconSize = 20.dp,
            onClick = actions.onSkipPrevious,
            testTag = "expanded_bar_previous",
        )
        Surface(
            onClick = actions.onTogglePlayPause,
            interactionSource = playInteraction,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier =
                Modifier
                    .size(48.dp)
                    .vaultTactilePress(playInteraction, reduceMotion = chrome.reduceMotion)
                    .semantics { contentDescription = primaryCd }
                    .testTag("expanded_bar_play_pause"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (status == PlaybackStatus.BUFFERING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    VaultIcon(
                        glyph = if (status == PlaybackStatus.PLAYING) VaultIconGlyph.PAUSE else VaultIconGlyph.PLAY,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        size = 20.dp,
                    )
                }
            }
        }
        TactilePlayerIconButton(
            glyph = VaultIconGlyph.NEXT,
            contentDescription = stringResource(Res.string.cd_next_track),
            tint = MaterialTheme.colorScheme.onSurface,
            iconSize = 20.dp,
            onClick = actions.onSkipNext,
            testTag = "expanded_bar_next",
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
            iconSize = 18.dp,
            onClick = actions.onCycleRepeat,
            testTag = "expanded_bar_repeat",
        )
    }
}
