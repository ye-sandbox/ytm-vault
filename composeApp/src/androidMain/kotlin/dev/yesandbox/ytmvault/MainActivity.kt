package dev.yesandbox.ytmvault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.yesandbox.ytmvault.di.androidPlatformModule
import dev.yesandbox.ytmvault.di.appModule
import dev.yesandbox.ytmvault.di.sharedModule
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Primary Android host activity configured with edge-to-edge system bars.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (GlobalContext.getOrNull() == null) {
            startKoin {
                modules(
                    androidPlatformModule(applicationContext),
                    sharedModule,
                    appModule,
                )
            }
        }
        setContent {
            YtmVaultApp()
        }
    }
}
