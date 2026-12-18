package com.medio.player.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.AccentColorOption
import com.medio.player.core.model.ThemeMode
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.domain.repository.PlaybackHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColorOption = AccentColorOption.CYAN,
    val autoResume: Boolean = true,
    val gesturesEnabled: Boolean = true,
    val doubleTapSeekSec: Int = 10,
    val defaultSpeed: Float = 1.0f,
    val showHiddenFolders: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val mediaRepository: MediaRepository,
    private val historyRepository: PlaybackHistoryRepository
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsDataStore.themeMode,
        settingsDataStore.accentColor,
        settingsDataStore.autoResume,
        settingsDataStore.gesturesEnabled,
        settingsDataStore.doubleTapSeekSeconds,
        settingsDataStore.defaultSpeed,
        settingsDataStore.showHiddenFolders
    ) { values ->
        SettingsUiState(
            themeMode = values[0] as ThemeMode,
            accentColor = values[1] as AccentColorOption,
            autoResume = values[2] as Boolean,
            gesturesEnabled = values[3] as Boolean,
            doubleTapSeekSec = values[4] as Int,
            defaultSpeed = values[5] as Float,
            showHiddenFolders = values[6] as Boolean
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) { viewModelScope.launch { settingsDataStore.setThemeMode(mode) } }
    fun setAccentColor(color: AccentColorOption) { viewModelScope.launch { settingsDataStore.setAccentColor(color) } }
    fun setAutoResume(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setAutoResume(enabled) } }
    fun setGesturesEnabled(enabled: Boolean) { viewModelScope.launch { settingsDataStore.setGesturesEnabled(enabled) } }
    fun setDoubleTapSeekSec(sec: Int) { viewModelScope.launch { settingsDataStore.setDoubleTapSeekSeconds(sec) } }
    fun setDefaultSpeed(speed: Float) { viewModelScope.launch { settingsDataStore.setDefaultSpeed(speed) } }
    fun setShowHiddenFolders(show: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowHiddenFolders(show)
            mediaRepository.refreshMedia()
        }
    }
    fun rescanMedia() { viewModelScope.launch { mediaRepository.refreshMedia() } }
    fun clearHistory() { viewModelScope.launch { historyRepository.clearAllHistory() } }
}
