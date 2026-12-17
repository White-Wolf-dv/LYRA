package com.lyra.player.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode as AnimRepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Usb
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.EqPreset
import com.lyra.player.data.model.EqualizerState
import com.lyra.player.data.model.OutputDeviceInfo
import com.lyra.player.data.model.OutputDeviceType
import com.lyra.player.data.model.RepeatMode
import com.lyra.player.data.model.formatDuration
import com.lyra.player.playback.PlaybackUiState
import com.lyra.player.ui.components.AlbumArtImage
import com.lyra.player.ui.components.GlowingBluePlayButton
import com.lyra.player.ui.components.LyricsModalSheet
import com.lyra.player.ui.components.OrbitalVinylStage
import com.lyra.player.ui.components.QueueModalSheet
import com.lyra.player.ui.components.StudioEqualizerPanel
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import com.lyra.player.ui.theme.bounceClick
import com.lyra.player.ui.theme.directionalMotionBlur
import com.lyra.player.ui.theme.rememberReducedMotion
import com.lyra.player.ui.theme.rememberTransitionMotionBlur
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NowPlayingScreen(
    playback: PlaybackUiState,
    eqState: EqualizerState,
    isFavorite: Boolean,
    volumeFraction: Float,
    outputDevice: OutputDeviceInfo,
    manualEqInPortrait: Boolean,
    onCollapse: () -> Unit,
    onTogglePortraitEq: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onJumpQueueIndex: (Int) -> Unit,
    onRemoveQueueIndex: (Int) -> Unit,
    onSelectEqPreset: (EqPreset) -> Unit,
    onUpdateEqBand: (Int, Float) -> Unit,
    onUpdateBass: (Float) -> Unit,
    onUpdateTreble: (Float) -> Unit,
    onToggleSpatial: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val track = playback.currentTrack ?: return
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()

    val animatedAmbient by animateColorAsState(
        targetValue = playback.ambientColor,
        animationSpec = tween(750),
        label = "ambientGlow"
    )

    val ambientTransition = rememberInfiniteTransition(label = "ambientDrift")
    val drift by ambientTransition.animateFloat(
        initialValue = -0.06f,
        targetValue = 0.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = FastOutSlowInEasing),
            repeatMode = AnimRepeatMode.Reverse
        ),
        label = "drift"
    )
    val activeDrift = if (playback.isPlaying && !reducedMotion) drift else 0f

    val dragOffsetY = remember { Animatable(0f) }
    var dragSpeedY by remember { mutableFloatStateOf(0f) }
    val dragMotionBlurY by animateFloatAsState(
        targetValue = if (reducedMotion) 0f else (dragSpeedY * 0.45f + abs(dragOffsetY.velocity) * 0.009f).coerceIn(0f, 26f),
        animationSpec = tween(70),
        label = "dragMotionBlur"
    )

    val trackBlur by rememberTransitionMotionBlur(key = track.id, peakBlurPx = 18f, decayMs = 240)
    val stageSwitchBlur by rememberTransitionMotionBlur(key = manualEqInPortrait, peakBlurPx = 22f, decayMs = 260)

    val favScale = remember { Animatable(1f) }
    val favBurst = remember { Animatable(0f) }
    var initializedFav by remember { mutableStateOf(false) }
    LaunchedEffect(isFavorite) {
        if (!initializedFav) {
            initializedFav = true
            return@LaunchedEffect
        }
        if (isFavorite && !reducedMotion) {
            launch {
                favScale.snapTo(1.34f)
                favScale.animateTo(1f, animationSpec = LyraMotion.expressiveSpring())
            }
            launch {
                favBurst.snapTo(0.01f)
                favBurst.animateTo(1f, animationSpec = tween(460, easing = LyraMotion.SmoothEase))
                favBurst.snapTo(0f)
            }
        }
    }

    var showLyricsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val progressFraction = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val dismissCornerRadius = (dragOffsetY.value / 14f).coerceIn(0f, 32f).dp

    if (isLandscape) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(LyraColors.Obsidian)
                .drawBehind {
                    val r = (size.maxDimension * 0.58f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(animatedAmbient.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * (0.14f + activeDrift * 0.5f), size.height * 0.35f),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(size.width * (0.14f + activeDrift * 0.5f), size.height * 0.35f)
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.30f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .bounceClick(pressedScale = 0.88f, onClick = onCollapse)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Collapse", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = playback.qualityInfo.badgeText,
                        color = LyraColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .directionalMotionBlur(blurX = trackBlur, blurY = 0f, edgeTreatment = TileMode.Decal),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AlbumArtImage(
                        albumArtUri = track.albumArtUri,
                        seedId = track.id,
                        modifier = Modifier
                            .size(116.dp)
                            .border(1.dp, LyraColors.GlassStrokeBright, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        sizePx = 320
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = track.title,
                        color = LyraColors.TextPrimary,
                        style = TextStyle(textDirection = TextDirection.Content),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = LyraColors.TextSecondary,
                        style = TextStyle(textDirection = TextDirection.Content),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Slider(
                        value = progressFraction,
                        onValueChange = { frac -> onSeekTo((frac * playback.durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = LyraColors.CobaltBright,
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        ),
                        modifier = Modifier.height(22.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatDuration(playback.positionMs), color = LyraColors.TextMuted, fontSize = 10.sp)
                        val rem = (playback.durationMs - playback.positionMs).coerceAtLeast(0L)
                        Text("-${formatDuration(rem)}", color = LyraColors.TextMuted, fontSize = 10.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .bounceClick(pressedScale = 0.86f, onClick = onSkipPrevious),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        GlowingBluePlayButton(
                            isPlaying = playback.isPlaying,
                            onClick = onTogglePlayPause,
                            size = 48.dp,
                            iconSize = 24.dp
                        )
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .bounceClick(pressedScale = 0.86f, onClick = onSkipNext),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }
            StudioEqualizerPanel(
                eqState = eqState,
                isPlaying = playback.isPlaying,
                onSelectPreset = onSelectEqPreset,
                onUpdateBand = onUpdateEqBand,
                onUpdateBass = onUpdateBass,
                onUpdateTreble = onUpdateTreble,
                onToggleSpatial = onToggleSpatial,
                modifier = Modifier
                    .weight(0.70f)
                    .fillMaxHeight()
            )
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .directionalMotionBlur(blurX = 0f, blurY = dragMotionBlurY, edgeTreatment = TileMode.Clamp)
                .graphicsLayer {
                    translationY = dragOffsetY.value.coerceAtLeast(0f)
                }
                .clip(RoundedCornerShape(topStart = dismissCornerRadius, topEnd = dismissCornerRadius))
                .background(LyraColors.Obsidian)
                .drawBehind {
                    val primaryR = (size.maxDimension * 0.64f).coerceAtLeast(1f)
                    val secondaryR = (size.maxDimension * 0.44f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                animatedAmbient.copy(alpha = 0.58f),
                                animatedAmbient.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (0.5f + activeDrift), size.height * 0.27f),
                            radius = primaryR
                        ),
                        radius = primaryR,
                        center = Offset(size.width * (0.5f + activeDrift), size.height * 0.27f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                LyraColors.AuroraViolet.copy(alpha = 0.16f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * (0.78f - activeDrift), size.height * 0.46f),
                            radius = secondaryR
                        ),
                        radius = secondaryR,
                        center = Offset(size.width * (0.78f - activeDrift), size.height * 0.46f)
                    )
                }
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        dragSpeedY = abs(delta)
                        scope.launch {
                            val next = (dragOffsetY.value + delta).coerceAtLeast(0f)
                            dragOffsetY.snapTo(next)
                        }
                    },
                    onDragStopped = { velocity ->
                        dragSpeedY = 0f
                        scope.launch {
                            if (dragOffsetY.value > 240f || velocity > 1100f) {
                                onCollapse()
                                dragOffsetY.snapTo(0f)
                            } else {
                                dragOffsetY.animateTo(0f, animationSpec = LyraMotion.expressiveSpring())
                            }
                        }
                    }
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onCollapse),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.09f))
                            .border(1.dp, LyraColors.GlassStroke, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Collapse", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "PLAYING FROM",
                        color = LyraColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = playback.sourceTitle,
                        color = Color.White,
                        style = TextStyle(textDirection = TextDirection.Content),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onTogglePortraitEq),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (manualEqInPortrait) LyraColors.CobaltPrimary.copy(alpha = 0.35f)
                                else Color.White.copy(alpha = 0.09f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (manualEqInPortrait) LyraColors.CobaltBright else LyraColors.GlassStroke,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Studio Equalizer",
                            tint = if (manualEqInPortrait) LyraColors.CobaltBright else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.50f))

            AnimatedContent(
                targetState = manualEqInPortrait,
                transitionSpec = {
                    (fadeIn(tween(280)) + scaleIn(initialScale = 0.90f, animationSpec = LyraMotion.gentleSpring())) togetherWith
                        (fadeOut(tween(200)) + scaleOut(targetScale = 0.90f))
                },
                modifier = Modifier.directionalMotionBlur(
                    blurX = stageSwitchBlur,
                    blurY = stageSwitchBlur * 0.55f,
                    edgeTreatment = TileMode.Decal
                ),
                label = "stageEqSwitch"
            ) { showEq ->
                if (showEq) {
                    StudioEqualizerPanel(
                        eqState = eqState,
                        isPlaying = playback.isPlaying,
                        onSelectPreset = onSelectEqPreset,
                        onUpdateBand = onUpdateEqBand,
                        onUpdateBass = onUpdateBass,
                        onUpdateTreble = onUpdateTreble,
                        onToggleSpatial = onToggleSpatial,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(336.dp)
                    )
                } else {
                    OrbitalVinylStage(
                        currentTrack = track,
                        previousTrack = playback.previousTrack,
                        nextTrack = playback.nextTrack,
                        previous2Track = playback.previous2Track,
                        next2Track = playback.next2Track,
                        isPlaying = playback.isPlaying,
                        progressFraction = progressFraction,
                        ambientColor = animatedAmbient,
                        eqBandGainsDb = eqState.bandGainsDb,
                        bassDb = eqState.bassDb,
                        trebleDb = eqState.trebleDb,
                        onSeekFraction = { frac -> onSeekTo((frac * playback.durationMs).toLong()) },
                        onPreviousClick = onSkipPrevious,
                        onNextClick = onSkipNext,
                        stageSize = 324.dp
                    )
                }
            }

            Spacer(Modifier.weight(0.60f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (slideInVertically { it / 3 } + fadeIn(tween(260))) togetherWith
                            (slideOutVertically { -it / 3 } + fadeOut(tween(180)))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .directionalMotionBlur(blurX = trackBlur, blurY = trackBlur * 0.35f, edgeTreatment = TileMode.Decal),
                    label = "trackTitleTransition"
                ) { t ->
                    Column {
                        Text(
                            text = t.title,
                            color = Color.White,
                            style = TextStyle(textDirection = TextDirection.Content),
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = t.artist,
                            color = LyraColors.TextSecondary,
                            style = TextStyle(textDirection = TextDirection.Content),
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.85f, onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    if (favBurst.value > 0.01f) {
                        val b = favBurst.value
                        Canvas(modifier = Modifier.size(56.dp)) {
                            val c = Offset(size.width / 2f, size.height / 2f)
                            val burstR = size.minDimension * (0.24f + 0.28f * b)
                            val dotAlpha = (1f - b).coerceIn(0f, 1f)
                            val ringAlpha = ((1f - b) * 0.55f).coerceIn(0f, 1f)
                            drawCircle(
                                color = LyraColors.CobaltBright.copy(alpha = ringAlpha),
                                radius = burstR,
                                center = c,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(width = (2.2f * (1f - b)).coerceAtLeast(0.5f).dp.toPx())
                            )
                            val dots = 10
                            for (i in 0 until dots) {
                                val ang = (i.toFloat() / dots) * 2.0 * PI
                                val p = Offset(
                                    c.x + (burstR * 1.12f * cos(ang)).toFloat(),
                                    c.y + (burstR * 1.12f * sin(ang)).toFloat()
                                )
                                drawCircle(
                                    color = (if (i % 2 == 0) LyraColors.CobaltBright else Color.White).copy(alpha = dotAlpha),
                                    radius = (2.8f * (1f - b * 0.65f)).dp.toPx(),
                                    center = p
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFavorite) LyraColors.CobaltPrimary.copy(alpha = 0.25f)
                                else Color.White.copy(alpha = 0.08f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isFavorite) LyraColors.CobaltBright.copy(alpha = 0.55f) else LyraColors.GlassStroke,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) LyraColors.CobaltBright else Color.White,
                            modifier = Modifier
                                .size(21.dp)
                                .graphicsLayer {
                                    scaleX = favScale.value
                                    scaleY = favScale.value
                                }
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatDuration(playback.positionMs),
                    color = LyraColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .bounceClick(pressedScale = 0.92f) { onToggleSpatial(!eqState.spatialAudioEnabled) }
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (eqState.spatialAudioEnabled) LyraColors.CobaltPrimary.copy(alpha = 0.28f)
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (eqState.spatialAudioEnabled) LyraColors.CobaltBright.copy(alpha = 0.65f) else LyraColors.GlassStroke,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "SPATIAL",
                            color = if (eqState.spatialAudioEnabled) LyraColors.CobaltBright else LyraColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.9.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(
                                width = 1.dp,
                                color = if (playback.qualityInfo.isHiRes) Color(0x66FBBF24) else LyraColors.GlassStroke,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = playback.qualityInfo.badgeText,
                            color = if (playback.qualityInfo.isHiRes) Color(0xFFFDE68A) else LyraColors.TextSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
                val remaining = (playback.durationMs - playback.positionMs).coerceAtLeast(0L)
                Text(
                    text = "-${formatDuration(remaining)}",
                    color = LyraColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.86f, onClick = onToggleShuffle),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) LyraColors.CobaltBright else LyraColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .bounceClick(pressedScale = 0.84f, onClick = onSkipPrevious),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                GlowingBluePlayButton(
                    isPlaying = playback.isPlaying,
                    onClick = onTogglePlayPause,
                    size = 66.dp,
                    iconSize = 32.dp
                )
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .bounceClick(pressedScale = 0.84f, onClick = onSkipNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.86f, onClick = onCycleRepeat),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatMode.OFF) LyraColors.CobaltBright else LyraColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.VolumeDown, null, tint = LyraColors.TextMuted, modifier = Modifier.size(18.dp))
                Slider(
                    value = volumeFraction,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White.copy(alpha = 0.88f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                Icon(Icons.Rounded.VolumeUp, null, tint = LyraColors.TextMuted, modifier = Modifier.size(18.dp))
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val deviceIcon = when (outputDevice.type) {
                    OutputDeviceType.BLUETOOTH -> Icons.Rounded.BluetoothAudio
                    OutputDeviceType.HEADPHONES -> Icons.Rounded.Headphones
                    OutputDeviceType.USB_AUDIO -> Icons.Rounded.Usb
                    OutputDeviceType.SPEAKER -> Icons.Rounded.Speaker
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LyraColors.CobaltPrimary.copy(alpha = 0.18f))
                        .border(BorderStroke(1.dp, LyraColors.CobaltBright.copy(alpha = 0.40f)), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(deviceIcon, null, tint = LyraColors.CobaltBright, modifier = Modifier.size(16.dp))
                    Text(
                        text = outputDevice.name,
                        color = LyraColors.CobaltBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .bounceClick(pressedScale = 0.88f) { showLyricsSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lyrics,
                            contentDescription = "Lyrics",
                            tint = if (playback.lyrics.isNotEmpty()) Color.White else LyraColors.TextSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .bounceClick(pressedScale = 0.88f) { showQueueSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QueueMusic,
                            contentDescription = "Queue",
                            tint = LyraColors.TextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }

    if (showLyricsSheet) {
        LyricsModalSheet(
            track = track,
            lyrics = playback.lyrics,
            positionMs = playback.positionMs,
            onSeekTo = onSeekTo,
            onDismiss = { showLyricsSheet = false }
        )
    }
    if (showQueueSheet) {
        QueueModalSheet(
            queue = playback.queue,
            currentIndex = playback.currentIndex,
            isPlaying = playback.isPlaying,
            onJumpTo = onJumpQueueIndex,
            onRemove = onRemoveQueueIndex,
            onDismiss = { showQueueSheet = false }
        )
    }
}
