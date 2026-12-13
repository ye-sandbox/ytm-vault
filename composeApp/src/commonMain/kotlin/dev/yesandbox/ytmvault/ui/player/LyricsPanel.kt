package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.lyrics.LyricLine
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.theme.vaultMetricNumberStyle
import dev.yesandbox.ytmvault.theme.vaultTactilePress
import dev.yesandbox.ytmvault.ui.LyricsLoadStatus
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.formatDurationMs
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_lyrics_error
import ytm_vault.composeapp.generated.resources.player_lyrics_line_seek_cd
import ytm_vault.composeapp.generated.resources.player_lyrics_loading
import ytm_vault.composeapp.generated.resources.player_lyrics_not_found
import ytm_vault.composeapp.generated.resources.player_lyrics_plain
import ytm_vault.composeapp.generated.resources.player_lyrics_retry
import ytm_vault.composeapp.generated.resources.player_lyrics_source_caption
import ytm_vault.composeapp.generated.resources.player_lyrics_synced
import ytm_vault.composeapp.generated.resources.player_tab_lyrics

@Composable
@Suppress("CyclomaticComplexMethod")
fun LyricsPanel(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val listState = rememberLazyListState()
    val sourceLabel =
        remember(lyricsState.source) {
            lyricsState.source
                .orEmpty()
                .replace(" · Synced", "", ignoreCase = true)
                .replace(" · Plain", "", ignoreCase = true)
                .ifBlank { "LRCLIB" }
        }
    val activeLineIndex =
        remember(lyricsState.lines, positionMs, lyricsState.isSynced) {
            if (!lyricsState.isSynced || lyricsState.lines.isEmpty()) {
                -1
            } else {
                lyricsState.lines.indexOfLast { (it.timestampMs ?: Long.MAX_VALUE) <= positionMs }.coerceAtLeast(0)
            }
        }

    LaunchedEffect(activeLineIndex, lyricsState.isSynced, lyricsState.videoId, chrome.reduceMotion) {
        if (lyricsState.isSynced && activeLineIndex >= 0 && lyricsState.lines.isNotEmpty()) {
            val target = (activeLineIndex - 2).coerceAtLeast(0)
            if (chrome.reduceMotion) listState.scrollToItem(target) else listState.animateScrollToItem(target)
        }
    }

    Column(modifier = modifier.fillMaxSize().testTag("lyrics_panel")) {
        LyricsPanelHeader(
            sourceLabel = sourceLabel,
            showModeBadge = lyricsState.status == LyricsLoadStatus.LOADED && lyricsState.lines.isNotEmpty(),
            isSynced = lyricsState.isSynced,
        )
        HorizontalDivider(thickness = chrome.borderWidth, color = MaterialTheme.colorScheme.outlineVariant)

        when {
            lyricsState.status == LyricsLoadStatus.IDLE || lyricsState.status == LyricsLoadStatus.LOADING -> {
                LyricsStatusPlaceholder(
                    message = stringResource(Res.string.player_lyrics_loading),
                    isLoading = true,
                    isError = false,
                    onRetry = null,
                    modifier = Modifier.weight(1f),
                )
            }
            lyricsState.status == LyricsLoadStatus.ERROR -> {
                LyricsStatusPlaceholder(
                    message =
                        lyricsState.errorMessage?.takeIf { it.isNotBlank() }
                            ?: stringResource(Res.string.player_lyrics_error),
                    isLoading = false,
                    isError = true,
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f),
                )
            }
            lyricsState.status == LyricsLoadStatus.NOT_FOUND || lyricsState.lines.isEmpty() -> {
                LyricsStatusPlaceholder(
                    message = stringResource(Res.string.player_lyrics_not_found),
                    isLoading = false,
                    isError = false,
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f),
                )
            }
            else -> {
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth().testTag("lyrics_list"),
                ) {
                    itemsIndexed(
                        items = lyricsState.lines,
                        key = { index, line -> "${index}_${line.timestampMs}" },
                    ) { index, line ->
                        LyricLineRow(
                            index = index,
                            line = line,
                            isSynced = lyricsState.isSynced,
                            isActive = lyricsState.isSynced && index == activeLineIndex,
                            isPast = lyricsState.isSynced && activeLineIndex >= 0 && index < activeLineIndex,
                            onSeekTo = onSeekTo,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LyricsPanelHeader(
    sourceLabel: String,
    showModeBadge: Boolean,
    isSynced: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(Res.string.player_tab_lyrics),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(Res.string.player_lyrics_source_caption, sourceLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (showModeBadge) {
            Spacer(Modifier.width(8.dp))
            VaultStatusBadge(
                label =
                    stringResource(if (isSynced) Res.string.player_lyrics_synced else Res.string.player_lyrics_plain),
                tone = if (isSynced) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                modifier = Modifier.testTag("lyrics_mode_badge"),
            )
        }
    }
}

@Composable
private fun LyricLineRow(
    index: Int,
    line: LyricLine,
    isSynced: Boolean,
    isActive: Boolean,
    isPast: Boolean,
    onSeekTo: (Long) -> Unit,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val interaction = remember { MutableInteractionSource() }
    val timeLabel = remember(line.timestampMs) { formatDurationMs(line.timestampMs ?: 0L) }
    val seekCd = stringResource(Res.string.player_lyrics_line_seek_cd, timeLabel, line.text)

    val rowBackground =
        when {
            !isActive -> Color.Transparent
            chrome.useFrostedChrome -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
            else -> MaterialTheme.colorScheme.primaryContainer
        }
    val textColor =
        when {
            isActive -> MaterialTheme.colorScheme.primary
            isPast -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.52f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val baseRowModifier =
        Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(VaultRadii.Small))
            .background(rowBackground)
    val rowModifier =
        if (isSynced) {
            baseRowModifier
                .vaultTactilePress(interaction, reduceMotion = chrome.reduceMotion)
                .clickable(
                    enabled = line.timestampMs != null,
                    interactionSource = interaction,
                    indication = ripple(),
                ) { line.timestampMs?.let(onSeekTo) }
                .semantics { contentDescription = seekCd }
        } else {
            baseRowModifier
        }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            rowModifier
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("lyric_line_$index"),
    ) {
        Text(
            text = line.text,
            style =
                MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                ),
            color = textColor,
            modifier = Modifier.weight(1f),
        )
        if (isSynced) {
            Spacer(Modifier.width(10.dp))
            Text(
                text = timeLabel,
                style = vaultMetricNumberStyle(sizeSp = 11f),
                color =
                    if (isActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isPast) 0.45f else 0.7f)
                    },
            )
        }
    }
}

@Composable
private fun LyricsStatusPlaceholder(
    message: String,
    isLoading: Boolean,
    isError: Boolean,
    onRetry: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val tag =
        when {
            isLoading -> "lyrics_loading"
            isError -> "lyrics_error"
            else -> "lyrics_not_found"
        }
    val boxModifier =
        if (isError) {
            modifier.fillMaxWidth().padding(24.dp).semantics { liveRegion = LiveRegionMode.Polite }
        } else {
            modifier.fillMaxWidth().padding(24.dp)
        }
    Box(
        contentAlignment = Alignment.Center,
        modifier = boxModifier.testTag(tag),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = message,
                style = if (isLoading) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (onRetry != null) {
                VaultSecondaryButton(
                    text = stringResource(Res.string.player_lyrics_retry),
                    onClick = onRetry,
                    modifier = Modifier.testTag("lyrics_retry_button"),
                )
            }
        }
    }
}
