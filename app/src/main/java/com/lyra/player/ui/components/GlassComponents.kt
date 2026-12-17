package com.lyra.player.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.lyra.player.data.model.Track
import com.lyra.player.ui.state.MainTab
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import com.lyra.player.ui.theme.bounceClick
import com.lyra.player.ui.theme.directionalMotionBlur
import com.lyra.player.ui.theme.rememberReducedMotion
import com.lyra.player.ui.theme.rememberTransitionMotionBlur

@Composable
fun LyraBrandLogo(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(width = 18.dp, height = 18.dp)) {
            val w = size.width / 5f
            drawRoundRect(
                color = LyraColors.CobaltBright,
                topLeft = Offset(0f, size.height * 0.38f),
                size = Size(w, size.height * 0.62f),
                cornerRadius = CornerRadius(w / 2f)
            )
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(w * 2f, size.height * 0.08f),
                size = Size(w, size.height * 0.92f),
                cornerRadius = CornerRadius(w / 2f)
            )
            drawRoundRect(
                color = LyraColors.CobaltPrimary,
                topLeft = Offset(w * 4f, size.height * 0.50f),
                size = Size(w, size.height * 0.50f),
                cornerRadius = CornerRadius(w / 2f)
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
    val shape = RoundedCornerShape(cornerRadius)
    val interactiveModifier = if (onClick != null) {
        Modifier.bounceClick(pressedScale = 0.97f, onClick = onClick)
    } else {
        Modifier
    }

    val baseModifier = modifier
        .then(interactiveModifier)
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF171D30),
                    Color(0xFF0E1320),
                    Color(0xFF0B0F19)
                )
            )
        )
        .then(
            if (accentGlowColor != null) {
                Modifier.drawBehind {
                    val r = (size.maxDimension * 0.78f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentGlowColor.copy(alpha = 0.32f), Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.12f),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(size.width * 0.14f, size.height * 0.12f)
                    )
                }
            } else {
                Modifier
            }
        )
        .border(BorderStroke(1.dp, LyraColors.GlassRimBrush), shape)

    Box(modifier = baseModifier, content = content)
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
    val pulseTransition = rememberInfiniteTransition(label = "playPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.84f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )
    val activePulse = if (isPlaying && !reducedMotion) pulse else 0.9f
    val playMorphBlur by rememberTransitionMotionBlur(key = isPlaying, peakBlurPx = 8f, rampUpMs = 40, decayMs = 170)

    Box(
        modifier = modifier
            .size(size)
            .bounceClick(pressedScale = 0.90f, onClick = onClick)
            .drawBehind {
                val glowRadius = (this.size.maxDimension * 0.88f * activePulse).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            LyraColors.CobaltGlow.copy(alpha = if (isPlaying) 0.58f else 0.36f),
                            Color.Transparent
                        ),
                        radius = glowRadius
                    ),
                    radius = glowRadius
                )
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(LyraColors.CobaltBright, LyraColors.CobaltPrimary, LyraColors.CobaltDeep)
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = isPlaying,
            transitionSpec = {
                (scaleIn(initialScale = 0.65f, animationSpec = LyraMotion.snappySpring()) + fadeIn(tween(150))) togetherWith
                    (scaleOut(targetScale = 0.65f, animationSpec = tween(120)) + fadeOut(tween(120)))
            },
            modifier = Modifier.directionalMotionBlur(blurX = playMorphBlur, blurY = playMorphBlur, edgeTreatment = TileMode.Decal),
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
    val shape = RoundedCornerShape(50)
    val bgStart by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltPrimary else LyraColors.SurfaceCard,
        animationSpec = LyraMotion.smoothTween(240),
        label = "pillBgStart"
    )
    val bgEnd by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltDeep else LyraColors.SurfaceCard,
        animationSpec = LyraMotion.smoothTween(240),
        label = "pillBgEnd"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) LyraColors.CobaltBright.copy(alpha = 0.65f) else LyraColors.GlassStroke,
        animationSpec = LyraMotion.smoothTween(240),
        label = "pillBorder"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else LyraColors.TextSecondary,
        animationSpec = LyraMotion.smoothTween(200),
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
        if (albumArtUri != null) {
            SubcomposeAsyncImage(
                model = ImageRequest.Builder(context)
                    .data(albumArtUri)
                    .size(sizePx)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { AbstractArtFallback(seedId = seedId) },
                error = { AbstractArtFallback(seedId = seedId) }
            )
        } else {
            AbstractArtFallback(seedId = seedId)
        }
    }
}

