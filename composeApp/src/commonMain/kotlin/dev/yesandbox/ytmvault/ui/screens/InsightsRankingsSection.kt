@file:Suppress("MatchingDeclarationName", "CyclomaticComplexMethod")

package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultCard
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_play_plural
import ytm_vault.composeapp.generated.resources.insights_play_singular
import ytm_vault.composeapp.generated.resources.insights_tab_albums
import ytm_vault.composeapp.generated.resources.insights_tab_artists
import ytm_vault.composeapp.generated.resources.insights_tab_tracks
import ytm_vault.composeapp.generated.resources.insights_top_albums
import ytm_vault.composeapp.generated.resources.insights_top_artists
import ytm_vault.composeapp.generated.resources.insights_top_tracks

enum class InsightsRankingTab { ARTISTS, TRACKS, ALBUMS }

private data class RankedEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val plays: Long,
)

@Suppress("LongMethod")
@Composable
fun InsightsCompactRankingsSection(
    topArtists: ImmutableList<ArtistPlayStat>,
    topTracks: ImmutableList<TrackPlayStat>,
    topAlbums: ImmutableList<AlbumPlayStat>,
    selectedTab: InsightsRankingTab,
    onSelectTab: (InsightsRankingTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val available =
        remember(topArtists, topTracks, topAlbums) {
            buildList {
                if (topArtists.isNotEmpty()) add(InsightsRankingTab.ARTISTS)
                if (topTracks.isNotEmpty()) add(InsightsRankingTab.TRACKS)
                if (topAlbums.isNotEmpty()) add(InsightsRankingTab.ALBUMS)
            }
        }
    if (available.isEmpty()) return
    val active = if (selectedTab in available) selectedTab else available.first()

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (available.size > 1) {
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("insights_ranking_tabs"),
                shape = RoundedCornerShape(VaultRadii.Medium),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    available.forEach { tab ->
                        val isSelected = tab == active
                        val label =
                            stringResource(
                                when (tab) {
                                    InsightsRankingTab.ARTISTS -> Res.string.insights_tab_artists
                                    InsightsRankingTab.TRACKS -> Res.string.insights_tab_tracks
                                    InsightsRankingTab.ALBUMS -> Res.string.insights_tab_albums
                                },
                            )
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(VaultRadii.Small),
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                            modifier =
                                Modifier
                                    .weight(1f)
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .testTag("insights_tab_${tab.name.lowercase()}"),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color =
                                        if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
        when (active) {
            InsightsRankingTab.ARTISTS ->
                RankedChartCard(
                    stringResource(Res.string.insights_top_artists),
                    topArtists.toArtistEntries(),
                    "insights_top_artists_card",
                )
            InsightsRankingTab.TRACKS ->
                RankedChartCard(
                    stringResource(Res.string.insights_top_tracks),
                    topTracks.toTrackEntries(),
                    "insights_top_tracks_card",
                )
            InsightsRankingTab.ALBUMS ->
                RankedChartCard(
                    stringResource(Res.string.insights_top_albums),
                    topAlbums.toAlbumEntries(),
                    "insights_top_albums_card",
                )
        }
    }
}

@Composable
fun InsightsExpandedRankingsGrid(
    topArtists: ImmutableList<ArtistPlayStat>,
    topTracks: ImmutableList<TrackPlayStat>,
    topAlbums: ImmutableList<AlbumPlayStat>,
    modifier: Modifier = Modifier,
) {
    val columns =
        buildList {
            val artists = topArtists.toArtistEntries()
            val tracks = topTracks.toTrackEntries()
            val albums = topAlbums.toAlbumEntries()
            if (artists.isNotEmpty()) {
                add(Triple(stringResource(Res.string.insights_top_artists), artists, "insights_top_artists_card"))
            }
            if (tracks.isNotEmpty()) {
                add(Triple(stringResource(Res.string.insights_top_tracks), tracks, "insights_top_tracks_card"))
            }
            if (albums.isNotEmpty()) {
                add(Triple(stringResource(Res.string.insights_top_albums), albums, "insights_top_albums_card"))
            }
        }
    if (columns.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth().testTag("insights_expanded_rankings_grid"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        columns.forEach { (title, entries, tag) ->
            RankedChartCard(title = title, entries = entries, cardTestTag = tag, modifier = Modifier.weight(1f))
        }
    }
}

private fun List<ArtistPlayStat>.toArtistEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry(
            id = "artist_${it.artistName}",
            title = it.artistName,
            subtitle = formatListeningTimeHoursMins(it.totalDurationSec),
            plays = it.playCount,
        )
    }

private fun List<TrackPlayStat>.toTrackEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry("track_${it.videoId}_${it.trackTitle}", it.trackTitle, it.artistName, it.playCount)
    }

private fun List<AlbumPlayStat>.toAlbumEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry("album_${it.albumTitle}_${it.artistName}", it.albumTitle, it.artistName, it.playCount)
    }

@Suppress("LongMethod")
@Composable
private fun RankedChartCard(
    title: String,
    entries: List<RankedEntry>,
    cardTestTag: String,
    modifier: Modifier = Modifier,
) {
    if (entries.isEmpty()) return
    val maxPlays = (entries.maxOfOrNull { it.plays } ?: 0L).coerceAtLeast(1L)

    VaultCard(modifier = modifier.fillMaxWidth().testTag(cardTestTag), contentPadding = 16.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = "#1–#${entries.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            entries.forEachIndexed { index, entry ->
                val ratio = (entry.plays.toFloat() / maxPlays.toFloat()).coerceIn(0.06f, 1f)
                val playLabel =
                    stringResource(
                        if (entry.plays == 1L) Res.string.insights_play_singular else Res.string.insights_play_plural,
                        entry.plays.toInt(),
                    )
                Column(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(VaultRadii.Small),
                            color =
                                if (index == 0) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                            modifier = Modifier.widthIn(min = 32.dp),
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color =
                                    if (index == 0) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                entry.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                entry.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            playLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(VaultRadii.Hairline))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth(ratio)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(VaultRadii.Hairline))
                                    .background(MaterialTheme.colorScheme.primary),
                        )
                    }
                }
            }
        }
    }
}
