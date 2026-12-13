package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.lyrics.LrcParser
import dev.yesandbox.ytmvault.lyrics.LyricLine
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.LyricsLoadStatus
import dev.yesandbox.ytmvault.ui.LyricsUiState
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_lyrics_empty
import ytm_vault.composeapp.generated.resources.player_lyrics_error
import ytm_vault.composeapp.generated.resources.player_lyrics_loading
import ytm_vault.composeapp.generated.resources.player_lyrics_plain_badge
import ytm_vault.composeapp.generated.resources.player_lyrics_retry
import ytm_vault.composeapp.generated.resources.player_lyrics_source_label
import ytm_vault.composeapp.generated.resources.player_lyrics_synced_badge
import ytm_vault.composeapp.generated.resources.player_lyrics_title

@Composable
fun LyricsPanel(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
    reducedMotion: Boolean = false,
) {
    Column(modifier = modifier.fillMaxWidth().testTag("lyrics_panel")) {
        if (showHeader) {
            LyricsPanelHeader(lyricsState = lyricsState)
            Spacer(modifier = Modifier.height(8.dp))
        }
        when (lyricsState.status) {
            LyricsLoadStatus.IDLE,
            LyricsLoadStatus.LOADING,
            -> LyricsLoadingState(modifier = Modifier.weight(1f).fillMaxWidth())

            LyricsLoadStatus.NOT_FOUND ->
                LyricsMessageState(
                    message = stringResource(Res.string.player_lyrics_empty),
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )

            LyricsLoadStatus.ERROR ->
                LyricsMessageState(
                    message = lyricsState.errorMessage ?: stringResource(Res.string.player_lyrics_error),
                    onRetry = onRetry,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )

            LyricsLoadStatus.LOADED ->
                LyricsLinesList(
                    lyricsState = lyricsState,
                    positionMs = positionMs,
                    onSeekTo = onSeekTo,
                    reducedMotion = reducedMotion,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
        }
    }
}

@Composable
private fun LyricsPanelHeader(
    lyricsState: LyricsUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(Res.string.player_lyrics_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (lyricsState.status == LyricsLoadStatus.LOADED) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val source = lyricsState.source
                if (!source.isNullOrBlank()) {
                    Text(
                        text = stringResource(Res.string.player_lyrics_source_label, source),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VaultStatusBadge(
                    label =
                        stringResource(
                            if (lyricsState.isSynced) {
                                Res.string.player_lyrics_synced_badge
                            } else {
                                Res.string.player_lyrics_plain_badge
                            },
                        ),
                    tone = if (lyricsState.isSynced) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                    modifier = Modifier.testTag("lyrics_sync_badge"),
                )
            }
        }
    }
}

@Composable
private fun LyricsLoadingState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.testTag("lyrics_loading_state"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
            )
            Text(
                text = stringResource(Res.string.player_lyrics_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LyricsMessageState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 24.dp).testTag("lyrics_message_state"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            VaultSecondaryButton(
                onClick = onRetry,
                modifier = Modifier.testTag("lyrics_retry_button"),
            ) {
                Text(stringResource(Res.string.player_lyrics_retry))
            }
        }
    }
}

@Composable
private fun LyricsLinesList(
    lyricsState: LyricsUiState,
    positionMs: Long,
    onSeekTo: (Long) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeIndex =
        remember(lyricsState.lines, positionMs, lyricsState.isSynced) {
            if (lyricsState.isSynced) {
                LrcParser.findActiveLineIndex(lyricsState.lines, positionMs)
            } else {
                -1
            }
        }
    val listState = rememberLazyListState()

    LaunchedEffect(lyricsState.videoId, activeIndex) {
        if (lyricsState.isSynced && activeIndex >= 0 && activeIndex < lyricsState.lines.size) {
            val targetIndex = (activeIndex - 2).coerceAtLeast(0)
            if (reducedMotion) {
                listState.scrollToItem(targetIndex)
            } else {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag("lyrics_lines_list"),
        contentPadding = PaddingValues(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        itemsIndexed(
            items = lyricsState.lines,
            key = { index, line -> "${index}_${line.timestampMs ?: -1L}" },
            contentType = { _, _ -> "lyric_line" },
        ) { index, line ->
            LyricLineRow(
                index = index,
                line = line,
                isActive = index == activeIndex,
                isPast = activeIndex >= 0 && index < activeIndex,
                onSeekTo = onSeekTo,
            )
        }
    }
}

@Composable
private fun LyricLineRow(
    index: Int,
    line: LyricLine,
    isActive: Boolean,
    isPast: Boolean,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val timestampMs = line.timestampMs
    val baseModifier =
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(VaultRadii.Small))
            .let { mod ->
                if (timestampMs != null) {
                    mod.clickable(
                        role = Role.Button,
                        onClick = { onSeekTo(timestampMs) },
                    )
                } else {
                    mod
                }
            }.testTag("lyric_line_$index")

    val containerColor =
        if (isActive) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            Color.Transparent
        }
    val textColor =
        when {
            isActive -> MaterialTheme.colorScheme.primary
            isPast -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    val textStyle =
        if (isActive) {
            MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        } else {
            MaterialTheme.typography.titleMedium
        }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(VaultRadii.Small),
        modifier = baseModifier,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = line.text,
                style = textStyle,
                color = textColor,
            )
        }
    }
}