@Composable
fun AbstractArtFallback(seedId: Long, modifier: Modifier = Modifier) {
    val palettes = listOf(
        Triple(Color(0xFF0B1F4D), Color(0xFF2563EB), Color(0xFF93C5FD)),
        Triple(Color(0xFF3F0D12), Color(0xFFA71D31), Color(0xFFFCA5A5)),
        Triple(Color(0xFF2E1A0C), Color(0xFFC26D3A), Color(0xFFFDE68A)),
        Triple(Color(0xFF1E1038), Color(0xFF6D28D9), Color(0xFFC4B5FD)),
        Triple(Color(0xFF082F2E), Color(0xFF0D9488), Color(0xFF99F6E4))
    )
    val chosen = palettes[((seedId and 0x7FFFFFFFL) % palettes.size).toInt()]
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(chosen.first, chosen.second.copy(alpha = 0.85f), chosen.first),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            )
        )
        val r = (size.maxDimension * 0.6f).coerceAtLeast(1f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(chosen.third.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(size.width * 0.65f, size.height * 0.35f),
                radius = r
            ),
            radius = r,
            center = Offset(size.width * 0.65f, size.height * 0.35f)
        )
        for (i in 1..4) {
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = size.minDimension * (0.16f * i),
                center = Offset(size.width * 0.5f, size.height * 0.5f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4f)
            )
        }
    }
}

@Composable
fun CollageCover2x2(
    tracks: List<Track>,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp
) {
    val uniqueCovers = tracks.distinctBy { it.albumId }.take(4)
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .border(1.dp, LyraColors.GlassStroke, shape)
    ) {
        if (uniqueCovers.size >= 4) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    AlbumArtImage(uniqueCovers[0].albumArtUri, uniqueCovers[0].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 220)
                    AlbumArtImage(uniqueCovers[1].albumArtUri, uniqueCovers[1].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 220)
                }
                Row(modifier = Modifier.weight(1f)) {
                    AlbumArtImage(uniqueCovers[2].albumArtUri, uniqueCovers[2].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 220)
                    AlbumArtImage(uniqueCovers[3].albumArtUri, uniqueCovers[3].id, Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(0.dp), 220)
                }
            }
        } else if (uniqueCovers.isNotEmpty()) {
            AlbumArtImage(uniqueCovers[0].albumArtUri, uniqueCovers[0].id, Modifier.fillMaxSize(), shape, 320)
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
    val transition = rememberInfiniteTransition(label = "eqBars")
    val h1 by transition.animateFloat(
        initialValue = 0.22f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.92f, targetValue = 0.26f,
        animationSpec = infiniteRepeatable(tween(360, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.36f, targetValue = 0.96f,
        animationSpec = infiniteRepeatable(tween(540, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "b3"
    )
    Canvas(modifier = modifier.size(14.dp)) {
        val barW = size.width / 5f
        val heights = if (isPlaying && !reducedMotion) listOf(h1, h2, h3) else listOf(0.35f, 0.58f, 0.35f)
        heights.forEachIndexed { idx, frac ->
            val barH = size.height * frac
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * barW * 2f, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f)
            )
        }
    }
}

@Composable
fun FloatingMiniPlayer(
    track: Track,
    isPlaying: Boolean,
    progressFraction: Float,
    ambientColor: Color,
    onOpenPlayer: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    val smoothProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "miniProgress"
    )
    val miniTrackBlur by rememberTransitionMotionBlur(key = track.id, peakBlurPx = 14f, decayMs = 220)
    val animatedAmbient by animateColorAsState(
        targetValue = ambientColor,
        animationSpec = tween(600),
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
                        .fillMaxWidth(smoothProgress)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                listOf(LyraColors.CobaltPrimary, LyraColors.CobaltBright)
                            )
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .directionalMotionBlur(blurX = miniTrackBlur, blurY = 0f, edgeTreatment = TileMode.Decal)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (scaleIn(initialScale = 0.88f, animationSpec = LyraMotion.snappySpring()) + fadeIn()) togetherWith
                            (scaleOut(targetScale = 0.88f) + fadeOut())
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
                        (slideInVertically { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutVertically { -it / 3 } + fadeOut(tween(180)))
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
                    animationSpec = LyraMotion.smoothTween(220),
                    label = "tabTint"
                )
                val pillWidth by animateDpAsState(
                    targetValue = if (selected) 26.dp else 0.dp,
                    animationSpec = LyraMotion.snappySpring(),
                    label = "tabPill"
                )
                val iconOffset by animateDpAsState(
                    targetValue = if (selected) (-2).dp else 0.dp,
                    animationSpec = LyraMotion.snappySpring(),
                    label = "tabLift"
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
                            .offset(y = iconOffset)
                    )
                    Text(
                        text = tab.label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                    Box(
                        modifier = Modifier
                            .width(pillWidth)
                            .height(2.5.dp)
                            .clip(CircleShape)
                            .background(LyraColors.CobaltBright)
                    )
                }
            }
        }
    }
}
