package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_recent_ledger
import ytm_vault.composeapp.generated.resources.insights_source_badge_lastfm
import ytm_vault.composeapp.generated.resources.insights_source_badge_listenbrainz
import ytm_vault.composeapp.generated.resources.insights_source_badge_stream
import ytm_vault.composeapp.generated.resources.insights_source_badge_vault

@Composable
fun RecentPlaysLedgerCard(
    recentPlays: List<ListeningEvent>,
    modifier: Modifier = Modifier,
) {
    if (recentPlays.isEmpty()) return

    VaultCard(
        modifier =
            modifier
                .fillMaxWidth()
                .testTag("insights_recent_plays_ledger"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(Res.string.insights_recent_ledger),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${recentPlays.size}",
                style = vaultMetricNumberStyle(sizeSp = 12f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Column {
            recentPlays.forEachIndexed { idx, event ->
                if (idx > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                RecentPlayLedgerRow(
                    event = event,
                    formattedTimestamp =
                        remember(event.playedAt) {
                            event.playedAt.take(16).replace('T', ' ')
                        },
                )
            }
        }
    }
}

@Composable
private fun RecentPlayLedgerRow(
    event: ListeningEvent,
    formattedTimestamp: String,
) {
    val (sourceLabel, sourceTone) =
        when (event.source.name) {
            "LOCAL_VAULT" -> stringResource(Res.string.insights_source_badge_vault) to VaultBadgeTone.VAULTED
            "LASTFM_IMPORT" -> stringResource(Res.string.insights_source_badge_lastfm) to VaultBadgeTone.INFO
            "LISTENBRAINZ_IMPORT" ->
                stringResource(Res.string.insights_source_badge_listenbrainz) to VaultBadgeTone.QUEUED
            else -> stringResource(Res.string.insights_source_badge_stream) to VaultBadgeTone.NEUTRAL
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp)
                .testTag("recent_play_row_${event.id}"),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = event.trackTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text =
                    listOfNotNull(event.artistName, event.albumTitle?.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VaultStatusBadge(
                label = sourceLabel,
                tone = sourceTone,
            )
            Text(
                text = formattedTimestamp,
                style = vaultMetricNumberStyle(sizeSp = 10f),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
