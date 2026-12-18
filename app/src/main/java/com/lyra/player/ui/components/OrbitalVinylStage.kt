package com.lyra.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.lyra.player.data.model.Track
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import com.lyra.player.ui.theme.bounceClick
import com.lyra.player.ui.theme.rememberReducedMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class OrbitalSphereItem(
    val slot: Int,
    val track: Track,
    val stableKey: String
)

@Composable
fun OrbitalVinylStage(
    currentTrack: Track,
    previousTrack: Track?,
    nextTrack: Track?,
    previous2Track: Track? = null,
    next2Track: Track? = null,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    ambientColor: Color,
    eqBandGainsDb: List<Float> = emptyList(),
    bassDb: Float = 0f,
    trebleDb: Float = 0f,
    onSeekFraction: (Float) -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    stageSize: Dp = 326.dp
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val latestOnSeek by rememberUpdatedState(onSeekFraction)
    val latestOnNext by rememberUpdatedState(onNextClick)
    val latestOnPrev by rememberUpdatedState(onPreviousClick)
    val latestProgressProvider by rememberUpdatedState(progressProvider)

    val rotationDegState = remember(currentTrack.id) { mutableFloatStateOf(0f) }
    val eqPhaseState = remember { mutableFloatStateOf(0f) }
    val eqPhaseSlowState = remember { mutableFloatStateOf(0f) }
    val playEnergyState = remember { mutableFloatStateOf(if (isPlaying) 1f else 0.08f) }

    val isDraggingSeekState = remember { mutableStateOf(false) }
    val dragProgressState = remember { mutableFloatStateOf(0f) }
    val arcProgressAnim = remember { Animatable(progressProvider().coerceIn(0f, 1f)) }

    val orbitShift = remember { Animatable(0f) }
    val dragShiftState = remember { mutableFloatStateOf(0f) }
    var pendingDragCarry by remember { mutableFloatStateOf(0f) }
    var pendingVelocityCarry by remember { mutableFloatStateOf(0f) }
    var lastTransitionDir by remember { mutableIntStateOf(0) }
    var lastTrackId by remember { mutableStateOf(currentTrack.id) }
    var lastPrevId by remember { mutableStateOf(previousTrack?.id) }
    var lastNextId by remember { mutableStateOf(nextTrack?.id) }

    val centerPauseScaleState = animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.965f,
        animationSpec = LyraMotion.expressiveSpring(),
        label = "centerPauseScale"
    )

    LaunchedEffect(Unit) {
        snapshotFlow {
            if (isDraggingSeekState.value) dragProgressState.floatValue
            else latestProgressProvider().coerceIn(0f, 1f)
        }.collectLatest { target ->
            if (isDraggingSeekState.value) {
                arcProgressAnim.snapTo(target)
            } else {
                val delta = abs(target - arcProgressAnim.value)
                if (delta > 0.15f) {
                    arcProgressAnim.snapTo(target)
                } else {
                    arcProgressAnim.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 260, easing = LinearEasing)
                    )
                }
            }
        }
    }

    LaunchedEffect(currentTrack.id) {
        if (currentTrack.id != lastTrackId) {
            val isGoingNext = currentTrack.id == lastNextId
            val isGoingPrev = currentTrack.id == lastPrevId
            val startFrom = when {
                reducedMotion -> 0f
                isGoingNext -> (1f + pendingDragCarry).coerceIn(-1.1f, 1.1f)
                isGoingPrev -> (-1f + pendingDragCarry).coerceIn(-1.1f, 1.1f)
                else -> 1f
            }
            val carryVel = pendingVelocityCarry.coerceIn(-6f, 6f)
            lastTransitionDir = when {
                isGoingNext -> 1
                isGoingPrev -> -1
                else -> 1
            }
            pendingDragCarry = 0f
            pendingVelocityCarry = 0f
            dragShiftState.floatValue = 0f
            lastTrackId = currentTrack.id
            lastPrevId = previousTrack?.id
            lastNextId = nextTrack?.id

            if (!reducedMotion && abs(startFrom) > 0.01f) {
                orbitShift.snapTo(startFrom)
                orbitShift.animateTo(
                    targetValue = 0f,
                    initialVelocity = carryVel,
                    animationSpec = LyraMotion.VinylOrbitSpring
                )
            } else {
                orbitShift.snapTo(0f)
            }
            lastTransitionDir = 0
        } else {
            lastPrevId = previousTrack?.id
            lastNextId = nextTrack?.id
        }
    }

    LaunchedEffect(isPlaying, currentTrack.id, reducedMotion) {
        if (reducedMotion) {
            playEnergyState.floatValue = if (isPlaying) 0.45f else 0.08f
            return@LaunchedEffect
        }
        val targetVel = if (isPlaying) 24f else 0f
        val targetEnergy = if (isPlaying) 1f else 0.08f
        var angularVelocity = if (isPlaying) 12f else 24f
        var lastNanos = withFrameNanos { it }
        val twoPi = (2.0 * PI).toFloat()

        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
            lastNanos = now

            val lerpRate = (dt * if (isPlaying) 3.6f else 4.8f).coerceIn(0f, 1f)
            angularVelocity += (targetVel - angularVelocity) * lerpRate
            playEnergyState.floatValue += (targetEnergy - playEnergyState.floatValue) * lerpRate

            rotationDegState.floatValue = (rotationDegState.floatValue + dt * angularVelocity) % 360f
            val speedFactor = (angularVelocity / 24f).coerceIn(0f, 1f)
            eqPhaseState.floatValue = (eqPhaseState.floatValue + dt * 2.85f * speedFactor) % twoPi
            eqPhaseSlowState.floatValue = (eqPhaseSlowState.floatValue + dt * 1.65f * speedFactor) % twoPi

            if (!isPlaying && angularVelocity < 0.06f && abs(playEnergyState.floatValue - targetEnergy) < 0.01f) {
                playEnergyState.floatValue = targetEnergy
                break
            }
        }
    }

    val stagePx = with(density) { stageSize.toPx() }
    val centerDiscSize = stageSize * 0.605f

    val items = remember(currentTrack, previousTrack, nextTrack, previous2Track, next2Track) {
        val raw = buildList {
            if (previous2Track != null) add(-2 to previous2Track)
            if (previousTrack != null) add(-1 to previousTrack)
            add(0 to currentTrack)
            if (nextTrack != null) add(1 to nextTrack)
            if (next2Track != null) add(2 to next2Track)
        }
        val idCounts = raw.groupingBy { it.second.id }.eachCount()
        raw.map { (slot, track) ->
            val keyStr = if ((idCounts[track.id] ?: 0) == 1) {
                "track_${track.id}"
            } else {
                "track_${track.id}_slot_$slot"
            }
            OrbitalSphereItem(slot = slot, track = track, stableKey = keyStr)
        }
    }

    val barWeights = remember(eqBandGainsDb, bassDb, trebleDb) {
        FloatArray(120) { i ->
            if (eqBandGainsDb.isEmpty()) 0.72f
            else {
                val norm = i / 120f
                val symNorm = 1f - abs(norm * 2f - 1f)
                val bandF = symNorm * eqBandGainsDb.lastIndex.coerceAtLeast(1)
                val lo = bandF.toInt().coerceIn(0, eqBandGainsDb.lastIndex)
                val hi = (lo + 1).coerceAtMost(eqBandGainsDb.lastIndex)
                val frac = bandF - lo
                val g = eqBandGainsDb[lo] * (1f - frac) + eqBandGainsDb[hi] * frac
                val shelf = if (symNorm < 0.35f) bassDb * 0.32f else if (symNorm > 0.65f) trebleDb * 0.32f else 0f
                (((g + shelf) + 12f) / 24f).coerceIn(0.32f, 1.18f)
            }
        }
    }

    val barTrig = remember {
        Pair(
            FloatArray(120) { i -> cos(((i / 120f * 360f) - 90f) * (PI / 180.0)).toFloat() },
            FloatArray(120) { i -> sin(((i / 120f * 360f) - 90f) * (PI / 180.0)).toFloat() }
        )
    }

    val eqAccentColor = remember(ambientColor) { lerp(ambientColor, Color.White, 0.42f) }
    val arcBrightColor = remember(ambientColor) {
        lerp(LyraColors.CobaltBright, lerp(ambientColor, Color.White, 0.35f), 0.35f)
    }

    val movingDirection by remember {
        derivedStateOf {
            when {
                orbitShift.value > 0.02f || dragShiftState.floatValue < -0.02f || lastTransitionDir == 1 -> 1
                orbitShift.value < -0.02f || dragShiftState.floatValue > 0.02f || lastTransitionDir == -1 -> -1
                else -> 0
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(stageSize)
                .pointerInput(currentTrack.id) {
                    fun offsetToFraction(pos: Offset): Float? {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dist = hypot(pos.x - cx, pos.y - cy)
                        if (dist < size.width * 0.415f || dist > size.width * 0.53f) return null
                        val angleDeg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        return (((angleDeg + 90f + 360f) % 360f) / 360f).coerceIn(0f, 1f)
                    }
                    detectTapGestures { pos ->
                        offsetToFraction(pos)?.let { frac ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragProgressState.floatValue = frac
                            latestOnSeek(frac)
                        }
                    }
                }
                .pointerInput(currentTrack.id) {
                    val velocityTracker = VelocityTracker()
                    fun posToFraction(pos: Offset): Float {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleDeg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        return (((angleDeg + 90f + 360f) % 360f) / 360f).coerceIn(0f, 1f)
                    }
                    var mode = 0
                    var lastHapticStep = -1

                    detectDragGestures(
                        onDragStart = { startPos ->
                            velocityTracker.resetTracking()
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dist = hypot(startPos.x - cx, startPos.y - cy)
                            if (dist >= size.width * 0.415f) {
                                mode = 1
                                isDraggingSeekState.value = true
                                val f = posToFraction(startPos)
                                dragProgressState.floatValue = f
                                lastHapticStep = (f * 24).toInt()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else {
                                mode = 2
                                scope.launch {
                                    val carry = orbitShift.value
                                    orbitShift.stop()
                                    if (abs(carry) > 0.001f) {
                                        dragShiftState.floatValue = (dragShiftState.floatValue + carry).coerceIn(-1.05f, 1.05f)
                                        orbitShift.snapTo(0f)
                                    }
                                }
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (mode == 1 && isDraggingSeekState.value) {
                                val f = posToFraction(change.position)
                                dragProgressState.floatValue = f
                                val step = (f * 24).toInt()
                                if (step != lastHapticStep) {
                                    lastHapticStep = step
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else if (mode == 2) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                val projected = dragAmount.x * 0.72f + dragAmount.y * 0.68f
                                val deltaNorm = projected / (size.width * 0.48f)
                                dragShiftState.floatValue = (dragShiftState.floatValue + deltaNorm).coerceIn(-1.05f, 1.05f)
                            }
                        },
                        onDragEnd = {
                            if (mode == 1 && isDraggingSeekState.value) {
                                isDraggingSeekState.value = false
                                latestOnSeek(dragProgressState.floatValue)
                            } else if (mode == 2) {
                                val vel = velocityTracker.calculateVelocity()
                                val projectedVel = ((vel.x * 0.72f + vel.y * 0.68f) / (size.width * 0.48f)).coerceIn(-6f, 6f)
                                val finalShift = dragShiftState.floatValue
                                when {
                                    finalShift < -0.22f || projectedVel < -1.8f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingDragCarry = finalShift
                                        pendingVelocityCarry = projectedVel
                                        dragShiftState.floatValue = 0f
                                        latestOnNext()
                                    }
                                    finalShift > 0.22f || projectedVel > 1.8f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingDragCarry = finalShift
                                        pendingVelocityCarry = projectedVel
                                        dragShiftState.floatValue = 0f
                                        latestOnPrev()
                                    }
                                    else -> {
                                        scope.launch {
                                            orbitShift.snapTo(finalShift)
                                            dragShiftState.floatValue = 0f
                                            orbitShift.animateTo(
                                                targetValue = 0f,
                                                initialVelocity = projectedVel,
                                                animationSpec = LyraMotion.VinylOrbitSpring
                                            )
                                        }
                                    }
                                }
                            }
                            mode = 0
                        },
                        onDragCancel = {
                            isDraggingSeekState.value = false
                            val carry = dragShiftState.floatValue
                            dragShiftState.floatValue = 0f
                            scope.launch {
                                orbitShift.snapTo(carry)
                                orbitShift.animateTo(0f, animationSpec = LyraMotion.VinylOrbitSpring)
                            }
                            mode = 0
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2f)
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val discR = size.minDimension * 0.3025f
                        val eqInnerR = size.minDimension * 0.318f
                        val eqMaxLen = size.minDimension * 0.118f
                        val arcRadius = size.minDimension * 0.462f
                        val baseBarLen = 5.5.dp.toPx()
                        val auraBaseR = (size.minDimension * 0.50f).coerceAtLeast(1f)

                        val auraBrush = Brush.radialGradient(
                            colors = listOf(
                                ambientColor.copy(alpha = if (isPlaying) 0.34f else 0.18f),
                                ambientColor.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = (auraBaseR * 1.06f).coerceAtLeast(1f)
                        )
                        val backdropBrush = Brush.radialGradient(
                            0.0f to Color.Black.copy(alpha = 0.55f),
                            0.66f to Color.Black.copy(alpha = 0.45f),
                            0.88f to Color.Black.copy(alpha = 0.20f),
                            1.0f to Color.Transparent,
                            center = center,
                            radius = arcRadius.coerceAtLeast(1f)
                        )
                        val arcBrush = Brush.sweepGradient(
                            colors = listOf(
                                LyraColors.CobaltDeep.copy(alpha = 0.85f),
                                LyraColors.CobaltPrimary,
                                arcBrightColor,
                                Color(0xFFBBD2FF)
                            ),
                            center = center
                        )
                        val discRingStroke = Stroke(width = 1.dp.toPx())
                        val trackRingStroke = Stroke(width = 1.6.dp.toPx())
                        val activeArcStroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                        val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
                        val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                        val glowStrokePx = 3.2.dp.toPx()
                        val baseStrokePx = 1.15.dp.toPx()
                        val extraStrokePx = 0.55.dp.toPx()
                        val trackSeed = ((currentTrack.id and 0xFFL).toFloat() * 0.11f)
                        val cosArr = barTrig.first
                        val sinArr = barTrig.second

                        onDrawBehind {
                            val eqPhase = eqPhaseState.floatValue
                            val eqPhaseSlow = eqPhaseSlowState.floatValue
                            val playEnergy = playEnergyState.floatValue
                            val smoothArcProgress = arcProgressAnim.value
                            val draggingSeek = isDraggingSeekState.value

                            val auraFactor = if (isPlaying && !reducedMotion) {
                                0.99f + 0.055f * sin(eqPhaseSlow)
                            } else 0.94f
                            drawCircle(brush = auraBrush, radius = auraBaseR * auraFactor, center = center)
                            drawCircle(brush = backdropBrush, radius = arcRadius, center = center)
                            drawCircle(
                                color = Color.White.copy(alpha = 0.09f),
                                radius = discR + 2.dp.toPx(),
                                center = center,
                                style = discRingStroke
                            )

                            for (i in 0 until 120) {
                                val norm = i / 120f
                                val angleRad = ((norm * 360f) - 90f) * (PI / 180.0)
                                val waveAmp = if (playEnergy > 0.09f && !reducedMotion) {
                                    val h1 = sin(angleRad * 3.0 + eqPhase + trackSeed).toFloat()
                                    val h2 = cos(angleRad * 5.0 - eqPhase * 2.0 + trackSeed * 1.4).toFloat()
                                    val h3 = sin(angleRad * 8.0 + eqPhaseSlow * 2.0 - trackSeed * 0.8).toFloat()
                                    val h4 = cos(angleRad * 13.0 - eqPhase * 3.0 + trackSeed * 2.1).toFloat()
                                    val envelope = 0.5f + 0.5f * sin(angleRad * 2.0 - eqPhaseSlow + trackSeed).toFloat()
                                    val combined = abs(h1 * 0.34f + h2 * 0.30f + h3 * 0.22f + h4 * 0.14f)
                                    val shaped = (combined * combined * 1.35f).coerceIn(0f, 1f)
                                    0.14f + 0.86f * shaped * (0.55f + 0.45f * envelope)
                                } else {
                                    0.06f * (1f + sin(angleRad * 4.0 + trackSeed).toFloat())
                                }
                                val intensity = (waveAmp * barWeights[i] * playEnergy).coerceIn(0f, 1f)
                                val barLen = baseBarLen + eqMaxLen * intensity
                                val cA = cosArr[i]
                                val sA = sinArr[i]
                                val startPt = Offset(center.x + eqInnerR * cA, center.y + eqInnerR * sA)
                                val endPt = Offset(center.x + (eqInnerR + barLen) * cA, center.y + (eqInnerR + barLen) * sA)

                                val isPassed = norm <= smoothArcProgress
                                val peakTint = lerp(eqAccentColor, Color.White, (0.35f + 0.60f * intensity).coerceIn(0f, 1f))
                                val barAlpha = if (isPassed) {
                                    (0.28f + 0.64f * intensity).coerceIn(0.22f, 0.92f)
                                } else {
                                    (0.14f + 0.52f * intensity).coerceIn(0.14f, 0.72f)
                                }
                                if (intensity > 0.55f) {
                                    drawLine(
                                        color = ambientColor.copy(alpha = (intensity - 0.48f) * 0.42f),
                                        start = startPt,
                                        end = endPt,
                                        strokeWidth = glowStrokePx,
                                        cap = StrokeCap.Round
                                    )
                                }
                                drawLine(
                                    color = peakTint.copy(alpha = barAlpha),
                                    start = startPt,
                                    end = endPt,
                                    strokeWidth = baseStrokePx + intensity * extraStrokePx,
                                    cap = StrokeCap.Round
                                )
                            }

                            drawCircle(
                                color = Color.White.copy(alpha = 0.08f),
                                radius = arcRadius,
                                center = center,
                                style = trackRingStroke
                            )
                            val sweepAngle = smoothArcProgress * 360f
                            if (sweepAngle > 0.4f) {
                                drawArc(
                                    brush = arcBrush,
                                    startAngle = -90f,
                                    sweepAngle = sweepAngle,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = activeArcStroke
                                )
                            }
                            val thumbRad = (sweepAngle - 90f) * (PI / 180.0)
                            val thumbPos = Offset(
                                center.x + (arcRadius * cos(thumbRad)).toFloat(),
                                center.y + (arcRadius * sin(thumbRad)).toFloat()
                            )
                            drawCircle(
                                color = arcBrightColor.copy(alpha = if (draggingSeek) 0.38f else 0.24f),
                                radius = (if (draggingSeek) 14.dp else 9.dp).toPx(),
                                center = thumbPos
                            )
                            drawCircle(
                                color = Color.White,
                                radius = (if (draggingSeek) 5.2.dp else 4.2.dp).toPx(),
                                center = thumbPos
                            )
                        }
                    }
            )

            val shiftProvider: () -> Float = remember {
                { (orbitShift.value + dragShiftState.floatValue).coerceIn(-1.25f, 1.25f) }
            }

            items.forEach { item ->
                key(item.stableKey) {
                    val incomingPriority = when {
                        movingDirection == 1 && (item.slot == 0 || item.slot == 1) -> 6f
                        movingDirection == -1 && (item.slot == 0 || item.slot == -1) -> 6f
                        else -> 0f
                    }
                    val sphereZ = 4f + (2f - abs(item.slot).coerceAtMost(2)) * 4f + incomingPriority
                    val onSphereClick: (() -> Unit)? = when (item.slot) {
                        -1 -> { { latestOnPrev() } }
                        1 -> { { latestOnNext() } }
                        else -> null
                    }

                    VinylPlanetSphere(
                        track = item.track,
                        slot = item.slot,
                        ambientColor = ambientColor,
                        isCenterActive = item.slot == 0,
                        rotationDegProvider = if (item.slot == 0) ({ rotationDegState.floatValue }) else ({ 0f }),
                        shiftProvider = shiftProvider,
                        centerPauseScaleState = centerPauseScaleState,
                        stagePx = stagePx,
                        onClick = onSphereClick,
                        modifier = Modifier
                            .size(centerDiscSize)
                            .zIndex(sphereZ)
                    )
                }
            }
        }
    }
}

@Composable
private fun VinylPlanetSphere(
    track: Track,
    slot: Int,
    ambientColor: Color,
    isCenterActive: Boolean,
    rotationDegProvider: () -> Float,
    shiftProvider: () -> Float,
    centerPauseScaleState: State<Float>,
    stagePx: Float,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val clickMod = if (onClick != null) {
        Modifier.bounceClick(pressedScale = 0.88f, onClick = onClick)
    } else {
        Modifier
    }
    val borderBrush = remember(ambientColor, isCenterActive) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isCenterActive) 0.34f else 0.48f),
                Color.White.copy(alpha = 0.10f),
                ambientColor.copy(alpha = 0.32f)
            )
        )
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val p = slot + shiftProvider()
                val absP = abs(p)
                if (absP > 1.98f) {
                    alpha = 0f
                    return@graphicsLayer
                }
                val tx: Float
                val ty: Float
                val sc: Float
                val al: Float
                if (absP <= 1f) {
                    val smoothU = absP * absP * (3f - 2f * absP)
                    tx = p * stagePx * 0.308f
                    ty = p * stagePx * 0.296f
                    val baseScale = 1.0f - 0.605f * smoothU
                    sc = if (isCenterActive) baseScale * centerPauseScaleState.value else baseScale
                    al = 1f
                } else {
                    val t = (absP - 1f).coerceIn(0f, 1f)
                    val baseAngleDeg = if (p > 0f) 43.8f else -136.2f
                    val angleRad = (baseAngleDeg - 42f * t) * (PI / 180.0)
                    val r = stagePx * (0.427f + 0.085f * t)
                    tx = (r * cos(angleRad)).toFloat()
                    ty = (r * sin(angleRad)).toFloat()
                    sc = (0.395f * (1f - 0.72f * t)).coerceAtLeast(0.05f)
                    al = (1f - t * 1.18f).coerceIn(0f, 1f)
                }
                translationX = tx
                translationY = ty
                scaleX = sc
                scaleY = sc
                rotationY = (-p * 24f).coerceIn(-36f, 36f)
                rotationX = (p * 15f).coerceIn(-24f, 24f)
                cameraDistance = 14f * density.density
                alpha = al
            }
            .then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val shadowCenter = Offset(size.width * 0.52f, size.height * 0.56f)
                    val shadowR = (size.minDimension * 0.56f).coerceAtLeast(1f)
                    val shadowBrush = Brush.radialGradient(
                        0.0f to Color.Black.copy(alpha = 0.72f),
                        0.74f to Color.Black.copy(alpha = 0.48f),
                        0.90f to ambientColor.copy(alpha = 0.22f),
                        1.0f to Color.Transparent,
                        center = shadowCenter,
                        radius = shadowR
                    )
                    onDrawBehind {
                        drawCircle(brush = shadowBrush, radius = shadowR, center = shadowCenter)
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(
                    width = if (isCenterActive) 1.3.dp else 1.1.dp,
                    brush = borderBrush,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            AlbumArtImage(
                albumArtUri = track.albumArtUri,
                seedId = track.id,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = rotationDegProvider()
                    },
                shape = CircleShape,
                sizePx = 440
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val c = Offset(w / 2f, h / 2f)
                        val maxR = (size.minDimension / 2f).coerceAtLeast(1f)
                        val sat = if (isCenterActive) 0f else 1f
                        val edgeDark = 0.62f + 0.22f * sat
                        val shadeBrush = Brush.radialGradient(
                            0.0f to Color.White.copy(alpha = 0.10f + 0.10f * sat),
                            0.45f to Color.Transparent,
                            0.76f to Color.Black.copy(alpha = 0.22f + 0.12f * sat),
                            0.93f to Color.Black.copy(alpha = edgeDark),
                            1.0f to Color.Black.copy(alpha = (edgeDark + 0.14f).coerceAtMost(0.92f)),
                            center = Offset(w * 0.35f, h * 0.30f),
                            radius = (maxR * 1.45f).coerceAtLeast(1f)
                        )
                        val sheenBrush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f), Color.Transparent)
                        )
                        val glossCenter = Offset(w * 0.30f, h * 0.24f)
                        val glossR = (maxR * (0.34f + 0.14f * sat)).coerceAtLeast(1f)
                        val glossBrush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f + 0.22f * sat),
                                Color.White.copy(alpha = 0.06f + 0.06f * sat),
                                Color.Transparent
                            ),
                            center = glossCenter,
                            radius = glossR
                        )
                        val rimBrush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                ambientColor.copy(alpha = 0.45f + 0.25f * sat),
                                Color.White.copy(alpha = 0.35f),
                                Color.Transparent
                            ),
                            start = Offset(w * 0.25f, h * 0.95f),
                            end = Offset(w * 0.96f, h * 0.28f)
                        )
                        val grooveStroke = Stroke(width = 0.75.dp.toPx())
                        val rimStroke = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        val holeStroke = Stroke(width = 1.dp.toPx())
                        val sheenWidth = 22.dp.toPx()
                        val grooveRadii = floatArrayOf(maxR * 0.86f, maxR * 0.78f, maxR * 0.70f, maxR * 0.60f, maxR * 0.48f)
                        val grooveAlpha = (0.065f * (1f - sat * 0.5f)).coerceAtLeast(0.025f)
                        val rimInset = 2.5.dp.toPx()
                        val rimSize = Size(w - rimInset * 2f, h - rimInset * 2f)

                        onDrawBehind {
                            drawCircle(brush = shadeBrush, radius = maxR, center = c)
                            for (gr in grooveRadii) {
                                drawCircle(Color.White.copy(alpha = grooveAlpha), gr, c, style = grooveStroke)
                            }
                            drawLine(sheenBrush, Offset(w * 0.20f, h * 0.10f), Offset(w * 0.80f, h * 0.90f), sheenWidth)
                            drawCircle(brush = glossBrush, radius = glossR, center = glossCenter)
                            drawArc(
                                brush = rimBrush,
                                startAngle = 15f,
                                sweepAngle = 92f,
                                useCenter = false,
                                topLeft = Offset(rimInset, rimInset),
                                size = rimSize,
                                style = rimStroke
                            )
                            val spindleAlpha = (1f - abs(slot + shiftProvider()) * 2.15f).coerceIn(0f, 1f)
                            if (spindleAlpha > 0.02f) {
                                val holeR = maxR * 0.072f
                                drawCircle(Color.White.copy(alpha = 0.18f * spindleAlpha), maxR * 0.145f, c, style = holeStroke)
                                drawCircle(Color(0xFF07090E).copy(alpha = spindleAlpha), holeR, c)
                                drawCircle(Color.White.copy(alpha = 0.32f * spindleAlpha), holeR, c, style = holeStroke)
                            }
                        }
                    }
            )
        }
    }
}
