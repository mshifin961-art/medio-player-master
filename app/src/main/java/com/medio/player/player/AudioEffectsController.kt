package com.medio.player.player

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqBandInfo(
    val index: Int,
    val centerFreqHz: Int,
    val levelDb: Int
)

data class AudioEffectsState(
    val equalizerSupported: Boolean = false,
    val equalizerEnabled: Boolean = false,
    val bands: List<EqBandInfo> = emptyList(),
    val minDb: Int = -15,
    val maxDb: Int = 15,
    val bassBoostSupported: Boolean = false,
    val bassBoostEnabled: Boolean = false,
    val bassBoostStrength: Int = 500,
    val virtualizerSupported: Boolean = false,
    val virtualizerEnabled: Boolean = false,
    val virtualizerStrength: Int = 500,
    val loudnessSupported: Boolean = false,
    val loudnessEnabled: Boolean = false,
    val loudnessGainMb: Int = 400
)

object AudioEffectsRegistry {
    val controller = AudioEffectsController()
}

class AudioEffectsController {
    private var audioSessionId: Int = 0
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null

    private var desiredEqEnabled = false
    private var desiredBandLevelsDb: List<Int> = emptyList()
    private var desiredBassEnabled = false
    private var desiredBassStrength = 500
    private var desiredVirtEnabled = false
    private var desiredVirtStrength = 500
    private var desiredLoudnessEnabled = false
    private var desiredLoudnessGainMb = 400

    private val _state = MutableStateFlow(AudioEffectsState())
    val state: StateFlow<AudioEffectsState> = _state.asStateFlow()

    fun attach(sessionId: Int) {
        if (sessionId <= 0 || sessionId == audioSessionId) return
        releaseEffectsOnly()
        audioSessionId = sessionId
        createEffects()
        applyDesiredSettings()
        publishState()
    }

    private fun createEffects() {
        if (audioSessionId <= 0) return
        equalizer = runCatching { Equalizer(0, audioSessionId) }.getOrNull()
        bassBoost = runCatching { BassBoost(0, audioSessionId) }.getOrNull()
        virtualizer = runCatching { Virtualizer(0, audioSessionId) }.getOrNull()
        loudnessEnhancer = runCatching { LoudnessEnhancer(audioSessionId) }.getOrNull()
    }

    private fun applyDesiredSettings() {
        equalizer?.let { eq ->
            runCatching {
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toInt()
                val maxMb = range[1].toInt()
                for (i in 0 until bands) {
                    val db = desiredBandLevelsDb.getOrNull(i) ?: 0
                    val mb = (db * 100).coerceIn(minMb, maxMb).toShort()
                    eq.setBandLevel(i.toShort(), mb)
                }
                eq.enabled = desiredEqEnabled
            }
        }
        bassBoost?.let { bb ->
            runCatching {
                bb.setStrength(desiredBassStrength.coerceIn(0, 1000).toShort())
                bb.enabled = desiredBassEnabled
            }
        }
        virtualizer?.let { virt ->
            runCatching {
                virt.setStrength(desiredVirtStrength.coerceIn(0, 1000).toShort())
                virt.enabled = desiredVirtEnabled
            }
        }
        loudnessEnhancer?.let { le ->
            runCatching {
                le.setTargetGain(desiredLoudnessGainMb.coerceIn(0, 3000))
                le.enabled = desiredLoudnessEnabled
            }
        }
    }

    fun setEqualizerEnabled(enabled: Boolean) {
        desiredEqEnabled = enabled
        runCatching { equalizer?.enabled = enabled }
        publishState()
    }

    fun setBandLevelDb(bandIndex: Int, levelDb: Int) {
        val current = desiredBandLevelsDb.toMutableList()
        val bandCount = equalizer?.numberOfBands?.toInt() ?: 5
        while (current.size < bandCount) current.add(0)
        if (bandIndex in current.indices) {
            current[bandIndex] = levelDb
        }
        desiredBandLevelsDb = current

        equalizer?.let { eq ->
            runCatching {
                val range = eq.bandLevelRange
                val mb = (levelDb * 100).coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                eq.setBandLevel(bandIndex.toShort(), mb)
            }
        }
        publishState()
    }

