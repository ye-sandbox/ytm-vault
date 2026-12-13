package dev.yesandbox.ytmvault.ui.screens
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.formatDurationSec
import dev.yesandbox.ytmvault.ui.components.primaryArtist
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.badge_playing
import ytm_vault.composeapp.generated.resources.badge_stream
import ytm_vault.composeapp.generated.resources.explore_track_row_cd
import ytm_vault.composeapp.generated.resources.explore_track_row_playing_cd

/**
 * Borderless dense list row for remote YouTube Music stream results.
 * Tap anywhere on the row to stream immediately without importing into local playlists.
 */
@Composable
fun RemoteTrackRow(
    track: RemoteTrack,
    isPlaying: Boolean,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semanticsColors = LocalVaultSemanticColors.current
    val interaction = remember { MutableInteractionSource() }
    val verticalPad = if (chrome.compactDensity) 6.dp else 8.dp
    val rowBg =
        if (isPlaying) {
            semanticsColors.selected.copy(alpha = 0.45f)
        } else {
            Color.Transparent
        }
    val subtitle =
        remember(track.artists, track.album) {
            val albumLabel = track.album?.takeIf { it.isNotBlank() }
            if (albumLabel != null) "${track.primaryArtist} · $albumLabel" else track.primaryArtist
        }
    val formattedDuration =
        remember(track.durationSec) {
            formatDurationSec(track.durationSec)
        }
    val rowContentDescription =
        if (isPlaying) {
            stringResource(
                Res.string.explore_track_row_playing_cd,
                track.title,
                track.primaryArtist,
                formattedDuration,
            )
        } else {
            stringResource(
                Res.string.explore_track_row_cd,
                track.title,
                track.primaryArtist,
                formattedDuration,
            )
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 56.dp)
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(rowBg)
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .clickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onPlay,
                ).semantics(mergeDescendants = true) {
                    contentDescription = rowContentDescription
                }.padding(start = 8.dp, top = verticalPad, bottom = verticalPad, end = 4.dp)
                .testTag("explore_row_${track.videoId}"),
    ) {
        TrackArtworkThumb(
            coverResKey = track.coverResKey,
            thumbnailUrl = track.thumbnailUrl,
            size = 48.dp,
            contentDescription = null,
            cornerRadius = VaultRadii.Small,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Spacer(Modifier.width(12.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                color =
                    if (isPlaying) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VaultStatusBadge(
                    label = stringResource(Res.string.badge_stream),
                    tone = VaultBadgeTone.NEUTRAL,
                )
                if (isPlaying) {
                    VaultStatusBadge(
                        label = stringResource(Res.string.badge_playing),
                        tone = VaultBadgeTone.INFO,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = formattedDuration,
            style = vaultMetricNumberStyle(sizeSp = 12f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.width(4.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(48.dp)
                    .clearAndSetSemantics {},
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isPlaying) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                        ),
            ) {
                VaultIcon(
                    glyph = VaultIconGlyph.PLAY,
                    contentDescription = null,
                    tint =
                        if (isPlaying) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    size = 16.dp,
                )
            }
        }
    }
}
