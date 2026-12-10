package dev.yesandbox.ytmvault

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import dev.yesandbox.ytmvault.di.appModule
import dev.yesandbox.ytmvault.di.desktopPlatformModule
import dev.yesandbox.ytmvault.di.sharedModule
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin

/**
 * Desktop JVM entry point for Windows and Linux distributions.
 */
fun main() {
    if (GlobalContext.getOrNull() == null) {
        startKoin {
            modules(
                desktopPlatformModule(),
                sharedModule,
                appModule,
            )
        }
    }
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "ytm-vault",
            state = rememberWindowState(width = 1080.dp, height = 740.dp),
        ) {
            YtmVaultApp()
        }
    }
}
