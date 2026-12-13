package dev.yesandbox.ytmvault.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultBadgeTone
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultSecondaryButton
import dev.yesandbox.ytmvault.ui.components.VaultStatusBadge
import dev.yesandbox.ytmvault.ui.components.isVaulted
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_action_close
import ytm_vault.composeapp.generated.resources.player_badge_offline_vault
import ytm_vault.composeapp.generated.resources.player_badge_stream
import ytm_vault.composeapp.generated.resources.player_close
import ytm_vault.composeapp.generated.resources.player_nothing_playing_body
import ytm_vault.composeapp.generated.resources.player_nothing_playing_title
import ytm_vault.composeapp.generated.resources.player_toggle_lyrics_hide
import ytm_vault.composeapp.generated.resources.player_toggle_lyrics_show
import ytm_vault.composeapp.generated.resources.player_toggle_queue_hide
import ytm_vault.composeapp.generated.resources.player_toggle_queue_show

@Composable
internal fun FullPlayerHeader(
    active: PlayerQueueItem?,
    onClose: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val closeInteraction = remember { MutableInteractionSource() }
    val closeDesc = stringResource(Res.string.player_close)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border =
                BorderStroke(
                    chrome.borderWidth,
                    if (chrome.highContrast) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .playerTactileScale(closeInteraction, pressedScale = 0.92f, reducedMotion = reducedMotion)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = closeInteraction,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onClose,
                    ).semantics { contentDescription = closeDesc }
                    .testTag("close_full_player"),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(48.dp)) {
                VaultIcon(
                    glyph = VaultIconGlyph.CHEVRON_BACK,
                    size = 20.dp,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
        if (active != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                VaultStatusBadge(
                    label =
                        stringResource(
                            if (active.isVaulted) {
                                Res.string.player_badge_offline_vault
                            } else {
                                Res.string.player_badge_stream
                            },
                        ),
                    tone = if (active.isVaulted) VaultBadgeTone.VAULTED else VaultBadgeTone.NEUTRAL,
                    modifier = Modifier.testTag("player_provenance_badge"),
                )
                trailingAction?.invoke()
            }
        }
    }
}

@Composable
internal fun PlayerErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    Surface(
        shape = RoundedCornerShape(VaultRadii.Medium),
        color = MaterialTheme.colorScheme.errorContainer,
        border =
            BorderStroke(
                width = chrome.borderWidth,
                color = MaterialTheme.colorScheme.error.copy(alpha = if (chrome.highContrast) 1f else 0.45f),
            ),
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .testTag("player_error_banner"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.WARNING,
                size = 18.dp,
                tint = MaterialTheme.colorScheme.error,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun QueueToggleChip(
    queueSize: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleDesc =
        stringResource(
            if (expanded) Res.string.player_toggle_queue_hide else Res.string.player_toggle_queue_show,
        )
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (expanded) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        border =
            BorderStroke(
                LocalVaultThemeChromeConfig.current.borderWidth,
                if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .semantics { contentDescription = toggleDesc }
                .testTag("player_toggle_queue"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.QUEUE,
                size = 16.dp,
                tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = queueSize.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
internal fun LyricsToggleChip(
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val toggleDesc =
        stringResource(
            if (expanded) Res.string.player_toggle_lyrics_hide else Res.string.player_toggle_lyrics_show,
        )
    Surface(
        onClick = onToggle,
        shape = RoundedCornerShape(VaultRadii.Small),
        color =
            if (expanded) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        border =
            BorderStroke(
                LocalVaultThemeChromeConfig.current.borderWidth,
                if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
        modifier =
            modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .semantics { contentDescription = toggleDesc }
                .testTag("player_toggle_lyrics"),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            VaultIcon(
                glyph = VaultIconGlyph.LYRICS,
                size = 18.dp,
                tint = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun FullPlayerEmptyState(
    onClose: () -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FullPlayerHeader(active = null, onClose = onClose, reducedMotion = reducedMotion)
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                modifier = Modifier.widthIn(max = 340.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(VaultRadii.Large),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        VaultIcon(
                            glyph = VaultIconGlyph.VAULT,
                            size = 28.dp,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = stringResource(Res.string.player_nothing_playing_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = stringResource(Res.string.player_nothing_playing_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                VaultSecondaryButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("full_player_empty_close"),
                ) {
                    Text(stringResource(Res.string.player_action_close))
                }
            }
        }
    }
}
