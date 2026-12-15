package com.lyra.player

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.lyra.player.data.db.LyraDatabase
import com.lyra.player.data.media.AudioMetadataReader
import com.lyra.player.data.media.AudioOutputMonitor
import com.lyra.player.data.media.LocalMediaScanner
import com.lyra.player.data.repository.MusicRepository
import com.lyra.player.playback.LyraAudioEngine
import com.lyra.player.playback.PlayerController

class LyraApplication : Application(), ImageLoaderFactory {

    lateinit var database: LyraDatabase
        private set
    lateinit var repository: MusicRepository
        private set
    lateinit var audioEngine: LyraAudioEngine
        private set
    lateinit var outputMonitor: AudioOutputMonitor
        private set
    lateinit var playerController: PlayerController
        private set
    lateinit var appImageLoader: ImageLoader
        private set

    override fun onCreate() {
        super.onCreate()
        appImageLoader = newImageLoader()
        database = LyraDatabase(this)
        repository = MusicRepository(
            scanner = LocalMediaScanner(this),
            db = database,
            metadataReader = AudioMetadataReader(this)
        )
        audioEngine = LyraAudioEngine(this)
        outputMonitor = AudioOutputMonitor(this)
        playerController = PlayerController(
            context = this,
            repository = repository,
            imageLoader = appImageLoader
        )
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("lyra_art_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .crossfade(220)
            .build()
    }
}
