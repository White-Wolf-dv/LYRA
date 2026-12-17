package com.lyra.player.ui.theme

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.isActive
import kotlin.math.abs

object LyraMotion {
    val SmoothEase = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    fun <T> snappySpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun <T> gentleSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> expressiveSpring() = spring<T>(
        dampingRatio = 0.62f,
        stiffness = 320f
    )

    val SheetOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.84f,
        stiffness = 380f
    )

    fun <T> smoothTween(durationMs: Int = 320) = tween<T>(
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

@Composable
fun rememberTransitionMotionBlur(
    key: Any?,
    peakBlurPx: Float = 20f,
    rampUpMs: Int = 55,
    decayMs: Int = 270
): State<Float> {
    val reducedMotion = rememberReducedMotion()
    val blurAnim = remember { Animatable(0f) }
    var isInitial by remember { mutableStateOf(true) }

    LaunchedEffect(key, reducedMotion) {
        if (isInitial) {
            isInitial = false
            return@LaunchedEffect
        }
        if (reducedMotion) {
            blurAnim.snapTo(0f)
            return@LaunchedEffect
        }
        blurAnim.animateTo(
            targetValue = peakBlurPx,
            animationSpec = tween(durationMillis = rampUpMs, easing = LyraMotion.SmoothEase)
        )
        blurAnim.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = decayMs, easing = LyraMotion.SmoothEase)
        )
    }
    return blurAnim.asState()
}

fun Modifier.directionalMotionBlur(
    blurX: Float = 0f,
    blurY: Float = 0f,
    edgeTreatment: TileMode = TileMode.Clamp
): Modifier = this.graphicsLayer {
    val rx = blurX.coerceIn(0f, 42f)
    val ry = blurY.coerceIn(0f, 42f)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (rx > 0.35f || ry > 0.35f)) {
        renderEffect = BlurEffect(
            radiusX = rx.coerceAtLeast(0.01f),
            radiusY = ry.coerceAtLeast(0.01f),
            edgeTreatment = edgeTreatment
        )
    } else {
        renderEffect = null
    }
    if (rx > 0.5f) {
        scaleX = 1f + (rx * 0.0014f).coerceAtMost(0.032f)
    }
    if (ry > 0.5f) {
        scaleY = 1f + (ry * 0.0014f).coerceAtMost(0.032f)
    }
}

fun Modifier.scrollVelocityMotionBlur(
    listState: LazyListState,
    isHorizontal: Boolean = false,
    maxBlurPx: Float = 14f
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    var targetBlur by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(listState.isScrollInProgress, reducedMotion) {
        if (reducedMotion || !listState.isScrollInProgress) {
            targetBlur = 0f
            return@LaunchedEffect
        }
        var prevIndex = listState.firstVisibleItemIndex
        var prevOffset = listState.firstVisibleItemScrollOffset
        var prevNanos = withFrameNanos { it }

        while (isActive && listState.isScrollInProgress) {
            val now = withFrameNanos { it }
            val dt = ((now - prevNanos) / 1_000_000_000f).coerceIn(0.004f, 0.06f)
            prevNanos = now

            val curIndex = listState.firstVisibleItemIndex
            val curOffset = listState.firstVisibleItemScrollOffset
            val itemPx = (listState.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 180).coerceAtLeast(48)
            val deltaPx = ((curIndex - prevIndex) * itemPx + (curOffset - prevOffset)).toFloat()
            prevIndex = curIndex
            prevOffset = curOffset

            val speedPxPerSec = abs(deltaPx) / dt
            val rawBlur = ((speedPxPerSec - 420f) / 2600f).coerceIn(0f, 1f) * maxBlurPx
            targetBlur += (rawBlur - targetBlur) * 0.42f
        }
        targetBlur = 0f
    }

    val smoothBlur by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else targetBlur,
        animationSpec = tween(durationMillis = if (targetBlur > 0.5f) 40 else 150),
        label = "scrollMotionBlur"
    )

    if (isHorizontal) {
        this.directionalMotionBlur(blurX = smoothBlur, blurY = 0f, edgeTreatment = TileMode.Clamp)
    } else {
        this.directionalMotionBlur(blurX = 0f, blurY = smoothBlur, edgeTreatment = TileMode.Clamp)
    }
}

fun Modifier.bounceClick(
    pressedScale: Float = 0.94f,
    enableHaptic: Boolean = true,
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.58f,
            stiffness = 520f
        ),
        label = "bounceScale"
    )

    val clickBlur by animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) 2.2f else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "bounceBlur"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && clickBlur > 0.35f) {
                renderEffect = BlurEffect(clickBlur, clickBlur, TileMode.Decal)
            } else {
                renderEffect = null
            }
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
