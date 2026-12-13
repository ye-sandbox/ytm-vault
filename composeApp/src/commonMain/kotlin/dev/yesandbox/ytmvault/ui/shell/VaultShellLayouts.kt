package dev.yesandbox.ytmvault.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerUiState
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.ui.VaultDestination
import dev.yesandbox.ytmvault.ui.VaultShellActions
import dev.yesandbox.ytmvault.ui.VaultUiState
import dev.yesandbox.ytmvault.ui.components.VaultFrostedChrome
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.player.MiniPlayerBar

@Suppress("LongMethod")
@Composable
internal fun CompactVaultLayout(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Dp) -> Unit,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            VaultFrostedChrome(bottomBorder = true) {
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.VAULT,
                            size = 22.dp,
                            tint = MaterialTheme.colorScheme.primary,
                            filled = true,
                        )
                        Column {
                            Text(
                                text = "ytm-vault",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            val subtitle =
                                if (uiState.selectedDestination == VaultDestination.SETTINGS &&
                                    uiState.isVaultAdvancedHubOpen
                                ) {
                                    "Vault & Advanced"
                                } else {
                                    uiState.selectedDestination.label
                                }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val isSettingsSelected = uiState.selectedDestination == VaultDestination.SETTINGS
                    IconButton(
                        onClick = { actions.onSelectDestination(VaultDestination.SETTINGS) },
                        modifier =
                            Modifier
                                .defaultMinSize(48.dp, 48.dp)
                                .testTag("nav_action_settings"),
                    ) {
                        VaultIcon(
                            glyph = VaultIconGlyph.SETTINGS,
                            size = 22.dp,
                            tint =
                                if (isSettingsSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            filled = isSettingsSelected,
                            contentDescription = "Settings",
                        )
                    }
                }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (playerState.currentItem != null) {
                    MiniPlayerBar(
                        playerState = playerState,
                        actions = actions.fullPlayer,
                        onOpenFullPlayer = onExpandPlayer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                VaultFrostedChrome(topBorder = true) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        modifier = Modifier.navigationBarsPadding(),
                    ) {
                        VaultDestination.primaryDestinations.forEach { dest ->
                            val selected = uiState.selectedDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { actions.onSelectDestination(dest) },
                                icon = { VaultIcon(glyph = dest.toIconGlyph(), size = 20.dp, filled = selected) },
                                label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                colors =
                                    NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                modifier = Modifier.testTag("nav_tab_${dest.name.lowercase()}"),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
        ) {
            content(if (playerState.currentItem != null) 172.dp else 96.dp)
        }
    }
}

@Suppress("LongMethod")
@Composable
internal fun ExpandedVaultLayout(
    uiState: VaultUiState,
    playerState: PlayerUiState,
    actions: VaultShellActions,
    onExpandPlayer: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Dp) -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Row(modifier = modifier.fillMaxSize().statusBarsPadding()) {
        NavigationRail(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxHeight().navigationBarsPadding(),
            header = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 12.dp),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.VAULT,
                        size = 24.dp,
                        tint = MaterialTheme.colorScheme.primary,
                        filled = true,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "vault",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        ) {
            VaultDestination.primaryDestinations.forEach { dest ->
                val selected = uiState.selectedDestination == dest
                NavigationRailItem(
                    selected = selected,
                    onClick = { actions.onSelectDestination(dest) },
                    icon = { VaultIcon(glyph = dest.toIconGlyph(), size = 20.dp, filled = selected) },
                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                    colors =
                        NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    modifier = Modifier.testTag("rail_tab_${dest.name.lowercase()}"),
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            val settingsSelected = uiState.selectedDestination == VaultDestination.SETTINGS
            NavigationRailItem(
                selected = settingsSelected,
                onClick = { actions.onSelectDestination(VaultDestination.SETTINGS) },
                icon = {
                    VaultIcon(
                        glyph = VaultIconGlyph.SETTINGS,
                        size = 20.dp,
                        filled = settingsSelected,
                    )
                },
                label = { Text(VaultDestination.SETTINGS.label, style = MaterialTheme.typography.labelSmall) },
                colors =
                    NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                modifier = Modifier.testTag("rail_tab_settings"),
            )
        }
        Box(
            modifier =
                Modifier
                    .fillMaxHeight()
                    .width(chrome.borderWidth)
                    .background(MaterialTheme.colorScheme.outlineVariant),
        )
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            content(if (playerState.currentItem != null) 104.dp else 24.dp)
            if (playerState.currentItem != null) {
                MiniPlayerBar(
                    playerState = playerState,
                    actions = actions.fullPlayer,
                    onOpenFullPlayer = onExpandPlayer,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = 680.dp)
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .navigationBarsPadding(),
                )
            }
        }
    }
}

internal fun VaultDestination.toIconGlyph(): VaultIconGlyph =
    when (this) {
        VaultDestination.LIBRARY -> VaultIconGlyph.VAULT
        VaultDestination.EXPLORE -> VaultIconGlyph.EXPLORE
        VaultDestination.INSIGHTS -> VaultIconGlyph.INSIGHTS
        VaultDestination.SETTINGS -> VaultIconGlyph.SETTINGS
    }
