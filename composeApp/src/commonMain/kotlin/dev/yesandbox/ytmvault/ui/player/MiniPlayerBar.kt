package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlaybackStatus
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.VaultShapes
import dev.yesandbox.ytmvault.ui.FullPlayerActions
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import dev.yesandbox.ytmvault.ui.components.coverPath
import dev.yesandbox.ytmvault.ui.components.isPlaying
import dev.yesandbox.ytmvault.ui.components.isVaulted
import dev.yesandbox.ytmvault.ui.components.progress
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_action_buffering
import ytm_vault.composeapp.generated.resources.player_action_pause
import ytm_vault.composeapp.generated.resources.player_action_play
import ytm_vault.composeapp.generated.resources.player_action_skip_next
import ytm_vault.composeapp.generated.resources.player_backend_unavailable
import ytm_vault.composeapp.generated.resources.player_open_full
import ytm_vault.composeapp.generated.resources.player_provenance_stream
import ytm_vault.composeapp.generated.resources.player_provenance_vaulted

@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun MiniPlayerBar(
    playerState: PlayerUiState,
    actions: FullPlayerActions,
    onOpenFullPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = playerState.errorMessage,
    isBackendAvailable: Boolean = playerState.isBackendAvailable,
    reducedMotion: Boolean = false,
) {
    val item = playerState.currentItem ?: return
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val barInteraction = remember { MutableInteractionSource() }
    val resolvedError =
        errorMessage ?: if (!isBackendAvailable) stringResource(Res.string.player_backend_unavailable) else null
    val hasError = resolvedError != null
    val isBuffering = playerState.status == PlaybackStatus.BUFFERING
    val hasNext = playerState.hasNextTrack()

    val containerColor =
        if (chrome.useFrostedChrome) {
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = if (chrome.isDark) 0.84f else 0.88f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val borderColor =
        when {
            hasError -> MaterialTheme.colorScheme.error.copy(alpha = if (chrome.highContrast) 1f else 0.65f)
            chrome.highContrast -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant
        }
    val frostSheen =
        if (chrome.useFrostedChrome) {
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = if (chrome.isDark) 0.08f else 0.42f), Color.Transparent),
            )
        } else {
            null
        }

    val openDesc = stringResource(Res.string.player_open_full)
    val provenanceText =
        stringResource(
            if (item.isVaulted) Res.string.player_provenance_vaulted else Res.string.player_provenance_stream,
        )
    val provenanceColor = if (item.isVaulted) semantics.vaulted else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = VaultShapes.large,
        color = containerColor,
        border = BorderStroke(chrome.borderWidth, borderColor),
        tonalElevation = if (chrome.useFrostedChrome) 4.dp else 0.dp,
        shadowElevation = if (chrome.highContrast) 0.dp else 6.dp,
        modifier =
            modifier
                .fillMaxWidth()
                .playerTactileScale(barInteraction, pressedScale = 0.985f, reducedMotion = reducedMotion)
                .clip(VaultShapes.large)
                .clickable(
                    interactionSource = barInteraction,
                    indication = ripple(),
                    role = Role.Button,
                    onClickLabel = openDesc,
                    onClick = onOpenFullPlayer,
                ).testTag("mini_player_bar"),
    ) {
        val columnModifier =
            if (frostSheen != null) {
                Modifier.fillMaxWidth().background(frostSheen)
            } else {
                Modifier.fillMaxWidth()
            }
        Column(modifier = columnModifier) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TrackArtworkThumb(
                    coverPath = item.coverPath,
                    fallbackTitle = item.title,
                    size = 44.dp,
                    cornerRadius = VaultRadii.Small,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (resolvedError != null) {
                        Text(
                            text = resolvedError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("mini_player_error_text"),
                        )
                    } else {
                        val subtitle =
                            buildAnnotatedString {
                                append(item.artistsLabel)
                                append(" · ")
                                withStyle(SpanStyle(color = provenanceColor)) { append(provenanceText) }
                            }
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                MiniTransportButton(
                    onClick = actions.onTogglePlayPause,
                    contentDescription =
                        stringResource(
                            when {
                                isBuffering -> Res.string.player_action_buffering
                                playerState.isPlaying -> Res.string.player_action_pause
                                else -> Res.string.player_action_play
                            },
                        ),
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("mini_player_play_pause"),
                ) {
                    if (isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        )
                    } else {
                        VaultIcon(
                            glyph = if (playerState.isPlaying) VaultIconGlyph.PAUSE else VaultIconGlyph.PLAY,
                            size = 20.dp,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                MiniTransportButton(
                    onClick = actions.onSkipNext,
                    enabled = hasNext,
                    contentDescription = stringResource(Res.string.player_action_skip_next),
                    reducedMotion = reducedMotion,
                    modifier = Modifier.testTag("mini_player_next"),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.SKIP_NEXT,
                        size = 20.dp,
                        tint =
                            if (hasNext) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.42f)
                            },
                    )
                }
            }
            LinearProgressIndicator(
                progress = { playerState.progress },
                modifier = Modifier.fillMaxWidth().height(2.5.dp),
                color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                strokeCap = StrokeCap.Butt,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun MiniTransportButton(
    onClick: () -> Unit,
    contentDescription: String,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .playerTactileScale(
                    interactionSource = interactionSource,
                    pressedScale = 0.90f,
                    enabled = enabled,
                    reducedMotion = reducedMotion,
                ).clip(CircleShape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = ripple(bounded = false, radius = 22.dp),
                    role = Role.Button,
                    onClick = onClick,
                ).semantics { this.contentDescription = contentDescription },
    ) {
        content()
    }
}
