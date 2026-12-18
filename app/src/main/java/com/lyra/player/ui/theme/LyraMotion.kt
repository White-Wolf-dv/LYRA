package com.lyra.player.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.flow.collectLatest

object LyraMotion {
    val SmoothEase = CubicBezierEasing(0.20f, 0.0f, 0.0f, 1.0f)

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.72f,
        stiffness = 340f
    )

    val ListPlacementSpring = spring<IntOffset>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    val VinylOrbitSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 260f,
        visibilityThreshold = 0.001f
    )

    val SheetOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 380f,
        visibilityThreshold = IntOffset.VisibilityThreshold
    )

    fun <T> smoothTween(durationMs: Int = 260) = tween<T>(
        durationMillis = durationMs,
        easing = SmoothEase
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

/**
 * Zero-recomposition tactile bounce:
 * reads scale exclusively inside graphicsLayer (Draw phase) without offscreen blur allocations.
 */
fun Modifier.bounceClick(
    pressedScale: Float = 0.94f,
    enableHaptic: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val scaleAnim = remember { Animatable(1f) }

    LaunchedEffect(interactionSource, enabled, reducedMotion) {
        interactionSource.interactions.collectLatest { interaction ->
            if (!enabled || reducedMotion) {
                scaleAnim.snapTo(1f)
                return@collectLatest
            }
            when (interaction) {
                is PressInteraction.Press -> {
                    scaleAnim.animateTo(
                        targetValue = pressedScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessHigh
                        )
                    )
                }
                is PressInteraction.Release,
                is PressInteraction.Cancel -> {
                    scaleAnim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.62f,
                            stiffness = 460f
                        )
                    )
                }
            }
        }
    }

    this
        .graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled
        ) {
            if (enableHaptic) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            onClick()
        }
}
