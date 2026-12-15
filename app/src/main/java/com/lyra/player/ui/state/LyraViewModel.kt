package com.lyra.player.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.lyra.player.LyraApplication
import com.lyra.player.data.media.AudioOutputMonitor
import com.lyra.player.data.model.AlbumGroup
import com.lyra.player.data.model.ArtistGroup
import com.lyra.player.data.model.CollectionViewData
import com.lyra.player.data.model.DailyMix
import com.lyra.player.data.model.EqPreset
import com.lyra.player.data.model.EqualizerState
import com.lyra.player.data.model.FolderGroup
import com.lyra.player.data.model.OutputDeviceInfo
import com.lyra.player.data.model.Track
import com.lyra.player.data.model.UserPlaylist
import com.lyra.player.data.model.WeeklyListeningStats
import com.lyra.player.data.repository.MusicRepository
import com.lyra.player.playback.LyraAudioEngine
import com.lyra.player.playback.PlaybackUiState
import com.lyra.player.playback.PlayerController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    LIBRARY("Library"),
    FOLDERS("Folders")
}

enum class HomeFilter(val label: String) {
    FOR_YOU("For you"),
    MOST_PLAYED("Most Played"),
    FAVORITES("Favorites"),
    RECENT("Recent"),
    LONG_MIX("Long Mix")
}

