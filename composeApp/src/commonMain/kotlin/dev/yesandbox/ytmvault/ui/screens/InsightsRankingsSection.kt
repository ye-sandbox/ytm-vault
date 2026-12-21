@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.AlbumPlayStat
import dev.yesandbox.ytmvault.domain.ArtistPlayStat
import dev.yesandbox.ytmvault.domain.DiscoveryMetrics
import dev.yesandbox.ytmvault.domain.TrackPlayStat
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.durationSec
import dev.yesandbox.ytmvault.ui.components.isNewDiscovery
import dev.yesandbox.ytmvault.ui.components.plays
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.insights_discovery_albums
import ytm_vault.composeapp.generated.resources.insights_discovery_artists
import ytm_vault.composeapp.generated.resources.insights_discovery_new_badge
import ytm_vault.composeapp.generated.resources.insights_discovery_tracks
import ytm_vault.composeapp.generated.resources.insights_rankings_title
import ytm_vault.composeapp.generated.resources.insights_top_albums
import ytm_vault.composeapp.generated.resources.insights_top_artists
import ytm_vault.composeapp.generated.resources.insights_top_tracks

enum class RankingsTab { ARTISTS, TRACKS, ALBUMS }

@Composable
fun InsightsCompactRankingsSection(
    discovery: DiscoveryMetrics,
    topArtists: List<ArtistPlayStat>,
    topTracks: List<TrackPlayStat>,
    topAlbums: List<AlbumPlayStat>,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(RankingsTab.ARTISTS) }
    val chrome = LocalVaultThemeChromeConfig.current

    VaultCard(modifier = modifier.fillMaxWidth().testTag("insights_compact_rankings")) {
        Text(stringResource(Res.string.insights_rankings_title), style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(10.dp))
        DiscoverySummaryStrip(discovery = discovery)
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(VaultRadii.Medium),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border =
                if (chrome.highContrast) {
                    BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant)
                } else {
                    null
                },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth().padding(4.dp),
            ) {
                RankingsTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val interaction = remember { MutableInteractionSource() }
                    val label =
                        when (tab) {
                            RankingsTab.ARTISTS -> stringResource(Res.string.insights_top_artists)
                            RankingsTab.TRACKS -> stringResource(Res.string.insights_top_tracks)
                            RankingsTab.ALBUMS -> stringResource(Res.string.insights_top_albums)
                        }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(VaultRadii.Small))
                                .background(
                                    if (isSelected) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ).vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = ripple(),
                                    role = Role.Tab,
                                    onClick = { selectedTab = tab },
                                ).semantics { selected = isSelected }
                                .testTag("insights_ranking_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        when (selectedTab) {
            RankingsTab.ARTISTS -> ArtistsRankList(topArtists)
            RankingsTab.TRACKS -> TracksRankList(topTracks)
            RankingsTab.ALBUMS -> AlbumsRankList(topAlbums)
        }
    }
}

@Composable
fun InsightsExpandedRankingsGrid(
    discovery: DiscoveryMetrics,
    topArtists: List<ArtistPlayStat>,
    topTracks: List<TrackPlayStat>,
    topAlbums: List<AlbumPlayStat>,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().testTag("insights_expanded_rankings"),
    ) {
        VaultCard(modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.insights_rankings_title), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            DiscoverySummaryStrip(discovery = discovery)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            VaultCard(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.insights_top_artists), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                ArtistsRankList(topArtists.take(5))
            }
            VaultCard(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.insights_top_tracks), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                TracksRankList(topTracks.take(5))
            }
            VaultCard(modifier = Modifier.weight(1f)) {
                Text(stringResource(Res.string.insights_top_albums), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(10.dp))
                AlbumsRankList(topAlbums.take(5))
            }
        }
    }
}

@Composable
private fun DiscoverySummaryStrip(discovery: DiscoveryMetrics) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        DiscoveryPill(
            stringResource(Res.string.insights_discovery_artists),
            discovery.newArtistsPercent.toInt(),
            discovery.newArtistsCount.toInt(),
            Modifier.weight(1f),
        )
        DiscoveryPill(
            stringResource(Res.string.insights_discovery_albums),
            discovery.newAlbumsPercent.toInt(),
            discovery.newAlbumsCount.toInt(),
            Modifier.weight(1f),
        )
        DiscoveryPill(
            stringResource(Res.string.insights_discovery_tracks),
            discovery.newTracksPercent.toInt(),
            discovery.newTracksCount.toInt(),
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun DiscoveryPill(
    label: String,
    percent: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Small))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "$percent% ($count)",
            style = vaultMetricNumberStyle(sizeSp = 12f, weight = FontWeight.SemiBold),
            color = LocalVaultSemanticColors.current.info,
            maxLines = 1,
        )
    }
}

@Composable
private fun ArtistsRankList(items: List<ArtistPlayStat>) {
    Column {
        items.forEachIndexed { idx, stat ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RankingRowItem(
                rank = idx + 1,
                title = stat.artist,
                subtitle = formatListeningDuration(stat.durationSec),
                plays = stat.plays,
                isNewDiscovery = stat.isNewDiscovery,
                coverResKey = null,
                isMonoSubtitle = true,
            )
        }
    }
}

@Composable
private fun TracksRankList(items: List<TrackPlayStat>) {
    Column {
        items.forEachIndexed { idx, stat ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RankingRowItem(idx + 1, stat.title, stat.artist, stat.plays, stat.isNewDiscovery, stat.coverResKey, false)
        }
    }
}

@Composable
private fun AlbumsRankList(items: List<AlbumPlayStat>) {
    Column {
        items.forEachIndexed { idx, stat ->
            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            RankingRowItem(idx + 1, stat.album, stat.artist, stat.plays, stat.isNewDiscovery, stat.coverResKey, false)
        }
    }
}

@Composable
private fun RankingRowItem(
    rank: Int,
    title: String,
    subtitle: String,
    plays: Int,
    isNewDiscovery: Boolean,
    coverResKey: String?,
    isMonoSubtitle: Boolean,
) {
    val newLabel = stringResource(Res.string.insights_discovery_new_badge)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
    ) {
        Text(
            text = rank.toString().padStart(2, '0'),
            style = vaultMetricNumberStyle(sizeSp = 12f, weight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(22.dp),
        )
        if (coverResKey != null) {
            Spacer(Modifier.width(6.dp))
            TrackArtworkThumb(
                coverResKey = coverResKey,
                thumbnailUrl = null,
                size = 38.dp,
                contentDescription = null,
                cornerRadius = VaultRadii.Small,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isNewDiscovery) {
                    VaultStatusBadge(label = newLabel, tone = VaultBadgeTone.INFO)
                }
            }
            Text(
                text = subtitle,
                style =
                    if (isMonoSubtitle) vaultMetricNumberStyle(sizeSp = 11f) else MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = plays.toString(),
            style = vaultMetricNumberStyle(sizeSp = 13f, weight = FontWeight.SemiBold),
            color = LocalVaultSemanticColors.current.vaulted,
        )
    }
}
