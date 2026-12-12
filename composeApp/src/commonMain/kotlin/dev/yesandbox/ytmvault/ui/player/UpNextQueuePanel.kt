package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.player.RepeatMode
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import dev.yesandbox.ytmvault.ui.components.coverPath
import dev.yesandbox.ytmvault.ui.components.formatDuration
import dev.yesandbox.ytmvault.ui.components.isVaulted
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_badge_playing
import ytm_vault.composeapp.generated.resources.player_provenance_stream
import ytm_vault.composeapp.generated.resources.player_provenance_vaulted
import ytm_vault.composeapp.generated.resources.player_up_next_empty
import ytm_vault.composeapp.generated.resources.player_up_next_header

@Composable
fun UpNextQueuePanel(
    playerState: PlayerUiState,
    onSelectQueueIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    reducedMotion: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeader) {
            UpNextQueueHeader(playerState = playerState)
        }
        if (playerState.queue.isEmpty()) {
            Box(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(Res.string.player_up_next_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            LazyColumn(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .testTag("up_next_queue_list"),
                contentPadding = PaddingValues(vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = playerState.queue,
                    key = { index, item -> "${index}_${item.videoId}" },
                    contentType = { _, _ -> "queue_item" },
                ) { index, queueItem ->
                    UpNextQueueRow(
                        item = queueItem,
                        isActive = index == playerState.currentIndex,
                        reducedMotion = reducedMotion,
                        onClick = { onSelectQueueIndex(index) },
                        modifier = Modifier.testTag("queue_item_${index}_${queueItem.videoId}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpNextQueueHeader(
    playerState: PlayerUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.player_up_next_header, playerState.queue.size),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("up_next_header"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (playerState.shuffleEnabled) {
                VaultStatusBadge(label = "SHUFFLE", tone = VaultBadgeTone.INFO)
            }
            if (playerState.repeatMode != RepeatMode.OFF) {
                val repeatLabel = if (playerState.repeatMode == RepeatMode.ONE) "REPEAT 1" else "REPEAT ALL"
                VaultStatusBadge(label = repeatLabel, tone = VaultBadgeTone.NEUTRAL)
            }
        }
    }
}

@Composable
private fun UpNextQueueRow(
    item: PlayerQueueItem,
    isActive: Boolean,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val chrome = LocalVaultThemeChromeConfig.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(VaultRadii.Medium)

    val containerColor =
        when {
            isActive -> semantics.selected
            chrome.useFrostedChrome -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surfaceContainerHigh
        }
    val borderColor =
        when {
            isActive -> MaterialTheme.colorScheme.primary.copy(alpha = if (chrome.highContrast) 1f else 0.55f)
            chrome.highContrast -> MaterialTheme.colorScheme.outline
            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
        }
    val vaultedLabel = stringResource(Res.string.player_provenance_vaulted)
    val streamLabel = stringResource(Res.string.player_provenance_stream)

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(chrome.borderWidth, borderColor),
        modifier =
            modifier
                .fillMaxWidth()
                .playerTactileScale(
                    interactionSource = interactionSource,
                    pressedScale = 0.985f,
                    reducedMotion = reducedMotion,
                ).clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(),
                    role = Role.Button,
                    onClick = onClick,
                ).semantics(mergeDescendants = true) { selected = isActive },
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TrackArtworkThumb(
                coverPath = item.coverPath,
                fallbackTitle = item.title,
                size = 40.dp,
                cornerRadius = VaultRadii.Small,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle =
                    buildAnnotatedString {
                        append(item.artistsLabel)
                        append(" · ")
                        withStyle(
                            SpanStyle(
                                color =
                                    if (item.isVaulted) {
                                        semantics.vaulted
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                            ),
                        ) {
                            append(if (item.isVaulted) vaultedLabel else streamLabel)
                        }
                    }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            if (isActive) {
                VaultStatusBadge(
                    label = stringResource(Res.string.player_badge_playing),
                    tone = VaultBadgeTone.VAULTED,
                    modifier = Modifier.testTag("queue_item_playing_badge"),
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = formatDuration(item.durationSec),
                style = MaterialTheme.typography.labelMedium,
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
