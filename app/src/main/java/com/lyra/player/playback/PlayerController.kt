package com.lyra.player.playback

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.lyra.player.data.model.AudioQualityInfo
import com.lyra.player.data.model.LyricLine
import com.lyra.player.data.model.RepeatMode
import com.lyra.player.data.model.Track
import com.lyra.player.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class PlaybackUiState(
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val sourceTitle: String = "Local Library",
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val qualityInfo: AudioQualityInfo = AudioQualityInfo(),
    val lyrics: List<LyricLine> = emptyList(),
    val ambientColor: Color = Color(0xFF1A3A7A)
) {
    val currentTrack: Track? get() = queue.getOrNull(currentIndex)
    val previousTrack: Track?
        get() = when {
            queue.isEmpty() -> null
            currentIndex > 0 -> queue[currentIndex - 1]
            else -> queue.lastOrNull()?.takeIf { queue.size > 1 }
        }
    val nextTrack: Track?
        get() = when {
            queue.isEmpty() -> null
            currentIndex in 0 until queue.lastIndex -> queue[currentIndex + 1]
            else -> queue.firstOrNull()?.takeIf { queue.size > 1 }
        }
    val previous2Track: Track?
        get() = when {
            queue.size < 3 || currentIndex !in queue.indices -> null
            else -> queue[(currentIndex - 2 + queue.size) % queue.size]
        }
    val next2Track: Track?
        get() = when {
            queue.size < 3 || currentIndex !in queue.indices -> null
            else -> queue[(currentIndex + 2) % queue.size]
        }
}

private data class PendingPlayRequest(
    val tracks: List<Track>,
    val startIndex: Int,
    val sourceTitle: String,
    val shuffle: Boolean
)

