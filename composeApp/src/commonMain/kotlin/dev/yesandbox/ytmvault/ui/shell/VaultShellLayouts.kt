package dev.yesandbox.ytmvault.ui.shell
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultShellActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultAppIcon
import dev.yesandbox.ytmvault.ui.components.VaultFrostedChrome
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.activeJobCount
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import dev.yesandbox.ytmvault.ui.player.ExpandedPlayerBar
import dev.yesandbox.ytmvault.ui.player.MiniPlayerBar
import dev.yesandbox.ytmvault.ui.player.PlayerSidePanel
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.app_name
import ytm_vault.composeapp.generated.resources.cd_brand_mark
import ytm_vault.composeapp.generated.resources.cd_open_activity
import ytm_vault.composeapp.generated.resources.cd_open_settings
import ytm_vault.composeapp.generated.resources.library_syncing_downloads
import ytm_vault.composeapp.generated.resources.library_vault_ready
import ytm_vault.composeapp.generated.resources.nav_advanced_hub
import ytm_vault.composeapp.generated.resources.nav_explore
import ytm_vault.composeapp.generated.resources.nav_insights
import ytm_vault.composeapp.generated.resources.nav_library
import ytm_vault.composeapp.generated.resources.nav_pinned_playlists
import ytm_vault.composeapp.generated.resources.nav_settings

