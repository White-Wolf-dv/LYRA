package com.lyra.player.data.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.lyra.player.data.model.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalMediaScanner(private val context: Context) {

    suspend fun scanAllAudio(minDurationMs: Long = 10_000L): List<Track> = withContext(Dispatchers.IO) {
        val tracks = ArrayList<Track>(256)
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.RELATIVE_PATH,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATA
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?"
        val selectionArgs = arrayOf(minDurationMs.toString())
        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        val albumArtBaseUri = Uri.parse("content://media/external/audio/albumart")

        context.contentResolver.query(
            collection,
            projection,
            selection,
            selectionArgs,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val relPathCol = cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
            val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val duration = cursor.getLong(durationCol)
                if (duration < minDurationMs) continue

                val rawTitle = cursor.getString(titleCol)?.trim().orEmpty()
                val rawArtist = cursor.getString(artistCol)?.trim().orEmpty()
                val rawAlbum = cursor.getString(albumCol)?.trim().orEmpty()
                val albumId = cursor.getLong(albumIdCol)

                val cleanArtist = if (rawArtist.isEmpty() || rawArtist.equals("<unknown>", true)) {
                    "Unknown Artist"
                } else {
                    rawArtist
                }
                val cleanAlbum = if (rawAlbum.isEmpty() || rawAlbum.equals("<unknown>", true)) {
                    "Single"
                } else {
                    rawAlbum
                }

                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                val normalizedPath = relPath.trimEnd('/').ifEmpty { "Internal Storage" }
                val folderName = normalizedPath.substringAfterLast('/').ifEmpty { "Music" }

                val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else "audio/*"
                val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol) else 0L
                val filePath = if (dataCol >= 0) cursor.getString(dataCol) else null
                val bitrate = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0

                val contentUri = ContentUris.withAppendedId(collection, id)
                val albumArtUri = ContentUris.withAppendedId(albumArtBaseUri, albumId)

                tracks.add(
                    Track(
                        id = id,
                        title = rawTitle.ifEmpty { "Untitled Track" },
                        artist = cleanArtist,
                        album = cleanAlbum,
                        albumId = albumId,
                        durationMs = duration,
                        contentUri = contentUri,
                        albumArtUri = albumArtUri,
                        folderName = folderName,
                        folderPath = normalizedPath,
                        filePath = filePath,
                        mimeType = mimeType,
                        bitrate = bitrate,
                        dateAddedSec = dateAdded,
                        sizeBytes = sizeBytes
                    )
                )
            }
        }
        tracks
    }
}
