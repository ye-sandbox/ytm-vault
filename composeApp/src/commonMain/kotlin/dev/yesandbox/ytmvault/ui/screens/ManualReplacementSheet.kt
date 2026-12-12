package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.domain.RemoteTrack
import dev.yesandbox.ytmvault.domain.Track
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.artistsLabel
import dev.yesandbox.ytmvault.ui.components.formatDuration
import kotlinx.collections.immutable.ImmutableList
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.action_cancel
import ytm_vault.composeapp.generated.resources.action_healing
import ytm_vault.composeapp.generated.resources.manual_replace_auto_heal
import ytm_vault.composeapp.generated.resources.manual_replace_confirm
import ytm_vault.composeapp.generated.resources.manual_replace_hint_default
import ytm_vault.composeapp.generated.resources.manual_replace_hint_invalid
import ytm_vault.composeapp.generated.resources.manual_replace_input_label
import ytm_vault.composeapp.generated.resources.manual_replace_input_placeholder
import ytm_vault.composeapp.generated.resources.manual_replace_quick_matches
import ytm_vault.composeapp.generated.resources.manual_replace_title
import kotlin.math.abs

private object VideoIdParser {
    private val bareVideoIdRegex = Regex("^[A-Za-z0-9_-]{11}$")
    private val queryVideoIdRegex = Regex("[?&]v=([A-Za-z0-9_-]{11})")
    private val shortUrlRegex = Regex("(?:youtu\\.be/|youtube\\.com/(?:shorts|embed|live)/)([A-Za-z0-9_-]{11})")

    fun parseVideoId(rawInput: String): String? {
        val trimmed = rawInput.trim()
        return when {
            trimmed.isEmpty() -> null
            bareVideoIdRegex.matches(trimmed) -> trimmed
            else ->
                queryVideoIdRegex.find(trimmed)?.groupValues?.get(1)
                    ?: shortUrlRegex.find(trimmed)?.groupValues?.get(1)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualReplacementSheet(
    track: Track,
    candidates: ImmutableList<RemoteTrack>,
    isHealingTracks: Boolean,
    isExpandedLayout: Boolean,
    onAutoHeal: () -> Unit,
    onBindReplacement: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var input by rememberSaveable(track.videoId) { mutableStateOf("") }
    val parsedVideoId = remember(input) { VideoIdParser.parseVideoId(input) }
    val rankedCandidates =
        remember(candidates, track.artists, track.durationSec) {
            candidates
                .sortedByDescending { c ->
                    val artistBonus = if (c.artists.any { it in track.artists }) 25 else 0
                    val durationBonus = if (abs(c.durationSec - track.durationSec) <= 5) 15 else 0
                    artistBonus + durationBonus
                }.take(2)
        }

    val sheetBody: @Composable (Modifier) -> Unit = { bodyMod ->
        ManualReplacementBody(
            track = track,
            input = input,
            parsedVideoId = parsedVideoId,
            candidates = rankedCandidates,
            isHealingTracks = isHealingTracks,
            onInputChange = { input = it },
            onAutoHeal = onAutoHeal,
            onConfirmManualId = onBindReplacement,
            onSelectCandidate = { candidate -> onBindReplacement(candidate.videoId) },
            onDismiss = onDismiss,
            modifier = bodyMod,
        )
    }

    if (isExpandedLayout) {
        AlertDialog(
            onDismissRequest = onDismiss,
            modifier = modifier.testTag("manual_replacement_dialog"),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(VaultRadii.Sheet),
            confirmButton = {},
            text = { sheetBody(Modifier) },
        )
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = VaultRadii.Sheet, topEnd = VaultRadii.Sheet),
            modifier = modifier.testTag("manual_replacement_sheet"),
        ) {
            sheetBody(Modifier.padding(horizontal = 20.dp))
        }
    }
}

@Suppress("LongMethod", "LongParameterList")
@Composable
private fun ManualReplacementBody(
    track: Track,
    input: String,
    parsedVideoId: String?,
    candidates: List<RemoteTrack>,
    isHealingTracks: Boolean,
    onInputChange: (String) -> Unit,
    onAutoHeal: () -> Unit,
    onConfirmManualId: (String) -> Unit,
    onSelectCandidate: (RemoteTrack) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantics = LocalVaultSemanticColors.current
    val showError = input.isNotBlank() && parsedVideoId == null

    Column(
        modifier = modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VaultIcon(glyph = VaultIconGlyph.LINK, size = 20.dp, tint = semantics.info)
            Text(stringResource(Res.string.manual_replace_title), style = MaterialTheme.typography.headlineSmall)
        }
        Surface(
            shape = RoundedCornerShape(VaultRadii.Medium),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    track.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${track.artistsLabel} · ${formatDuration(track.durationSec)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Original ID: ${track.videoId}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        OutlinedTextField(
            value = input,
            onValueChange = onInputChange,
            label = { Text(stringResource(Res.string.manual_replace_input_label)) },
            placeholder = { Text(stringResource(Res.string.manual_replace_input_placeholder)) },
            singleLine = true,
            isError = showError,
            supportingText = {
                when {
                    parsedVideoId != null ->
                        Text(
                            text = "Detected video ID: $parsedVideoId",
                            color = semantics.vaulted,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    showError ->
                        Text(
                            stringResource(Res.string.manual_replace_hint_invalid),
                            color = MaterialTheme.colorScheme.error,
                        )
                    else -> Text(stringResource(Res.string.manual_replace_hint_default))
                }
            },
            shape = RoundedCornerShape(VaultRadii.Medium),
            modifier = Modifier.fillMaxWidth().testTag("manual_replace_input"),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultSecondaryButton(onClick = onDismiss, modifier = Modifier.weight(1f).testTag("manual_replace_cancel")) {
                Text(stringResource(Res.string.action_cancel))
            }
            VaultPrimaryButton(
                onClick = { parsedVideoId?.let(onConfirmManualId) },
                enabled = parsedVideoId != null,
                modifier = Modifier.weight(1.3f).testTag("manual_replace_confirm"),
            ) {
                VaultIcon(glyph = VaultIconGlyph.LINK, size = 16.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(Res.string.manual_replace_confirm))
            }
        }
        VaultSecondaryButton(
            onClick = onAutoHeal,
            enabled = !isHealingTracks,
            modifier = Modifier.fillMaxWidth().testTag("manual_heal_auto_btn"),
        ) {
            if (isHealingTracks) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.action_healing))
            } else {
                VaultIcon(glyph = VaultIconGlyph.HEAL, size = 16.dp, tint = semantics.tombstoned)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(Res.string.manual_replace_auto_heal))
            }
        }
        if (candidates.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.manual_replace_quick_matches),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            candidates.forEach { candidate ->
                VaultCard(
                    onClick = { onSelectCandidate(candidate) },
                    contentPadding = 10.dp,
                    modifier = Modifier.testTag("manual_candidate_${candidate.videoId}"),
                ) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                candidate.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val artistsText = candidate.artists.joinToString(", ")
                            Text(
                                text = "$artistsText · ${formatDuration(candidate.durationSec)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        VaultStatusBadge(label = candidate.videoId, tone = VaultBadgeTone.INFO)
                    }
                }
            }
        }
    }
}
