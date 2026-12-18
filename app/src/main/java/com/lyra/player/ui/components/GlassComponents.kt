package com.lyra.player.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.lyra.player.data.model.Track
import com.lyra.player.ui.state.MainTab
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import com.lyra.player.ui.theme.bounceClick
import com.lyra.player.ui.theme.rememberReducedMotion

private val GlassCardBgBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF171D30), Color(0xFF0E1320), Color(0xFF0B0F19))
)

private val PlayBtnBgBrush = Brush.linearGradient(
    colors = listOf(LyraColors.CobaltBright, LyraColors.CobaltPrimary, LyraColors.CobaltDeep)
)

private val ProgressBarBrush = Brush.horizontalGradient(
    listOf(LyraColors.CobaltPrimary, LyraColors.CobaltBright)
)

private val FallbackPalettes = listOf(
    Triple(Color(0xFF0B1F4D), Color(0xFF2563EB), Color(0xFF93C5FD)),
    Triple(Color(0xFF3F0D12), Color(0xFFA71D31), Color(0xFFFCA5A5)),
    Triple(Color(0xFF2E1A0C), Color(0xFFC26D3A), Color(0xFFFDE68A)),
    Triple(Color(0xFF1E1038), Color(0xFF6D28D9), Color(0xFFC4B5FD)),
    Triple(Color(0xFF082F2E), Color(0xFF0D9488), Color(0xFF99F6E4))
)

@Composable
fun LyraBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 18.dp, height = 18.dp)) {
            val w = size.width / 5f
            val r = CornerRadius(w / 2f)
            drawRoundRect(
                color = LyraColors.CobaltBright,
                topLeft = Offset(0f, size.height * 0.38f),
                size = Size(w, size.height * 0.62f),
                cornerRadius = r
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 2f, size.height * 0.08f),
                size = Size(w, size.height * 0.92f),
                cornerRadius = r
            )
            drawRoundRect(
                color = LyraColors.CobaltPrimary,
                topLeft = Offset(w * 4f, size.height * 0.50f),
                size = Size(w, size.height * 0.50f),
                cornerRadius = r
            )
        }
        Text(
            text = "LYRA",
            color = LyraColors.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.6.sp
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentGlowColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val interactiveModifier = if (onClick != null) {
        Modifier.bounceClick(pressedScale = 0.97f, onClick = onClick)
    } else {
        Modifier
    }
    val glowModifier = if (accentGlowColor != null) {
        Modifier.drawWithCache {
            val r = (size.maxDimension * 0.78f).coerceAtLeast(1f)
            val center = Offset(size.width * 0.14f, size.height * 0.12f)
            val brush = Brush.radialGradient(
                colors = listOf(accentGlowColor.copy(alpha = 0.32f), Color.Transparent),
                center = center,
                radius = r
            )
            onDrawBehind {
                drawCircle(brush = brush, radius = r, center = center)
            }
        }
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .then(interactiveModifier)
            .clip(shape)
            .background(GlassCardBgBrush)
            .then(glowModifier)
            .border(BorderStroke(1.dp, LyraColors.GlassRimBrush), shape),
        content = content
    )
}

