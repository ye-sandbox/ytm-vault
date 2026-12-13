package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.domain.ListeningEventSource
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_recent_plays_count
import ytm_vault.composeapp.generated.resources.insights_recent_plays_title

internal fun formatListeningTimeHoursMins(totalDurationSec: Long): String {
    val safeMinutes = totalDurationSec.coerceAtLeast(0L) / 60L
    return "${safeMinutes / 60L}h ${safeMinutes % 60L}m"
}

internal fun formatPlayedAtLabel(isoTimestamp: String): String = isoTimestamp.take(16).replace("T", " · ")

@Composable
fun RecentPlaysLedgerCard(
    recentEvents: ImmutableList<ListeningEvent>,
    modifier: Modifier = Modifier,
) {
    if (recentEvents.isEmpty()) return

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_recent_plays_card"), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.insights_recent_plays_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                stringResource(Res.string.insights_recent_plays_count, recentEvents.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        recentEvents.forEachIndexed { idx, event ->
            if (idx > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
            RecentPlayLedgerRow(event = event)
        }
    }
}

@Composable
private fun RecentPlayLedgerRow(event: ListeningEvent) {
    val (badgeLabel, tone) =
        when (event.source) {
            ListeningEventSource.LOCAL_VAULT -> "VAULTED" to VaultBadgeTone.VAULTED
            ListeningEventSource.STREAM -> "STREAM" to VaultBadgeTone.NEUTRAL
            ListeningEventSource.LASTFM_IMPORT -> "LAST.FM" to VaultBadgeTone.INFO
            ListeningEventSource.LISTENBRAINZ_IMPORT -> "LISTENBRAINZ" to VaultBadgeTone.INFO
        }
    val subtitle =
        if (!event.albumTitle.isNullOrBlank()) {
            "${event.artistName} · ${event.albumTitle}"
        } else {
            event.artistName
        }

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .semantics(mergeDescendants = true) {}
                .testTag("recent_play_${event.id}"),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = event.trackTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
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
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            VaultStatusBadge(
                label = badgeLabel,
                tone = tone,
                modifier = Modifier.testTag("recent_play_source_${event.source.name.lowercase()}"),
            )
            Text(
                text = formatPlayedAtLabel(event.playedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun InsightMetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
) {
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = RoundedCornerShape(VaultRadii.Small),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = value,
                style = vaultMetricNumberStyle(),
                color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
