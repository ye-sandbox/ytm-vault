@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

object VaultMotion {
    const val DURATION_QUICK = 120
    const val DURATION_FAST = 150
    const val DURATION_BASE = 220
    const val DURATION_SLOW = 360

    val TablynEaseOut = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    val TablynEaseInOut = CubicBezierEasing(0.77f, 0f, 0.175f, 1f)
    val TablynEaseDrawer = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    val TablynSpring =
        spring<Float>(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow,
        )

    fun enterModal(reducedMotion: Boolean = false): EnterTransition =
        if (reducedMotion) {
            fadeIn(tween(DURATION_FAST))
        } else {
            fadeIn(tween(DURATION_BASE, easing = TablynEaseOut)) +
                scaleIn(
                    initialScale = 0.95f,
                    animationSpec = tween(DURATION_BASE, easing = TablynEaseOut),
                )
        }

    fun exitModal(reducedMotion: Boolean = false): ExitTransition =
        if (reducedMotion) {
            fadeOut(tween(DURATION_QUICK))
        } else {
            fadeOut(tween(DURATION_FAST, easing = TablynEaseOut)) +
                scaleOut(
                    targetScale = 0.95f,
                    animationSpec = tween(DURATION_FAST, easing = TablynEaseOut),
                )
        }
}

@Composable
fun Modifier.vaultTactilePress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec =
            tween(
                durationMillis = VaultMotion.DURATION_QUICK,
                easing = VaultMotion.TablynEaseOut,
            ),
        label = "vault_tactile_press",
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