@Composable
fun GlowingBluePlayButton(
    isPlaying: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    iconSize: Dp = 26.dp
) {
    val reducedMotion = rememberReducedMotion()
    val pulseState = if (isPlaying && !reducedMotion) {
        val pulseTransition = rememberInfiniteTransition(label = "playPulse")
        pulseTransition.animateFloat(
            initialValue = 0.86f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glowPulse"
        )
    } else {
        null
    }

    Box(
        modifier = modifier
            .size(size)
            .bounceClick(pressedScale = 0.90f, onClick = onClick)
            .drawWithCache {
                val baseRadius = (this.size.maxDimension * 0.88f).coerceAtLeast(1f)
                val glowColor = LyraColors.CobaltGlow.copy(alpha = if (isPlaying) 0.56f else 0.34f)
                val brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    radius = (baseRadius * 1.15f).coerceAtLeast(1f)
                )
                onDrawBehind {
                    val activePulse = pulseState?.value ?: 0.90f
                    drawCircle(brush = brush, radius = baseRadius * activePulse)
                }
            }
            .clip(CircleShape)
            .background(PlayBtnBgBrush)
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(initialScale = 0.72f, animationSpec = LyraMotion.snappySpring()) + fadeIn(tween(140))) togetherWith
                    (scaleOut(targetScale = 0.72f, animationSpec = tween(110)) + fadeOut(tween(110)))
            },
            label = "playPauseMorph"
        ) { playing ->
            Icon(
                imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (playing) "Pause" else "Play",
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

@Composable
fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(50) }
    val bgStart by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltPrimary else LyraColors.SurfaceCard,
        animationSpec = LyraMotion.smoothTween(220),
        label = "pillBgStart"
    )
    val bgEnd by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltDeep else LyraColors.SurfaceCard,
        animationSpec = LyraMotion.smoothTween(220),
        label = "pillBgEnd"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltBright.copy(alpha = 0.65f) else LyraColors.GlassStroke,
        animationSpec = LyraMotion.smoothTween(220),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else LyraColors.TextSecondary,
        animationSpec = LyraMotion.smoothTween(180),
        label = "pillText"
    )
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .bounceClick(pressedScale = 0.93f, onClick = onClick)
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(bgStart, bgEnd)))
            .border(width = 1.dp, color = borderColor, shape = shape)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun AlbumArtImage(
    albumArtUri: Uri?,
    seedId: Long,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    sizePx: Int = 360
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .clip(shape)
            .background(LyraColors.SurfaceCard)
    ) {
        AbstractArtFallback(seedId = seedId)
        if (albumArtUri != null) {
            val request = remember(albumArtUri, sizePx) {
                ImageRequest.Builder(context)
                    .data(albumArtUri)
                    .size(sizePx)
                    .apply {
                        if (sizePx >= 280) crossfade(160) else crossfade(false)
                    }
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun AbstractArtFallback(seedId: Long, modifier: Modifier = Modifier) {
    val chosen = remember(seedId) {
        FallbackPalettes[((seedId and 0x7FFFFFFFL) % FallbackPalettes.size).toInt()]
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.linearGradient(
                    colors = listOf(chosen.first, chosen.second.copy(alpha = 0.85f), chosen.first),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
                val r = (size.maxDimension * 0.6f).coerceAtLeast(1f)
                val glowCenter = Offset(size.width * 0.65f, size.height * 0.35f)
                val glowBrush = Brush.radialGradient(
                    colors = listOf(chosen.third.copy(alpha = 0.65f), Color.Transparent),
                    center = glowCenter,
                    radius = r
                )
                val ringStroke = Stroke(width = 1.4f)
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val minDim = size.minDimension
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = glowBrush, radius = r, center = glowCenter)
                    for (i in 1..4) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = minDim * (0.16f * i),
                            center = center,
                            style = ringStroke
                        )
                    }
                }
            }
    )
}

@Composable
fun CollageCover2x2(
    tracks: List<Track>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp
) {
    val uniqueCovers = remember(tracks) { tracks.distinctBy { it.albumId }.take(4) }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, LyraColors.GlassStroke, shape)
    ) {
        if (uniqueCovers.size >= 4) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    AlbumArtImage(uniqueCovers[0].albumArtUri, uniqueCovers[0].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 200)
                    AlbumArtImage(uniqueCovers[1].albumArtUri, uniqueCovers[1].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 200)
                }
                Row(modifier = Modifier.weight(1f)) {
                    AlbumArtImage(uniqueCovers[2].albumArtUri, uniqueCovers[2].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 200)
                    AlbumArtImage(uniqueCovers[3].albumArtUri, uniqueCovers[3].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 200)
                }
            }
        } else if (uniqueCovers.isNotEmpty()) {
            AlbumArtImage(uniqueCovers[0].albumArtUri, uniqueCovers[0].id, Modifier.fillMaxSize(), shape, 300)
        } else {
            AbstractArtFallback(seedId = 1L)
        }
    }
}