    fun setAllBandLevelsDb(levelsDb: List<Int>) {
        desiredBandLevelsDb = levelsDb
        equalizer?.let { eq ->
            runCatching {
                val bands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                for (i in 0 until bands) {
                    val db = levelsDb.getOrNull(i) ?: 0
                    val mb = (db * 100).coerceIn(range[0].toInt(), range[1].toInt()).toShort()
                    eq.setBandLevel(i.toShort(), mb)
                }
            }
        }
        publishState()
    }

    fun setBassBoost(enabled: Boolean, strength: Int = desiredBassStrength) {
        desiredBassEnabled = enabled
        desiredBassStrength = strength.coerceIn(0, 1000)
        runCatching {
            bassBoost?.setStrength(desiredBassStrength.toShort())
            bassBoost?.enabled = enabled
        }
        publishState()
    }

    fun setVirtualizer(enabled: Boolean, strength: Int = desiredVirtStrength) {
        desiredVirtEnabled = enabled
        desiredVirtStrength = strength.coerceIn(0, 1000)
        runCatching {
            virtualizer?.setStrength(desiredVirtStrength.toShort())
            virtualizer?.enabled = enabled
        }
        publishState()
    }

    fun setLoudness(enabled: Boolean, gainMb: Int = desiredLoudnessGainMb) {
        desiredLoudnessEnabled = enabled
        desiredLoudnessGainMb = gainMb.coerceIn(0, 3000)
        runCatching {
            loudnessEnhancer?.setTargetGain(desiredLoudnessGainMb)
            loudnessEnhancer?.enabled = enabled
        }
        publishState()
    }

    private fun publishState() {
        val eq = equalizer
        val bandCount = eq?.numberOfBands?.toInt() ?: 5
        val range = runCatching { eq?.bandLevelRange }.getOrNull()
        val minDb = (range?.getOrNull(0)?.toInt() ?: -1500) / 100
        val maxDb = (range?.getOrNull(1)?.toInt() ?: 1500) / 100
        val defaultFreqs = listOf(60, 230, 910, 3600, 14000)

        val bands = (0 until bandCount).map { idx ->
            val freqHz = runCatching { (eq?.getCenterFreq(idx.toShort()) ?: 0) / 1000 }.getOrElse {
                defaultFreqs.getOrElse(idx) { 1000 }
            }
            val levelDb = runCatching {
                eq?.getBandLevel(idx.toShort())?.toInt()?.div(100)
            }.getOrNull() ?: desiredBandLevelsDb.getOrElse(idx) { 0 }

            EqBandInfo(
                index = idx,
                centerFreqHz = if (freqHz > 0) freqHz else defaultFreqs.getOrElse(idx) { 1000 },
                levelDb = levelDb
            )
        }

        _state.value = AudioEffectsState(
            equalizerSupported = eq != null,
            equalizerEnabled = desiredEqEnabled,
            bands = bands,
            minDb = minDb,
            maxDb = maxDb,
            bassBoostSupported = bassBoost != null,
            bassBoostEnabled = desiredBassEnabled,
            bassBoostStrength = desiredBassStrength,
            virtualizerSupported = virtualizer != null,
            virtualizerEnabled = desiredVirtEnabled,
            virtualizerStrength = desiredVirtStrength,
            loudnessSupported = loudnessEnhancer != null,
            loudnessEnabled = desiredLoudnessEnabled,
            loudnessGainMb = desiredLoudnessGainMb
        )
    }

    private fun releaseEffectsOnly() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudnessEnhancer?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
    }

    fun release() {
        releaseEffectsOnly()
        audioSessionId = 0
    }
}
