package com.lyra.player.playback

import android.content.Context
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.os.Build
import com.lyra.player.data.model.EqPreset
import com.lyra.player.data.model.EqualizerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * True 10-band studio DSP engine built on Android 10+ (API 29+) DynamicsProcessing
 * with built-in anti-clipping limiter, Bass/Treble shelf controls, Spatializer/Virtualizer,
 * off-main-thread DSP application, debounced persistence, and automatic graceful fallback.
 */
class LyraAudioEngine(context: Context) {
    private val prefs = context.getSharedPreferences("lyra_audio_dsp", Context.MODE_PRIVATE)
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val dspLock = Any()
    private val dspScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _state = MutableStateFlow(loadSavedState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private var currentSessionId: Int = 0
    private var dynamicsProcessing: DynamicsProcessing? = null
    private var fallbackEq: Equalizer? = null
    private var fallbackBass: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var applyJob: Job? = null
    private var persistJob: Job? = null

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        synchronized(dspLock) {
            if (audioSessionId == currentSessionId && (dynamicsProcessing != null || fallbackEq != null)) {
                applyCurrentStateLocked()
                return
            }
            releaseEffectsLocked()
            currentSessionId = audioSessionId
            val dpCreated = runCatching {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true,
                    BAND_COUNT,
                    false,
                    0,
                    false,
                    0,
                    true
                ).build()
                DynamicsProcessing(0, audioSessionId, config).also { dp ->
                    val limiter = DynamicsProcessing.Limiter(
                        true,
                        true,
                        0,
                        2.0f,
                        60.0f,
                        10.0f,
                        -1.0f,
                        0.0f
                    )
                    dp.setLimiterAllChannelsTo(limiter)
                }
            }.getOrNull()
            if (dpCreated != null) {
                dynamicsProcessing = dpCreated
            } else {
                fallbackEq = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
                fallbackBass = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
            }
            if (_state.value.spatialAudioEnabled) {
                virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
            }
            applyCurrentStateLocked()
        }
    }

    fun selectPreset(preset: EqPreset) {
        val current = _state.value
        val updated = if (preset == EqPreset.CUSTOM) {
            current.copy(preset = EqPreset.CUSTOM)
        } else {
            current.copy(
                preset = preset,
                bandGainsDb = preset.bandsDb,
                bassDb = preset.bassDb,
                trebleDb = preset.trebleDb
            )
        }
        updateAndPersist(updated)
    }

    fun updateBandGain(bandIndex: Int, gainDb: Float) {
        if (bandIndex !in 0 until BAND_COUNT) return
        val clamped = gainDb.coerceIn(-12f, 12f)
        val newBands = _state.value.bandGainsDb.toMutableList()
        newBands[bandIndex] = clamped
        updateAndPersist(
            _state.value.copy(
                preset = EqPreset.CUSTOM,
                bandGainsDb = newBands
            )
        )
    }

    fun updateBass(bassDb: Float) {
        val clamped = bassDb.coerceIn(-12f, 12f)
        updateAndPersist(
            _state.value.copy(
                preset = EqPreset.CUSTOM,
                bassDb = clamped
            )
        )
    }

    fun updateTreble(trebleDb: Float) {
        val clamped = trebleDb.coerceIn(-12f, 12f)
        updateAndPersist(
            _state.value.copy(
                preset = EqPreset.CUSTOM,
                trebleDb = clamped
            )
        )
    }

    fun setSpatialAudioEnabled(enabled: Boolean) {
        val statusText = computeSpatialStatus(enabled)
        updateAndPersist(
            _state.value.copy(
                spatialAudioEnabled = enabled,
                spatialStatusText = statusText
            )
        )
    }

    private fun computeSpatialStatus(enabled: Boolean): String {
        if (!enabled) return "Off"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val spatializer = runCatching { audioManager.spatializer }.getOrNull()
            if (spatializer != null && spatializer.isHeadTrackerAvailable) {
                return "Head tracking on"
            }
        }
        return "Spatial stage on"
    }

    private fun updateAndPersist(newState: EqualizerState) {
        _state.value = newState
        applyJob?.cancel()
        applyJob = dspScope.launch {
            synchronized(dspLock) {
                applyCurrentStateLocked()
            }
        }
        persistJob?.cancel()
        persistJob = dspScope.launch(Dispatchers.IO) {
            delay(300L)
            saveState(newState)
        }
    }

    private fun applyCurrentStateLocked() {
        val st = _state.value
        val effectiveGains = FloatArray(BAND_COUNT) { idx ->
            val base = st.bandGainsDb.getOrElse(idx) { 0f }
            val bassShelf = when (idx) {
                0 -> st.bassDb * 0.65f
                1 -> st.bassDb * 0.45f
                2 -> st.bassDb * 0.22f
                else -> 0f
            }
            val trebleShelf = when (idx) {
                7 -> st.trebleDb * 0.25f
                8 -> st.trebleDb * 0.48f
                9 -> st.trebleDb * 0.68f
                else -> 0f
            }
            (base + bassShelf + trebleShelf).coerceIn(-12f, 12f)
        }
        dynamicsProcessing?.let { dp ->
            runCatching {
                for (i in 0 until BAND_COUNT) {
                    val eqBand = DynamicsProcessing.EqBand(true, BAND_UPPER_CUTOFF_HZ[i], effectiveGains[i])
                    dp.setPreEqBandAllChannelsTo(i, eqBand)
                }
                dp.enabled = st.enabled
            }
        }
        fallbackEq?.let { eq ->
            runCatching {
                val nBands = eq.numberOfBands.toInt()
                val minLevel = eq.bandLevelRange[0].toInt()
                val maxLevel = eq.bandLevelRange[1].toInt()
                for (b in 0 until nBands) {
                    val mappedIdx = ((b.toFloat() / (nBands - 1).coerceAtLeast(1)) * (BAND_COUNT - 1)).toInt()
                    val millibels = (effectiveGains[mappedIdx] * 100f).toInt().coerceIn(minLevel, maxLevel)
                    eq.setBandLevel(b.toShort(), millibels.toShort())
                }
                eq.enabled = st.enabled
            }
        }
        fallbackBass?.let { bb ->
            runCatching {
                val strength = ((st.bassDb.coerceAtLeast(0f) / 12f) * 1000f).toInt().coerceIn(0, 1000)
                bb.setStrength(strength.toShort())
                bb.enabled = st.enabled && strength > 0
            }
        }
        if (st.spatialAudioEnabled && virtualizer == null && currentSessionId > 0) {
            virtualizer = runCatching { Virtualizer(0, currentSessionId) }.getOrNull()
        }
        virtualizer?.let { virt ->
            runCatching {
                if (virt.strengthSupported) {
                    virt.setStrength(if (st.spatialAudioEnabled) 750.toShort() else 0.toShort())
                }
                virt.enabled = st.spatialAudioEnabled
            }
        }
    }

    fun releaseEffects() {
        applyJob?.cancel()
        synchronized(dspLock) {
            releaseEffectsLocked()
        }
    }

    private fun releaseEffectsLocked() {
        runCatching { dynamicsProcessing?.release() }
        runCatching { fallbackEq?.release() }
        runCatching { fallbackBass?.release() }
        runCatching { virtualizer?.release() }
        dynamicsProcessing = null
        fallbackEq = null
        fallbackBass = null
        virtualizer = null
        currentSessionId = 0
    }

    private fun loadSavedState(): EqualizerState {
        val presetName = prefs.getString("preset", EqPreset.BASS.name) ?: EqPreset.BASS.name
        val preset = EqPreset.entries.firstOrNull { it.name == presetName } ?: EqPreset.BASS
        val bandsStr = prefs.getString("bands", null)
        val bands = bandsStr?.split(",")?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == BAND_COUNT }
            ?: preset.bandsDb
        val bass = prefs.getFloat("bass", preset.bassDb)
        val treble = prefs.getFloat("treble", preset.trebleDb)
        val spatial = prefs.getBoolean("spatial", false)
        return EqualizerState(
            enabled = true,
            preset = preset,
            bandGainsDb = bands,
            bassDb = bass,
            trebleDb = treble,
            spatialAudioEnabled = spatial,
            spatialStatusText = computeSpatialStatus(spatial)
        )
    }

    private fun saveState(st: EqualizerState) {
        prefs.edit()
            .putString("preset", st.preset.name)
            .putString("bands", st.bandGainsDb.joinToString(","))
            .putFloat("bass", st.bassDb)
            .putFloat("treble", st.trebleDb)
            .putBoolean("spatial", st.spatialAudioEnabled)
            .apply()
    }

    companion object {
        const val BAND_COUNT = 10
        val BAND_LABELS = listOf("32", "64", "125", "250", "500", "1K", "2K", "4K", "8K", "10K")
        val BAND_UPPER_CUTOFF_HZ = floatArrayOf(
            45f, 90f, 180f, 360f, 720f, 1400f, 2800f, 5600f, 9000f, 20000f
        )
    }
}