@Composable
fun AnimatedEqualizerBars(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    color: Color = LyraColors.CobaltBright
) {
    val reducedMotion = rememberReducedMotion()
    val running = isPlaying && !reducedMotion
    val barsState = if (running) {
        val transition = rememberInfiniteTransition(label = "eqBars")
        Triple(
            transition.animateFloat(
                initialValue = 0.22f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "b1"
            ),
            transition.animateFloat(
                initialValue = 0.92f,
                targetValue = 0.26f,
                animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "b2"
            ),
            transition.animateFloat(
                initialValue = 0.36f,
                targetValue = 0.96f,
                animationSpec = infiniteRepeatable(tween(540, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "b3"
            )
        )
    } else {
        null
    }

    Canvas(modifier = modifier.size(14.dp)) {
        val barW = size.width / 5f
        val r = CornerRadius(barW / 2f)
        val f1 = barsState?.first?.value ?: 0.35f
        val f2 = barsState?.second?.value ?: 0.58f
        val f3 = barsState?.third?.value ?: 0.35f
        drawRoundRect(color, Offset(0f, size.height * (1f - f1)), Size(barW, size.height * f1), r)
        drawRoundRect(color, Offset(barW * 2f, size.height * (1f - f2)), Size(barW, size.height * f2), r)
        drawRoundRect(color, Offset(barW * 4f, size.height * (1f - f3)), Size(barW, size.height * f3), r)
    }
}

@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    durationMs: Long,
    positionMsProvider: () -> Long,
    ambientColor: Color,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = remember { RoundedCornerShape(20.dp) }
    val animatedAmbient by animateColorAsState(
        targetValue = ambientColor,
        animationSpec = tween(550),
        label = "miniAmbient"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .bounceClick(pressedScale = 0.98f, onClick = onOpenPlayer)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        animatedAmbient.copy(alpha = 0.38f),
                        Color(0xF2121726),
                        Color(0xF70D101A)
                    )
                )
            )
            .border(1.dp, LyraColors.GlassRimBrush, shape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val frac = if (durationMs > 0L) {
                                (positionMsProvider().toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            } else 0f
                            transformOrigin = TransformOrigin(0f, 0.5f)
                            scaleX = frac
                        }
                        .background(ProgressBarBrush)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.90f, animationSpec = LyraMotion.snappySpring()) + fadeIn(tween(180))) togetherWith
                            (scaleOut(targetScale = 0.90f, animationSpec = tween(140)) + fadeOut(tween(140)))
                    },
                    label = "miniArt"
                ) { t ->
                    AlbumArtImage(
                        albumArtUri = t.albumArtUri,
                        seedId = t.id,
                        modifier = Modifier.size(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        sizePx = 140
                    )
                }
                Spacer(Modifier.width(12.dp))
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (slideInVertically(LyraMotion.smoothTween(220)) { it / 3 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(160)))
                    },
                    modifier = Modifier.weight(1f),
                    label = "miniText"
                ) { t ->
                    Column {
                        Text(
                            text = t.title,
                            color = LyraColors.TextPrimary,
                            style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Content),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = t.artist,
                            color = LyraColors.TextSecondary,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Content),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .bounceClick(pressedScale = 0.88f, onClick = onNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = LyraColors.TextSecondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LyraBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val liftPx = with(LocalDensity.current) { (-2).dp.toPx() }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color(0xF607090F),
        border = BorderStroke(0.5.dp, LyraColors.GlassStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val icon = when (tab) {
                    MainTab.HOME -> Icons.Rounded.Home
                    MainTab.SEARCH -> Icons.Rounded.Search
                    MainTab.LIBRARY -> Icons.Rounded.LibraryMusic
                    MainTab.FOLDERS -> Icons.Rounded.Folder
                }
                val tint by animateColorAsState(
                    targetValue = if (selected) LyraColors.CobaltBright else LyraColors.TextMuted,
                    animationSpec = LyraMotion.smoothTween(200),
                    label = "tabTint"
                )
                val pillScaleState = animateFloatAsState(
                    targetValue = if (selected) 1f else 0f,
                    animationSpec = LyraMotion.snappySpring(),
                    label = "tabPillScale"
                )
                val iconLiftState = animateFloatAsState(
                    targetValue = if (selected) liftPx else 0f,
                    animationSpec = LyraMotion.snappySpring(),
                    label = "tabIconLift"
                )
                Column(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                        .bounceClick(pressedScale = 0.90f, onClick = { onSelectTab(tab) })
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer { translationY = iconLiftState.value }
                    )
                    Text(
                        text = tab.label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .width(26.dp)
                            .height(2.5.dp)
                            .graphicsLayer {
                                scaleX = pillScaleState.value
                                alpha = pillScaleState.value
                            }
                            .clip(CircleShape)
                            .background(LyraColors.CobaltBright)
                    )
                }
            }
        }
    }
}
