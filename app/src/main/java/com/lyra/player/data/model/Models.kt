package com.lyra.player.data.model

import android.net.Uri
import androidx.compose.runtime.Immutable

@Immutable
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val albumArtUri: Uri,
    val folderName: String,
    val folderPath: String,
    val filePath: String?,
    val mimeType: String,
    val bitrate: Int,
    val dateAddedSec: Long,
    val sizeBytes: Long
) {
    val formattedDuration: String
        get() = formatDuration(durationMs)
}

@Immutable
data class FolderGroup(
    val name: String,
    val path: String,
    val tracks: List<Track>
) {
    val totalDurationMs: Long get() = tracks.sumOf { it.durationMs }
}

@Immutable
data class AlbumGroup(
    val albumId: Long,
    val title: String,
    val artist: String,
    val albumArtUri: Uri,
    val tracks: List<Track>
)

@Immutable
data class ArtistGroup(
    val name: String,
    val tracks: List<Track>
)

@Immutable
data class UserPlaylist(
    val id: Long,
    val name: String,
    val trackIds: List<Long>,
    val createdAtMs: Long
)

@Immutable
data class DailyMix(
    val numberLabel: String,
    val title: String,
    val subtitleArtists: String,
    val tracks: List<Track>
) {
    val totalDurationFormatted: String
        get() = formatDurationVerbose(tracks.sumOf { it.durationMs })
}

@Immutable
data class WeeklyListeningStats(
    val totalSecondsThisWeek: Long,
    val growthPercent: Int,
    val dailySeconds: List<Long>, // 7 values: Mon..Sun
    val todayIndex: Int           // 0..6 (Mon..Sun)
) {
    val formattedTotal: String
        get() {
            val hours = totalSecondsThisWeek / 3600
            val minutes = (totalSecondsThisWeek % 3600) / 60
            return when {
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m"
                else -> "${totalSecondsThisWeek}s"
            }
        }
}

@Immutable
data class AudioQualityInfo(
    val badgeText: String = "LOCAL",
    val isHiRes: Boolean = false,
    val sampleRateHz: Int = 44100,
    val bitrateKbps: Int = 0,
    val codec: String = "AUDIO"
)

@Immutable
data class LyricLine(
    val timestampMs: Long,
    val text: String
)

enum class OutputDeviceType {
    SPEAKER,
    HEADPHONES,
    BLUETOOTH,
    USB_AUDIO
}

@Immutable
data class OutputDeviceInfo(
    val name: String = "Phone Speaker",
    val type: OutputDeviceType = OutputDeviceType.SPEAKER
)

enum class EqPreset(val displayName: String, val bandsDb: List<Float>, val bassDb: Float, val trebleDb: Float) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f),
    BASS("Bass", listOf(6.0f, 5.2f, 3.8f, 1.8f, 0.2f, -0.4f, 0.5f, 1.4f, 2.0f, 2.4f), 5f, 2f),
    VOCAL("Vocal", listOf(-2.0f, -1.2f, 0.0f, 1.5f, 3.4f, 4.2f, 3.6f, 2.0f, 0.8f, 0.2f), -1f, 2f),
    NIGHT("Night", listOf(3.2f, 2.5f, 1.2f, 0.2f, -0.8f, -0.5f, 0.4f, 1.5f, 2.2f, 1.8f), 2f, 1f),
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f, 0f)
}

@Immutable
data class EqualizerState(
    val enabled: Boolean = true,
    val preset: EqPreset = EqPreset.BASS,
    val bandGainsDb: List<Float> = EqPreset.BASS.bandsDb,
    val bassDb: Float = 3f,
    val trebleDb: Float = 2f,
    val spatialAudioEnabled: Boolean = false,
    val spatialStatusText: String = "Off"
)

enum class RepeatMode {
    OFF, ALL, ONE
}

@Immutable
data class CollectionViewData(
    val id: String,
    val categoryLabel: String, // PLAYLIST, FOLDER, ALBUM, ARTIST
    val title: String,
    val subtitleMeta: String,
    val tracks: List<Track>,
    val userPlaylistId: Long? = null
)

fun formatDuration(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalSec = safeMs / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%d:%02d".format(minutes, seconds)
    }
}

fun formatDurationVerbose(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val totalMin = safeMs / 60_000L
    val hours = totalMin / 60L
    val mins = totalMin % 60L
    return when {
        hours > 0L && mins > 0L -> "${hours}h ${mins}m"
        hours > 0L -> "${hours}h"
        else -> "${mins.coerceAtLeast(1L)}m"
    }
}
