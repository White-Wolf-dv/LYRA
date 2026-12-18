package com.lyra.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.Track
import com.lyra.player.ui.components.AlbumArtImage
import com.lyra.player.ui.components.AnimatedEqualizerBars
import com.lyra.player.ui.theme.LyraColors
import com.lyra.player.ui.theme.LyraMotion

@Composable
fun SearchScreen(
    query: String,
    allTracks: List<Track>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    onQueryChange: (String) -> Unit,
    onTrackClick: (List<Track>, Int) -> Unit,
    onTrackMoreClick: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val results = remember(query, allTracks) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) {
            allTracks.take(40)
        } else {
            allTracks.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
    }
    val listState = rememberLazyListState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LyraColors.Obsidian)
            .statusBarsPadding()
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.displaySmall,
            color = LyraColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            placeholder = { Text("Songs, artists, albums, or folders...", color = LyraColors.TextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = LyraColors.TextSecondary) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Rounded.Close, "Clear", tint = LyraColors.TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = LyraColors.SurfaceCard,
                unfocusedContainerColor = LyraColors.SurfaceCard,
                focusedBorderColor = LyraColors.CobaltBright,
                unfocusedBorderColor = LyraColors.GlassStroke,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            )
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = if (query.isBlank()) "All Local Songs (${allTracks.size})" else "Matches (${results.size})",
            color = LyraColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(bottom = 160.dp)
        ) {
            itemsIndexed(
                items = results,
                key = { _, t -> t.id },
                contentType = { _, _ -> "search_track_row" }
            ) { idx, track ->
                val isCurrent = track.id == currentTrackId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(
                            fadeInSpec = LyraMotion.smoothTween(180),
                            placementSpec = LyraMotion.ListPlacementSpring,
                            fadeOutSpec = LyraMotion.smoothTween(140)
                        )
                        .clickable { onTrackClick(results, idx) }
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AlbumArtImage(
                        albumArtUri = track.albumArtUri,
                        seedId = track.id,
                        modifier = Modifier.size(48.dp),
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
                            text = "${track.artist} · ${track.folderName}",
                            color = LyraColors.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isCurrent) {
                        AnimatedEqualizerBars(isPlaying = isPlaying, modifier = Modifier.padding(end = 8.dp))
                    } else {
                        Text(track.formattedDuration, color = LyraColors.TextMuted, fontSize = 12.sp)
                    }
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
}
