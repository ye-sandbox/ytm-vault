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
import dev.yesandbox.ytmvault.domain.DiscoveryMetrics
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultCard
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_discovery_percent
import ytm_vault.composeapp.generated.resources.insights_discovery_top_new
import ytm_vault.composeapp.generated.resources.insights_play_plural
import ytm_vault.composeapp.generated.resources.insights_play_singular
import ytm_vault.composeapp.generated.resources.insights_tab_albums
import ytm_vault.composeapp.generated.resources.insights_tab_artists
import ytm_vault.composeapp.generated.resources.insights_tab_tracks
import ytm_vault.composeapp.generated.resources.insights_top_albums
import ytm_vault.composeapp.generated.resources.insights_top_artists
import ytm_vault.composeapp.generated.resources.insights_top_tracks
import kotlin.math.roundToInt

enum class InsightsRankingTab { ARTISTS, TRACKS, ALBUMS }

private data class RankedEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val plays: Long,
    val coverUrl: String? = null,
)

private data class DiscoveryFooterInfo(
    val newPercent: Int,
    val topNewLabel: String?,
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
    discovery: DiscoveryMetrics? = null,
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
                    title = stringResource(Res.string.insights_top_artists),
                    entries = topArtists.toArtistEntries(),
                    cardTestTag = "insights_top_artists_card",
                    discoveryFooter =
                        discovery?.let {
                            DiscoveryFooterInfo(
                                newPercent = it.newArtistsPercent.roundToInt(),
                                topNewLabel = it.topNewArtist?.artistName,
                            )
                        },
                )
            InsightsRankingTab.TRACKS ->
                RankedChartCard(
                    title = stringResource(Res.string.insights_top_tracks),
                    entries = topTracks.toTrackEntries(),
                    cardTestTag = "insights_top_tracks_card",
                    discoveryFooter =
                        discovery?.let {
                            DiscoveryFooterInfo(
                                newPercent = it.newTracksPercent.roundToInt(),
                                topNewLabel = it.topNewTrack?.let { t -> "${t.trackTitle} · ${t.artistName}" },
                            )
                        },
                )
            InsightsRankingTab.ALBUMS ->
                RankedChartCard(
                    title = stringResource(Res.string.insights_top_albums),
                    entries = topAlbums.toAlbumEntries(),
                    cardTestTag = "insights_top_albums_card",
                    discoveryFooter =
                        discovery?.let {
                            DiscoveryFooterInfo(
                                newPercent = it.newAlbumsPercent.roundToInt(),
                                topNewLabel = it.topNewAlbum?.let { a -> "${a.albumTitle} · ${a.artistName}" },
                            )
                        },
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
    discovery: DiscoveryMetrics? = null,
) {
    val columns =
        buildList {
            val artists = topArtists.toArtistEntries()
            val tracks = topTracks.toTrackEntries()
            val albums = topAlbums.toAlbumEntries()
            if (artists.isNotEmpty()) {
                add(
                    RankingColumnSpec(
                        title = stringResource(Res.string.insights_top_artists),
                        entries = artists,
                        tag = "insights_top_artists_card",
                        footer =
                            discovery?.let {
                                DiscoveryFooterInfo(
                                    newPercent = it.newArtistsPercent.roundToInt(),
                                    topNewLabel = it.topNewArtist?.artistName,
                                )
                            },
                    ),
                )
            }
            if (tracks.isNotEmpty()) {
                add(
                    RankingColumnSpec(
                        title = stringResource(Res.string.insights_top_tracks),
                        entries = tracks,
                        tag = "insights_top_tracks_card",
                        footer =
                            discovery?.let {
                                DiscoveryFooterInfo(
                                    newPercent = it.newTracksPercent.roundToInt(),
                                    topNewLabel = it.topNewTrack?.let { t -> "${t.trackTitle} · ${t.artistName}" },
                                )
                            },
                    ),
                )
            }
            if (albums.isNotEmpty()) {
                add(
                    RankingColumnSpec(
                        title = stringResource(Res.string.insights_top_albums),
                        entries = albums,
                        tag = "insights_top_albums_card",
                        footer =
                            discovery?.let {
                                DiscoveryFooterInfo(
                                    newPercent = it.newAlbumsPercent.roundToInt(),
                                    topNewLabel = it.topNewAlbum?.let { a -> "${a.albumTitle} · ${a.artistName}" },
                                )
                            },
                    ),
                )
            }
        }
    if (columns.isEmpty()) return

    Row(
        modifier = modifier.fillMaxWidth().testTag("insights_expanded_rankings_grid"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        columns.forEach { col ->
            RankedChartCard(
                title = col.title,
                entries = col.entries,
                cardTestTag = col.tag,
                discoveryFooter = col.footer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private data class RankingColumnSpec(
    val title: String,
    val entries: List<RankedEntry>,
    val tag: String,
    val footer: DiscoveryFooterInfo?,
)

private fun List<ArtistPlayStat>.toArtistEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry(
            id = "artist_${it.artistName}",
            title = it.artistName,
            subtitle = formatListeningTimeHoursMins(it.totalDurationSec),
            plays = it.playCount,
            coverUrl = it.coverUrl,
        )
    }

private fun List<TrackPlayStat>.toTrackEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry(
            id = "track_${it.videoId}_${it.trackTitle}",
            title = it.trackTitle,
            subtitle = it.artistName,
            plays = it.playCount,
            coverUrl = it.coverUrl,
        )
    }

private fun List<AlbumPlayStat>.toAlbumEntries(): List<RankedEntry> =
    take(10).map {
        RankedEntry(
            id = "album_${it.albumTitle}_${it.artistName}",
            title = it.albumTitle,
            subtitle = it.artistName,
            plays = it.playCount,
            coverUrl = it.coverUrl,
        )
    }

@Suppress("LongMethod")
@Composable
private fun RankedChartCard(
    title: String,
    entries: List<RankedEntry>,
    cardTestTag: String,
    modifier: Modifier = Modifier,
    discoveryFooter: DiscoveryFooterInfo? = null,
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
                        if (index == 0 && !entry.coverUrl.isNullOrBlank()) {
                            TrackArtworkThumb(
                                coverPath = entry.coverUrl,
                                fallbackTitle = entry.title,
                                size = 38.dp,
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
        if (discoveryFooter != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Small),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(Res.string.insights_discovery_percent, discoveryFooter.newPercent),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                if (!discoveryFooter.topNewLabel.isNullOrBlank()) {
                    Text(
                        text = stringResource(Res.string.insights_discovery_top_new, discoveryFooter.topNewLabel),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp).weight(1f, fill = false),
                    )
                }
            }
        }
    }
}
