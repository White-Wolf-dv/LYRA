package com.lyra.player.ui.components

import android.net.Uri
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.lyra.player.data.model.Track
import com.lyra.player.ui.state.MainTab
import com.lyra.player.ui.theme.LyraColors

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
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF151A2A),
                    Color(0xFF0E121D)
                )
            )
        )
        .then(
            if (accentGlowColor != null) {
                Modifier.drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentGlowColor.copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.15f),
                            radius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                        ),
                        radius = (size.maxDimension * 0.72f).coerceAtLeast(1f),
                        center = Offset(size.width * 0.12f, size.height * 0.15f)
                    )
                }
            } else {
                Modifier
            }
        )
        .border(BorderStroke(1.dp, LyraColors.GlassStroke), shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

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
    Box(
        modifier = modifier
            .size(size)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LyraColors.CobaltGlow, Color.Transparent),
                        radius = (this.size.maxDimension * 0.85f).coerceAtLeast(1f)
                    ),
                    radius = (this.size.maxDimension * 0.85f).coerceAtLeast(1f)
                )
            }
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(LyraColors.CobaltBright, LyraColors.CobaltDeep)
                )
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = if (isPlaying) "Pause" else "Play",
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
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
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) {
                    Brush.horizontalGradient(listOf(LyraColors.CobaltPrimary, LyraColors.CobaltDeep))
                } else {
                    Brush.horizontalGradient(listOf(LyraColors.SurfaceCard, LyraColors.SurfaceCard))
                }
            )
            .border(
                width = 1.dp,
                color = if (selected) LyraColors.CobaltBright.copy(alpha = 0.55f) else LyraColors.GlassStroke,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else LyraColors.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

/**
 * Displays album art with downsampled Coil caching and a rich abstract LYRA artwork fallback
 * when a local file has no embedded cover art.
 */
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
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(chosen.third.copy(alpha = 0.65f), Color.Transparent),
                center = Offset(size.width * 0.65f, size.height * 0.35f),
                radius = (size.maxDimension * 0.6f).coerceAtLeast(1f)
            ),
            radius = (size.maxDimension * 0.6f).coerceAtLeast(1f),
            center = Offset(size.width * 0.65f, size.height * 0.35f)
        )
        // Subtle contour rings inspired by LYRA's artwork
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
    val transition = rememberInfiniteTransition(label = "eqBars")
    val h1 by transition.animateFloat(
        initialValue = 0.25f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse),
        label = "b1"
    )
    val h2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.3f,
        animationSpec = infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse),
        label = "b2"
    )
    val h3 by transition.animateFloat(
        initialValue = 0.4f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(510, easing = LinearEasing), RepeatMode.Reverse),
        label = "b3"
    )

    Canvas(modifier = modifier.size(14.dp)) {
        val barW = size.width / 5f
        val heights = if (isPlaying) listOf(h1, h2, h3) else listOf(0.35f, 0.55f, 0.35f)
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
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        ambientColor.copy(alpha = 0.34f),
                        Color(0xF0121622),
                        Color(0xF50E111A)
                    )
                )
            )
            .border(1.dp, LyraColors.GlassStrokeBright, shape)
            .clickable(onClick = onOpenPlayer)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Hairline top progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(Color.White.copy(alpha = 0.08f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .background(LyraColors.CobaltBright)
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    seedId = track.id,
                    modifier = Modifier.size(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    sizePx = 140
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = LyraColors.TextPrimary,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = LyraColors.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onTogglePlay) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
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
        color = Color(0xF507090E),
        border = BorderStroke(0.5.dp, LyraColors.GlassStroke)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp),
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
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectTab(tab) }
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.label,
                        tint = if (selected) LyraColors.CobaltBright else LyraColors.TextMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        color = if (selected) LyraColors.CobaltBright else LyraColors.TextMuted,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
