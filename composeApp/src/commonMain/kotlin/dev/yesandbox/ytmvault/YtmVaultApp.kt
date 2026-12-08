package dev.yesandbox.ytmvault

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.VaultTheme
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf

private enum class VaultTab(
    val label: String,
    val badge: String,
) {
    VAULT(label = "Vault", badge = "V"),
    EXPLORE(label = "Explore", badge = "E"),
    QUEUE(label = "Queue", badge = "Q"),
}

@Immutable
internal data class VaultModuleSummary(
    val id: String,
    val title: String,
    val subtitle: String,
    val statusCount: String,
)

private val bootstrapModules: ImmutableList<VaultModuleSummary> =
    persistentListOf(
        VaultModuleSummary(
            id = "immutable-sync",
            title = "Immutable Offline Vault",
            subtitle = "Tombstone-first playlist snapshots stored in SQLite WAL",
            statusCount = "0/0",
        ),
        VaultModuleSummary(
            id = "lazy-queue",
            title = "Lazy Download Queue",
            subtitle = "Single-concurrency jittered downloader with Auto-Heal",
            statusCount = "0 queued",
        ),
        VaultModuleSummary(
            id = "portability",
            title = "Playlist Export & Import",
            subtitle = "Portable .ytvault.json, .m3u8, and .ytvault.zip archives",
            statusCount = "v1 ready",
        ),
    )

/**
 * Root Compose Multiplatform application entry point.
 */
@Composable
fun YtmVaultApp(modifier: Modifier = Modifier) {
    VaultTheme {
        VaultShellScreen(modifier = modifier)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun VaultShellScreen(
    modifier: Modifier = Modifier,
    modules: ImmutableList<VaultModuleSummary> = bootstrapModules,
) {
    var selectedTab by rememberSaveable { mutableStateOf(VaultTab.VAULT) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ytm-vault · ${selectedTab.label}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
            )
        },
        bottomBar = {
            VaultBottomBar(
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Pre-MVP bootstrap shell for Android, Windows, and Linux.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(
                items = modules,
                key = { it.id },
                contentType = { "module_card" },
            ) { module ->
                VaultModuleCard(module = module)
            }
        }
    }
}

@Composable
private fun VaultBottomBar(
    selectedTab: VaultTab,
    onSelectTab: (VaultTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    NavigationBar(modifier = modifier) {
        VaultTab.entries.forEach { tab ->
            NavigationBarItem(
                selected = selectedTab == tab,
                onClick = { onSelectTab(tab) },
                icon = {
                    Text(
                        text = tab.badge,
                        style = MaterialTheme.typography.labelLarge,
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
            )
        }
    }
}

@Composable
private fun VaultModuleCard(
    module: VaultModuleSummary,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = module.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = module.statusCount,
                    style =
                        MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum",
                        ),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = module.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview
@Composable
private fun VaultShellScreenPreview() {
    VaultTheme(darkTheme = true) {
        VaultShellScreen()
    }
}
