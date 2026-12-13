package dev.yesandbox.ytmvault.ui.player
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.PlayerActions
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_buffering
import ytm_vault.composeapp.generated.resources.cd_mini_player_expand
import ytm_vault.composeapp.generated.resources.cd_next_track
import ytm_vault.composeapp.generated.resources.cd_pause
import ytm_vault.composeapp.generated.resources.cd_play

@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    actions: PlayerActions,
    modifier: Modifier = Modifier,
) {
    val current = playerState.currentItem ?: return
    val chrome = LocalVaultThemeChromeConfig.current
    val bodyInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }
    val nextInteraction = remember { MutableInteractionSource() }

    val progress =
        if (playerState.durationMs > 0L) {
            (playerState.positionMs.toFloat() / playerState.durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }
    val containerColor =
        if (chrome.useFrostedChrome) {
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = if (chrome.isDark) 0.92f else 0.95f)
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    val artworkModel =
        remember(current.localCoverPath, current.thumbnailUrl) {
            current.localCoverPath?.takeIf { it.isNotBlank() } ?: current.thumbnailUrl
        }
    val expandCd = stringResource(Res.string.cd_mini_player_expand, current.title, current.artist)

    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = containerColor,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("mini_player_bar"),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier =
                        Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(VaultRadii.Small))
                            .vaultTactilePress(bodyInteraction, reduceMotion = chrome.reduceMotion)
                            .clickable(
                                interactionSource = bodyInteraction,
                                indication = ripple(),
                                onClick = actions.onOpenFullPlayer,
                            ).semantics(mergeDescendants = true) { contentDescription = expandCd }
                            .padding(end = 6.dp),
                ) {
                    TrackArtworkThumb(
                        coverResKey = current.coverResKey,
                        thumbnailUrl = artworkModel,
                        size = 44.dp,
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

                IconButton(
                    onClick = actions.onTogglePlayPause,
                    interactionSource = playInteraction,
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .vaultTactilePress(playInteraction, reduceMotion = chrome.reduceMotion)
                            .testTag("mini_player_play_pause"),
                ) {
                    if (playerState.status == PlaybackStatus.BUFFERING) {
                        val bufferingCd = stringResource(Res.string.cd_buffering)
                        CircularProgressIndicator(
                            modifier =
                                Modifier
                                    .size(20.dp)
                                    .semantics { contentDescription = bufferingCd },
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        VaultIcon(
                            glyph =
                                if (playerState.status == PlaybackStatus.PLAYING) {
                                    VaultIconGlyph.PAUSE
                                } else {
                                    VaultIconGlyph.PLAY
                                },
                            contentDescription =
                                stringResource(
                                    if (playerState.status
                                        == PlaybackStatus.PLAYING
                                    ) {
                                        Res.string.cd_pause
                                    } else {
                                        Res.string.cd_play
                                    },
                                ),
                            tint = MaterialTheme.colorScheme.primary,
                            size = 20.dp,
                        )
                    }
                }

                IconButton(
                    onClick = actions.onSkipNext,
                    interactionSource = nextInteraction,
                    modifier =
                        Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .vaultTactilePress(nextInteraction, reduceMotion = chrome.reduceMotion)
                            .testTag("mini_player_next"),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.NEXT,
                        contentDescription = stringResource(Res.string.cd_next_track),
                        tint = MaterialTheme.colorScheme.onSurface,
                        size = 20.dp,
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(2.dp),
            )
        }
    }
}
