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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.AlbumGroup
import com.lyra.player.data.model.ArtistGroup
import com.lyra.player.data.model.CollectionViewData
import com.lyra.player.data.model.Track
import com.lyra.player.data.model.UserPlaylist
import com.lyra.player.data.model.formatDurationVerbose
import com.lyra.player.ui.components.AlbumArtImage
import com.lyra.player.ui.components.CollageCover2x2
import com.lyra.player.ui.components.CreatePlaylistDialog
import com.lyra.player.ui.components.GlassCard
import com.lyra.player.ui.theme.LyraColors

@Composable
fun LibraryScreen(
    allTracks: List<Track>,
    favoriteIds: Set<Long>,
    playCounts: Map<Long, Int>,
    playlists: List<UserPlaylist>,
    albums: List<AlbumGroup>,
    artists: List<ArtistGroup>,
    onOpenCollection: (CollectionViewData) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    val favoriteTracks = remember(allTracks, favoriteIds) { allTracks.filter { it.id in favoriteIds } }
    val mostPlayedTracks = remember(allTracks, playCounts) {
        allTracks.sortedByDescending { playCounts[it.id] ?: 0 }
    }
    val allDurationLabel = remember(allTracks) { formatDurationVerbose(allTracks.sumOf { it.durationMs }) }
    val trackMap = remember(allTracks) { allTracks.associateBy { it.id } }
    val listState = rememberLazyListState()
    val albumRowState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(LyraColors.Obsidian)
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 160.dp)
    ) {
        item(key = "lib_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Library", style = MaterialTheme.typography.displaySmall, color = LyraColors.TextPrimary)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(LyraColors.CobaltPrimary.copy(alpha = 0.2f))
                        .border(1.dp, LyraColors.CobaltBright.copy(alpha = 0.45f), RoundedCornerShape(50))
                        .clickable { showCreateDialog = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, tint = LyraColors.CobaltBright, modifier = Modifier.size(16.dp))
                    Text("Playlist", color = LyraColors.CobaltBright, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item(key = "quick_tiles") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                QuickCollectionTile(
                    icon = Icons.Rounded.Favorite,
                    title = "Favorites",
                    subtitle = "${favoriteTracks.size} songs",
                    accent = Color(0xFF4F7BFF),
                    onClick = {
                        onOpenCollection(
                            CollectionViewData(
                                id = "favorites",
                                categoryLabel = "SMART PLAYLIST",
                                title = "Favorites",
                                subtitleMeta = "Local · ${favoriteTracks.size} songs · ${formatDurationVerbose(favoriteTracks.sumOf { it.durationMs })}",
                                tracks = favoriteTracks
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
                QuickCollectionTile(
                    icon = Icons.Rounded.TrendingUp,
                    title = "Most Played",
                    subtitle = "${mostPlayedTracks.size} songs",
                    accent = Color(0xFF38BDF8),
                    onClick = {
                        onOpenCollection(
                            CollectionViewData(
                                id = "most_played",
                                categoryLabel = "SMART PLAYLIST",
                                title = "Most Played",
                                subtitleMeta = "Local · ${mostPlayedTracks.size} songs · ${formatDurationVerbose(mostPlayedTracks.sumOf { it.durationMs })}",
                                tracks = mostPlayedTracks
                            )
                        )
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(12.dp))
            QuickCollectionTile(
                icon = Icons.Rounded.MusicNote,
                title = "All Local Songs",
                subtitle = "${allTracks.size} tracks · $allDurationLabel",
                accent = LyraColors.CobaltPrimary,
                onClick = {
                    onOpenCollection(
                        CollectionViewData(
                            id = "all_songs",
                            categoryLabel = "OFFLINE LIBRARY",
                            title = "All Songs",
                            subtitleMeta = "Local · ${allTracks.size} songs · $allDurationLabel",
                            tracks = allTracks
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            )
        }

        if (playlists.isNotEmpty()) {
            item(key = "playlists_title") {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Your Playlists",
                    style = MaterialTheme.typography.titleLarge,
                    color = LyraColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
            }
            items(playlists, key = { "pl_${it.id}" }, contentType = { "playlist_row" }) { pl ->
                val plTracks = remember(pl.trackIds, trackMap) { pl.trackIds.mapNotNull { trackMap[it] } }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onOpenCollection(
                                CollectionViewData(
                                    id = "playlist_${pl.id}",
                                    categoryLabel = "PLAYLIST",
                                    title = pl.name,
                                    subtitleMeta = "Local · ${plTracks.size} songs · ${formatDurationVerbose(plTracks.sumOf { it.durationMs })}",
                                    tracks = plTracks,
                                    userPlaylistId = pl.id
                                )
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CollageCover2x2(tracks = plTracks, modifier = Modifier.size(54.dp), cornerRadius = 14.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, color = LyraColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                        Text("${plTracks.size} songs", color = LyraColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }

        if (albums.isNotEmpty()) {
            item(key = "albums_section") {
                val topAlbums = remember(albums) { albums.take(25) }
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Albums",
                    style = MaterialTheme.typography.titleLarge,
                    color = LyraColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
                LazyRow(
                    state = albumRowState,
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(topAlbums, key = { it.albumId }, contentType = { "album_card" }) { album ->
                        Column(
                            modifier = Modifier
                                .width(132.dp)
                                .clickable {
                                    onOpenCollection(
                                        CollectionViewData(
                                            id = "album_${album.albumId}",
                                            categoryLabel = "ALBUM",
                                            title = album.title,
                                            subtitleMeta = "${album.artist} · ${album.tracks.size} songs",
                                            tracks = album.tracks
                                        )
                                    )
                                }
                        ) {
                            AlbumArtImage(
                                albumArtUri = album.albumArtUri,
                                seedId = album.albumId,
                                modifier = Modifier.size(132.dp),
                                shape = RoundedCornerShape(18.dp),
                                sizePx = 260
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(album.title, color = LyraColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(album.artist, color = LyraColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        if (artists.isNotEmpty()) {
            item(key = "artists_title") {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Artists",
                    style = MaterialTheme.typography.titleLarge,
                    color = LyraColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                )
            }
            items(artists.take(20), key = { "art_${it.name}" }, contentType = { "artist_row" }) { artist ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onOpenCollection(
                                CollectionViewData(
                                    id = "artist_${artist.name}",
                                    categoryLabel = "ARTIST",
                                    title = artist.name,
                                    subtitleMeta = "Local · ${artist.tracks.size} songs · ${formatDurationVerbose(artist.tracks.sumOf { it.durationMs })}",
                                    tracks = artist.tracks
                                )
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(LyraColors.SurfaceCard)
                            .border(1.dp, LyraColors.GlassStroke, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Person, null, tint = LyraColors.CobaltBright, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(artist.name, color = LyraColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${artist.tracks.size} songs", color = LyraColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePlaylistDialog(
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun QuickCollectionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        cornerRadius = 18.dp,
        accentGlowColor = accent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, color = LyraColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1)
                Text(subtitle, color = LyraColors.TextSecondary, fontSize = 11.sp, maxLines = 1)
            }
        }
    }
}
