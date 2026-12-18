package com.lyra.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.DailyMix
import com.lyra.player.data.model.Track
import com.lyra.player.data.model.WeeklyListeningStats
import com.lyra.player.ui.components.AlbumArtImage
import com.lyra.player.ui.components.FilterPill
import com.lyra.player.ui.components.GlassCard
import com.lyra.player.ui.components.GlowingBluePlayButton
import com.lyra.player.ui.components.LyraBrandLogo
import com.lyra.player.ui.state.HomeFilter
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion
import java.time.LocalTime

@Composable
fun HomeScreen(
    dailyMix: DailyMix,
    filteredTracks: List<Track>,
    selectedFilter: HomeFilter,
    weeklyStats: WeeklyListeningStats,
    isScanning: Boolean,
    isPlaying: Boolean,
    currentTrackId: Long?,
    onSelectFilter: (HomeFilter) -> Unit,
    onSearchClick: () -> Unit,
    onRescanClick: () -> Unit,
    onPlayDailyMix: () -> Unit,
    onOpenDailyMixDetail: () -> Unit,
    onTrackClick: (List<Track>, Int, String) -> Unit,
    onSeeAllFiltered: () -> Unit,
    modifier: Modifier = Modifier
) {
    val greeting = remember {
        when (LocalTime.now().hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Late night"
        }
    }
    val sectionTitle = when (selectedFilter) {
        HomeFilter.FOR_YOU -> "Most played"
        HomeFilter.MOST_PLAYED -> "Most played"
        HomeFilter.FAVORITES -> "Your favorites"
        HomeFilter.RECENT -> "Recently added"
        HomeFilter.LONG_MIX -> "Extended cuts"
    }
    val listState = rememberLazyListState()
    val rowState = rememberLazyListState()
    val previewList = remember(filteredTracks) { filteredTracks.take(15) }
    val isMixPlaying = remember(isPlaying, currentTrackId, dailyMix.tracks) {
        isPlaying && dailyMix.tracks.any { it.id == currentTrackId }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(LyraColors.Obsidian)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LyraBrandLogo()
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(LyraColors.SurfaceCard)
                            .border(1.dp, LyraColors.GlassStroke, CircleShape)
                            .clickable(onClick = onSearchClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = LyraColors.TextPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(LyraColors.CobaltBright, LyraColors.CobaltDeep))
                            )
                            .clickable(onClick = onRescanClick),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Rescan offline music",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "greeting") {
            Text(
                text = greeting,
                style = MaterialTheme.typography.displaySmall,
                color = LyraColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        item(key = "filters") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(HomeFilter.entries, key = { it.name }) { filter ->
                    FilterPill(
                        label = filter.label,
                        selected = filter == selectedFilter,
                        onClick = { onSelectFilter(filter) }
                    )
                }
            }
        }

        item(key = "daily_mix") {
            Spacer(Modifier.height(6.dp))
            DailyMixHeroCard(
                dailyMix = dailyMix,
                isMixPlaying = isMixPlaying,
                onCardClick = onOpenDailyMixDetail,
                onPlayClick = onPlayDailyMix,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        item(key = "filtered_section") {
            Spacer(Modifier.height(26.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = sectionTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = LyraColors.TextPrimary
                )
                Text(
                    text = "See all",
                    color = LyraColors.CobaltBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onSeeAllFiltered)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(14.dp))
            if (previewList.isEmpty()) {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isScanning) "Scanning local audio..." else "No local audio files found",
                            color = LyraColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Add MP3, FLAC, WAV, AAC, or OPUS tracks to your phone and tap the refresh button above.",
                            color = LyraColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyRow(
                    state = rowState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(
                        items = previewList,
                        key = { _, t -> t.id },
                        contentType = { _, _ -> "home_track_card" }
                    ) { idx, track ->
                        Column(
                            modifier = Modifier
                                .width(146.dp)
                                .animateItem(
                                    fadeInSpec = LyraMotion.smoothTween(200),
                                    placementSpec = LyraMotion.ListPlacementSpring,
                                    fadeOutSpec = LyraMotion.smoothTween(150)
                                )
                                .clickable { onTrackClick(filteredTracks, idx, sectionTitle) }
                        ) {
                            AlbumArtImage(
                                albumArtUri = track.albumArtUri,
                                seedId = track.id,
                                modifier = Modifier
                                    .size(146.dp)
                                    .border(
                                        width = if (track.id == currentTrackId) 1.5.dp else 1.dp,
                                        color = if (track.id == currentTrackId) LyraColors.CobaltBright else LyraColors.GlassStroke,
                                        shape = RoundedCornerShape(20.dp)
                                    ),
                                shape = RoundedCornerShape(20.dp),
                                sizePx = 320
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = track.title,
                                color = if (track.id == currentTrackId) LyraColors.CobaltBright else LyraColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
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
                    }
                }
            }
        }

        item(key = "weekly_stats") {
            Spacer(Modifier.height(24.dp))
            WeeklyStatsCard(
                stats = weeklyStats,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }
    }
}

@Composable
private fun DailyMixHeroCard(
    dailyMix: DailyMix,
    isMixPlaying: Boolean,
    onCardClick: () -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbs = remember(dailyMix.tracks) { dailyMix.tracks.distinctBy { it.albumId }.take(3) }
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        accentGlowColor = LyraColors.CobaltPrimary,
        onClick = onCardClick
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = dailyMix.numberLabel,
                color = LyraColors.CobaltBright,
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = dailyMix.title,
                color = LyraColors.TextPrimary,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = dailyMix.subtitleArtists,
                color = LyraColors.TextSecondary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (thumbs.isNotEmpty()) {
                        Box(modifier = Modifier.width((28 + (thumbs.size - 1) * 16).dp).height(30.dp)) {
                            thumbs.forEachIndexed { idx, t ->
                                AlbumArtImage(
                                    albumArtUri = t.albumArtUri,
                                    seedId = t.id,
                                    modifier = Modifier
                                        .offset(x = (idx * 16).dp)
                                        .size(30.dp)
                                        .border(1.5.dp, Color(0xFF0E121D), RoundedCornerShape(8.dp)),
                                    shape = RoundedCornerShape(8.dp),
                                    sizePx = 100
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(
                        text = if (dailyMix.tracks.isEmpty()) {
                            "Offline smart mix"
                        } else {
                            "${dailyMix.tracks.size} songs · ${dailyMix.totalDurationFormatted}"
                        },
                        color = LyraColors.TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                GlowingBluePlayButton(
                    isPlaying = isMixPlaying,
                    onClick = onPlayClick,
                    size = 48.dp,
                    iconSize = 24.dp
                )
            }
        }
    }
}

@Composable
private fun WeeklyStatsCard(
    stats: WeeklyListeningStats,
    modifier: Modifier = Modifier
) {
    val dayLetters = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val maxDay = (stats.dailySeconds.maxOrNull() ?: 1L).coerceAtLeast(1L)
    val todayBrush = remember { Brush.verticalGradient(listOf(LyraColors.CobaltBright, LyraColors.CobaltDeep)) }
    val idleBrush = remember { Brush.verticalGradient(listOf(Color(0xFF283047), Color(0xFF1A2030))) }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "THIS WEEK",
                    color = LyraColors.TextMuted,
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.3.sp
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stats.formattedTotal,
                        color = LyraColors.TextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    )
                    val growthSign = if (stats.growthPercent >= 0) "+" else ""
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(LyraColors.CobaltPrimary.copy(alpha = 0.22f))
                            .border(1.dp, LyraColors.CobaltBright.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "$growthSign${stats.growthPercent}%",
                            color = LyraColors.CobaltBright,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.height(62.dp)
            ) {
                stats.dailySeconds.forEachIndexed { idx, secs ->
                    val isToday = idx == stats.todayIndex
                    val frac = if (secs <= 0L) 0.14f else (secs.toFloat() / maxDay.toFloat()).coerceIn(0.22f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .width(8.dp),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (isToday) todayBrush else idleBrush)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = dayLetters[idx],
                            color = if (isToday) Color.White else LyraColors.TextMuted,
                            fontSize = 9.sp,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
