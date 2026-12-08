package dev.yesandbox.ytmvault

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

/**
 * Desktop JVM entry point for Windows and Linux distributions.
 */
fun main() =
    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "ytm-vault",
            state = rememberWindowState(width = 1024.dp, height = 720.dp),
        ) {
            YtmVaultApp()
        }
    }
