package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.remove_confirm
import ytm_vault.composeapp.generated.resources.remove_dialog_body
import ytm_vault.composeapp.generated.resources.remove_dialog_body_playlist
import ytm_vault.composeapp.generated.resources.remove_dialog_title
import ytm_vault.composeapp.generated.resources.sync_cancel

/**
 * Opaque destructive confirmation dialog clarifying that track removal is strictly
 * local-only and never mutates upstream YouTube Music playlists.
 */
@Composable
fun LocalRemovalConfirmDialog(
    track: Track,
    playlistTitle: String?,
    onConfirmRemove: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bodyText =
        if (!playlistTitle.isNullOrBlank()) {
            stringResource(Res.string.remove_dialog_body_playlist, track.title, playlistTitle)
        } else {
            stringResource(Res.string.remove_dialog_body, track.title)
        }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(VaultRadii.Sheet),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        title = {
            Text(
                text = stringResource(Res.string.remove_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Text(
                text = bodyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("cancel_remove_local"),
            ) {
                Text(stringResource(Res.string.sync_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRemove(track.videoId) },
                shape = RoundedCornerShape(VaultRadii.Medium),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("confirm_remove_local"),
            ) {
                Text(
                    text = stringResource(Res.string.remove_confirm),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        modifier = modifier,
    )
}
