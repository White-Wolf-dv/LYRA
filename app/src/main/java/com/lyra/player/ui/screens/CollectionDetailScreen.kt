package com.lyra.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.CollectionViewData
import com.lyra.player.data.model.Track
import com.lyra.player.ui.components.AlbumArtImage
import com.lyra.player.ui.components.AnimatedEqualizerBars
import com.lyra.player.ui.components.CollageCover2x2
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion

@Composable
fun CollectionDetailScreen(
    collection: CollectionViewData,
    playCounts: Map<Long, Int>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onBack: () -> Unit,
    onPlayAll: (List<Track>, Boolean) -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    onDeletePlaylist: ((Long) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var selectedSortTab by remember(collection.id) { mutableIntStateOf(0) }
    val sortTabs = remember { listOf("All tracks", "Most played", "A – Z") }
    val sortedTracks = remember(collection.tracks, selectedSortTab, playCounts) {
        when (selectedSortTab) {
            1 -> collection.tracks.sortedByDescending { playCounts[it.id] ?: 0 }
            2 -> collection.tracks.sortedBy { it.title.lowercase() }
            else -> collection.tracks
        }
    }
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF141826), LyraColors.Obsidian, LyraColors.Obsidian)
                )
            )
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item(key = "top_bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.ChevronLeft, "Back", tint = Color.White, modifier = Modifier.size(24.dp))
                }
                if (collection.userPlaylistId != null && onDeletePlaylist != null) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { onDeletePlaylist(collection.userPlaylistId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Delete, "Delete playlist", tint = LyraColors.TextSecondary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        item(key = "hero") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollageCover2x2(
                    tracks = collection.tracks,
                    modifier = Modifier.size(112.dp),
                    cornerRadius = 20.dp
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection.categoryLabel,
                        color = LyraColors.CobaltBright,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = collection.title,
                        color = LyraColors.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = collection.subtitleMeta,
                        color = LyraColors.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(LyraColors.CobaltBright, LyraColors.CobaltDeep))
                                )
                                .clickable { onPlayAll(sortedTracks, false) }
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Text("Play", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(LyraColors.SurfaceCard)
                                .border(BorderStroke(1.dp, LyraColors.GlassStroke), RoundedCornerShape(50))
                                .clickable { onPlayAll(sortedTracks, true) }
                                .padding(horizontal = 15.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = LyraColors.TextPrimary, modifier = Modifier.size(16.dp))
                            Text("Shuffle", color = LyraColors.TextPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        item(key = "sort_tabs") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF0E111B))
                    .border(1.dp, LyraColors.GlassStroke, RoundedCornerShape(14.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sortTabs.forEachIndexed { idx, label ->
                    val active = idx == selectedSortTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) Color(0xFF1D2335) else Color.Transparent)
                            .clickable { selectedSortTab = idx }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else LyraColors.TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        itemsIndexed(
            items = sortedTracks,
            key = { _, t -> t.id },
            contentType = { _, _ -> "collection_track_row" }
        ) { idx, track ->
            val isCurrent = track.id == currentTrackId
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = LyraMotion.smoothTween(200),
                        placementSpec = LyraMotion.ListPlacementSpring,
                        fadeOutSpec = LyraMotion.smoothTween(150)
                    )
                    .clickable { onTrackClick(sortedTracks, idx) }
                    .background(if (isCurrent) LyraColors.CobaltPrimary.copy(alpha = 0.12f) else Color.Transparent)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.width(26.dp), contentAlignment = Alignment.CenterStart) {
                    if (isCurrent) {
                        AnimatedEqualizerBars(isPlaying = isPlaying)
                    } else {
                        Text(
                            text = "${idx + 1}",
                            color = LyraColors.TextMuted,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                AlbumArtImage(
                    albumArtUri = track.albumArtUri,
                    seedId = track.id,
                    modifier = Modifier.size(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    sizePx = 140
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        color = if (isCurrent) LyraColors.CobaltBright else LyraColors.TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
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
                Text(
                    text = track.formattedDuration,
                    color = LyraColors.TextMuted,
                    fontSize = 12.sp
                )
                IconButton(onClick = { onTrackMoreClick(track) }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "Options",
                        tint = LyraColors.TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
