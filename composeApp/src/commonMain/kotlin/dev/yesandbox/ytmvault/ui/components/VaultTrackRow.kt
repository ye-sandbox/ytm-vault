package dev.yesandbox.ytmvault.ui.components
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.yesandbox.ytmvault.domain.RemoteStatus
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.formatDurationSec
import dev.yesandbox.ytmvault.ui.components.isTombstoned
import dev.yesandbox.ytmvault.ui.components.isVaulted
import dev.yesandbox.ytmvault.ui.components.primaryArtist
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_healing
import ytm_vault.composeapp.generated.resources.badge_replaced
import ytm_vault.composeapp.generated.resources.badge_stream
import ytm_vault.composeapp.generated.resources.badge_tombstoned
import ytm_vault.composeapp.generated.resources.badge_vaulted

@Composable
fun TrackArtworkThumb(
    @Suppress("UNUSED_PARAMETER") coverResKey: String,
    thumbnailUrl: String?,
    size: Dp,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp? = null,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val shape = RoundedCornerShape(cornerRadius ?: chrome.artworkRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(size)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        VaultIcon(
            glyph = VaultIconGlyph.VAULT,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            size = (size * 0.45f).coerceIn(14.dp, 40.dp),
        )
        if (!thumbnailUrl.isNullOrBlank()) {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/**
 * Dense archival track row for Library and Playlist Detail views.
 * Merges semantics on the primary clickable info region (title, artist/album, badges, duration)
 * while keeping trailing contextual and overflow buttons as separate >= 48.dp targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VaultTrackRow(
    track: Track,
    isActive: Boolean,
    onPlay: () -> Unit,
    onEnqueueDownload: () -> Unit,
    onAutoHeal: () -> Unit,
    onManualReplace: () -> Unit,
    onRemoveLocal: () -> Unit,
    modifier: Modifier = Modifier,
    isHealing: Boolean = false,
    isHealingAny: Boolean = false,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current
    val interaction = remember { MutableInteractionSource() }

    val isUnvaultedTombstone = track.isTombstoned && !track.isVaulted
    val rowBg =
        when {
            isActive -> semantics.selected.copy(alpha = 0.45f)
            isUnvaultedTombstone -> semantics.tombstonedContainer.copy(alpha = 0.24f)
            else -> Color.Transparent
        }
    val verticalPad = if (chrome.compactDensity) 6.dp else 8.dp
    val subtitle =
        remember(track.artists, track.album) {
            val albumLabel = track.album?.takeIf { it.isNotBlank() }
            if (albumLabel != null) "${track.primaryArtist} · $albumLabel" else track.primaryArtist
        }
    val artworkModel =
        remember(track.localCoverPath, track.thumbnailUrl) {
            track.localCoverPath?.takeIf { it.isNotBlank() } ?: track.thumbnailUrl
        }

    val rowModifier =
        if (track.isTombstoned) {
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(rowBg)
                .border(
                    width = chrome.borderWidth,
                    color = semantics.tombstoned.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(VaultRadii.Medium),
                )
        } else {
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(rowBg)
        }

    Column(
        modifier = rowModifier.testTag("track_row_${track.videoId}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 56.dp)
                        .clip(RoundedCornerShape(VaultRadii.Medium))
                        .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                        .clickable(
                            interactionSource = interaction,
                            indication = ripple(),
                            onClick = onPlay,
                        ).semantics(mergeDescendants = true) {}
                        .padding(start = 8.dp, top = verticalPad, bottom = verticalPad, end = 4.dp),
            ) {
                TrackArtworkThumb(
                    coverResKey = track.coverResKey,
                    thumbnailUrl = artworkModel,
                    size = 48.dp,
                    contentDescription = null,
                    cornerRadius = VaultRadii.Small,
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
                            if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        TrackStatusBadges(track = track, isHealing = isHealing)
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = formatDurationSec(track.durationSec),
                    style = vaultMetricNumberStyle(sizeSp = 12f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            VaultTrackRowActions(
                track = track,
                isHealing = isHealing,
                isHealingAny = isHealingAny,
                onEnqueueDownload = onEnqueueDownload,
                onAutoHeal = onAutoHeal,
                onManualReplace = onManualReplace,
                onRemoveLocal = onRemoveLocal,
            )
        }

        if (isUnvaultedTombstone) {
            VaultTombstoneRecoveryBar(
                videoId = track.videoId,
                isHealing = isHealing,
                isHealingAny = isHealingAny,
                onAutoHeal = onAutoHeal,
                onManualReplace = onManualReplace,
            )
        }
    }
}

@Composable
private fun TrackStatusBadges(
    track: Track,
    isHealing: Boolean,
) {
    val codecChip =
        remember(track.audioCodec, track.bitrateKbps) {
            val codec = track.audioCodec?.uppercase().orEmpty()
            val bitrate = track.bitrateKbps?.let { " ${it}k" }.orEmpty()
            "$codec$bitrate".trim().ifBlank { "AUDIO" }
        }

    when {
        track.isTombstoned && track.isVaulted -> {
            VaultStatusBadge(
                label = stringResource(Res.string.badge_vaulted),
                tone = VaultBadgeTone.VAULTED,
            )
            VaultStatusBadge(
                label = stringResource(Res.string.badge_tombstoned),
                tone = VaultBadgeTone.TOMBSTONED,
            )
        }
        track.isTombstoned -> {
            VaultStatusBadge(
                label =
                    if (isHealing) {
                        stringResource(Res.string.action_healing)
                    } else {
                        stringResource(Res.string.badge_tombstoned)
                    },
                tone = VaultBadgeTone.TOMBSTONED,
            )
        }
        track.remoteStatus == RemoteStatus.REPLACED -> {
            VaultStatusBadge(
                label = stringResource(Res.string.badge_replaced),
                tone = VaultBadgeTone.INFO,
            )
            if (track.isVaulted) {
                VaultStatusBadge(
                    label = codecChip,
                    tone = VaultBadgeTone.VAULTED,
                )
            }
        }
        track.isVaulted -> {
            VaultStatusBadge(
                label = stringResource(Res.string.badge_vaulted),
                tone = VaultBadgeTone.VAULTED,
            )
            VaultStatusBadge(
                label = codecChip,
                tone = VaultBadgeTone.NEUTRAL,
            )
        }
        else -> {
            VaultStatusBadge(
                label = stringResource(Res.string.badge_stream),
                tone = VaultBadgeTone.NEUTRAL,
            )
        }
    }
}
