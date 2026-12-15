package com.lyra.player.data.repository

import com.lyra.player.data.db.LyraDatabase
import com.lyra.player.data.media.AudioMetadataReader
import com.lyra.player.data.media.LocalMediaScanner
import com.lyra.player.data.model.AlbumGroup
import com.lyra.player.data.model.ArtistGroup
import com.lyra.player.data.model.AudioQualityInfo
import com.lyra.player.data.model.DailyMix
import com.lyra.player.data.model.FolderGroup
import com.lyra.player.data.model.LyricLine
import com.lyra.player.data.model.Track
import com.lyra.player.data.model.UserPlaylist
import com.lyra.player.data.model.WeeklyListeningStats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.LocalTime

class MusicRepository(
    private val scanner: LocalMediaScanner,
    private val db: LyraDatabase,
    private val metadataReader: AudioMetadataReader
) {
    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    private val _folders = MutableStateFlow<List<FolderGroup>>(emptyList())
    val folders: StateFlow<List<FolderGroup>> = _folders.asStateFlow()

    private val _albums = MutableStateFlow<List<AlbumGroup>>(emptyList())
    val albums: StateFlow<List<AlbumGroup>> = _albums.asStateFlow()

    private val _artists = MutableStateFlow<List<ArtistGroup>>(emptyList())
    val artists: StateFlow<List<ArtistGroup>> = _artists.asStateFlow()

    private val _favoriteIds = MutableStateFlow<Set<Long>>(emptySet())
    val favoriteIds: StateFlow<Set<Long>> = _favoriteIds.asStateFlow()

    private val _playCounts = MutableStateFlow<Map<Long, Int>>(emptyMap())
    val playCounts: StateFlow<Map<Long, Int>> = _playCounts.asStateFlow()

    private val _playlists = MutableStateFlow<List<UserPlaylist>>(emptyList())
    val playlists: StateFlow<List<UserPlaylist>> = _playlists.asStateFlow()

    private val _weeklyStats = MutableStateFlow(
        WeeklyListeningStats(0L, 0, List(7) { 0L }, 0)
    )
    val weeklyStats: StateFlow<WeeklyListeningStats> = _weeklyStats.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    suspend fun refreshLibrary() {
        _isScanning.value = true
        try {
            val scanned = scanner.scanAllAudio()
            _tracks.value = scanned
            _folders.value = scanned
                .groupBy { it.folderPath }
                .map { (path, list) ->
                    FolderGroup(
                        name = list.first().folderName,
                        path = path,
                        tracks = list
                    )
                }
                .sortedByDescending { it.tracks.size }

            _albums.value = scanned
                .groupBy { it.albumId }
                .map { (albumId, list) ->
                    val first = list.first()
                    AlbumGroup(
                        albumId = albumId,
                        title = first.album,
                        artist = first.artist,
                        albumArtUri = first.albumArtUri,
                        tracks = list
                    )
                }
                .sortedBy { it.title.lowercase() }

            _artists.value = scanned
                .groupBy { it.artist }
                .map { (artist, list) -> ArtistGroup(artist, list) }
                .sortedByDescending { it.tracks.size }

            refreshUserData()
        } finally {
            _isScanning.value = false
        }
    }

    suspend fun refreshUserData() = withContext(Dispatchers.IO) {
        _favoriteIds.value = db.getFavoriteIds()
        _playCounts.value = db.getPlayCounts()
        _playlists.value = db.getPlaylists()
        _weeklyStats.value = db.getWeeklyListeningStats()
    }

    suspend fun toggleFavorite(trackId: Long): Boolean = withContext(Dispatchers.IO) {
        val isFav = db.toggleFavorite(trackId)
        _favoriteIds.value = db.getFavoriteIds()
        isFav
    }

    suspend fun recordPlay(trackId: Long) = withContext(Dispatchers.IO) {
        db.recordPlay(trackId)
        _playCounts.value = db.getPlayCounts()
    }

    suspend fun addListeningSeconds(seconds: Long) = withContext(Dispatchers.IO) {
        db.addListeningSeconds(seconds)
        _weeklyStats.value = db.getWeeklyListeningStats()
    }

    suspend fun createPlaylist(name: String) = withContext(Dispatchers.IO) {
        if (name.isBlank()) return@withContext
        db.createPlaylist(name)
        _playlists.value = db.getPlaylists()
    }

    suspend fun deletePlaylist(playlistId: Long) = withContext(Dispatchers.IO) {
        db.deletePlaylist(playlistId)
        _playlists.value = db.getPlaylists()
    }

    suspend fun addTrackToPlaylist(playlistId: Long, trackId: Long) = withContext(Dispatchers.IO) {
        db.addTrackToPlaylist(playlistId, trackId)
        _playlists.value = db.getPlaylists()
    }

    suspend fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) = withContext(Dispatchers.IO) {
        db.removeTrackFromPlaylist(playlistId, trackId)
        _playlists.value = db.getPlaylists()
    }

    suspend fun readQualityInfo(track: Track): AudioQualityInfo = metadataReader.readQualityInfo(track)

    suspend fun readSyncedLyrics(track: Track): List<LyricLine> = metadataReader.readSyncedLyrics(track)

    fun buildSmartDailyMix(allTracks: List<Track>, favorites: Set<Long>, counts: Map<Long, Int>): DailyMix {
        val hour = LocalTime.now().hour
        val mixTitle = when (hour) {
            in 5..11 -> "Morning Clarity"
            in 12..16 -> "Afternoon Focus"
            in 17..20 -> "Golden Hour Flow"
            else -> "Late Night Drive"
        }

        val scored = allTracks.sortedByDescending { track ->
            val favBonus = if (track.id in favorites) 15 else 0
            val playScore = (counts[track.id] ?: 0).coerceAtMost(20)
            // Deterministic daily rotation seed so the offline mix stays fresh each day
            val daySeed = ((track.id * 31L + java.time.LocalDate.now().dayOfYear * 17L) % 19).toInt()
            favBonus + playScore + daySeed
        }.take(32)

        val topArtists = scored
            .map { it.artist }
            .distinct()
            .filterNot { it == "Unknown Artist" }
            .take(3)

        val subtitle = when {
            topArtists.isEmpty() -> "Your offline library mix"
            topArtists.size >= 3 -> "${topArtists[0]}, ${topArtists[1]},\n${topArtists[2]} and more"
            else -> topArtists.joinToString(", ")
        }

        return DailyMix(
            numberLabel = "DAILY MIX · 01",
            title = mixTitle,
            subtitleArtists = subtitle,
            tracks = scored
        )
    }

    fun getMostPlayed(allTracks: List<Track>, counts: Map<Long, Int>): List<Track> {
        return allTracks.sortedWith(
            compareByDescending<Track> { counts[it.id] ?: 0 }
                .thenByDescending { it.dateAddedSec }
        )
    }
}
