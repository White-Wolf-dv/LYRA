package com.lyra.player.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.EqPreset
import com.lyra.player.data.model.EqualizerState
import com.lyra.player.playback.LyraAudioEngine
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import com.lyra.player.ui.theme.bounceClick
import com.lyra.player.ui.theme.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun StudioEqualizerPanel(
    eqState: EqualizerState,
    isPlaying: Boolean,
    onSelectPreset: (EqPreset) -> Unit,
    onUpdateBand: (Int, Float) -> Unit,
    onUpdateBass: (Float) -> Unit,
    onUpdateTreble: (Float) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeBandIndex by remember { mutableIntStateOf(-1) }
    val haptic = LocalHapticFeedback.current

    val animatedBandStates: List<State<Float>> = List(LyraAudioEngine.BAND_COUNT) { idx ->
        val raw = eqState.bandGainsDb.getOrElse(idx) { 0f }
        animateFloatAsState(
            targetValue = raw,
            animationSpec = if (activeBandIndex == idx) {
                tween(durationMillis = 16)
            } else {
                spring(
                    dampingRatio = 0.72f,
                    stiffness = 280f + idx * 14f
                )
            },
            label = "eqBand_$idx"
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Equalizer",
                        color = LyraColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${eqState.preset.displayName} · Studio DSP",
                        color = LyraColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF0F1320))
                        .border(1.dp, LyraColors.GlassStroke, RoundedCornerShape(14.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    EqPreset.entries.forEach { preset ->
                        val selected = eqState.preset == preset
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) Color(0xFF252E4A) else Color.Transparent,
                            animationSpec = LyraMotion.smoothTween(200),
                            label = "presetBg"
                        )
                        val pillBorder by animateColorAsState(
                            targetValue = if (selected) LyraColors.CobaltBright.copy(alpha = 0.55f) else Color.Transparent,
                            animationSpec = LyraMotion.smoothTween(200),
                            label = "presetBorder"
                        )
                        Box(
                            modifier = Modifier
                                .bounceClick(pressedScale = 0.92f) { onSelectPreset(preset) }
                                .clip(RoundedCornerShape(10.dp))
                                .background(pillBg)
                                .border(width = 1.dp, color = pillBorder, shape = RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = preset.displayName,
                                color = if (selected) Color.White else LyraColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0A0E18))
                    .border(1.dp, LyraColors.GlassRimBrush, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BezierEqualizerCanvas(
                    bandGainStates = animatedBandStates,
                    isPlaying = isPlaying,
                    activeBandIndex = activeBandIndex,
                    onActiveBandChanged = { idx ->
                        if (idx >= 0 && idx != activeBandIndex) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        activeBandIndex = idx
                    },
                    onBandGainChanged = onUpdateBand,
                    modifier = Modifier.fillMaxSize()
                )

                AnimatedVisibility(
                    visible = activeBandIndex in 0 until LyraAudioEngine.BAND_COUNT,
                    enter = fadeIn(tween(110)) + scaleIn(initialScale = 0.88f),
                    exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.88f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    val safeIdx = activeBandIndex.coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                    val freqLabel = LyraAudioEngine.BAND_LABELS[safeIdx]
                    val gainVal = eqState.bandGainsDb.getOrElse(safeIdx) { 0f }
                    val sign = if (gainVal >= 0f) "+" else ""
                    val gainFormatted = "%.1f".format(gainVal)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xEE151E36))
                            .border(1.dp, LyraColors.CobaltBright.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "$freqLabel · $sign$gainFormatted dB",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(86.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RotaryToneCard(
                    label = "Bass",
                    valueDb = eqState.bassDb,
                    onValueChange = onUpdateBass,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                RotaryToneCard(
                    label = "Treble",
                    valueDb = eqState.trebleDb,
                    onValueChange = onUpdateTreble,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                SpatialAudioCard(
                    enabled = eqState.spatialAudioEnabled,
                    statusText = eqState.spatialStatusText,
                    onToggle = onToggleSpatial,
                    modifier = Modifier.weight(1.18f).fillMaxHeight()
                )
            }
        }
    }
}

@Composable
private fun BezierEqualizerCanvas(
    bandGainStates: List<State<Float>>,
    isPlaying: Boolean,
    activeBandIndex: Int,
    onActiveBandChanged: (Int) -> Unit,
    onBandGainChanged: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val latestOnActiveBandChanged by rememberUpdatedState(onActiveBandChanged)
    val latestOnBandGainChanged by rememberUpdatedState(onBandGainChanged)

    val animPhaseState = if (isPlaying && !reducedMotion) {
        val transition = rememberInfiniteTransition(label = "spectrumPhase")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
            label = "phase"
        )
    } else {
        null
    }

    val curvePath = remember { Path() }
    val fillPath = remember { Path() }
    val points = remember { Array(LyraAudioEngine.BAND_COUNT) { Offset.Zero } }

    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("+12", color = LyraColors.TextMuted, fontSize = 9.sp)
                Text("0", color = LyraColors.TextMuted, fontSize = 9.sp)
                Text("-12", color = LyraColors.TextMuted, fontSize = 9.sp)
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        fun updateFromOffset(pos: Offset) {
                            val padX = 12.dp.toPx()
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val usableH = size.height.toFloat().coerceAtLeast(1f)
                            val ratioX = ((pos.x - padX) / usableW).coerceIn(0f, 1f)
                            val bandIdx = (ratioX * (LyraAudioEngine.BAND_COUNT - 1)).roundToInt()
                                .coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                            val gain = (1f - (pos.y / usableH).coerceIn(0f, 1f)) * 24f - 12f
                            latestOnActiveBandChanged(bandIdx)
                            latestOnBandGainChanged(bandIdx, gain)
                        }
                        detectTapGestures { offset ->
                            updateFromOffset(offset)
                            latestOnActiveBandChanged(-1)
                        }
                    }
                    .pointerInput(Unit) {
                        var draggedBand = -1
                        detectDragGestures(
                            onDragStart = { start ->
                                val padX = 12.dp.toPx()
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val ratioX = ((start.x - padX) / usableW).coerceIn(0f, 1f)
                                draggedBand = (ratioX * (LyraAudioEngine.BAND_COUNT - 1)).roundToInt()
                                    .coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                                latestOnActiveBandChanged(draggedBand)
                            },
                            onDrag = { change, _ ->
                                if (draggedBand >= 0) {
                                    change.consume()
                                    val usableH = size.height.toFloat().coerceAtLeast(1f)
                                    val gain = (1f - (change.position.y / usableH).coerceIn(0f, 1f)) * 24f - 12f
                                    latestOnBandGainChanged(draggedBand, gain)
                                }
                            },
                            onDragEnd = {
                                draggedBand = -1
                                latestOnActiveBandChanged(-1)
                            },
                            onDragCancel = {
                                draggedBand = -1
                                latestOnActiveBandChanged(-1)
                            }
                        )
                    }
                    .drawWithCache {
                        val padX = 12.dp.toPx()
                        val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                        val h = size.height
                        val midY = h / 2f
                        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                        val barCount = 36
                        val barStep = size.width / barCount
                        val barWidth = (barStep * 0.56f).coerceAtLeast(2.dp.toPx())
                        val barRadius = CornerRadius(barWidth / 2f)
                        val minBarH = 4.dp.toPx()

                        val barBrush = Brush.verticalGradient(
                            colors = listOf(
                                LyraColors.CobaltPrimary.copy(alpha = 0.36f),
                                LyraColors.CobaltDeep.copy(alpha = 0.05f)
                            ),
                            startY = h * 0.16f,
                            endY = h
                        )
                        val fillBrush = Brush.verticalGradient(
                            colors = listOf(
                                LyraColors.CobaltPrimary.copy(alpha = 0.30f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h
                        )
                        val glowStroke = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
                        val lineStroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                        val activeHaloR = 16.dp.toPx()
                        val activeDotR = 6.5.dp.toPx()
                        val normalDotR = 4.8.dp.toPx()
                        val activeInnerR = 3.4.dp.toPx()
                        val normalInnerR = 2.4.dp.toPx()

                        onDrawBehind {
                            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, h * 0.08f), Offset(size.width, h * 0.08f), 1f, pathEffect = dashEffect)
                            drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, midY), Offset(size.width, midY), 1.2f, pathEffect = dashEffect)
                            drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, h * 0.92f), Offset(size.width, h * 0.92f), 1f, pathEffect = dashEffect)

                            val phase = animPhaseState?.value ?: 0f
                            val isLive = animPhaseState != null

                            for (b in 0 until barCount) {
                                val normX = b.toFloat() / (barCount - 1)
                                val bandFloat = normX * (LyraAudioEngine.BAND_COUNT - 1)
                                val lo = bandFloat.toInt().coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                                val hi = (lo + 1).coerceAtMost(LyraAudioEngine.BAND_COUNT - 1)
                                val frac = bandFloat - lo
                                val loGain = bandGainStates.getOrNull(lo)?.value ?: 0f
                                val hiGain = bandGainStates.getOrNull(hi)?.value ?: 0f
                                val interpolatedGain = loGain * (1f - frac) + hiGain * frac
                                val eqWeight = ((interpolatedGain + 12f) / 24f).coerceIn(0.12f, 1f)
                                val liveMotion = if (isLive) {
                                    val wave1 = sin(phase * 1.4f + b * 0.52f)
                                    val wave2 = cos(phase * 2.3f - b * 0.31f)
                                    0.55f + 0.45f * abs(wave1 * 0.65f + wave2 * 0.35f)
                                } else {
                                    0.30f
                                }
                                val barH = (h * 0.84f * eqWeight * liveMotion).coerceAtLeast(minBarH)
                                drawRoundRect(
                                    brush = barBrush,
                                    topLeft = Offset(b * barStep + (barStep - barWidth) / 2f, h - barH),
                                    size = Size(barWidth, barH),
                                    cornerRadius = barRadius
                                )
                            }

                            for (idx in 0 until LyraAudioEngine.BAND_COUNT) {
                                val x = padX + (idx.toFloat() / (LyraAudioEngine.BAND_COUNT - 1)) * usableW
                                val gain = (bandGainStates.getOrNull(idx)?.value ?: 0f).coerceIn(-12f, 12f)
                                val y = h * (0.08f + ((12f - gain) / 24f) * 0.84f)
                                points[idx] = Offset(x, y)
                            }

                            curvePath.rewind()
                            curvePath.moveTo(points[0].x, points[0].y)
                            for (i in 0 until LyraAudioEngine.BAND_COUNT - 1) {
                                val p0 = points[i]
                                val p1 = points[i + 1]
                                val midX = (p0.x + p1.x) / 2f
                                curvePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                            }

                            fillPath.rewind()
                            fillPath.addPath(curvePath)
                            fillPath.lineTo(points[LyraAudioEngine.BAND_COUNT - 1].x, h)
                            fillPath.lineTo(points[0].x, h)
                            fillPath.close()

                            drawPath(path = fillPath, brush = fillBrush)
                            drawPath(path = curvePath, color = LyraColors.CobaltGlow, style = glowStroke)
                            drawPath(path = curvePath, color = LyraColors.CobaltBright, style = lineStroke)

                            for (idx in 0 until LyraAudioEngine.BAND_COUNT) {
                                val pt = points[idx]
                                val isActive = idx == activeBandIndex
                                if (isActive) {
                                    drawCircle(
                                        color = LyraColors.CobaltBright.copy(alpha = 0.28f),
                                        radius = activeHaloR,
                                        center = pt
                                    )
                                }
                                drawCircle(
                                    color = LyraColors.CobaltPrimary,
                                    radius = if (isActive) activeDotR else normalDotR,
                                    center = pt
                                )
                                drawCircle(
                                    color = Color.White,
                                    radius = if (isActive) activeInnerR else normalInnerR,
                                    center = pt
                                )
                            }
                        }
                    }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 6.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            LyraAudioEngine.BAND_LABELS.forEachIndexed { idx, label ->
                Text(
                    text = label,
                    color = if (idx == activeBandIndex) LyraColors.CobaltBright else LyraColors.TextMuted,
                    fontSize = 9.sp,
                    fontWeight = if (idx == activeBandIndex) FontWeight.Bold else FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun RotaryToneCard(
    label: String,
    valueDb: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val latestValueDb by rememberUpdatedState(valueDb)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    val shape = remember { RoundedCornerShape(16.dp) }
    val animatedDbState = animateFloatAsState(
        targetValue = valueDb,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 420f),
        label = "rotary_$label"
    )
    val rounded = valueDb.roundToInt()
    val formatted = if (rounded > 0) "+$rounded" else "$rounded"

    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0E1320))
            .border(BorderStroke(1.dp, LyraColors.GlassRimBrush), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxHeight()) {
            Text(
                text = label,
                color = LyraColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            Column {
                Text(
                    text = formatted,
                    color = LyraColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "dB",
                    color = LyraColors.TextMuted,
                    fontSize = 10.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .size(54.dp)
                .pointerInput(Unit) {
                    var current = 0f
                    var lastInt = 0
                    detectDragGestures(
                        onDragStart = {
                            current = latestValueDb
                            lastInt = current.roundToInt()
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            current = (current - dragAmount.y * 0.08f).coerceIn(-12f, 12f)
                            val newInt = current.roundToInt()
                            if (newInt == 0 && lastInt != 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (newInt != lastInt && newInt % 2 == 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            lastInt = newInt
                            latestOnValueChange(current)
                        }
                    )
                }
                .drawWithCache {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val ringR = size.minDimension * 0.44f
                    val knobR = size.minDimension * 0.34f
                    val ringTopLeft = Offset(c.x - ringR, c.y - ringR)
                    val ringSize = Size(ringR * 2f, ringR * 2f)
                    val trackStroke = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    val activeStroke = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                    val knobBorderStroke = Stroke(width = 1.dp.toPx())
                    val knobBrush = Brush.radialGradient(
                        colors = listOf(Color(0xFF26304A), Color(0xFF101420)),
                        center = Offset(c.x - 4f, c.y - 4f),
                        radius = (knobR * 1.4f).coerceAtLeast(1f)
                    )
                    val dotR = knobR * 0.62f
                    val dotSize = 3.dp.toPx()

                    onDrawBehind {
                        drawArc(
                            color = Color.White.copy(alpha = 0.11f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = trackStroke
                        )
                        val fraction = ((animatedDbState.value + 12f) / 24f).coerceIn(0f, 1f)
                        val activeSweep = fraction * 270f
                        drawArc(
                            color = LyraColors.CobaltBright,
                            startAngle = 135f,
                            sweepAngle = activeSweep,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = activeStroke
                        )
                        drawCircle(brush = knobBrush, radius = knobR, center = c)
                        drawCircle(color = Color.White.copy(alpha = 0.16f), radius = knobR, center = c, style = knobBorderStroke)
                        val pointerAngleRad = Math.toRadians(135.0 + activeSweep)
                        val dotPos = Offset(
                            c.x + (dotR * cos(pointerAngleRad)).toFloat(),
                            c.y + (dotR * sin(pointerAngleRad)).toFloat()
                        )
                        drawCircle(color = LyraColors.CobaltBright, radius = dotSize, center = dotPos)
                    }
                }
        )
    }
}

@Composable
private fun SpatialAudioCard(
    enabled: Boolean,
    statusText: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(16.dp) }
    val borderColor by animateColorAsState(
        targetValue = if (enabled) LyraColors.CobaltBright.copy(alpha = 0.55f) else LyraColors.GlassStroke,
        animationSpec = LyraMotion.smoothTween(240),
        label = "spatialBorder"
    )
    Box(
        modifier = modifier
            .bounceClick(pressedScale = 0.96f) { onToggle(!enabled) }
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.linearGradient(listOf(Color(0xFF182448), Color(0xFF0E1426)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF0E1320), Color(0xFF0E1320)))
                }
            )
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (enabled) LyraColors.CobaltPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.06f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SurroundSound,
                        contentDescription = "Spatial Audio",
                        tint = if (enabled) LyraColors.CobaltBright else LyraColors.TextSecondary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = LyraColors.CobaltPrimary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFF262D42),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
            }
            Column {
                Text(
                    text = "Spatial Audio",
                    color = LyraColors.TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = statusText,
                    color = if (enabled) LyraColors.CobaltBright else LyraColors.TextMuted,
                    fontSize = 10.sp
                )
            }
        }
    }
}
