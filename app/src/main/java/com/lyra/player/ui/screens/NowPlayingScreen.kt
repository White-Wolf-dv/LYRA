package com.lyra.player.ui.screens

import android.content.res.Configuration
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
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

    val animatedAmbient by animateColorAsState(
        targetValue = playback.ambientColor,
        animationSpec = tween(700),
        label = "ambientGlow"
    )

    var showLyricsSheet by remember { mutableStateOf(false) }
    var showQueueSheet by remember { mutableStateOf(false) }

    val progressFraction = if (playback.durationMs > 0L) {
        (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    if (isLandscape) {
        // =========================================================================
        // LANDSCAPE STUDIO EQUALIZER MODE (AUTO-SWITCH ON ROTATION)
        // =========================================================================
        Row(
            modifier = modifier
                .fillMaxSize()
                .background(LyraColors.Obsidian)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(animatedAmbient.copy(alpha = 0.25f), Color.Transparent),
                            center = Offset(size.width * 0.14f, size.height * 0.35f),
                            radius = (size.maxDimension * 0.55f).coerceAtLeast(1f)
                        ),
                        radius = (size.maxDimension * 0.55f).coerceAtLeast(1f),
                        center = Offset(size.width * 0.14f, size.height * 0.35f)
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Left Mini-NowPlaying Studio Column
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
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable(onClick = onCollapse),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowDown, "Collapse", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = playback.qualityInfo.badgeText,
                        color = LyraColors.TextSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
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
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        color = LyraColors.TextSecondary,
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
                        IconButton(onClick = onSkipPrevious) {
                            Icon(Icons.Rounded.SkipPrevious, "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        GlowingBluePlayButton(
                            isPlaying = playback.isPlaying,
                            onClick = onTogglePlayPause,
                            size = 48.dp,
                            iconSize = 24.dp
                        )
                        IconButton(onClick = onSkipNext) {
                            Icon(Icons.Rounded.SkipNext, "Next", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                    }
                }
            }

            // Right Studio 10-Band Equalizer Panel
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
        // =========================================================================
        // PORTRAIT MODE: ORBITAL VINYL PLAYER + DYNAMIC AMBIENT GLOW
        // =========================================================================
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(LyraColors.Obsidian)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                animatedAmbient.copy(alpha = 0.56f),
                                animatedAmbient.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.28f),
                            radius = (size.maxDimension * 0.62f).coerceAtLeast(1f)
                        ),
                        radius = (size.maxDimension * 0.62f).coerceAtLeast(1f),
                        center = Offset(size.width * 0.5f, size.height * 0.28f)
                    )
                }
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.KeyboardArrowDown, "Collapse", tint = Color.White, modifier = Modifier.size(24.dp))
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
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Studio EQ manual toggle (great when device auto-rotate is locked)
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (manualEqInPortrait) LyraColors.CobaltPrimary.copy(alpha = 0.35f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (manualEqInPortrait) LyraColors.CobaltBright else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable(onClick = onTogglePortraitEq),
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

            Spacer(Modifier.weight(0.55f))

            if (manualEqInPortrait) {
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
                // Orbital Vinyl Disc + Circular Seekbar + Prev/Next Satellites + Horizontal Swipe
                var swipeAccum = 0f
                Box(
                    modifier = Modifier.pointerInput(track.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccum = 0f },
                            onHorizontalDrag = { _, dragAmount -> swipeAccum += dragAmount },
                            onDragEnd = {
                                if (swipeAccum < -90f) onSkipNext()
                                else if (swipeAccum > 90f) onSkipPrevious()
                            }
                        )
                    },
                    contentAlignment = Alignment.Center
                ) {
                    OrbitalVinylStage(
                        currentTrack = track,
                        previousTrack = playback.previousTrack,
                        nextTrack = playback.nextTrack,
                        isPlaying = playback.isPlaying,
                        progressFraction = progressFraction,
                        ambientColor = animatedAmbient,
                        onSeekFraction = { frac -> onSeekTo((frac * playback.durationMs).toLong()) },
                        onPreviousClick = onSkipPrevious,
                        onNextClick = onSkipNext,
                        stageSize = 312.dp
                    )
                }
            }

            Spacer(Modifier.weight(0.65f))

            // Track Title, Artist & Favorite Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = Color.White,
                        fontSize = 23.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.artist,
                        color = LyraColors.TextSecondary,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isFavorite) LyraColors.CobaltPrimary.copy(alpha = 0.22f)
                            else Color.White.copy(alpha = 0.08f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isFavorite) LyraColors.CobaltBright.copy(alpha = 0.5f) else LyraColors.GlassStroke,
                            shape = CircleShape
                        )
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = if (isFavorite) LyraColors.CobaltBright else Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Elapsed Time | SPATIAL & HI-RES Badges | Remaining Time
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
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (eqState.spatialAudioEnabled) LyraColors.CobaltPrimary.copy(alpha = 0.25f)
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (eqState.spatialAudioEnabled) LyraColors.CobaltBright.copy(alpha = 0.6f) else LyraColors.GlassStroke,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable { onToggleSpatial(!eqState.spatialAudioEnabled) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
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
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.07f))
                            .border(
                                width = 1.dp,
                                color = if (playback.qualityInfo.isHiRes) Color(0x66FBBF24) else LyraColors.GlassStroke,
                                shape = RoundedCornerShape(6.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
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

            // Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onToggleShuffle) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (playback.shuffleEnabled) LyraColors.CobaltBright else LyraColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(onClick = onSkipPrevious) {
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
                IconButton(onClick = onSkipNext) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onCycleRepeat) {
                    Icon(
                        imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = "Repeat",
                        tint = if (playback.repeatMode != RepeatMode.OFF) LyraColors.CobaltBright else LyraColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // Hardware Volume Control Row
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
                        activeTrackColor = Color.White.copy(alpha = 0.85f),
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                Icon(Icons.Rounded.VolumeUp, null, tint = LyraColors.TextMuted, modifier = Modifier.size(18.dp))
            }

            Spacer(Modifier.height(14.dp))

            // Bottom Utility Row: Output Device Pill | Lyrics | Queue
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
                        .background(LyraColors.CobaltPrimary.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, LyraColors.CobaltBright.copy(alpha = 0.35f)), RoundedCornerShape(50))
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

                IconButton(onClick = { showLyricsSheet = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Lyrics,
                        contentDescription = "Lyrics",
                        tint = if (playback.lyrics.isNotEmpty()) Color.White else LyraColors.TextSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                IconButton(onClick = { showQueueSheet = true }) {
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
