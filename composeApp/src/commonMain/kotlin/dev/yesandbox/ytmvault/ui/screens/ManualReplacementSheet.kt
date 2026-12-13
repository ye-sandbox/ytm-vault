package dev.yesandbox.ytmvault.ui.screens
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.formatDurationSec
import dev.yesandbox.ytmvault.ui.components.primaryArtist
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.badge_tombstoned
import ytm_vault.composeapp.generated.resources.playlist_healing_progress
import ytm_vault.composeapp.generated.resources.replace_apply
import ytm_vault.composeapp.generated.resources.replace_auto_heal_cta
import ytm_vault.composeapp.generated.resources.replace_bind_candidate
import ytm_vault.composeapp.generated.resources.replace_candidates_empty
import ytm_vault.composeapp.generated.resources.replace_candidates_header
import ytm_vault.composeapp.generated.resources.replace_input_label
import ytm_vault.composeapp.generated.resources.replace_input_placeholder
import ytm_vault.composeapp.generated.resources.replace_sheet_subtitle
import ytm_vault.composeapp.generated.resources.replace_sheet_title
import ytm_vault.composeapp.generated.resources.sync_cancel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualReplacementSheet(
    track: Track,
    replacementCandidates: List<RemoteTrack>,
    isExpandedLayout: Boolean,
    isHealingTracks: Boolean,
    onAutoHeal: (String) -> Unit,
    onBindReplacement: (String, String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            title =
                { Text(stringResource(Res.string.replace_sheet_title), style = MaterialTheme.typography.titleLarge) },
            text = {
                ManualReplacementBody(
                    track,
                    replacementCandidates,
                    isHealingTracks,
                    onAutoHeal,
                    onBindReplacement,
                    onDismiss,
                )
            },
            confirmButton = {},
            modifier = modifier,
        )
    } else {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier,
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
                Text(stringResource(Res.string.replace_sheet_title), style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(6.dp))
                ManualReplacementBody(
                    track,
                    replacementCandidates,
                    isHealingTracks,
                    onAutoHeal,
                    onBindReplacement,
                    onDismiss,
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ManualReplacementBody(
    track: Track,
    replacementCandidates: List<RemoteTrack>,
    isHealingTracks: Boolean,
    onAutoHeal: (String) -> Unit,
    onBindReplacement: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    var replacementInput by remember(track.videoId) { mutableStateOf(track.replacementVideoId.orEmpty()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(Res.string.replace_sheet_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(VaultRadii.Medium))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        chrome.borderWidth,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(VaultRadii.Medium),
                    ).padding(10.dp),
        ) {
            TrackArtworkThumb(
                coverResKey = track.coverResKey,
                thumbnailUrl = track.localCoverPath ?: track.thumbnailUrl,
                size = 48.dp,
                contentDescription = null,
                cornerRadius = VaultRadii.Small,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Text(
                    track.title,
                    style =
                        MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.primaryArtist} · ${track.album}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    VaultStatusBadge(stringResource(Res.string.badge_tombstoned), VaultBadgeTone.TOMBSTONED)
                    Text(
                        track.videoId,
                        style =
                            vaultMetricNumberStyle(10f),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (isHealingTracks) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(Res.string.playlist_healing_progress), style = MaterialTheme.typography.labelLarge)
            }
        } else {
            VaultPrimaryButton(
                text = stringResource(Res.string.replace_auto_heal_cta),
                leadingGlyph = VaultIconGlyph.HEAL,
                onClick = { onAutoHeal(track.videoId) },
                modifier = Modifier.fillMaxWidth().testTag("manual_replace_auto_heal"),
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        OutlinedTextField(
            value = replacementInput,
            onValueChange = { replacementInput = it },
            enabled = !isHealingTracks,
            singleLine = true,
            label = { Text(stringResource(Res.string.replace_input_label)) },
            placeholder = { Text(stringResource(Res.string.replace_input_placeholder)) },
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.fillMaxWidth().testTag("manual_replace_input"),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VaultSecondaryButton(
                text = stringResource(Res.string.sync_cancel),
                onClick = onDismiss,
                enabled = !isHealingTracks,
                modifier = Modifier.weight(1f).testTag("manual_replace_cancel"),
            )
            VaultPrimaryButton(
                text = stringResource(Res.string.replace_apply),
                leadingGlyph = VaultIconGlyph.REPLACE,
                enabled = replacementInput.isNotBlank() && !isHealingTracks,
                onClick = { onBindReplacement(track.videoId, replacementInput.trim()) },
                modifier = Modifier.weight(1.3f).testTag("manual_replace_confirm"),
            )
        }

        if (replacementCandidates.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.replace_candidates_header, replacementCandidates.size),
                style = MaterialTheme.typography.titleSmall,
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
            ) {
                items(replacementCandidates, key = { it.videoId }) { candidate ->
                    ReplacementCandidateRow(
                        candidate = candidate,
                        enabled = !isHealingTracks,
                        onSelect = { onBindReplacement(track.videoId, candidate.videoId) },
                    )
                }
            }
        } else {
            Text(
                text = stringResource(Res.string.replace_candidates_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ReplacementCandidateRow(
    candidate: RemoteTrack,
    enabled: Boolean,
    onSelect: () -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(chrome.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(enabled = enabled, onClick = onSelect)
                .testTag("replacement_candidate_${candidate.videoId}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
            TrackArtworkThumb(
                candidate.coverResKey,
                candidate.thumbnailUrl,
                40.dp,
                null,
                cornerRadius = VaultRadii.Small,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    candidate.title,
                    style =
                        MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${candidate.primaryArtist} · ${formatDurationSec(candidate.durationSec)}",
                    style = vaultMetricNumberStyle(11f),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = onSelect, enabled = enabled, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                Text(stringResource(Res.string.replace_bind_candidate))
            }
        }
    }
}