class LyraViewModel(
    private val repository: MusicRepository,
    private val playerController: PlayerController,
    private val audioEngine: LyraAudioEngine,
    private val outputMonitor: AudioOutputMonitor
) : ViewModel() {

    val tracks: StateFlow<List<Track>> = repository.tracks
    val folders: StateFlow<List<FolderGroup>> = repository.folders
    val albums: StateFlow<List<AlbumGroup>> = repository.albums
    val artists: StateFlow<List<ArtistGroup>> = repository.artists
    val favoriteIds: StateFlow<Set<Long>> = repository.favoriteIds
    val playCounts: StateFlow<Map<Long, Int>> = repository.playCounts
    val playlists: StateFlow<List<UserPlaylist>> = repository.playlists
    val weeklyStats: StateFlow<WeeklyListeningStats> = repository.weeklyStats
    val isScanning: StateFlow<Boolean> = repository.isScanning

    val playback: StateFlow<PlaybackUiState> = playerController.state
    val equalizer: StateFlow<EqualizerState> = audioEngine.state
    val outputDevice: StateFlow<OutputDeviceInfo> = outputMonitor.outputDevice

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _selectedHomeFilter = MutableStateFlow(HomeFilter.FOR_YOU)
    val selectedHomeFilter: StateFlow<HomeFilter> = _selectedHomeFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _activeCollection = MutableStateFlow<CollectionViewData?>(null)
    val activeCollection: StateFlow<CollectionViewData?> = _activeCollection.asStateFlow()

    private val _isNowPlayingOpen = MutableStateFlow(false)
    val isNowPlayingOpen: StateFlow<Boolean> = _isNowPlayingOpen.asStateFlow()

    private val _manualEqModeInPortrait = MutableStateFlow(false)
    val manualEqModeInPortrait: StateFlow<Boolean> = _manualEqModeInPortrait.asStateFlow()

    private val _volumeFraction = MutableStateFlow(outputMonitor.getNormalizedVolume())
    val volumeFraction: StateFlow<Float> = _volumeFraction.asStateFlow()

    private val _trackForOptions = MutableStateFlow<Track?>(null)
    val trackForOptions: StateFlow<Track?> = _trackForOptions.asStateFlow()

    val dailyMix: StateFlow<DailyMix> = combine(
        tracks,
        favoriteIds,
        playCounts
    ) { all, favs, counts ->
        repository.buildSmartDailyMix(all, favs, counts)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DailyMix("DAILY MIX · 01", "Late Night Drive", "Scanning your local music...", emptyList())
    )

    val homeFilteredTracks: StateFlow<List<Track>> = combine(
        tracks,
        favoriteIds,
        playCounts,
        selectedHomeFilter
    ) { all, favs, counts, filter ->
        when (filter) {
            HomeFilter.FOR_YOU -> repository.getMostPlayed(all, counts)
            HomeFilter.MOST_PLAYED -> repository.getMostPlayed(all, counts)
            HomeFilter.FAVORITES -> all.filter { it.id in favs }.ifEmpty { all }
            HomeFilter.RECENT -> all.sortedByDescending { it.dateAddedSec }
            HomeFilter.LONG_MIX -> all.filter { it.durationMs >= 210_000L }.ifEmpty { all }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private var initialized = false

    fun onPermissionGranted() {
        playerController.connect()
        if (!initialized) {
            initialized = true
            rescanLibrary()
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            repository.refreshLibrary()
        }
    }

    fun selectTab(tab: MainTab) {
        _activeCollection.value = null
        _selectedTab.value = tab
    }

    fun selectHomeFilter(filter: HomeFilter) {
        _selectedHomeFilter.value = filter
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun openCollection(collection: CollectionViewData) {
        _activeCollection.value = collection
    }

    fun closeCollection() {
        _activeCollection.value = null
    }

    fun openNowPlaying() {
        if (playback.value.currentTrack != null) {
            _isNowPlayingOpen.value = true
        }
    }

    fun closeNowPlaying() {
        _isNowPlayingOpen.value = false
        _manualEqModeInPortrait.value = false
    }

    fun togglePortraitEqMode() {
        _manualEqModeInPortrait.value = !_manualEqModeInPortrait.value
    }

    fun playTracks(list: List<Track>, startIndex: Int, sourceTitle: String, shuffle: Boolean = false, openPlayer: Boolean = false) {
        if (list.isEmpty()) return
        playerController.playQueue(list, startIndex, sourceTitle, shuffle)
        if (openPlayer) {
            _isNowPlayingOpen.value = true
        }
    }

    fun playDailyMix() {
        val mix = dailyMix.value
        if (mix.tracks.isNotEmpty()) {
            playTracks(mix.tracks, 0, mix.title, shuffle = false, openPlayer = true)
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun skipNext() = playerController.skipNext()
    fun skipPrevious() = playerController.skipPrevious()
    fun seekTo(ms: Long) = playerController.seekTo(ms)
    fun toggleShuffle() = playerController.toggleShuffle()
    fun cycleRepeatMode() = playerController.cycleRepeatMode()
    fun addToQueueNext(track: Track) = playerController.addToQueueNext(track)
    fun removeFromQueue(index: Int) = playerController.removeFromQueue(index)
    fun jumpToQueueIndex(index: Int) = playerController.jumpToQueueIndex(index)

    fun toggleFavorite(trackId: Long) {
        viewModelScope.launch {
            repository.toggleFavorite(trackId)
        }
    }

    fun createPlaylist(name: String) {
        viewModelScope.launch {
            repository.createPlaylist(name)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repository.deletePlaylist(playlistId)
            if (_activeCollection.value?.userPlaylistId == playlistId) {
                _activeCollection.value = null
            }
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, trackId)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, trackId)
            val active = _activeCollection.value
            if (active != null && active.userPlaylistId == playlistId) {
                _activeCollection.value = active.copy(tracks = active.tracks.filterNot { it.id == trackId })
            }
        }
    }

    fun showTrackOptions(track: Track?) {
        _trackForOptions.value = track
    }

    // Equalizer & DSP actions
    fun selectEqPreset(preset: EqPreset) = audioEngine.selectPreset(preset)
    fun updateEqBand(index: Int, gainDb: Float) = audioEngine.updateBandGain(index, gainDb)
    fun updateBass(bassDb: Float) = audioEngine.updateBass(bassDb)
    fun updateTreble(trebleDb: Float) = audioEngine.updateTreble(trebleDb)
    fun setSpatialAudio(enabled: Boolean) = audioEngine.setSpatialAudioEnabled(enabled)

    // Volume control synced with Android STREAM_MUSIC
    fun syncHardwareVolume() {
        _volumeFraction.value = outputMonitor.getNormalizedVolume()
    }

    fun setVolume(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        _volumeFraction.value = clamped
        outputMonitor.setNormalizedVolume(clamped)
    }

    class Factory(private val app: LyraApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LyraViewModel(
                repository = app.repository,
                playerController = app.playerController,
                audioEngine = app.audioEngine,
                outputMonitor = app.outputMonitor
            ) as T
        }
    }
}
