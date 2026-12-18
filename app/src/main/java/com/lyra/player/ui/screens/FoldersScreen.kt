package com.lyra.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lyra.player.data.model.CollectionViewData
import com.lyra.player.data.model.FolderGroup
import com.lyra.player.data.model.formatDurationVerbose
import com.lyra.player.ui.components.GlassCard
import com.lyra.player.ui.theme.LyraColors

@Composable
fun FoldersScreen(
    folders: List<FolderGroup>,
    onOpenFolder: (CollectionViewData) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(LyraColors.Obsidian)
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 160.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "folders_header") {
            Column(modifier = Modifier.padding(vertical = 14.dp)) {
                Text("Folders", style = MaterialTheme.typography.displaySmall, color = LyraColors.TextPrimary)
                Text(
                    text = "${folders.size} audio directories on device",
                    color = LyraColors.TextSecondary,
                    fontSize = 13.sp
                )
            }
        }
        items(folders, key = { it.path }, contentType = { "folder_card" }) { folder ->
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                onClick = {
                    onOpenFolder(
                        CollectionViewData(
                            id = "folder_${folder.path}",
                            categoryLabel = "FOLDER",
                            title = folder.name,
                            subtitleMeta = "${folder.path} · ${folder.tracks.size} songs · ${formatDurationVerbose(folder.totalDurationMs)}",
                            tracks = folder.tracks
                        )
                    )
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(LyraColors.CobaltPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.FolderOpen, null, tint = LyraColors.CobaltBright, modifier = Modifier.size(23.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = folder.name,
                            color = LyraColors.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = folder.path,
                            color = LyraColors.TextMuted,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${folder.tracks.size}",
                            color = LyraColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "songs",
                            color = LyraColors.TextMuted,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}
