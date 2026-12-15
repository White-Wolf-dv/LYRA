package com.lyra.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lyra.player.data.model.CollectionViewData
import com.lyra.player.data.model.formatDurationVerbose
import com.lyra.player.ui.components.FloatingMiniPlayer
import com.lyra.player.ui.components.LyraBottomBar
import com.lyra.player.ui.components.TrackOptionsSheet
import com.lyra.player.ui.screens.CollectionDetailScreen
import com.lyra.player.ui.screens.FoldersScreen
import com.lyra.player.ui.screens.HomeScreen
import com.lyra.player.ui.screens.LibraryScreen
import com.lyra.player.ui.screens.NowPlayingScreen
import com.lyra.player.ui.screens.SearchScreen
import com.lyra.player.ui.state.LyraViewModel
import com.lyra.player.ui.state.MainTab
import com.lyra.player.ui.theme.LyraColors

@Composable
fun LyraRootApp(viewModel: LyraViewModel) {
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playCounts by viewModel.playCounts.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val weeklyStats by viewModel.weeklyStats.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val eqState by viewModel.equalizer.collectAsStateWithLifecycle()
    val outputDevice by viewModel.outputDevice.collectAsStateWithLifecycle()
    val volumeFraction by viewModel.volumeFraction.collectAsStateWithLifecycle()

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val selectedHomeFilter by viewModel.selectedHomeFilter.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeCollection by viewModel.activeCollection.collectAsStateWithLifecycle()
    val isNowPlayingOpen by viewModel.isNowPlayingOpen.collectAsStateWithLifecycle()
    val manualEqInPortrait by viewModel.manualEqModeInPortrait.collectAsStateWithLifecycle()
    val trackForOptions by viewModel.trackForOptions.collectAsStateWithLifecycle()

    val dailyMix by viewModel.dailyMix.collectAsStateWithLifecycle()
    val homeFilteredTracks by viewModel.homeFilteredTracks.collectAsStateWithLifecycle()

    BackHandler(enabled = isNowPlayingOpen || activeCollection != null) {
        when {
            isNowPlayingOpen -> viewModel.closeNowPlaying()
            activeCollection != null -> viewModel.closeCollection()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LyraColors.Obsidian)
    ) {
        // Main Content Layer
        val openCollection = activeCollection
        if (openCollection != null) {
            CollectionDetailScreen(
                collection = openCollection,
                playCounts = playCounts,
                currentTrackId = playback.currentTrack?.id,
                isPlaying = playback.isPlaying,
                onBack = viewModel::closeCollection,
                onPlayAll = { list, shuffle ->
                    viewModel.playTracks(list, 0, openCollection.title, shuffle = shuffle, openPlayer = true)
                },
                onTrackClick = { list, idx ->
                    viewModel.playTracks(list, idx, openCollection.title, shuffle = false, openPlayer = true)
                },
                onTrackMoreClick = { viewModel.showTrackOptions(it) },
                onDeletePlaylist = { id -> viewModel.deletePlaylist(id) }
            )
        } else {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    dailyMix = dailyMix,
                    filteredTracks = homeFilteredTracks,
                    selectedFilter = selectedHomeFilter,
                    weeklyStats = weeklyStats,
                    isScanning = isScanning,
                    isPlaying = playback.isPlaying,
                    currentTrackId = playback.currentTrack?.id,
                    onSelectFilter = viewModel::selectHomeFilter,
                    onSearchClick = { viewModel.selectTab(MainTab.SEARCH) },
                    onRescanClick = viewModel::rescanLibrary,
                    onPlayDailyMix = viewModel::playDailyMix,
                    onOpenDailyMixDetail = {
                        viewModel.openCollection(
                            CollectionViewData(
                                id = "daily_mix_01",
                                categoryLabel = dailyMix.numberLabel,
                                title = dailyMix.title,
                                subtitleMeta = "Smart Mix · ${dailyMix.tracks.size} songs · ${dailyMix.totalDurationFormatted}",
                                tracks = dailyMix.tracks
                            )
                        )
                    },
                    onTrackClick = { list, idx, src ->
                        viewModel.playTracks(list, idx, src, shuffle = false, openPlayer = true)
                    },
                    onSeeAllFiltered = {
                        viewModel.openCollection(
                            CollectionViewData(
                                id = "home_${selectedHomeFilter.name}",
                                categoryLabel = "COLLECTION",
                                title = selectedHomeFilter.label,
                                subtitleMeta = "Local · ${homeFilteredTracks.size} songs · ${formatDurationVerbose(homeFilteredTracks.sumOf { it.durationMs })}",
                                tracks = homeFilteredTracks
                            )
                        )
                    }
                )

                MainTab.SEARCH -> SearchScreen(
                    query = searchQuery,
                    allTracks = tracks,
                    currentTrackId = playback.currentTrack?.id,
                    isPlaying = playback.isPlaying,
                    onQueryChange = viewModel::updateSearchQuery,
                    onTrackClick = { list, idx ->
                        viewModel.playTracks(list, idx, "Search Results", shuffle = false, openPlayer = true)
                    },
                    onTrackMoreClick = { viewModel.showTrackOptions(it) }
                )

                MainTab.LIBRARY -> LibraryScreen(
                    allTracks = tracks,
                    favoriteIds = favoriteIds,
                    playCounts = playCounts,
                    playlists = playlists,
                    albums = albums,
                    artists = artists,
                    onOpenCollection = viewModel::openCollection,
                    onCreatePlaylist = viewModel::createPlaylist
                )

                MainTab.FOLDERS -> FoldersScreen(
                    folders = folders,
                    onOpenFolder = viewModel::openCollection
                )
            }
        }

        // Bottom Floating Mini-Player + Bottom Navigation Bar
        Column(modifier = Modifier.align(Alignment.BottomCenter)) {
            val activeTrack = playback.currentTrack
            if (activeTrack != null && !isNowPlayingOpen) {
                val frac = if (playback.durationMs > 0L) {
                    (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f

                FloatingMiniPlayer(
                    track = activeTrack,
                    isPlaying = playback.isPlaying,
                    progressFraction = frac,
                    ambientColor = playback.ambientColor,
                    onOpenPlayer = viewModel::openNowPlaying,
                    onTogglePlay = viewModel::togglePlayPause,
                    onNext = viewModel::skipNext
                )
            }
            LyraBottomBar(
                selectedTab = selectedTab,
                onSelectTab = viewModel::selectTab
            )
        }

        // Full-Screen Now Playing Overlay (Portrait Orbital Vinyl <-> Landscape Studio Equalizer)
        AnimatedVisibility(
            visible = isNowPlayingOpen && playback.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut()
        ) {
            val currentId = playback.currentTrack?.id
            NowPlayingScreen(
                playback = playback,
                eqState = eqState,
                isFavorite = currentId != null && currentId in favoriteIds,
                volumeFraction = volumeFraction,
                outputDevice = outputDevice,
                manualEqInPortrait = manualEqInPortrait,
                onCollapse = viewModel::closeNowPlaying,
                onTogglePortraitEq = viewModel::togglePortraitEqMode,
                onTogglePlayPause = viewModel::togglePlayPause,
                onSkipNext = viewModel::skipNext,
                onSkipPrevious = viewModel::skipPrevious,
                onSeekTo = viewModel::seekTo,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleFavorite = { currentId?.let { viewModel.toggleFavorite(it) } },
                onVolumeChange = viewModel::setVolume,
                onJumpQueueIndex = viewModel::jumpToQueueIndex,
                onRemoveQueueIndex = viewModel::removeFromQueue,
                onSelectEqPreset = viewModel::selectEqPreset,
                onUpdateEqBand = viewModel::updateEqBand,
                onUpdateBass = viewModel::updateBass,
                onUpdateTreble = viewModel::updateTreble,
                onToggleSpatial = viewModel::setSpatialAudio
            )
        }

        // Per-Track Options Bottom Sheet
        val optTrack = trackForOptions
        if (optTrack != null) {
            TrackOptionsSheet(
                track = optTrack,
                isFavorite = optTrack.id in favoriteIds,
                playlists = playlists,
                onToggleFavorite = { viewModel.toggleFavorite(optTrack.id) },
                onPlayNext = { viewModel.addToQueueNext(optTrack) },
                onAddToPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, optTrack.id) },
                onCreatePlaylist = viewModel::createPlaylist,
                onDismiss = { viewModel.showTrackOptions(null) }
            )
        }
    }
}
