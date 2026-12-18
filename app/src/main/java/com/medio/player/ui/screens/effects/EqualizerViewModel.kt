package com.medio.player.ui.screens.effects

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.EqualizerPreset
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.player.AudioEffectsRegistry
import com.medio.player.player.AudioEffectsState
import com.medio.player.player.AudioPlaybackManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EqualizerUiState(
    val effects: AudioEffectsState = AudioEffectsState(),
    val preset: EqualizerPreset = EqualizerPreset.FLAT,
    val skipSilence: Boolean = false,
    val pitch: Float = 1.0f,
    val volume: Float = 1.0f,
    val crossfadeSeconds: Int = 0
)

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val audioPlaybackManager: AudioPlaybackManager
) : ViewModel() {

    val uiState: StateFlow<EqualizerUiState> = combine(
        AudioEffectsRegistry.controller.state,
        settingsDataStore.equalizerPreset,
        settingsDataStore.audioSkipSilence,
        settingsDataStore.audioPitch,
        settingsDataStore.audioVolume,
        settingsDataStore.audioCrossfadeSeconds
    ) { values ->
        EqualizerUiState(
            effects = values[0] as AudioEffectsState,
            preset = values[1] as EqualizerPreset,
            skipSilence = values[2] as Boolean,
            pitch = values[3] as Float,
            volume = values[4] as Float,
            crossfadeSeconds = values[5] as Int
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), EqualizerUiState())

    fun setEqualizerEnabled(enabled: Boolean) {
        AudioEffectsRegistry.controller.setEqualizerEnabled(enabled)
        viewModelScope.launch { settingsDataStore.setEqualizerEnabled(enabled) }
    }

    fun selectPreset(preset: EqualizerPreset) {
        AudioEffectsRegistry.controller.setEqualizerEnabled(true)
        AudioEffectsRegistry.controller.setAllBandLevelsDb(preset.bandOffsetsDb)
        viewModelScope.launch {
            settingsDataStore.setEqualizerEnabled(true)
            settingsDataStore.setEqualizerPreset(preset)
            settingsDataStore.setEqualizerBandLevelsDb(preset.bandOffsetsDb)
        }
    }

    fun setBandLevel(bandIndex: Int, levelDb: Int) {
        AudioEffectsRegistry.controller.setBandLevelDb(bandIndex, levelDb)
        val updated = AudioEffectsRegistry.controller.state.value.bands.map { it.levelDb }
        viewModelScope.launch {
            settingsDataStore.setEqualizerPreset(EqualizerPreset.CUSTOM)
            settingsDataStore.setEqualizerBandLevelsDb(updated)
        }
    }

    fun setBassBoost(enabled: Boolean, strength: Int) {
        AudioEffectsRegistry.controller.setBassBoost(enabled, strength)
        viewModelScope.launch {
            settingsDataStore.setBassBoostEnabled(enabled)
            settingsDataStore.setBassBoostStrength(strength)
        }
    }

    fun setVirtualizer(enabled: Boolean, strength: Int) {
        AudioEffectsRegistry.controller.setVirtualizer(enabled, strength)
        viewModelScope.launch {
            settingsDataStore.setVirtualizerEnabled(enabled)
            settingsDataStore.setVirtualizerStrength(strength)
        }
    }

    fun setLoudness(enabled: Boolean, gainMb: Int) {
        AudioEffectsRegistry.controller.setLoudness(enabled, gainMb)
        viewModelScope.launch {
            settingsDataStore.setLoudnessEnabled(enabled)
            settingsDataStore.setLoudnessGainMb(gainMb)
        }
    }

    fun setSkipSilence(enabled: Boolean) {
        audioPlaybackManager.setSkipSilenceEnabled(enabled)
        viewModelScope.launch { settingsDataStore.setAudioSkipSilence(enabled) }
    }

    fun setPitch(pitch: Float) {
        audioPlaybackManager.setPitch(pitch)
        viewModelScope.launch { settingsDataStore.setAudioPitch(pitch) }
    }

    fun setPlayerVolume(volume: Float) {
        audioPlaybackManager.setPlayerVolume(volume)
        viewModelScope.launch { settingsDataStore.setAudioVolume(volume) }
    }

    fun setCrossfadeSeconds(sec: Int) {
        viewModelScope.launch { settingsDataStore.setAudioCrossfadeSeconds(sec) }
    }
}
