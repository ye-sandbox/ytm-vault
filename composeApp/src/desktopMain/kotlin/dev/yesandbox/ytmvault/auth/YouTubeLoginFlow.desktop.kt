package dev.yesandbox.ytmvault.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.awt.Desktop
import java.net.URI

private const val YTM_ORIGIN_URL = "https://music.youtube.com"

private data class DesktopLoginFormState(
    val cookieHeader: String = "",
    val authUser: String = "0",
    val pageId: String = "",
    val validationError: String? = null,
)

/**
 * Desktop JVM session import dialog that opens `music.youtube.com` in the system browser
 * and validates pasted `Cookie`, `X-Goog-AuthUser`, and optional Brand Account `pageId`.
 */
@Composable
actual fun YouTubeLoginDialog(
    onResult: (YouTubeLoginResult) -> Unit,
    modifier: Modifier,
) {
    var formState by remember { mutableStateOf(DesktopLoginFormState()) }

    AlertDialog(
        modifier = modifier,
        onDismissRequest = { onResult(YouTubeLoginResult.Cancelled) },
        title = { Text(text = "Connect YouTube Music Session") },
        text = {
            YouTubeLoginDialogContent(
                state = formState,
                onStateChange = { formState = it },
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsed =
                        YouTubeAuthSession.parseFromCookieHeader(
                            cookieHeader = formState.cookieHeader,
                            authUser = formState.authUser,
                            pageId = formState.pageId.takeIf { it.isNotBlank() },
                        )
                    if (parsed == null) {
                        formState = formState.copy(validationError = "Missing SAPISID or __Secure-3PAPISID cookie.")
                    } else {
                        onResult(YouTubeLoginResult.Success(parsed))
                    }
                },
            ) {
                Text(text = "Save Session")
            }
        },
        dismissButton = {
            TextButton(onClick = { onResult(YouTubeLoginResult.Cancelled) }) {
                Text(text = "Cancel")
            }
        },
    )
}

@Composable
private fun YouTubeLoginDialogContent(
    state: DesktopLoginFormState,
    onStateChange: (DesktopLoginFormState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text =
                "Sign in via your browser, then paste the Cookie header from " +
                    "music.youtube.com (must include SAPISID or __Secure-3PAPISID).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(onClick = { openInBrowser(YTM_ORIGIN_URL) }) {
            Text(text = "Open music.youtube.com")
        }
        OutlinedTextField(
            value = state.cookieHeader,
            onValueChange = { onStateChange(state.copy(cookieHeader = it, validationError = null)) },
            label = { Text(text = "Cookie header") },
            placeholder = { Text(text = "SAPISID=...; __Secure-3PAPISID=...; HSID=...") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = state.authUser,
                onValueChange = { onStateChange(state.copy(authUser = it)) },
                label = { Text(text = "X-Goog-AuthUser") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = state.pageId,
                onValueChange = { onStateChange(state.copy(pageId = it)) },
                label = { Text(text = "Page ID (optional)") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        state.validationError?.let { error ->
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

private fun openInBrowser(url: String) {
    runCatching {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(URI(url))
        }
    }
}
