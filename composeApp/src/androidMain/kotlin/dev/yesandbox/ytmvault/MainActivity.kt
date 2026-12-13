package dev.yesandbox.ytmvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.yesandbox.ytmvault.analytics.PeriodicReportWorker
import dev.yesandbox.ytmvault.domain.InsightsSourceFilter
import dev.yesandbox.ytmvault.ui.VaultDestination

/**
 * Primary Android host activity configured with edge-to-edge system bars.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val initialDestination =
            intent
                ?.getStringExtra(PeriodicReportWorker.EXTRA_DESTINATION)
                ?.let { name -> VaultDestination.entries.firstOrNull { it.name == name } }
        val initialSourceFilter =
            intent
                ?.getStringExtra(PeriodicReportWorker.EXTRA_SOURCE_FILTER)
                ?.let { name -> InsightsSourceFilter.entries.firstOrNull { it.name == name } }
        setContent {
            YtmVaultApp(
                initialDestination = initialDestination,
                initialSourceFilter = initialSourceFilter,
            )
        }
    }
}
