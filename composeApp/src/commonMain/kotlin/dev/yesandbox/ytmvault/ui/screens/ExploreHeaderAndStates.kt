package dev.yesandbox.ytmvault.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.yesandbox.ytmvault.theme.LocalVaultThemeChromeConfig
import dev.yesandbox.ytmvault.theme.VaultMotion
import dev.yesandbox.ytmvault.theme.VaultRadii
import dev.yesandbox.ytmvault.ui.components.VaultEmptyStateCard
import dev.yesandbox.ytmvault.ui.components.VaultFrostedChrome
import dev.yesandbox.ytmvault.ui.components.VaultIcon
import dev.yesandbox.ytmvault.ui.components.VaultIconGlyph
import dev.yesandbox.ytmvault.ui.components.VaultPrimaryButton
import dev.yesandbox.ytmvault.ui.components.VaultSkeletonRow
import org.jetbrains.compose.resources.stringResource
import ytm_vault.composeapp.generated.resources.Res
import ytm_vault.composeapp.generated.resources.cd_clear_search
import ytm_vault.composeapp.generated.resources.explore_empty_body
import ytm_vault.composeapp.generated.resources.explore_empty_title
import ytm_vault.composeapp.generated.resources.explore_loading_skeleton_cd
import ytm_vault.composeapp.generated.resources.explore_retry
import ytm_vault.composeapp.generated.resources.explore_search_action
import ytm_vault.composeapp.generated.resources.explore_search_placeholder
import ytm_vault.composeapp.generated.resources.explore_sync_helper

@Composable
fun ExploreSearchHeader(
    query: String,
    isSearchingExplore: Boolean,
    isExpandedLayout: Boolean,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val horizontalPad = if (isExpandedLayout) 20.dp else 16.dp
    val canSearch = query.isNotBlank() && !isSearchingExplore

    VaultFrostedChrome(
        bottomBorder = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPad, vertical = 14.dp),
        ) {
            val columnModifier =
                if (isExpandedLayout) {
                    Modifier.fillMaxWidth().widthIn(max = 720.dp)
                } else {
                    Modifier.fillMaxWidth()
                }
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = columnModifier,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = stringResource(Res.string.explore_search_placeholder),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingIcon = {
                            VaultIcon(
                                glyph = VaultIconGlyph.SEARCH,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 18.dp,
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { onQueryChange("") },
                                    modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("explore_clear_button"),
                                ) {
                                    VaultIcon(
                                        glyph = VaultIconGlyph.CLOSE,
                                        contentDescription = stringResource(Res.string.cd_clear_search),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 18.dp,
                                    )
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { if (canSearch) onSearch() }),
                        shape = RoundedCornerShape(VaultRadii.Medium),
                        colors =
                            OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        modifier =
                            Modifier
                                .weight(1f)
                                .onPreviewKeyEvent { event ->
                                    val isEnter = event.key == Key.Enter || event.key == Key.NumPadEnter
                                    if (!isEnter) return@onPreviewKeyEvent false
                                    if (event.type == KeyEventType.KeyUp && canSearch) onSearch()
                                    true
                                }.testTag("explore_search_input"),
                    )

                    VaultPrimaryButton(
                        text = stringResource(Res.string.explore_search_action),
                        onClick = { if (canSearch) onSearch() },
                        enabled = canSearch,
                        isLoading = isSearchingExplore,
                        modifier = Modifier.heightIn(min = 56.dp).testTag("explore_search_button"),
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    VaultIcon(
                        glyph = VaultIconGlyph.SYNC,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        size = 14.dp,
                    )
                    Text(
                        text = stringResource(Res.string.explore_sync_helper),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
fun ExploreErrorBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val chrome = LocalVaultThemeChromeConfig.current
    val shape = RoundedCornerShape(VaultRadii.Medium)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { liveRegion = LiveRegionMode.Polite }
                .clip(shape)
                .background(MaterialTheme.colorScheme.errorContainer)
                .border(chrome.borderWidth, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), shape)
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
                .testTag("explore_error_banner"),
    ) {
        VaultIcon(
            glyph = VaultIconGlyph.WARNING,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onErrorContainer,
            size = 18.dp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onRetry,
            colors =
                ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            modifier =
                Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("explore_retry_button"),
        ) {
            Text(
                text = stringResource(Res.string.explore_retry),
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

@Composable
fun ExploreEmptyState(modifier: Modifier = Modifier) {
    VaultEmptyStateCard(
        glyph = VaultIconGlyph.EXPLORE,
        title = stringResource(Res.string.explore_empty_title),
        body = stringResource(Res.string.explore_empty_body),
        modifier = modifier.testTag("explore_empty_state"),
    )
}

@Composable
fun rememberSkeletonPulseAlpha(): Float {
    val reduceMotion = LocalVaultThemeChromeConfig.current.reduceMotion
    if (reduceMotion) return 0.68f
    val transition = rememberInfiniteTransition(label = "explore_skeleton_pulse")
    val animatedAlpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.88f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = VaultMotion.TablynEaseInOut),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "explore_skeleton_alpha",
    )
    return animatedAlpha
}

@Composable
fun ExploreSkeletonCard(
    pulseAlpha: Float,
    modifier: Modifier = Modifier,
) {
    val loadingDescription = stringResource(Res.string.explore_loading_skeleton_cd)
    VaultSkeletonRow(
        height = 64.dp,
        modifier =
            modifier
                .clip(RoundedCornerShape(VaultRadii.Medium))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .graphicsLayer { alpha = pulseAlpha }
                .semantics { contentDescription = loadingDescription },
    )
}
