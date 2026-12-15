package com.lyra.player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.EqPreset
import com.lyra.player.data.model.EqualizerState
import com.lyra.player.playback.LyraAudioEngine
import com.lyra.player.ui.theme.LyraColors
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

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Preset Selector Pill Strip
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
                    .background(Color(0xFF10131D))
                    .border(1.dp, LyraColors.GlassStroke, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                EqPreset.entries.forEach { preset ->
                    val selected = eqState.preset == preset
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) Color(0xFF23293E) else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) LyraColors.GlassStrokeBright else Color.Transparent,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectPreset(preset) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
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

        // 10-Band Interactive Cubic Bezier Equalizer + Reactive Spectrum Bars
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0B0E17))
                .border(1.dp, LyraColors.GlassStroke, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            BezierEqualizerCanvas(
                bandGainsDb = eqState.bandGainsDb,
                isPlaying = isPlaying,
                activeBandIndex = activeBandIndex,
                onActiveBandChanged = { activeBandIndex = it },
                onBandGainChanged = onUpdateBand,
                modifier = Modifier.fillMaxSize()
            )

            // Floating live dB readout badge when user drags a frequency point
            if (activeBandIndex in 0 until LyraAudioEngine.BAND_COUNT) {
                val freqLabel = LyraAudioEngine.BAND_LABELS[activeBandIndex]
                val gainVal = eqState.bandGainsDb.getOrElse(activeBandIndex) { 0f }
                val sign = if (gainVal >= 0f) "+" else ""
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xE6151C30))
                        .border(1.dp, LyraColors.CobaltBright.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "$freqLabel · $sign${"%.1f".format(gainVal)} dB",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Bottom 3 Studio Control Cards: Bass Knob | Treble Knob | Spatial Audio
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

@Composable
private fun BezierEqualizerCanvas(
    bandGainsDb: List<Float>,
    isPlaying: Boolean,
    activeBandIndex: Int,
    onActiveBandChanged: (Int) -> Unit,
    onBandGainChanged: (Int, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "spectrumPhase")
    val animPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "phase"
    )

    Column(modifier = modifier) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Y-axis dB scale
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

            // Interactive Bezier curve & spectrum canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(bandGainsDb) {
                        fun updateFromOffset(pos: Offset) {
                            val padX = 12.dp.toPx()
                            val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                            val usableH = size.height.toFloat().coerceAtLeast(1f)
                            val ratioX = ((pos.x - padX) / usableW).coerceIn(0f, 1f)
                            val bandIdx = (ratioX * (LyraAudioEngine.BAND_COUNT - 1)).roundToInt()
                                .coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                            val gain = (1f - (pos.y / usableH).coerceIn(0f, 1f)) * 24f - 12f
                            onActiveBandChanged(bandIdx)
                            onBandGainChanged(bandIdx, gain)
                        }

                        detectTapGestures { offset ->
                            updateFromOffset(offset)
                            onActiveBandChanged(-1)
                        }
                    }
                    .pointerInput(bandGainsDb) {
                        var draggedBand = -1
                        detectDragGestures(
                            onDragStart = { start ->
                                val padX = 12.dp.toPx()
                                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                                val ratioX = ((start.x - padX) / usableW).coerceIn(0f, 1f)
                                draggedBand = (ratioX * (LyraAudioEngine.BAND_COUNT - 1)).roundToInt()
                                    .coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                                onActiveBandChanged(draggedBand)
                            },
                            onDrag = { change, _ ->
                                if (draggedBand >= 0) {
                                    change.consume()
                                    val usableH = size.height.toFloat().coerceAtLeast(1f)
                                    val gain = (1f - (change.position.y / usableH).coerceIn(0f, 1f)) * 24f - 12f
                                    onBandGainChanged(draggedBand, gain)
                                }
                            },
                            onDragEnd = {
                                draggedBand = -1
                                onActiveBandChanged(-1)
                            },
                            onDragCancel = {
                                draggedBand = -1
                                onActiveBandChanged(-1)
                            }
                        )
                    }
            ) {
                val padX = 12.dp.toPx()
                val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                val h = size.height
                val midY = h / 2f

                // Horizontal reference grid lines (+12, 0, -12)
                val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, h * 0.08f),
                    end = Offset(size.width, h * 0.08f),
                    strokeWidth = 1f,
                    pathEffect = dashEffect
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.14f),
                    start = Offset(0f, midY),
                    end = Offset(size.width, midY),
                    strokeWidth = 1.2f,
                    pathEffect = dashEffect
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.06f),
                    start = Offset(0f, h * 0.92f),
                    end = Offset(size.width, h * 0.92f),
                    strokeWidth = 1f,
                    pathEffect = dashEffect
                )

                // Background reactive spectrum bars (36 bars shaped by EQ band curve)
                val barCount = 36
                val barStep = size.width / barCount
                val barWidth = (barStep * 0.56f).coerceAtLeast(2.dp.toPx())
                for (b in 0 until barCount) {
                    val normX = b.toFloat() / (barCount - 1)
                    val bandFloat = normX * (LyraAudioEngine.BAND_COUNT - 1)
                    val lo = bandFloat.toInt().coerceIn(0, LyraAudioEngine.BAND_COUNT - 1)
                    val hi = (lo + 1).coerceAtMost(LyraAudioEngine.BAND_COUNT - 1)
                    val frac = bandFloat - lo
                    val interpolatedGain = bandGainsDb.getOrElse(lo) { 0f } * (1f - frac) +
                        bandGainsDb.getOrElse(hi) { 0f } * frac
                    val eqWeight = ((interpolatedGain + 12f) / 24f).coerceIn(0.12f, 1f)

                    val liveMotion = if (isPlaying) {
                        val wave1 = sin(animPhase * 1.4f + b * 0.52f)
                        val wave2 = cos(animPhase * 2.3f - b * 0.31f)
                        0.55f + 0.45f * abs(wave1 * 0.65f + wave2 * 0.35f)
                    } else {
                        0.30f
                    }
                    val barH = (h * 0.84f * eqWeight * liveMotion).coerceAtLeast(4.dp.toPx())
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                LyraColors.CobaltPrimary.copy(alpha = 0.34f),
                                LyraColors.CobaltDeep.copy(alpha = 0.08f)
                            ),
                            startY = h - barH,
                            endY = h
                        ),
                        topLeft = Offset(b * barStep + (barStep - barWidth) / 2f, h - barH),
                        size = Size(barWidth, barH),
                        cornerRadius = CornerRadius(barWidth / 2f)
                    )
                }

                // Compute 10 EQ control points
                val points = List(LyraAudioEngine.BAND_COUNT) { idx ->
                    val x = padX + (idx.toFloat() / (LyraAudioEngine.BAND_COUNT - 1)) * usableW
                    val gain = bandGainsDb.getOrElse(idx) { 0f }.coerceIn(-12f, 12f)
                    val y = h * (0.08f + ((12f - gain) / 24f) * 0.84f)
                    Offset(x, y)
                }

                // Smooth Cubic Bezier curve + translucent blue fill underneath
                val curvePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (i in 0 until points.lastIndex) {
                        val p0 = points[i]
                        val p1 = points[i + 1]
                        val midX = (p0.x + p1.x) / 2f
                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    }
                }

                val fillPath = Path().apply {
                    addPath(curvePath)
                    lineTo(points.last().x, h)
                    lineTo(points.first().x, h)
                    close()
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            LyraColors.CobaltPrimary.copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )

                // Outer glow stroke + crisp core stroke
                drawPath(
                    path = curvePath,
                    color = LyraColors.CobaltGlow,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawPath(
                    path = curvePath,
                    color = LyraColors.CobaltBright,
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                )

                // Frequency nodes
                points.forEachIndexed { idx, pt ->
                    val isActive = idx == activeBandIndex
                    if (isActive) {
                        drawCircle(
                            color = LyraColors.CobaltBright.copy(alpha = 0.25f),
                            radius = 15.dp.toPx(),
                            center = pt
                        )
                    }
                    drawCircle(
                        color = LyraColors.CobaltPrimary,
                        radius = (if (isActive) 6.5.dp else 4.8.dp).toPx(),
                        center = pt
                    )
                    drawCircle(
                        color = Color.White,
                        radius = (if (isActive) 3.4.dp else 2.4.dp).toPx(),
                        center = pt
                    )
                }
            }
        }

        // X-axis frequency labels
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
    val shape = RoundedCornerShape(16.dp)
    val rounded = valueDb.roundToInt()
    val formatted = if (rounded > 0) "+$rounded" else "$rounded"

    Row(
        modifier = modifier
            .clip(shape)
            .background(Color(0xFF0E121D))
            .border(BorderStroke(1.dp, LyraColors.GlassStroke), shape)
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

        // Interactive Rotary Knob (vertical drag gives ultra-precise mobile control)
        Canvas(
            modifier = Modifier
                .size(54.dp)
                .pointerInput(valueDb) {
                    var current = valueDb
                    detectDragGestures(
                        onDragStart = { current = valueDb },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            // Drag up increases dB, drag down decreases dB
                            current = (current - dragAmount.y * 0.08f).coerceIn(-12f, 12f)
                            onValueChange(current)
                        }
                    )
                }
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val ringR = size.minDimension * 0.44f
            val knobR = size.minDimension * 0.34f

            // Background arc (270 degrees, gap at bottom)
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = Offset(c.x - ringR, c.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )

            // Active cobalt value arc from center (0 dB = 270 deg top)
            val fraction = ((valueDb + 12f) / 24f).coerceIn(0f, 1f)
            val activeSweep = fraction * 270f
            drawArc(
                color = LyraColors.CobaltBright,
                startAngle = 135f,
                sweepAngle = activeSweep,
                useCenter = false,
                topLeft = Offset(c.x - ringR, c.y - ringR),
                size = Size(ringR * 2f, ringR * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Dark metallic knob cap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF232B42), Color(0xFF101420)),
                    center = Offset(c.x - 4f, c.y - 4f),
                    radius = knobR * 1.4f
                ),
                radius = knobR,
                center = c
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = knobR,
                center = c,
                style = Stroke(width = 1.dp.toPx())
            )

            // Indicator dot on knob cap
            val pointerAngleRad = Math.toRadians((135.0 + activeSweep))
            val dotR = knobR * 0.62f
            val dotPos = Offset(
                c.x + (dotR * cos(pointerAngleRad)).toFloat(),
                c.y + (dotR * sin(pointerAngleRad)).toFloat()
            )
            drawCircle(
                color = LyraColors.CobaltBright,
                radius = 3.dp.toPx(),
                center = dotPos
            )
        }
    }
}

@Composable
private fun SpatialAudioCard(
    enabled: Boolean,
    statusText: String,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (enabled) {
                    Brush.linearGradient(listOf(Color(0xFF162040), Color(0xFF0E1322)))
                } else {
                    Brush.linearGradient(listOf(Color(0xFF0E121D), Color(0xFF0E121D)))
                }
            )
            .border(
                width = 1.dp,
                color = if (enabled) LyraColors.CobaltBright.copy(alpha = 0.45f) else LyraColors.GlassStroke,
                shape = shape
            )
            .clickable { onToggle(!enabled) }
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
                        .background(if (enabled) LyraColors.CobaltPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f)),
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
