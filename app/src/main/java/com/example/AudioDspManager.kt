package com.example

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Frequency band state for Equalizer representation in Compose UI
 */
data class EqBand(
    val bandIndex: Short,
    val centerFreqHz: Int,
    val minLevelMb: Short = -1500, // -15 dB in mB
    val maxLevelMb: Short = 1500,  // +15 dB in mB
    val currentLevelMb: Short = 0
) {
    val displayFrequency: String
        get() = when {
            centerFreqHz >= 1_000_000 -> "${centerFreqHz / 1_000_000}kHz"
            centerFreqHz >= 1_000 -> "${centerFreqHz / 1_000}Hz"
            else -> "${centerFreqHz}mHz"
        }

    val displayDb: String
        get() {
            val db = currentLevelMb / 100f
            return if (db > 0) "+%.1fdB".format(db) else "%.1fdB".format(db)
        }
}

/**
 * Hi-Fi DSP Presets
 */
data class DspPreset(
    val name: String,
    val description: String,
    val bandLevels: List<Short>, // in mB (-1500 to +1500)
    val bassBoost: Int,          // 0 to 1000
    val virtualizer: Int,        // 0 to 1000
    val loudnessGainMb: Int      // 0 to 1200
)

/**
 * Overall DSP Engine State
 */
data class DspState(
    val isMasterEnabled: Boolean = true,
    val activePresetName: String = "Hi-Fi Studio",
    val bands: List<EqBand> = emptyList(),
    val bassBoostEnabled: Boolean = true,
    val bassBoostStrength: Int = 650, // 0..1000
    val virtualizerEnabled: Boolean = true,
    val virtualizerStrength: Int = 450, // 0..1000
    val loudnessEnabled: Boolean = true,
    val loudnessGainMb: Int = 400, // 0..1200 mB (+4 dB)
    val clarityHighPass: Boolean = true,
    val activeAudioSessionId: Int = 0
)

/**
 * High-Fidelity Audio DSP Manager
 * Wraps Android's native hardware Audio Effects (Equalizer, BassBoost, Virtualizer, LoudnessEnhancer)
 * with graceful fallback and real-time reactive StateFlow updates for Jetpack Compose UI.
 */
class AudioDspManager private constructor() {

    private val tag = "AudioDspManager"

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private val _dspState = MutableStateFlow(DspState(bands = defaultBands()))
    val dspState: StateFlow<DspState> = _dspState.asStateFlow()