class PlayerController(
    private val context: Context,
    private val repository: MusicRepository,
    private val imageLoader: ImageLoader
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, _ -> }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate + exceptionHandler)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private var controller: MediaController? = null
    private var isConnecting = false
    private var pendingPlay: PendingPlayRequest? = null
    private var tickerJob: Job? = null
    private var trackMetaJob: Job? = null
    private var accumulatedListenMs: Long = 0L
    private var lastRecordedTrackId: Long = -1L

    fun connect() {
        if (controller != null || isConnecting) return
        isConnecting = true
        scope.launch {
            try {
                val token = SessionToken(context, ComponentName(context, LyraPlaybackService::class.java))
                val mc = MediaController.Builder(context, token).buildAsync().await()
                controller = mc
                mc.addListener(playerListener)
                syncFromPlayer(mc)
                startPositionTicker()
                val pending = pendingPlay
                if (pending != null) {
                    pendingPlay = null
                    playQueueInternal(mc, pending.tracks, pending.startIndex, pending.sourceTitle, pending.shuffle)
                }
            } catch (_: Throwable) {
            } finally {
                isConnecting = false
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.value = _state.value.copy(isPlaying = isPlaying)
            if (!isPlaying) flushListeningStats()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let { syncFromPlayer(it) }
            val track = _state.value.currentTrack
            if (track != null) {
                onTrackBecameActive(track)
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            controller?.let { syncFromPlayer(it) }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.value = _state.value.copy(shuffleEnabled = shuffleModeEnabled)
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.value = _state.value.copy(repeatMode = mapRepeatMode(repeatMode))
        }
    }

    fun playQueue(tracks: List<Track>, startIndex: Int, sourceTitle: String, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, tracks.lastIndex)
        val (boundedQueue, boundedIndex) = if (tracks.size > MAX_IPC_QUEUE_SIZE) {
            val half = MAX_IPC_QUEUE_SIZE / 2
            val start = (safeIndex - half).coerceIn(0, tracks.size - MAX_IPC_QUEUE_SIZE)
            val sub = tracks.subList(start, start + MAX_IPC_QUEUE_SIZE)
            sub to (safeIndex - start)
        } else {
            tracks to safeIndex
        }
        val mc = controller
        if (mc == null) {
            pendingPlay = PendingPlayRequest(boundedQueue, boundedIndex, sourceTitle, shuffle)
            _positionMs.value = 0L
            _state.value = _state.value.copy(
                queue = boundedQueue,
                currentIndex = boundedIndex,
                sourceTitle = sourceTitle,
                durationMs = boundedQueue[boundedIndex].durationMs,
                shuffleEnabled = shuffle
            )
            connect()
            return
        }
        playQueueInternal(mc, boundedQueue, boundedIndex, sourceTitle, shuffle)
    }

    private fun playQueueInternal(
        mc: MediaController,
        tracks: List<Track>,
        safeIndex: Int,
        sourceTitle: String,
        shuffle: Boolean
    ) {
        val items = tracks.map { it.toMediaItem() }
        _positionMs.value = 0L
        _state.value = _state.value.copy(
            queue = tracks,
            currentIndex = safeIndex,
            sourceTitle = sourceTitle,
            durationMs = tracks[safeIndex].durationMs,
            shuffleEnabled = shuffle
        )
        runCatching {
            mc.shuffleModeEnabled = shuffle
            mc.setMediaItems(items, safeIndex, 0L)
            mc.prepare()
            mc.play()
        }
        onTrackBecameActive(tracks[safeIndex])
    }

    fun addToQueueNext(track: Track) {
        val mc = controller ?: return
        val currentQueue = _state.value.queue.toMutableList()
        if (currentQueue.isEmpty()) {
            playQueue(listOf(track), 0, "Up Next")
            return
        }
        val insertIndex = (_state.value.currentIndex + 1).coerceIn(0, currentQueue.size)
        currentQueue.add(insertIndex, track)
        runCatching { mc.addMediaItem(insertIndex, track.toMediaItem()) }
        _state.value = _state.value.copy(queue = currentQueue)
    }

    fun removeFromQueue(index: Int) {
        val mc = controller ?: return
        val currentQueue = _state.value.queue.toMutableList()
        if (index !in currentQueue.indices) return
        currentQueue.removeAt(index)
        runCatching { mc.removeMediaItem(index) }
        val newCurrentIdx = mc.currentMediaItemIndex.takeIf { it in currentQueue.indices } ?: -1
        _state.value = _state.value.copy(queue = currentQueue, currentIndex = newCurrentIdx)
    }

    fun jumpToQueueIndex(index: Int) {
        val mc = controller ?: return
        if (index !in _state.value.queue.indices) return
        runCatching {
            mc.seekTo(index, 0L)
            mc.play()
        }
    }

    fun togglePlayPause() {
        val mc = controller ?: return
        runCatching {
            if (mc.isPlaying) {
                mc.pause()
            } else {
                if (mc.playbackState == Player.STATE_ENDED) {
                    mc.seekTo(0, 0L)
                }
                mc.play()
            }
        }
    }

    fun skipNext() {
        val mc = controller ?: return
        runCatching {
            if (mc.hasNextMediaItem()) {
                mc.seekToNextMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(0, 0L)
            }
            mc.play()
        }
    }

    fun skipPrevious() {
        val mc = controller ?: return
        runCatching {
            if (mc.currentPosition > 3500L) {
                mc.seekTo(0L)
            } else if (mc.hasPreviousMediaItem()) {
                mc.seekToPreviousMediaItem()
            } else if (mc.mediaItemCount > 0) {
                mc.seekTo(mc.mediaItemCount - 1, 0L)
            }
            mc.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val mc = controller ?: return
        val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
        runCatching { mc.seekTo(clamped) }
        _positionMs.value = clamped
    }

    fun toggleShuffle() {
        val mc = controller ?: return
        val next = !mc.shuffleModeEnabled
        runCatching { mc.shuffleModeEnabled = next }
        _state.value = _state.value.copy(shuffleEnabled = next)
    }

    fun cycleRepeatMode() {
        val mc = controller ?: return
        val next = when (mc.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        runCatching { mc.repeatMode = next }
        _state.value = _state.value.copy(repeatMode = mapRepeatMode(next))
    }

    private fun syncFromPlayer(mc: MediaController) {
        val idx = mc.currentMediaItemIndex
        val duration = mc.duration.takeIf { it > 0L } ?: _state.value.queue.getOrNull(idx)?.durationMs ?: 0L
        _positionMs.value = mc.currentPosition.coerceAtLeast(0L)
        _state.value = _state.value.copy(
            currentIndex = if (idx in _state.value.queue.indices) idx else _state.value.currentIndex,
            isPlaying = mc.isPlaying,
            durationMs = duration,
            shuffleEnabled = mc.shuffleModeEnabled,
            repeatMode = mapRepeatMode(mc.repeatMode)
        )
    }

    private fun startPositionTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            var lastTick = System.currentTimeMillis()
            while (isActive) {
                delay(250L)
                val now = System.currentTimeMillis()
                val elapsed = (now - lastTick).coerceIn(0L, 1000L)
                lastTick = now
                val mc = controller
                if (mc != null && mc.isPlaying) {
                    val pos = mc.currentPosition.coerceAtLeast(0L)
                    _positionMs.value = pos
                    val dur = mc.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    if (dur != _state.value.durationMs) {
                        _state.value = _state.value.copy(durationMs = dur)
                    }
                    accumulatedListenMs += elapsed
                    if (accumulatedListenMs >= 10_000L) {
                        flushListeningStats()
                    }
                }
            }
        }
    }

    private fun flushListeningStats() {
        val secs = accumulatedListenMs / 1000L
        if (secs > 0L) {
            accumulatedListenMs %= 1000L
            scope.launch {
                runCatching { repository.addListeningSeconds(secs) }
            }
        }
    }

    private fun onTrackBecameActive(track: Track) {
        if (track.id != lastRecordedTrackId) {
            lastRecordedTrackId = track.id
            scope.launch {
                runCatching { repository.recordPlay(track.id) }
            }
        }
        trackMetaJob?.cancel()
        trackMetaJob = scope.launch {
            val quality = runCatching { repository.readQualityInfo(track) }.getOrDefault(AudioQualityInfo())
            val lyrics = runCatching { repository.readSyncedLyrics(track) }.getOrDefault(emptyList())
            val ambient = extractAmbientColor(track)
            _state.value = _state.value.copy(
                qualityInfo = quality,
                lyrics = lyrics,
                ambientColor = ambient
            )
        }
    }

    private suspend fun extractAmbientColor(track: Track): Color = withContext(Dispatchers.IO) {
        val fallback = fallbackAmbientColor(track.id)
        runCatching {
            val req = ImageRequest.Builder(context)
                .data(track.albumArtUri)
                .size(128)
                .allowHardware(false)
                .build()
            val res = imageLoader.execute(req)
            val bmp: Bitmap? = (res as? SuccessResult)?.drawable?.let { (it as? BitmapDrawable)?.bitmap }
            if (bmp != null) {
                val palette = Palette.from(bmp).generate()
                val rgb = palette.vibrantSwatch?.rgb
                    ?: palette.darkVibrantSwatch?.rgb
                    ?: palette.dominantSwatch?.rgb
                    ?: palette.mutedSwatch?.rgb
                if (rgb != null) Color(rgb) else fallback
            } else {
                fallback
            }
        }.getOrDefault(fallback)
    }

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri)
            .build()
        return MediaItem.Builder()
            .setMediaId(id.toString())
            .setUri(contentUri)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun mapRepeatMode(mode: Int): RepeatMode = when (mode) {
        Player.REPEAT_MODE_ALL -> RepeatMode.ALL
        Player.REPEAT_MODE_ONE -> RepeatMode.ONE
        else -> RepeatMode.OFF
    }

    companion object {
        private const val MAX_IPC_QUEUE_SIZE = 250

        fun fallbackAmbientColor(seedId: Long): Color {
            val palette = listOf(
                Color(0xFF1D4ED8),
                Color(0xFF991B1B),
                Color(0xFF9A5B25),
                Color(0xFF5B21B6),
                Color(0xFF0F5E59)
            )
            return palette[((seedId and 0x7FFFFFFFL) % palette.size).toInt()]
        }
    }
}
