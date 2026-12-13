@file:Suppress("MatchingDeclarationName")

package dev.yesandbox.ytmvault.theme

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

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

    fun enterModal(reducedMotion: Boolean = false): EnterTransition = gentlePopEnter(reducedMotion)

    fun exitModal(reducedMotion: Boolean = false): ExitTransition = gentlePopExit(reducedMotion)

    fun sheetEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(DURATION_FAST, easing = TablynEaseOut))
        } else {
            slideInVertically(
                animationSpec = tween(DURATION_SLOW, easing = TablynEaseDrawer),
                initialOffsetY = { it / 2 },
            ) + fadeIn(tween(DURATION_BASE, easing = TablynEaseOut))
        }

    fun sheetExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(DURATION_QUICK, easing = TablynEaseOut))
        } else {
            slideOutVertically(
                animationSpec = tween(DURATION_BASE, easing = TablynEaseDrawer),
                targetOffsetY = { it / 2 },
            ) + fadeOut(tween(DURATION_FAST, easing = TablynEaseOut))
        }

    fun fullPlayerEnterTransition(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(DURATION_FAST, easing = TablynEaseOut))
        } else {
            slideInVertically(
                animationSpec = tween(DURATION_SLOW, easing = TablynEaseDrawer),
                initialOffsetY = { it / 5 },
            ) + fadeIn(tween(DURATION_BASE, easing = TablynEaseOut))
        }

    fun fullPlayerExitTransition(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(DURATION_QUICK, easing = TablynEaseOut))
        } else {
            slideOutVertically(
                animationSpec = tween(DURATION_SLOW, easing = TablynEaseDrawer),
                targetOffsetY = { it / 5 },
            ) + fadeOut(tween(DURATION_FAST, easing = TablynEaseOut))
        }

    fun gentlePopEnter(reduceMotion: Boolean): EnterTransition =
        if (reduceMotion) {
            fadeIn(tween(DURATION_FAST, easing = TablynEaseOut))
        } else {
            scaleIn(
                initialScale = 0.95f,
                animationSpec = tween(DURATION_BASE, easing = TablynEaseOut),
            ) + fadeIn(tween(DURATION_FAST, easing = TablynEaseOut))
        }

    fun gentlePopExit(reduceMotion: Boolean): ExitTransition =
        if (reduceMotion) {
            fadeOut(tween(DURATION_QUICK, easing = TablynEaseOut))
        } else {
            scaleOut(
                targetScale = 0.95f,
                animationSpec = tween(DURATION_FAST, easing = TablynEaseOut),
            ) + fadeOut(tween(DURATION_QUICK, easing = TablynEaseOut))
        }
}

/**
 * Tactile press scale (0.97f over 120ms) implemented with Modifier.Node (zero Modifier.composed).
 */
fun Modifier.vaultTactilePress(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
): Modifier = this then VaultTactilePressElement(interactionSource, enabled, reduceMotion)

private data class VaultTactilePressElement(
    val interactionSource: InteractionSource,
    val enabled: Boolean,
    val reduceMotion: Boolean,
) : ModifierNodeElement<VaultTactilePressNode>() {
    override fun create(): VaultTactilePressNode = VaultTactilePressNode(interactionSource, enabled, reduceMotion)

    override fun update(node: VaultTactilePressNode) {
        node.updateParams(interactionSource, enabled, reduceMotion)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "vaultTactilePress"
        properties["enabled"] = enabled
        properties["reduceMotion"] = reduceMotion
    }
}

private class VaultTactilePressNode(
    private var interactionSource: InteractionSource,
    private var enabled: Boolean,
    private var reduceMotion: Boolean,
) : Modifier.Node(),
    DrawModifierNode {
    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
    }

    fun updateParams(
        newSource: InteractionSource,
        newEnabled: Boolean,
        newReduceMotion: Boolean,
    ) {
        val sourceChanged = newSource != interactionSource
        interactionSource = newSource
        enabled = newEnabled
        reduceMotion = newReduceMotion
        if (sourceChanged && isAttached) {
            startCollecting()
        }
    }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob =
            coroutineScope.launch {
                interactionSource.interactions.collect { interaction ->
                    if (!enabled || reduceMotion) {
                        if (scaleAnim.value != 1f) {
                            scaleAnim.snapTo(1f)
                            invalidateDraw()
                        }
                        return@collect
                    }
                    when (interaction) {
                        is PressInteraction.Press -> {
                            launch {
                                scaleAnim.animateTo(
                                    targetValue = 0.97f,
                                    animationSpec =
                                        tween(VaultMotion.DURATION_QUICK, easing = VaultMotion.TablynEaseOut),
                                )
                            }
                        }

                        is PressInteraction.Release, is PressInteraction.Cancel -> {
                            launch {
                                scaleAnim.animateTo(
                                    targetValue = 1f,
                                    animationSpec =
                                        tween(VaultMotion.DURATION_FAST, easing = VaultMotion.TablynEaseOut),
                                )
                            }
                        }
                    }
                }
            }
    }

    override fun ContentDrawScope.draw() {
        val currentScale = scaleAnim.value
        if (currentScale == 1f) {
            drawContent()
        } else {
            scale(scaleX = currentScale, scaleY = currentScale) {
                this@draw.drawContent()
            }
        }
    }
}
