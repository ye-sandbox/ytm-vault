package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_cancel
import ytm_vault.composeapp.generated.resources.remove_local_confirm
import ytm_vault.composeapp.generated.resources.remove_local_dialog_body
import ytm_vault.composeapp.generated.resources.remove_local_dialog_title

@Composable
fun LocalRemovalConfirmDialog(
    track: Track,
    playlistTitle: String,
    onConfirmRemove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(VaultRadii.Sheet),
        icon = {
            VaultIcon(
                glyph = VaultIconGlyph.WARNING,
                size = 24.dp,
                tint = MaterialTheme.colorScheme.error,
                contentDescription = "Warning",
            )
        },
        title = {
            Text(
                text = stringResource(Res.string.remove_local_dialog_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.remove_local_dialog_body, track.title, playlistTitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Small),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${track.artistsLabel} · ${track.videoId}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        dismissButton = {
            VaultSecondaryButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("remove_local_cancel"),
            ) {
                Text(stringResource(Res.string.action_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmRemove,
                shape = RoundedCornerShape(VaultRadii.Medium),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                modifier =
                    Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("remove_local_confirm"),
            ) {
                Text(stringResource(Res.string.remove_local_confirm))
            }
        },
        modifier = modifier.testTag("local_removal_confirm_dialog"),
    )
}