    companion object {
        val instance: AudioDspManager by lazy { AudioDspManager() }

        val PRESETS = listOf(
            DspPreset(
                name = "Hi-Fi Studio",
                description = "Warm bass, crisp treble, studio clarity",
                bandLevels = listOf(350, 200, -100, 250, 450),
                bassBoost = 600,
                virtualizer = 400,
                loudnessGainMb = 350
            ),
            DspPreset(
                name = "Bass Explosion",
                description = "Deep sub-bass boost for electronic & hip-hop",
                bandLevels = listOf(800, 600, 100, 200, 300),
                bassBoost = 900,
                virtualizer = 300,
                loudnessGainMb = 500
            ),
            DspPreset(
                name = "Vocal Clarity",
                description = "Elevated mids for acoustic & podcast brilliance",
                bandLevels = listOf(-200, 100, 600, 500, 200),
                bassBoost = 200,
                virtualizer = 500,
                loudnessGainMb = 300
            ),
            DspPreset(
                name = "Cyberpunk 3D",
                description = "Expansive 3D spatializer & synthwave sparkle",
                bandLevels = listOf(500, 300, 0, 400, 700),
                bassBoost = 750,
                virtualizer = 850,
                loudnessGainMb = 450
            ),
            DspPreset(
                name = "Flat Master",
                description = "Pure uncolored audiophile reference response",
                bandLevels = listOf(0, 0, 0, 0, 0),
                bassBoost = 0,
                virtualizer = 0,
                loudnessGainMb = 0
            )
        )

        private fun defaultBands(): List<EqBand> {
            val frequencies = listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000)
            val defaultLevels = listOf<Short>(350, 200, -100, 250, 450)
            return frequencies.mapIndexed { index, freq ->
                EqBand(
                    bandIndex = index.toShort(),
                    centerFreqHz = freq,
                    minLevelMb = -1500,
                    maxLevelMb = 1500,
                    currentLevelMb = defaultLevels.getOrElse(index) { 0 }
                )
            }
        }
    }

    /**
     * Attaches the DSP effect chain to the ExoPlayer / system audio session ID
     */
    fun attachAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0) return

        Log.d(tag, "Attaching DSP engine to AudioSessionId: $audioSessionId")
        releaseEffects()

        _dspState.update { it.copy(activeAudioSessionId = audioSessionId) }

        try {
            // 1. Equalizer
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = _dspState.value.isMasterEnabled
                val numBands = numberOfBands
                val (minLevel, maxLevel) = bandLevelRange
                Log.d(tag, "Equalizer initialized with $numBands bands. Range: $minLevel..$maxLevel")

                val updatedBands = mutableListOf<EqBand>()
                val currentBands = _dspState.value.bands

                for (i in 0 until numBands) {
                    val bandIndex = i.toShort()
                    val centerFreq = getCenterFreq(bandIndex)
                    val targetLevel = currentBands.getOrNull(i)?.currentLevelMb
                        ?: 0.toShort()
                    val clamped = targetLevel.coerceIn(minLevel, maxLevel)
                    setBandLevel(bandIndex, clamped)

                    updatedBands.add(
                        EqBand(
                            bandIndex = bandIndex,
                            centerFreqHz = centerFreq,
                            minLevelMb = minLevel,
                            maxLevelMb = maxLevel,
                            currentLevelMb = clamped
                        )
                    )
                }

                if (updatedBands.isNotEmpty()) {
                    _dspState.update { it.copy(bands = updatedBands) }
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Equalizer hardware init warning: ${e.message}")
        }

        try {
            // 2. Bass Boost
            bassBoost = BassBoost(0, audioSessionId).apply {
                if (strengthSupported) {
                    enabled = _dspState.value.isMasterEnabled && _dspState.value.bassBoostEnabled
                    setStrength(_dspState.value.bassBoostStrength.toShort())
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "BassBoost hardware init warning: ${e.message}")
        }

        try {
            // 3. Virtualizer (3D Surround)
            virtualizer = Virtualizer(0, audioSessionId).apply {
                if (strengthSupported) {
                    enabled = _dspState.value.isMasterEnabled && _dspState.value.virtualizerEnabled
                    setStrength(_dspState.value.virtualizerStrength.toShort())
                }
            }
        } catch (e: Exception) {
            Log.w(tag, "Virtualizer hardware init warning: ${e.message}")
        }

        try {
            // 4. Loudness Enhancer (Clean gain booster)
            loudnessEnhancer = LoudnessEnhancer(audioSessionId).apply {
                enabled = _dspState.value.isMasterEnabled && _dspState.value.loudnessEnabled
                setTargetGain(_dspState.value.loudnessGainMb)
            }
        } catch (e: Exception) {
            Log.w(tag, "LoudnessEnhancer hardware init warning: ${e.message}")
        }
    }

    /**
     * Master DSP toggle switch
     */
    fun setMasterEnabled(enabled: Boolean) {
        _dspState.update { it.copy(isMasterEnabled = enabled) }
        try {
            equalizer?.enabled = enabled
            bassBoost?.enabled = enabled && _dspState.value.bassBoostEnabled
            virtualizer?.enabled = enabled && _dspState.value.virtualizerEnabled
            loudnessEnhancer?.enabled = enabled && _dspState.value.loudnessEnabled
        } catch (e: Exception) {
            Log.e(tag, "Error updating master DSP state", e)
        }
    }

    /**
     * Adjust a specific frequency band level
     */
    fun setBandLevel(bandIndex: Short, levelMb: Short) {
        val current = _dspState.value
        val updatedBands = current.bands.map { band ->
            if (band.bandIndex == bandIndex) {
                val clamped = levelMb.coerceIn(band.minLevelMb, band.maxLevelMb)
                try {
                    equalizer?.setBandLevel(bandIndex, clamped)
                } catch (e: Exception) {
                    Log.w(tag, "Error setting band $bandIndex level", e)
                }
                band.copy(currentLevelMb = clamped)
            } else {
                band
            }
        }

        _dspState.update {
            it.copy(
                bands = updatedBands,
                activePresetName = "Custom"
            )
        }
    }

    /**
     * Set Bass Boost strength (0..1000)
     */
    fun setBassBoost(enabled: Boolean, strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _dspState.update {
            it.copy(
                bassBoostEnabled = enabled,
                bassBoostStrength = clamped,
                activePresetName = "Custom"
            )
        }
        try {
            bassBoost?.apply {
                this.enabled = _dspState.value.isMasterEnabled && enabled
                setStrength(clamped.toShort())
            }
        } catch (e: Exception) {
            Log.w(tag, "Error adjusting BassBoost", e)
        }
    }

    /**
     * Set 3D Spatializer / Virtualizer strength (0..1000)
     */
    fun setVirtualizer(enabled: Boolean, strength: Int) {
        val clamped = strength.coerceIn(0, 1000)
        _dspState.update {
            it.copy(
                virtualizerEnabled = enabled,
                virtualizerStrength = clamped,
                activePresetName = "Custom"
            )
        }
        try {
            virtualizer?.apply {
                this.enabled = _dspState.value.isMasterEnabled && enabled
                setStrength(clamped.toShort())
            }
        } catch (e: Exception) {
            Log.w(tag, "Error adjusting Virtualizer", e)
        }
    }

    /**
     * Set Loudness Enhancer gain (0..1200 mB)
     */
    fun setLoudness(enabled: Boolean, gainMb: Int) {
        val clamped = gainMb.coerceIn(0, 1200)
        _dspState.update {
            it.copy(
                loudnessEnabled = enabled,
                loudnessGainMb = clamped,
                activePresetName = "Custom"
            )
        }
        try {
            loudnessEnhancer?.apply {
                this.enabled = _dspState.value.isMasterEnabled && enabled
                setTargetGain(clamped)
            }
        } catch (e: Exception) {
            Log.w(tag, "Error adjusting LoudnessEnhancer", e)
        }
    }

    /**
     * Apply a predefined DSP Profile
     */
    fun applyPreset(presetName: String) {
        val preset = PRESETS.find { it.name == presetName } ?: return

        val currentBands = _dspState.value.bands
        val updatedBands = currentBands.mapIndexed { index, band ->
            val targetLevel = preset.bandLevels.getOrNull(index) ?: 0.toShort()
            val clamped = targetLevel.coerceIn(band.minLevelMb, band.maxLevelMb)
            try {
                equalizer?.setBandLevel(band.bandIndex, clamped)
            } catch (e: Exception) {
                Log.w(tag, "Error applying preset band $index", e)
            }
            band.copy(currentLevelMb = clamped)
        }

        _dspState.update {
            it.copy(
                activePresetName = preset.name,
                bands = updatedBands,
                bassBoostStrength = preset.bassBoost,
                virtualizerStrength = preset.virtualizer,
                loudnessGainMb = preset.loudnessGainMb
            )
        }

        try {
            bassBoost?.setStrength(preset.bassBoost.toShort())
            virtualizer?.setStrength(preset.virtualizer.toShort())
            loudnessEnhancer?.setTargetGain(preset.loudnessGainMb)
        } catch (e: Exception) {
            Log.w(tag, "Error applying preset effects", e)
        }
    }

    /**
     * Release hardware effects
     */
    fun releaseEffects() {
        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
            loudnessEnhancer?.release()
        } catch (e: Exception) {
            Log.w(tag, "Error releasing audiofx", e)
        } finally {
            equalizer = null
            bassBoost = null
            virtualizer = null
            loudnessEnhancer = null
        }
    }

    fun release() {
        releaseEffects()
        _dspState.update { it.copy(activeAudioSessionId = 0) }
    }
}
