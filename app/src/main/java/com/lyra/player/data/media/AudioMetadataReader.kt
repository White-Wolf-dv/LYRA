package com.lyra.player.data.media

import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import com.lyra.player.data.model.AudioQualityInfo
import com.lyra.player.data.model.LyricLine
import com.lyra.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class AudioMetadataReader(private val context: Context) {

    private val lrcRegex = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?\\](.*)")

    suspend fun readQualityInfo(track: Track): AudioQualityInfo = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, track.contentUri, null)
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (!mime.startsWith("audio/")) continue

                val sampleRate = if (format.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                } else 44100

                val bitrateBps = when {
                    format.containsKey(MediaFormat.KEY_BIT_RATE) -> format.getInteger(MediaFormat.KEY_BIT_RATE)
                    track.bitrate > 0 -> track.bitrate
                    track.durationMs > 0 -> ((track.sizeBytes * 8_000L) / track.durationMs).toInt()
                    else -> 0
                }
                val bitrateKbps = bitrateBps / 1000

                val codec = when {
                    mime.contains("flac", true) -> "FLAC"
                    mime.contains("alac", true) -> "ALAC"
                    mime.contains("raw", true) || track.mimeType.contains("wav", true) -> "WAV"
                    mime.contains("opus", true) -> "OPUS"
                    mime.contains("vorbis", true) -> "OGG"
                    mime.contains("mp4a", true) || mime.contains("aac", true) -> "AAC"
                    mime.contains("mpeg", true) -> "MP3"
                    else -> mime.substringAfter("audio/").uppercase().take(4).ifEmpty { "AUDIO" }
                }

                val isLossless = codec == "FLAC" || codec == "ALAC" || codec == "WAV"
                val isHiRes = (isLossless && sampleRate >= 48000) || sampleRate >= 88200
                val sampleKhz = if (sampleRate % 1000 == 0) {
                    "${sampleRate / 1000}"
                } else {
                    String.format(Locale.US, "%.1f", sampleRate / 1000f)
                }

                val badge = when {
                    isHiRes && sampleRate >= 88200 -> "HI-RES 24/$sampleKhz"
                    isLossless -> "$codec ${sampleKhz}K"
                    bitrateKbps > 0 -> "$codec ${bitrateKbps}K"
                    else -> "$codec ${sampleKhz}K"
                }

                return@withContext AudioQualityInfo(
                    badgeText = badge,
                    isHiRes = isHiRes,
                    sampleRateHz = sampleRate,
                    bitrateKbps = bitrateKbps,
                    codec = codec
                )
            }
        } catch (_: Throwable) {
            // Fallback below
        } finally {
            runCatching { extractor.release() }
        }

        val fallbackCodec = track.mimeType.substringAfter("audio/").uppercase().take(4).ifEmpty { "LOCAL" }
        AudioQualityInfo(badgeText = fallbackCodec, isHiRes = false, codec = fallbackCodec)
    }

    suspend fun readSyncedLyrics(track: Track): List<LyricLine> = withContext(Dispatchers.IO) {
        val path = track.filePath?.takeIf { it.isNotBlank() } ?: return@withContext emptyList()
        val lrcFile = runCatching {
            val audioFile = File(path)
            File(audioFile.parentFile, audioFile.nameWithoutExtension + ".lrc")
        }.getOrNull() ?: return@withContext emptyList()
        if (!lrcFile.exists() || !lrcFile.canRead()) {
            return@withContext emptyList()
        }

        val parsed = ArrayList<LyricLine>()
        runCatching {
            lrcFile.readLines(Charsets.UTF_8).forEach { rawLine ->
                val matches = lrcRegex.findAll(rawLine).toList()
                if (matches.isNotEmpty()) {
                    val lyricText = rawLine.replace(Regex("\\[\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?\\]"), "").trim()
                    if (lyricText.isNotEmpty()) {
                        matches.forEach { m ->
                            val min = m.groupValues[1].toLongOrNull() ?: 0L
                            val sec = m.groupValues[2].toLongOrNull() ?: 0L
                            val fracRaw = m.groupValues[3]
                            val ms = when (fracRaw.length) {
                                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                                3 -> fracRaw.toLongOrNull() ?: 0L
                                else -> 0L
                            }
                            parsed.add(LyricLine((min * 60L + sec) * 1000L + ms, lyricText))
                        }
                    }
                }
            }
        }
        parsed.sortedBy { it.timestampMs }
    }
}
