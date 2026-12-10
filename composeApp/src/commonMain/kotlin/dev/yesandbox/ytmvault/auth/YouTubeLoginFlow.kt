package dev.yesandbox.ytmvault.auth

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform-specific interactive login dialog for `music.youtube.com`.
 */
@Composable
expect fun YouTubeLoginDialog(
    onResult: (YouTubeLoginResult) -> Unit,
    modifier: Modifier = Modifier,
)
