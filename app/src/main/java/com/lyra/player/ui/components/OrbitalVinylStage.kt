package com.lyra.player.ui.components

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class OrbitalSphereItem(
    val slot: Int, // -2 = far prev, -1 = prev, 0 = current, +1 = next, +2 = far next
    val track: Track
)

@Composable
fun OrbitalVinylStage(
    currentTrack: Track,
    previousTrack: Track?,
    nextTrack: Track?,
    previous2Track: Track? = null,
    next2Track: Track? = null,
    isPlaying: Boolean,
    progressFraction: Float,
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

    // چرخش نرم صفحه وینیل مرکزی با اینرسی واقعی
    var rotationDegrees by remember(currentTrack.id) { mutableFloatStateOf(0f) }
    var angularVelocity by remember(currentTrack.id) { mutableFloatStateOf(0f) }

    // وضعیت Seek دایره‌ای و درگ مداری کره‌ها
    var isDraggingSeek by remember { mutableStateOf(false) }
    var isDraggingOrbit by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(progressFraction) }
    var lastHapticStep by remember { mutableIntStateOf(-1) }

    // شیفت پیوسته مداری (-1 تا +1) برای حرکت یکپارچه هر ۴ کره روی محور مورب
    val orbitShift = remember { Animatable(0f) }
    var dragShift by remember { mutableFloatStateOf(0f) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    var pendingDragCarry by remember { mutableFloatStateOf(0f) }
    var lastTransitionDir by remember { mutableIntStateOf(0) } // +1 = رفتن به آهنگ بعدی، -1 = قبلی

    var lastTrackId by remember { mutableStateOf(currentTrack.id) }
    var lastPrevId by remember { mutableStateOf(previousTrack?.id) }
    var lastNextId by remember { mutableStateOf(nextTrack?.id) }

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
            lastTransitionDir = when {
                isGoingNext -> 1
                isGoingPrev -> -1
                else -> 1
            }
            pendingDragCarry = 0f
            dragShift = 0f
            dragVelocity = 0f

            lastTrackId = currentTrack.id
            lastPrevId = previousTrack?.id
            lastNextId = nextTrack?.id

            if (!reducedMotion && abs(startFrom) > 0.01f) {
                orbitShift.snapTo(startFrom)
                orbitShift.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = 220f
                    )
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

    LaunchedEffect(progressFraction, isDraggingSeek) {
        if (!isDraggingSeek) {
            dragProgress = progressFraction.coerceIn(0f, 1f)
        }
    }

    // انیمیشن نرم برگشت رینگ پیشرفت هنگام عوض شدن آهنگ (مثل ویدیو)
    val smoothArcProgress by animateFloatAsState(
        targetValue = if (isDraggingSeek) dragProgress else progressFraction.coerceIn(0f, 1f),
        animationSpec = if (isDraggingSeek) tween(16) else tween(340, easing = LyraMotion.SmoothEase),
        label = "smoothArcProgress"
    )

    // چرخش با اینرسی برای دیسک مرکزی
    LaunchedEffect(isPlaying, currentTrack.id, reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        val targetVelocity = if (isPlaying) 24f else 0f
        var lastNanos = withFrameNanos { it }
        while (isActive) {
            val now = withFrameNanos { it }
            val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
            lastNanos = now

            val lerpSpeed = if (isPlaying) 3.4f else 4.2f
            angularVelocity += (targetVelocity - angularVelocity) * (dt * lerpSpeed).coerceIn(0f, 1f)
            if (!isPlaying && angularVelocity < 0.08f) {
                angularVelocity = 0f
                break
            }
            rotationDegrees = (rotationDegrees + dt * angularVelocity) % 360f
        }
    }

    // فاز زمان زنده برای اکولایزر شعاعی دورتادور دایره مرکزی
    val liveTransition = rememberInfiniteTransition(label = "radialEqLive")
    val eqPhase by liveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhase"
    )
    val eqPhaseSlow by liveTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(3700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "eqPhaseSlow"
    )
    val auraBreath by liveTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auraBreath"
    )

    val playEnergy by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0.08f,
        animationSpec = LyraMotion.gentleSpring(),
        label = "radialEqEnergy"
    )
    val centerPauseScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.965f,
        animationSpec = LyraMotion.expressiveSpring(),
        label = "centerPauseScale"
    )

    val effectiveShift = (orbitShift.value + dragShift).coerceIn(-1.25f, 1.25f)
    val instantSpeed = if (reducedMotion) {
        0f
    } else {
        (abs(orbitShift.velocity) + abs(dragVelocity)).coerceIn(0f, 10f)
    }

    val stagePx = with(density) { stageSize.toPx() }
    val centerDiscSize = stageSize * 0.605f

    // لیست هر ۵ اسلات (۴ تای همزمان هنگام جابه‌جایی دیده می‌شوند، دقیقاً شبیه ویدیو)
    val items = remember(currentTrack, previousTrack, nextTrack, previous2Track, next2Track) {
        buildList {
            if (previous2Track != null) add(OrbitalSphereItem(-2, previous2Track))
            if (previousTrack != null) add(OrbitalSphereItem(-1, previousTrack))
            add(OrbitalSphereItem(0, currentTrack))
            if (nextTrack != null) add(OrbitalSphereItem(1, nextTrack))
            if (next2Track != null) add(OrbitalSphereItem(2, next2Track))
        }
    }

    // رنگ‌های هماهنگ اکولایزر و رینگ با کاور فعلی
    val eqAccentColor = remember(ambientColor) {
        lerp(ambientColor, Color.White, 0.42f)
    }
    val arcBrightColor = remember(ambientColor) {
        lerp(LyraColors.CobaltBright, lerp(ambientColor, Color.White, 0.35f), 0.35f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .size(stageSize)
                .pointerInput(currentTrack.id) {
                    fun offsetToFraction(pos: Offset): Float? {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = pos.x - cx
                        val dy = pos.y - cy
                        val dist = hypot(dx, dy)
                        val minR = size.width * 0.415f
                        val maxR = size.width * 0.53f
                        if (dist < minR || dist > maxR) return null
                        val angleDeg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                        val normalized = (angleDeg + 90f + 360f) % 360f
                        return (normalized / 360f).coerceIn(0f, 1f)
                    }
                    detectTapGestures { pos ->
                        offsetToFraction(pos)?.let { frac ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dragProgress = frac
                            latestOnSeek(frac)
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
                    var mode = 0 // 1 = seek outer ring, 2 = diagonal 3D sphere drag
                    detectDragGestures(
                        onDragStart = { startPos ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dist = hypot(startPos.x - cx, startPos.y - cy)
                            if (dist >= size.width * 0.415f) {
                                mode = 1
                                isDraggingSeek = true
                                dragProgress = posToFraction(startPos)
                                lastHapticStep = (dragProgress * 24).toInt()
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else {
                                mode = 2
                                isDraggingOrbit = true
                                dragVelocity = 0f
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (mode == 1 && isDraggingSeek) {
                                dragProgress = posToFraction(change.position)
                                val step = (dragProgress * 24).toInt()
                                if (step != lastHapticStep) {
                                    lastHapticStep = step
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            } else if (mode == 2 && isDraggingOrbit) {
                                // پشتیبانی هم‌زمان از کشیدن مورب (مثل ویدیو) و کشیدن افقی
                                val projected = dragAmount.x * 0.72f + dragAmount.y * 0.68f
                                val deltaNorm = projected / (size.width * 0.48f)
                                dragShift = (dragShift + deltaNorm).coerceIn(-1.05f, 1.05f)
                                dragVelocity = (deltaNorm * 32f).coerceIn(-9f, 9f)
                            }
                        },
                        onDragEnd = {
                            if (mode == 1 && isDraggingSeek) {
                                isDraggingSeek = false
                                latestOnSeek(dragProgress)
                            } else if (mode == 2 && isDraggingOrbit) {
                                val finalShift = dragShift
                                val finalVel = dragVelocity
                                isDraggingOrbit = false
                                dragVelocity = 0f
                                when {
                                    finalShift < -0.22f || finalVel < -2.4f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingDragCarry = finalShift
                                        dragShift = 0f
                                        latestOnNext()
                                    }
                                    finalShift > 0.22f || finalVel > 2.4f -> {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        pendingDragCarry = finalShift
                                        dragShift = 0f
                                        latestOnPrev()
                                    }
                                    else -> {
                                        scope.launch {
                                            orbitShift.snapTo(finalShift)
                                            dragShift = 0f
                                            orbitShift.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 280f)
                                            )
                                        }
                                    }
                                }
                            }
                            mode = 0
                        },
                        onDragCancel = {
                            isDraggingSeek = false
                            isDraggingOrbit = false
                            dragVelocity = 0f
                            val carry = dragShift
                            dragShift = 0f
                            scope.launch {
                                orbitShift.snapTo(carry)
                                orbitShift.animateTo(0f, animationSpec = LyraMotion.expressiveSpring())
                            }
                            mode = 0
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            // لایه ۱: هاله محیطی + اکولایزر شعاعی زنده دورتادور دایره مرکزی + رینگ پیشرفت
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(2f)
            ) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val discR = size.minDimension * 0.3025f
                val eqInnerR = size.minDimension * 0.318f
                val eqMaxLen = size.minDimension * 0.118f
                val arcRadius = size.minDimension * 0.462f

                // هاله نرم محیطی پشت استیج
                val auraFactor = if (isPlaying && !reducedMotion) auraBreath else 0.94f
                val auraR = (size.minDimension * 0.50f * auraFactor).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ambientColor.copy(alpha = if (isPlaying) 0.34f else 0.18f),
                            ambientColor.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = auraR
                    ),
                    radius = auraR,
                    center = center
                )

                // حلقه تیره ظریف زیر اکولایزر شعاعی برای عمق و کنتراست عالی (دقیقاً مثل ویدیو)
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.Black.copy(alpha = 0.55f),
                        0.66f to Color.Black.copy(alpha = 0.45f),
                        0.88f to Color.Black.copy(alpha = 0.20f),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = arcRadius.coerceAtLeast(1f)
                    ),
                    radius = arcRadius,
                    center = center
                )

                // رینگ بسیار ظریف مرز داخلی اکولایزر نزدیک دیسک مرکزی
                drawCircle(
                    color = Color.White.copy(alpha = 0.09f),
                    radius = discR + 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // اکولایزر شعاعی ۱۲۰ خطی دورتادور دایره مرکزی (دقیقاً مطابق video_1.mp4)
                val barCount = 120
                val trackSeed = ((currentTrack.id and 0xFFL).toFloat() * 0.11f)
                val baseBarLen = 5.5.dp.toPx()

                for (i in 0 until barCount) {
                    val norm = i.toFloat() / barCount
                    val angleRad = ((norm * 360f) - 90f) * (PI / 180.0)

                    // ترکیب تنظیمات واقعی اکولایزر ۱۰ بانده با موج‌های ارگانیک دایره‌ای
                    val eqGainWeight = if (eqBandGainsDb.isNotEmpty()) {
                        // تقارن نرم حول دایره تا شکستگی بین نقطه ۰ و ۳۶۰ درجه نداشته باشد
                        val symNorm = 1f - abs(norm * 2f - 1f)
                        val bandF = symNorm * eqBandGainsDb.lastIndex.coerceAtLeast(1)
                        val lo = bandF.toInt().coerceIn(0, eqBandGainsDb.lastIndex)
                        val hi = (lo + 1).coerceAtMost(eqBandGainsDb.lastIndex)
                        val frac = bandF - lo
                        val g = eqBandGainsDb[lo] * (1f - frac) + eqBandGainsDb[hi] * frac
                        val shelf = if (symNorm < 0.35f) bassDb * 0.32f else if (symNorm > 0.65f) trebleDb * 0.32f else 0f
                        (((g + shelf) + 12f) / 24f).coerceIn(0.32f, 1.18f)
                    } else {
                        0.72f
                    }

                    // ترکیب هارمونیک‌های بسته روی دایره (ضرایب صحیح زاویه برای پیوستگی کامل ۳۶۰ درجه)
                    val waveAmp = if (isPlaying && !reducedMotion) {
                        val h1 = sin(angleRad * 3.0 + eqPhase * 1.0 + trackSeed).toFloat()
                        val h2 = cos(angleRad * 5.0 - eqPhase * 2.0 + trackSeed * 1.4).toFloat()
                        val h3 = sin(angleRad * 8.0 + eqPhaseSlow * 2.0 - trackSeed * 0.8).toFloat()
                        val h4 = cos(angleRad * 13.0 - eqPhase * 3.0 + trackSeed * 2.1).toFloat()
                        val envelope = 0.5f + 0.5f * sin(angleRad * 2.0 - eqPhaseSlow + trackSeed).toFloat()
                        val combined = abs(h1 * 0.34f + h2 * 0.30f + h3 * 0.22f + h4 * 0.14f)
                        // پیک‌های واضح و دره‌های نرم دقیقاً مثل ویدیو
                        val shaped = (combined * combined * 1.35f).coerceIn(0f, 1f)
                        (0.14f + 0.86f * shaped * (0.55f + 0.45f * envelope))
                    } else {
                        val restWave = 0.5f + 0.5f * sin(angleRad * 4.0 + trackSeed).toFloat()
                        0.12f * restWave
                    }

                    val intensity = (waveAmp * eqGainWeight * playEnergy).coerceIn(0f, 1f)
                    val barLen = baseBarLen + eqMaxLen * intensity

                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val startPt = Offset(center.x + eqInnerR * cosA, center.y + eqInnerR * sinA)
                    val endPt = Offset(center.x + (eqInnerR + barLen) * cosA, center.y + (eqInnerR + barLen) * sinA)

                    val isPassed = norm <= smoothArcProgress
                    val peakTint = lerp(eqAccentColor, Color.White, (0.35f + 0.60f * intensity).coerceIn(0f, 1f))
                    val barAlpha = if (isPassed) {
                        (0.28f + 0.64f * intensity).coerceIn(0.22f, 0.92f)
                    } else {
                        (0.14f + 0.52f * intensity).coerceIn(0.14f, 0.72f)
                    }

                    // هاله ظریف فقط روی پیک‌های بلند اکولایزر
                    if (intensity > 0.52f) {
                        drawLine(
                            color = ambientColor.copy(alpha = (intensity - 0.45f) * 0.45f),
                            start = startPt,
                            end = endPt,
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    drawLine(
                        color = peakTint.copy(alpha = barAlpha),
                        start = startPt,
                        end = endPt,
                        strokeWidth = (1.15f + intensity * 0.55f).dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // مسیر باریک رینگ پیشرفت بیرونی
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = arcRadius,
                    center = center,
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // کمان پیشرفت درخشان از ساعت ۱۲
                val sweepAngle = smoothArcProgress * 360f
                if (sweepAngle > 0.4f) {
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                LyraColors.CobaltDeep.copy(alpha = 0.85f),
                                LyraColors.CobaltPrimary,
                                arcBrightColor,
                                Color(0xFFBBD2FF)
                            ),
                            center = center
                        ),
                        startAngle = -90f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                        size = Size(arcRadius * 2f, arcRadius * 2f),
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // نقطه مرواریدی سفید درخشان انتهای کمان پیشرفت (دقیقاً مثل ویدیو)
                val thumbRad = ((smoothArcProgress * 360f) - 90f) * (PI / 180.0)
                val thumbPos = Offset(
                    center.x + (arcRadius * cos(thumbRad)).toFloat(),
                    center.y + (arcRadius * sin(thumbRad)).toFloat()
                )
                val thumbGlowR = (if (isDraggingSeek) 18.dp else 12.dp).toPx().coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            arcBrightColor.copy(alpha = 0.78f),
                            LyraColors.CobaltPrimary.copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        center = thumbPos,
                        radius = thumbGlowR
                    ),
                    radius = thumbGlowR,
                    center = thumbPos
                )
                drawCircle(
                    color = Color.White,
                    radius = (if (isDraggingSeek) 5.2.dp else 4.2.dp).toPx(),
                    center = thumbPos
                )
            }

            // لایه ۲: کره‌های سه‌بعدی در حال جابه‌جایی روی محور مورب (-136° <-> 0 <-> +44°)
            items.forEach { item ->
                val p = item.slot + effectiveShift
                if (abs(p) > 1.98f) return@forEach

                // محاسبه دقیق مختصات (x, y)، مقیاس، شفافیت و عمق مثل ویدیو
                val tx: Float
                val ty: Float
                val scale: Float
                val alpha: Float

                val absP = abs(p)
                if (absP <= 1f) {
                    // مسیر مورب اصلی بین بالا-چپ (-1)، مرکز (0) و پایین-راست (+1)
                    val smoothU = absP * absP * (3f - 2f * absP)
                    tx = p * stagePx * 0.308f
                    ty = p * stagePx * 0.296f
                    val baseScale = 1.0f - 0.605f * smoothU // 1.0 در مرکز -> 0.395 در موقعیت ماهواره
                    scale = if (item.slot == 0) baseScale * centerPauseScale else baseScale
                    alpha = 1f
                } else {
                    // مسیر منحنی ورود/خروج نرم از لبه‌های راست و چپ (مثل کره‌های چهارم در ویدیو)
                    val t = (absP - 1f).coerceIn(0f, 1f)
                    val baseAngleDeg = if (p > 0f) 43.8f else -136.2f
                    val curveAngleDeg = baseAngleDeg - 42f * t
                    val angleRad = curveAngleDeg * (PI / 180.0)
                    val r = stagePx * (0.427f + 0.085f * t)
                    tx = (r * cos(angleRad)).toFloat()
                    ty = (r * sin(angleRad)).toFloat()
                    scale = 0.395f * (1f - 0.72f * t)
                    alpha = (1f - t * 1.18f).coerceIn(0f, 1f)
                }

                if (alpha <= 0.01f || scale <= 0.05f) return@forEach

                // نمایش سوراخ مشکی وسط وینیل فقط وقتی کره در جایگاه مرکزی است
                val spindleAlpha = (1f - absP * 2.15f).coerceIn(0f, 1f)

                // چرخش پرسپکتیو سه‌بعدی کروی هنگام حرکت روی مدار
                val rotY = (-p * 24f).coerceIn(-36f, 36f)
                val rotX = (p * 15f).coerceIn(-24f, 24f)

                // تعیین لایه‌بندی عمقی (zIndex):
                // - در حالت سکون: مرکز و ماهواره‌ها روی اکولایزر شعاعی (zIndex > 2) هستند
                // - هنگام جابه‌جایی: کره ورودی به مرکز از جلوی کره خروجی رد می‌شود و سایه می‌اندازد (دقیقاً شبیه ویدیو!)
                val movingForward = effectiveShift > 0.02f || dragShift < -0.02f || lastTransitionDir == 1
                val movingBackward = effectiveShift < -0.02f || dragShift > 0.02f || lastTransitionDir == -1
                val incomingPriority = when {
                    movingForward && (item.slot == 0 && effectiveShift > 0.01f || item.slot == 1 && dragShift < -0.01f) -> 6f
                    movingBackward && (item.slot == 0 && effectiveShift < -0.01f || item.slot == -1 && dragShift > 0.01f) -> 6f
                    else -> 0f
                }
                val sphereZ = 4f + (2f - absP.coerceAtMost(2f)) * 4f + incomingPriority

                // موشن بلور جهت‌دار مماس بر مسیر حرکت مورب هنگام جابه‌جایی سریع
                val moveBlur = if (instantSpeed > 0.25f) {
                    (instantSpeed * 3.8f * (0.65f + 0.35f * (1f - absP.coerceAtMost(1f)))).coerceIn(0f, 22f)
                } else {
                    0f
                }

                val onSphereClick: (() -> Unit)? = when (item.slot) {
                    -1 -> { { latestOnPrev() } }
                    1 -> { { latestOnNext() } }
                    else -> null
                }

                // رد حرکتی ظریف پشت کره‌های در حال جابه‌جایی سریع (برای حس موشن بلور در همه نسخه‌های اندروید)
                if (instantSpeed > 0.45f && alpha > 0.3f) {
                    val dirSign = if ((orbitShift.velocity + dragVelocity) >= 0f) -1f else 1f
                    val ghostShift = (instantSpeed * 5.2f).coerceAtMost(20f) * dirSign
                    Box(
                        modifier = Modifier
                            .size(centerDiscSize)
                            .zIndex(sphereZ - 0.15f)
                            .graphicsLayer {
                                translationX = tx + ghostShift * 0.72f
                                translationY = ty + ghostShift * 0.68f
                                scaleX = scale * 0.98f
                                scaleY = scale * 0.98f
                                rotationY = rotY
                                rotationX = rotX
                                cameraDistance = 14f * density.density
                                this.alpha = alpha * (instantSpeed * 0.055f).coerceAtMost(0.24f)
                            }
                            .clip(CircleShape)
                    ) {
                        AlbumArtImage(
                            albumArtUri = item.track.albumArtUri,
                            seedId = item.track.id,
                            modifier = Modifier.fillMaxSize(),
                            shape = CircleShape,
                            sizePx = 200
                        )
                    }
                }

                VinylPlanetSphere(
                    track = item.track,
                    ambientColor = ambientColor,
                    isCenterActive = item.slot == 0,
                    vinylRotationDeg = if (item.slot == 0) rotationDegrees else 0f,
                    spindleHoleAlpha = spindleAlpha,
                    satelliteAmount = absP.coerceIn(0f, 1f),
                    onClick = onSphereClick,
                    modifier = Modifier
                        .size(centerDiscSize)
                        .zIndex(sphereZ)
                        .graphicsLayer {
                            translationX = tx
                            translationY = ty
                            scaleX = scale * (1f + (moveBlur * 0.0014f).coerceAtMost(0.035f))
                            scaleY = scale * (1f + (moveBlur * 0.0014f).coerceAtMost(0.035f))
                            rotationY = rotY
                            rotationX = rotX
                            cameraDistance = 14f * density.density
                            this.alpha = alpha
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && moveBlur > 0.4f) {
                                renderEffect = BlurEffect(
                                    radiusX = moveBlur,
                                    radiusY = moveBlur,
                                    edgeTreatment = TileMode.Decal
                                )
                            } else {
                                renderEffect = null
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun VinylPlanetSphere(
    track: Track,
    ambientColor: Color,
    isCenterActive: Boolean,
    vinylRotationDeg: Float,
    spindleHoleAlpha: Float,
    satelliteAmount: Float,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val clickMod = if (onClick != null) {
        Modifier.bounceClick(pressedScale = 0.88f, onClick = onClick)
    } else {
        Modifier
    }

    Box(
        modifier = modifier.then(clickMod),
        contentAlignment = Alignment.Center
    ) {
        // سایه عمقی نرم زیر کره (باعث می‌شود هنگام عبور کره جدید از روی کره قبلی کاملاً سه‌بعدی به نظر برسد)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val shadowCenter = Offset(size.width * 0.52f, size.height * 0.56f)
            val shadowR = (size.minDimension * 0.56f).coerceAtLeast(1f)
            drawCircle(
                brush = Brush.radialGradient(
                    0.0f to Color.Black.copy(alpha = 0.72f),
                    0.74f to Color.Black.copy(alpha = 0.48f),
                    0.90f to ambientColor.copy(alpha = 0.22f),
                    1.0f to Color.Transparent,
                    center = shadowCenter,
                    radius = shadowR
                ),
                radius = shadowR,
                center = shadowCenter
            )
        }

        // بدنه کره سه‌بعدی / دیسک وینیل
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .border(
                    width = if (isCenterActive) 1.3.dp else 1.1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f + 0.16f * satelliteAmount),
                            Color.White.copy(alpha = 0.10f),
                            ambientColor.copy(alpha = 0.32f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            // کاور آلبوم با چرخش اینرسی درون کره
            AlbumArtImage(
                albumArtUri = track.albumArtUri,
                seedId = track.id,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        rotationZ = vinylRotationDeg
                    },
                shape = CircleShape,
                sizePx = if (isCenterActive) 560 else 240
            )

            // نورپردازی سه‌بعدی کروی، خطوط وینیل و سوراخ مرکزی مشکی (دقیقاً مطابق video_1.mp4)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val c = Offset(w / 2f, h / 2f)
                val maxR = (size.minDimension / 2f).coerceAtLeast(1f)

                // ۱) سایه‌روشن حجمی کروی (در حالت ماهواره عمق کروی بیشتر، در مرکز دیسک وینیل نرم‌تر)
                val lightCenter = Offset(w * 0.35f, h * 0.30f)
                val shadeR = (maxR * 1.45f).coerceAtLeast(1f)
                val edgeDark = 0.62f + 0.22f * satelliteAmount
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color.White.copy(alpha = 0.10f + 0.10f * satelliteAmount),
                        0.45f to Color.Transparent,
                        0.76f to Color.Black.copy(alpha = 0.22f + 0.12f * satelliteAmount),
                        0.93f to Color.Black.copy(alpha = edgeDark),
                        1.0f to Color.Black.copy(alpha = (edgeDark + 0.14f).coerceAtMost(0.92f)),
                        center = lightCenter,
                        radius = shadeR
                    ),
                    radius = maxR,
                    center = c
                )

                // ۲) شیارهای ظریف وینیل
                val grooveSteps = listOf(0.86f, 0.78f, 0.70f, 0.60f, 0.48f)
                val grooveAlpha = (0.065f * (1f - satelliteAmount * 0.5f)).coerceAtLeast(0.025f)
                grooveSteps.forEach { ratio ->
                    drawCircle(
                        color = Color.White.copy(alpha = grooveAlpha),
                        radius = maxR * ratio,
                        center = c,
                        style = Stroke(width = 0.75.dp.toPx())
                    )
                }

                // ۳) درخشش مورب وینیل روی صفحه
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    start = Offset(w * 0.20f, h * 0.10f),
                    end = Offset(w * 0.80f, h * 0.90f),
                    strokeWidth = 22.dp.toPx()
                )

                // ۴) هایلایت گنبدی شیشه‌ای بالا-چپ (باعث می‌شود کره‌ها حس گوی سه‌بعدی واقعی بگیرند)
                val glossCenter = Offset(w * 0.30f, h * 0.24f)
                val glossR = (maxR * (0.34f + 0.14f * satelliteAmount)).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f + 0.22f * satelliteAmount),
                            Color.White.copy(alpha = 0.06f + 0.06f * satelliteAmount),
                            Color.Transparent
                        ),
                        center = glossCenter,
                        radius = glossR
                    ),
                    radius = glossR,
                    center = glossCenter
                )

                // ۵) نور لبه‌ی برگشتی پایین-راست (Rim Light کروی)
                drawArc(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            ambientColor.copy(alpha = 0.45f + 0.25f * satelliteAmount),
                            Color.White.copy(alpha = 0.35f),
                            Color.Transparent
                        ),
                        start = Offset(w * 0.25f, h * 0.95f),
                        end = Offset(w * 0.96f, h * 0.28f)
                    ),
                    startAngle = 15f,
                    sweepAngle = 92f,
                    useCenter = false,
                    topLeft = Offset(2.5.dp.toPx(), 2.5.dp.toPx()),
                    size = Size(w - 5.dp.toPx(), h - 5.dp.toPx()),
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )

                // ۶) سوراخ مرکزی مشکی دیسک وینیل (فقط در حالت مرکزی ظاهر می‌شود، در حالت ماهواره محو می‌شود)
                if (spindleHoleAlpha > 0.02f) {
                    val holeR = maxR * 0.072f
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f * spindleHoleAlpha),
                        radius = maxR * 0.145f,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0xFF07090E).copy(alpha = spindleHoleAlpha),
                        radius = holeR,
                        center = c
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.32f * spindleHoleAlpha),
                        radius = holeR,
                        center = c,
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
            }
        }
    }
}
