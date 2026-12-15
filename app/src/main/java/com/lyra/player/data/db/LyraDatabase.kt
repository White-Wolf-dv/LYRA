package com.lyra.player.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lyra.player.data.model.UserPlaylist
import com.lyra.player.data.model.WeeklyListeningStats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

class LyraDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE favorites (
                track_id INTEGER PRIMARY KEY,
                added_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE play_stats (
                track_id INTEGER PRIMARY KEY,
                play_count INTEGER NOT NULL DEFAULT 0,
                last_played_at INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE daily_listening (
                day_key TEXT PRIMARY KEY,
                seconds INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE playlists (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                created_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE playlist_tracks (
                playlist_id INTEGER NOT NULL,
                track_id INTEGER NOT NULL,
                position INTEGER NOT NULL,
                PRIMARY KEY (playlist_id, track_id)
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Reserved for future schema migrations
    }

    fun getFavoriteIds(): Set<Long> {
        val result = LinkedHashSet<Long>()
        readableDatabase.rawQuery("SELECT track_id FROM favorites ORDER BY added_at DESC", null).use { c ->
            while (c.moveToNext()) {
                result.add(c.getLong(0))
            }
        }
        return result
    }

    fun toggleFavorite(trackId: Long): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery("SELECT 1 FROM favorites WHERE track_id = ?", arrayOf(trackId.toString())).use {
            it.moveToFirst()
        }
        return if (exists) {
            db.delete("favorites", "track_id = ?", arrayOf(trackId.toString()))
            false
        } else {
            val cv = ContentValues().apply {
                put("track_id", trackId)
                put("added_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("favorites", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            true
        }
    }

    fun recordPlay(trackId: Long) {
        val db = writableDatabase
        val now = System.currentTimeMillis()
        db.beginTransaction()
        try {
            val currentCount = db.rawQuery(
                "SELECT play_count FROM play_stats WHERE track_id = ?",
                arrayOf(trackId.toString())
            ).use { c -> if (c.moveToFirst()) c.getInt(0) else -1 }

            val cv = ContentValues().apply {
                put("track_id", trackId)
                put("play_count", if (currentCount >= 0) currentCount + 1 else 1)
                put("last_played_at", now)
            }
            if (currentCount >= 0) {
                db.update("play_stats", cv, "track_id = ?", arrayOf(trackId.toString()))
            } else {
                db.insert("play_stats", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getPlayCounts(): Map<Long, Int> {
        val result = HashMap<Long, Int>()
        readableDatabase.rawQuery("SELECT track_id, play_count FROM play_stats", null).use { c ->
            while (c.moveToNext()) {
                result[c.getLong(0)] = c.getInt(1)
            }
        }
        return result
    }

    fun getLastPlayedMap(): Map<Long, Long> {
        val result = HashMap<Long, Long>()
        readableDatabase.rawQuery("SELECT track_id, last_played_at FROM play_stats", null).use { c ->
            while (c.moveToNext()) {
                result[c.getLong(0)] = c.getLong(1)
            }
        }
        return result
    }

    fun addListeningSeconds(deltaSeconds: Long) {
        if (deltaSeconds <= 0L) return
        val key = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existing = db.rawQuery(
                "SELECT seconds FROM daily_listening WHERE day_key = ?",
                arrayOf(key)
            ).use { c -> if (c.moveToFirst()) c.getLong(0) else -1L }

            val cv = ContentValues().apply {
                put("day_key", key)
                put("seconds", if (existing >= 0L) existing + deltaSeconds else deltaSeconds)
            }
            if (existing >= 0L) {
                db.update("daily_listening", cv, "day_key = ?", arrayOf(key))
            } else {
                db.insert("daily_listening", null, cv)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun getWeeklyListeningStats(): WeeklyListeningStats {
        val today = LocalDate.now()
        val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val prevMonday = monday.minusWeeks(1)
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE

        val dbMap = HashMap<String, Long>()
        val minKey = prevMonday.format(formatter)
        readableDatabase.rawQuery(
            "SELECT day_key, seconds FROM daily_listening WHERE day_key >= ?",
            arrayOf(minKey)
        ).use { c ->
            while (c.moveToNext()) {
                dbMap[c.getString(0)] = c.getLong(1)
            }
        }

        val currentWeek = (0L..6L).map { offset ->
            dbMap[monday.plusDays(offset).format(formatter)] ?: 0L
        }
        val prevWeekTotal = (0L..6L).sumOf { offset ->
            dbMap[prevMonday.plusDays(offset).format(formatter)] ?: 0L
        }
        val thisWeekTotal = currentWeek.sum()
        val growth = when {
            prevWeekTotal <= 0L && thisWeekTotal > 0L -> 100
            prevWeekTotal <= 0L -> 0
            else -> (((thisWeekTotal - prevWeekTotal).toDouble() / prevWeekTotal.toDouble()) * 100.0).toInt()
        }
        val todayIdx = (today.dayOfWeek.value - 1).coerceIn(0, 6)

        return WeeklyListeningStats(
            totalSecondsThisWeek = thisWeekTotal,
            growthPercent = growth,
            dailySeconds = currentWeek,
            todayIndex = todayIdx
        )
    }

    fun getPlaylists(): List<UserPlaylist> {
        val db = readableDatabase
        val list = ArrayList<UserPlaylist>()
        db.rawQuery("SELECT id, name, created_at FROM playlists ORDER BY created_at DESC", null).use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val name = c.getString(1)
                val created = c.getLong(2)
                val trackIds = ArrayList<Long>()
                db.rawQuery(
                    "SELECT track_id FROM playlist_tracks WHERE playlist_id = ? ORDER BY position ASC",
                    arrayOf(id.toString())
                ).use { tc ->
                    while (tc.moveToNext()) {
                        trackIds.add(tc.getLong(0))
                    }
                }
                list.add(UserPlaylist(id = id, name = name, trackIds = trackIds, createdAtMs = created))
            }
        }
        return list
    }

    fun createPlaylist(name: String): Long {
        val cv = ContentValues().apply {
            put("name", name.trim())
            put("created_at", System.currentTimeMillis())
        }
        return writableDatabase.insert("playlists", null, cv)
    }

    fun deletePlaylist(playlistId: Long) {
        val db = writableDatabase
        db.delete("playlist_tracks", "playlist_id = ?", arrayOf(playlistId.toString()))
        db.delete("playlists", "id = ?", arrayOf(playlistId.toString()))
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: Long) {
        val db = writableDatabase
        val nextPos = db.rawQuery(
            "SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlist_id = ?",
            arrayOf(playlistId.toString())
        ).use { if (it.moveToFirst()) it.getInt(0) else 0 }

        val cv = ContentValues().apply {
            put("playlist_id", playlistId)
            put("track_id", trackId)
            put("position", nextPos)
        }
        db.insertWithOnConflict("playlist_tracks", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: Long) {
        writableDatabase.delete(
            "playlist_tracks",
            "playlist_id = ? AND track_id = ?",
            arrayOf(playlistId.toString(), trackId.toString())
        )
    }

    companion object {
        private const val DB_NAME = "lyra_offline.db"
        private const val DB_VERSION = 1
    }
}