@Composable
fun CompactVaultShell(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
    content: @Composable (bottomPadding: Dp) -> Unit,
) {
    val hasMiniPlayer = playerState.currentItem != null
    val dynamicBottomPadding = if (hasMiniPlayer) 172.dp else 96.dp
    val hasActiveActivity = uiState.healthSummary.activeJobCount > 0 || uiState.isP2pHosting

    val subtitle =
        when {
            uiState.selectedDestination == VaultDestination.SETTINGS && uiState.isVaultAdvancedHubOpen ->
                stringResource(Res.string.nav_advanced_hub)
            uiState.selectedDestination == VaultDestination.LIBRARY -> stringResource(Res.string.nav_library)
            uiState.selectedDestination == VaultDestination.EXPLORE -> stringResource(Res.string.nav_explore)
            uiState.selectedDestination == VaultDestination.INSIGHTS -> stringResource(Res.string.nav_insights)
            else -> stringResource(Res.string.nav_settings)
        }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                VaultFrostedChrome(
                    bottomBorder = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        VaultAppIcon(
                            size = 28.dp,
                            contentDescription = stringResource(Res.string.cd_brand_mark),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box {
                            IconButton(
                                onClick = actions.onOpenQuickActivity,
                                modifier = Modifier.testTag("top_bar_activity_button"),
                            ) {
                                VaultIcon(
                                    glyph = VaultIconGlyph.ACTIVITY,
                                    contentDescription = stringResource(Res.string.cd_open_activity),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    size = 20.dp,
                                )
                            }
                            if (hasActiveActivity) {
                                Box(
                                    modifier =
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 10.dp, end = 10.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(LocalVaultSemanticColors.current.vaulted),
                                )
                            }
                        }
                        IconButton(
                            onClick = { actions.onSelectDestination(VaultDestination.SETTINGS) },
                            modifier = Modifier.testTag("top_bar_settings_button"),
                        ) {
                            VaultIcon(
                                glyph = VaultIconGlyph.SETTINGS,
                                contentDescription = stringResource(Res.string.cd_open_settings),
                                tint =
                                    if (uiState.selectedDestination == VaultDestination.SETTINGS) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                size = 20.dp,
                            )
                        }
                    }
                }

                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                ) {
                    content(dynamicBottomPadding)
                }
            }

            Column(
                modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
            ) {
                if (hasMiniPlayer) {
                    MiniPlayerBar(
                        playerState = playerState,
                        actions = actions.player,
                    )
                }
                VaultFrostedChrome(
                    topBorder = true,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0f),
                        tonalElevation = 0.dp,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        VaultDestination.primaryDestinations.forEach { dest ->
                            val selected = uiState.selectedDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { actions.onSelectDestination(dest) },
                                icon = {
                                    VaultIcon(
                                        glyph = destinationGlyph(dest),
                                        contentDescription = null,
                                        size = 20.dp,
                                    )
                                },
                                label = {
                                    Text(
                                        text = destinationLabel(dest),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.routeId}"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExpandedVaultShell(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    lyricsState: LyricsUiState,
    actions: VaultShellActions,
    modifier: Modifier = Modifier,
    content: @Composable (bottomPadding: Dp) -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val hasPlayer = playerState.currentItem != null
    val pinnedIds = uiState.userPreferences.pinnedPlaylistIds
    val pinnedPlaylists = uiState.playlists.filter { it.id in pinnedIds }.ifEmpty { uiState.playlists.take(3) }
    var sidePanelTab by remember(uiState.userPreferences.showLyricsByDefault) {
        mutableIntStateOf(if (uiState.userPreferences.showLyricsByDefault) 0 else 1)
    }

    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Column(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
                    .navigationBarsPadding(),
        ) {
            Row(
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxWidth(),
            ) {
                // Left Sidebar (240dp, surfaceContainerLow)
                Column(
                    modifier =
                        Modifier
                            .width(240.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(horizontal = 12.dp, vertical = 16.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        VaultAppIcon(
                            size = 28.dp,
                            contentDescription = stringResource(Res.string.cd_brand_mark),
                        )
                        Text(
                            text = stringResource(Res.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    VaultDestination.primaryDestinations.forEach { dest ->
                        SidebarNavItem(
                            label = destinationLabel(dest),
                            glyph = destinationGlyph(dest),
                            selected = uiState.selectedDestination == dest,
                            onClick = { actions.onSelectDestination(dest) },
                            testTag = "sidebar_${dest.routeId}",
                        )
                    }

                    Spacer(Modifier.height(16.dp))
                    HorizontalDivider(
                        thickness = chrome.borderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = stringResource(Res.string.nav_pinned_playlists),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    Spacer(Modifier.height(8.dp))

                    pinnedPlaylists.forEach { playlist ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(VaultRadii.Small))
                                    .clickable { actions.vault.onOpenPlaylist(playlist) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            TrackArtworkThumb(
                                coverResKey = playlist.coverResKey,
                                thumbnailUrl = null,
                                size = 28.dp,
                                contentDescription = null,
                                cornerRadius = VaultRadii.Hairline,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = playlist.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.weight(1f))

                    val pillLabel =
                        if (uiState.healthSummary.activeJobCount > 0) {
                            stringResource(Res.string.library_syncing_downloads, uiState.healthSummary.activeJobCount)
                        } else {
                            stringResource(Res.string.library_vault_ready)
                        }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        onClick = actions.onOpenQuickActivity,
                        shape = RoundedCornerShape(VaultRadii.Medium),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border =
                            BorderStroke(
                                chrome.borderWidth,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                            ),
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("sidebar_status_pill"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            VaultIcon(
                                glyph = VaultIconGlyph.ACTIVITY,
                                contentDescription = null,
                                tint = LocalVaultSemanticColors.current.vaulted,
                                size = 16.dp,
                            )
                            Text(
                                text = pillLabel,
                                style = vaultMetricNumberStyle(sizeSp = 11f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    SidebarNavItem(
                        label = stringResource(Res.string.nav_settings),
                        glyph = VaultIconGlyph.SETTINGS,
                        selected = uiState.selectedDestination == VaultDestination.SETTINGS,
                        onClick = { actions.onSelectDestination(VaultDestination.SETTINGS) },
                        testTag = "sidebar_settings",
                    )
                }

                VerticalDivider(
                    thickness = chrome.borderWidth,
                    color = MaterialTheme.colorScheme.outlineVariant,
                )

                // Center Content Pane
                Box(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                ) {
                    content(24.dp)
                }

                // Collapsible Docked Right Side Panel (336dp, surfaceContainer)
                if (hasPlayer && uiState.isDesktopSidePanelOpen) {
                    VerticalDivider(
                        thickness = chrome.borderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    Box(
                        modifier =
                            Modifier
                                .width(336.dp)
                                .fillMaxHeight(),
                    ) {
                        PlayerSidePanel(
                            playerState = playerState,
                            lyricsState = lyricsState,
                            selectedTab = sidePanelTab,
                            onSelectTab = { sidePanelTab = it },
                            actions = actions.player,
                        )
                    }
                }
            }

            if (hasPlayer) {
                ExpandedPlayerBar(
                    playerState = playerState,
                    isSidePanelOpen = uiState.isDesktopSidePanelOpen,
                    selectedSidePanelTab = sidePanelTab,
                    onSelectSidePanelTab = { requestedTab ->
                        if (uiState.isDesktopSidePanelOpen && sidePanelTab == requestedTab) {
                            actions.player.onToggleSidePanel()
                        } else {
                            sidePanelTab = requestedTab
                            if (!uiState.isDesktopSidePanelOpen) {
                                actions.player.onToggleSidePanel()
                            }
                        }
                    },
                    actions = actions.player,
                )
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    label: String,
    glyph: VaultIconGlyph,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(
                    if (selected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ).clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag(testTag),
    ) {
        VaultIcon(
            glyph = glyph,
            contentDescription = null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            size = 18.dp,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color =
                if (selected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun destinationGlyph(dest: VaultDestination): VaultIconGlyph =
    when (dest) {
        VaultDestination.LIBRARY -> VaultIconGlyph.LIBRARY
        VaultDestination.EXPLORE -> VaultIconGlyph.EXPLORE
        VaultDestination.INSIGHTS -> VaultIconGlyph.INSIGHTS
        VaultDestination.SETTINGS -> VaultIconGlyph.SETTINGS
    }

@Composable
private fun destinationLabel(dest: VaultDestination): String =
    when (dest) {
        VaultDestination.LIBRARY -> stringResource(Res.string.nav_library)
        VaultDestination.EXPLORE -> stringResource(Res.string.nav_explore)
        VaultDestination.INSIGHTS -> stringResource(Res.string.nav_insights)
        VaultDestination.SETTINGS -> stringResource(Res.string.nav_settings)
    }
