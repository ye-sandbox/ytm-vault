package dev.yesandbox.ytmvault.ui.player
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.player.PlayerQueueItem
import dev.yesandbox.ytmvault.theme.LocalVaultSemanticColors
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultArtworkCornerStyle
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.TrackArtworkThumb
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.album
import dev.yesandbox.ytmvault.ui.components.artist
import dev.yesandbox.ytmvault.ui.components.coverResKey
import dev.yesandbox.ytmvault.ui.components.title
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.player_backend_unavailable
import ytm_vault.composeapp.generated.resources.player_empty_body
import ytm_vault.composeapp.generated.resources.player_empty_close
import ytm_vault.composeapp.generated.resources.player_empty_title

@Composable
fun PlayerStageContent(
    item: PlayerQueueItem,
    errorMessage: String?,
    isBackendAvailable: Boolean,
    artworkSize: Dp,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val resolvedArtworkSize = artworkSize.coerceIn(148.dp, 280.dp)
    val artworkCornerRadius =
        when (chrome.artworkCornerStyle) {
            VaultArtworkCornerStyle.ROUNDED -> VaultRadii.Sheet
            VaultArtworkCornerStyle.SOFT -> VaultRadii.Small
        }
    val artworkModel =
        remember(item.localCoverPath, item.thumbnailUrl) {
            item.localCoverPath?.takeIf { it.isNotBlank() } ?: item.thumbnailUrl
        }
    val resolvedError =
        errorMessage?.takeIf { it.isNotBlank() }
            ?: if (!isBackendAvailable) stringResource(Res.string.player_backend_unavailable) else null

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier =
                Modifier
                    .clip(RoundedCornerShape(artworkCornerRadius))
                    .border(
                        width = chrome.borderWidth,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(artworkCornerRadius),
                    ),
        ) {
            TrackArtworkThumb(
                coverResKey = item.coverResKey,
                thumbnailUrl = artworkModel,
                size = resolvedArtworkSize,
                contentDescription = item.title,
                cornerRadius = artworkCornerRadius,
                modifier = Modifier.testTag("full_player_artwork"),
            )
        }

        Spacer(Modifier.height(if (resolvedArtworkSize < 180.dp) 12.dp else 20.dp))

        Text(
            text = item.title,
            style =
                if (resolvedArtworkSize < 180.dp) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.headlineSmall
                },
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("full_player_title"),
        )

        Spacer(Modifier.height(4.dp))

        Text(
            text = item.artist,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .testTag("full_player_artist"),
        )

        val albumLabel = item.album?.takeIf { it.isNotBlank() }
        if (albumLabel != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = albumLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .widthIn(max = 420.dp)
                        .fillMaxWidth()
                        .testTag("full_player_album"),
            )
        }

        if (resolvedError != null) {
            Spacer(Modifier.height(12.dp))
            PlayerErrorBanner(
                message = resolvedError,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PlayerErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val semantics = LocalVaultSemanticColors.current

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(semantics.tombstonedContainer)
                .border(
                    width = chrome.borderWidth,
                    color = semantics.tombstoned.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(VaultRadii.Medium),
                ).padding(horizontal = 12.dp, vertical = 10.dp)
                .testTag("full_player_error_banner"),
    ) {
        VaultIcon(
            glyph = VaultIconGlyph.WARNING,
            contentDescription = null,
            tint = semantics.tombstoned,
            size = 18.dp,
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun FullPlayerEmptyState(
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("full_player_empty_state"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            VaultEmptyStateCard(
                glyph = VaultIconGlyph.VAULT,
                title = stringResource(Res.string.player_empty_title),
                body = stringResource(Res.string.player_empty_body),
                actionLabel = stringResource(Res.string.player_empty_close),
                onAction = onClose,
            )
        }
    }
}
