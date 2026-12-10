package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.ListeningEvent
import dev.yesandbox.ytmvault.ui.InsightsPeriod
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard

/**
 * Last.fm-style Local Listening Insights & Charts computed 100% offline from SQLite `listening_events`.
 */
@Composable
fun InsightsScreen(
    uiState: VaultUiState,
    onSelectPeriod: (InsightsPeriod) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "period_chips") {
            PeriodChipRow(selectedPeriod = uiState.insightsPeriod, onSelectPeriod = onSelectPeriod)
        }
        item(key = "summary_card") {
            InsightsKpiCard(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                items =
                    listOf(
                        "Plays" to uiState.listeningSummary.totalPlays.toString(),
                        "Time" to formatMinutesLabel(uiState.listeningSummary.totalDurationSec),
                        "Artists" to uiState.listeningSummary.uniqueArtists.toString(),
                        "Tracks" to uiState.listeningSummary.uniqueTracks.toString(),
                    ),
            )
        }
        if (uiState.listeningSummary.totalPlays == 0L) {
            item(key = "insights_empty") {
                VaultEmptyStateCard(
                    title = "No listening history in this window",
                    subtitle =
                        "Play tracks from your Vault or Explore (past 50% or 4 minutes) to record " +
                            "offline listening events.",
                )
            }
        } else {
            item(key = "streaks_clock_card") {
                val peakHourText =
                    uiState.listeningClock.peakHour?.let { hour ->
                        "${hour.toString().padStart(2, '0')}:00"
                    } ?: "--"
                val peakDayText =
                    uiState.listeningClock.peakWeekday?.let { idx ->
                        WEEKDAY_SHORT_LABELS.getOrElse(idx) { "--" }
                    } ?: "--"
                InsightsKpiCard(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    items =
                        listOf(
                            "Streak" to "${uiState.listeningStreaks.currentStreakDays}d",
                            "Best" to "${uiState.listeningStreaks.longestStreakDays}d",
                            "Peak Hour" to peakHourText,
                            "Peak Day" to peakDayText,
                        ),
                )
            }
            insightsChartsItems(uiState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodChipRow(
    selectedPeriod: InsightsPeriod,
    onSelectPeriod: (InsightsPeriod) -> Unit,
) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        InsightsPeriod.entries.forEach { period ->
            FilterChip(
                selected = selectedPeriod == period,
                onClick = { onSelectPeriod(period) },
                label = { Text(period.label) },
            )
        }
    }
}

private fun LazyListScope.insightsChartsItems(uiState: VaultUiState) {
    val maxArtistPlays =
        uiState.topArtists
            .firstOrNull()
            ?.playCount
            ?.coerceAtLeast(1L) ?: 1L
    val maxTrackPlays =
        uiState.topTracks
            .firstOrNull()
            ?.playCount
            ?.coerceAtLeast(1L) ?: 1L

    item(key = "top_artists_header") {
        Text(text = "Top Artists", style = MaterialTheme.typography.titleLarge)
    }
    itemsIndexed(items = uiState.topArtists, key = { _, artist -> "artist_${artist.artistName}" }) { index, artist ->
        RankedChartRow(
            rank = index + 1,
            title = artist.artistName,
            subtitle = formatMinutesLabel(artist.totalDurationSec),
            playCount = artist.playCount,
            maxPlays = maxArtistPlays,
        )
    }

    item(key = "top_tracks_header") {
        Text(text = "Top Tracks", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp))
    }
    itemsIndexed(
        items = uiState.topTracks,
        key = { index, track -> "track_${index}_${track.trackTitle}_${track.artistName}" },
    ) { index, track ->
        RankedChartRow(
            rank = index + 1,
            title = track.trackTitle,
            subtitle = track.artistName,
            playCount = track.playCount,
            maxPlays = maxTrackPlays,
        )
    }

    insightsAlbumItems(uiState)
    insightsRecentPlayItems(uiState)
}

private fun LazyListScope.insightsAlbumItems(uiState: VaultUiState) {
    if (uiState.topAlbums.isNotEmpty()) {
        val maxAlbumPlays =
            uiState.topAlbums
                .first()
                .playCount
                .coerceAtLeast(1L)
        item(key = "top_albums_header") {
            Text(
                text = "Top Albums",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        itemsIndexed(
            items = uiState.topAlbums,
            key = { index, album -> "album_${index}_${album.albumTitle}_${album.artistName}" },
        ) { index, album ->
            RankedChartRow(
                rank = index + 1,
                title = album.albumTitle,
                subtitle = album.artistName,
                playCount = album.playCount,
                maxPlays = maxAlbumPlays,
            )
        }
    }
}

private fun LazyListScope.insightsRecentPlayItems(uiState: VaultUiState) {
    if (uiState.recentPlays.isNotEmpty()) {
        item(key = "recent_header") {
            Text(
                text = "Recent Plays",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        itemsIndexed(items = uiState.recentPlays, key = { _, event -> "recent_${event.id}" }) { _, event ->
            RecentPlayRow(event = event)
        }
    }
}

@Composable
private fun RecentPlayRow(event: ListeningEvent) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.trackTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${event.artistName} · ${event.source.name}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = event.playedAt.take(10),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InsightsKpiCard(
    containerColor: Color,
    items: List<Pair<String, String>>,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            items.forEach { (label, value) ->
                InsightsKpi(label = label, value = value)
            }
        }
    }
}

private val WEEKDAY_SHORT_LABELS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

@Composable
private fun InsightsKpi(
    label: String,
    value: String,
) {
    Column {
        Text(text = value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RankedChartRow(
    rank: Int,
    title: String,
    subtitle: String,
    playCount: Long,
    maxPlays: Long,
) {
    val fraction = (playCount.toFloat() / maxPlays.toFloat()).coerceIn(0f, 1f)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "#$rank",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Text(text = "$playCount plays", style = MaterialTheme.typography.labelLarge)
            }
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }
    }
}

private fun formatMinutesLabel(totalSeconds: Long): String {
    val minutes = totalSeconds / 60L
    return if (minutes >= 60L) {
        "${minutes / 60L}h ${minutes % 60L}m"
    } else {
        "${minutes}m"
    }
}
