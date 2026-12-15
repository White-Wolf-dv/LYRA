package com.lyra.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.lyra.player.data.model.Track
import com.lyra.player.ui.theme.LyraColors
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun OrbitalVinylStage(
    currentTrack: Track,
    previousTrack: Track?,
    nextTrack: Track?,
    isPlaying: Boolean,
    progressFraction: Float,
    ambientColor: Color,
    onSeekFraction: (Float) -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    stageSize: Dp = 316.dp
) {
    var rotationDegrees by remember(currentTrack.id) { mutableFloatStateOf(0f) }
    var isDraggingSeek by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progressFraction) }

    LaunchedEffect(progressFraction, isDraggingSeek) {
        if (!isDraggingSeek) {
            dragProgress = progressFraction.coerceIn(0f, 1f)
        }
    }

    // Zero-recomposition GPU rotation loop: only updates graphicsLayer draw phase
    LaunchedEffect(isPlaying, currentTrack.id) {
        if (isPlaying) {
            var lastNanos = withFrameNanos { it }
            while (isActive) {
                val now = withFrameNanos { it }
                val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.1f)
                lastNanos = now
                rotationDegrees = (rotationDegrees + dt * 26f) % 360f
            }
        }
    }

    val activeProgress = if (isDraggingSeek) dragProgress else progressFraction.coerceIn(0f, 1f)
    val vinylSize = stageSize * 0.68f
    val satelliteSize = stageSize * 0.21f

    Box(
        modifier = modifier.size(stageSize),
        contentAlignment = Alignment.Center
    ) {
        // Circular 96-tick track + glowing progress arc + draggable thumb
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(currentTrack.id) {
                    fun offsetToFraction(pos: Offset): Float? {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val dist = hypot(dx, dy)
                        val minR = size.width * 0.30f
                        val maxR = size.width * 0.52f
                        if (dist < minR || dist > maxR) return null
                        // 0f starts at top (-90 deg) and sweeps clockwise
                        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        val normalized = (angleDeg + 90f + 360f) % 360f
                        return (normalized / 360f).coerceIn(0f, 1f)
                    }

                    detectTapGestures { pos ->
                        offsetToFraction(pos)?.let { frac ->
                            dragProgress = frac
                            onSeekFraction(frac)
                        }
                    }
                }
                .pointerInput(currentTrack.id) {
                    fun posToFraction(pos: Offset): Float {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val angleDeg = Math.toDegrees(atan2((pos.y - cy).toDouble(), (pos.x - cx).toDouble())).toFloat()
                        val normalized = (angleDeg + 90f + 360f) % 360f
                        return (normalized / 360f).coerceIn(0f, 1f)
                    }

                    detectDragGestures(
                        onDragStart = { startPos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dist = hypot(startPos.x - cx, startPos.y - cy)
                            if (dist >= size.width * 0.28f) {
                                isDraggingSeek = true
                                dragProgress = posToFraction(startPos)
                            }
                        },
                        onDrag = { change, _ ->
                            if (isDraggingSeek) {
                                change.consume()
                                dragProgress = posToFraction(change.position)
                            }
                        },
                        onDragEnd = {
                            if (isDraggingSeek) {
                                isDraggingSeek = false
                                onSeekFraction(dragProgress)
                            }
                        },
                        onDragCancel = {
                            isDraggingSeek = false
                        }
                    )
                }
        ) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val tickOuterR = size.minDimension * 0.445f
            val tickInnerR = size.minDimension * 0.415f
            val arcRadius = size.minDimension * 0.468f

            // Subtle ambient outer halo behind the vinyl
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ambientColor.copy(alpha = 0.28f), Color.Transparent),
                    center = center,
                    radius = (size.minDimension * 0.50f).coerceAtLeast(1f)
                ),
                radius = (size.minDimension * 0.50f).coerceAtLeast(1f),
                center = center
            )

            // Outer faint guide orbit ring
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = arcRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // 96 precision tick marks around the vinyl circumference
            val totalTicks = 96
            for (i in 0 until totalTicks) {
                val frac = i.toFloat() / totalTicks
                val rad = ((frac * 360f) - 90f) * (PI / 180.0)
                val isPassed = frac <= activeProgress
                val isMajor = i % 8 == 0
                val inner = if (isMajor) tickInnerR - 3.dp.toPx() else tickInnerR
                val start = Offset(
                    center.x + (inner * cos(rad)).toFloat(),
                    center.y + (inner * sin(rad)).toFloat()
                )
                val end = Offset(
                    center.x + (tickOuterR * cos(rad)).toFloat(),
                    center.y + (tickOuterR * sin(rad)).toFloat()
                )
                drawLine(
                    color = if (isPassed) {
                        LyraColors.CobaltBright.copy(alpha = 0.72f)
                    } else {
                        Color.White.copy(alpha = if (isMajor) 0.22f else 0.12f)
                    },
                    start = start,
                    end = end,
                    strokeWidth = if (isMajor) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active progress arc
            val sweepAngle = activeProgress * 360f
            if (sweepAngle > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            LyraColors.CobaltDeep,
                            LyraColors.CobaltPrimary,
                            LyraColors.CobaltBright,
                            Color(0xFF93B4FF)
                        ),
                        center = center
                    ),
                    startAngle = -90f,
                    sweepAngle = sweepAngle,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Glowing draggable progress thumb knob
            val thumbRad = ((activeProgress * 360f) - 90f) * (PI / 180.0)
            val thumbPos = Offset(
                center.x + (arcRadius * cos(thumbRad)).toFloat(),
                center.y + (arcRadius * sin(thumbRad)).toFloat()
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(LyraColors.CobaltBright.copy(alpha = 0.65f), Color.Transparent),
                    center = thumbPos,
                    radius = (if (isDraggingSeek) 18.dp else 13.dp).toPx()
                ),
                radius = (if (isDraggingSeek) 18.dp else 13.dp).toPx(),
                center = thumbPos
            )
            drawCircle(
                color = LyraColors.CobaltPrimary,
                radius = (if (isDraggingSeek) 7.5.dp else 6.dp).toPx(),
                center = thumbPos
            )
            drawCircle(
                color = Color.White,
                radius = (if (isDraggingSeek) 4.dp else 3.2.dp).toPx(),
                center = thumbPos
            )
        }

        // Spinning Vinyl Disc (central album art with grooves & spindle hole)
        AnimatedContent(
            targetState = currentTrack,
            transitionSpec = {
                (fadeIn() + scaleIn(initialScale = 0.90f)) togetherWith (fadeOut() + scaleOut(targetScale = 0.90f))
            },
            label = "vinylTrackChange"
        ) { track ->
            Box(
                modifier = Modifier
                    .size(vinylSize)
                    .shadow(24.dp, CircleShape, ambientColor = ambientColor, spotColor = ambientColor)
                    .graphicsLayer {
                        rotationZ = rotationDegrees
                    }
                    .clip(CircleShape)
                    .border(1.5.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    seedId = track.id,
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    sizePx = 560
                )

                // Realistic vinyl grooves + specular light reflection + spindle hole
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val maxR = (size.minDimension / 2f).coerceAtLeast(1f)

                    // Dark edge vignette
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to Color.Transparent,
                            0.72f to Color.Transparent,
                            0.94f to Color.Black.copy(alpha = 0.42f),
                            1.0f to Color.Black.copy(alpha = 0.72f),
                            center = c,
                            radius = maxR
                        ),
                        radius = maxR,
                        center = c
                    )

                    // Subtle concentric vinyl grooves
                    val grooveSteps = listOf(0.88f, 0.80f, 0.72f, 0.64f, 0.56f, 0.46f)
                    grooveSteps.forEach { ratio ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.065f),
                            radius = maxR * ratio,
                            center = c,
                            style = Stroke(width = 0.8.dp.toPx())
                        )
                    }

                    // Subtle diagonal vinyl sheen
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.16f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.2f, size.height * 0.12f),
                        end = Offset(size.width * 0.8f, size.height * 0.88f),
                        strokeWidth = 22.dp.toPx()
                    )

                    // Inner vinyl label ring & spindle hole
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.45f),
                        radius = maxR * 0.14f,
                        center = c,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF0A0C12),
                        radius = maxR * 0.085f,
                        center = c
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.25f),
                        radius = maxR * 0.085f,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }

        // Previous Track Orbital Satellite (Top-Left at ~ -135 deg)
        if (previousTrack != null) {
            Box(
                modifier = Modifier
                    .offset {
                        val r = (stageSize.toPx() * 0.415f)
                        val rad = Math.toRadians(-136.0)
                        IntOffset((r * cos(rad)).roundToInt(), (r * sin(rad)).roundToInt())
                    }
                    .size(satelliteSize)
                    .shadow(14.dp, CircleShape)
                    .clip(CircleShape)
                    .border(1.2.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onPreviousClick)
            ) {
                AlbumArtImage(
                    albumArtUri = previousTrack.albumArtUri,
                    seedId = previousTrack.id,
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    sizePx = 180
                )
            }
        }

        // Next Track Orbital Satellite (Bottom-Right at ~ +42 deg)
        if (nextTrack != null) {
            Box(
                modifier = Modifier
                    .offset {
                        val r = (stageSize.toPx() * 0.415f)
                        val rad = Math.toRadians(42.0)
                        IntOffset((r * cos(rad)).roundToInt(), (r * sin(rad)).roundToInt())
                    }
                    .size(satelliteSize)
                    .shadow(14.dp, CircleShape)
                    .clip(CircleShape)
                    .border(1.2.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable(onClick = onNextClick)
            ) {
                AlbumArtImage(
                    albumArtUri = nextTrack.albumArtUri,
                    seedId = nextTrack.id,
                    modifier = Modifier.fillMaxSize(),
                    shape = CircleShape,
                    sizePx = 180
                )
            }
        }
    }
}
