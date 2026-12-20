package com.medio.player.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.model.AccentColorOption
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.ThemeMode
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.domain.repository.MediaRepository
import com.medio.player.player.AudioPlaybackManager
import com.medio.player.ui.screens.onboarding.PrivacyPolicyCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore,
    private val mediaRepository: MediaRepository,
    val audioPlaybackManager: AudioPlaybackManager
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = settingsDataStore.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.DARK)

    val accentColor: StateFlow<AccentColorOption> = settingsDataStore.accentColor
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AccentColorOption.CYAN)

    val onboardingCompleted: StateFlow<Boolean> = settingsDataStore.onboardingCompleted
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val acceptedPrivacyPolicyVersion: StateFlow<Int> = settingsDataStore.acceptedPrivacyPolicyVersion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val currentTrack: StateFlow<MediaItem?> = audioPlaybackManager.currentTrack
    val isPlaying: StateFlow<Boolean> = audioPlaybackManager.isPlaying
    val currentPosition: StateFlow<Long> = audioPlaybackManager.currentPosition
    val duration: StateFlow<Long> = audioPlaybackManager.duration

    private val _hasMediaPermission = MutableStateFlow(false)
    val hasMediaPermission: StateFlow<Boolean> = _hasMediaPermission.asStateFlow()

    fun setPermissionGranted(granted: Boolean) {
        _hasMediaPermission.value = granted
        if (granted) {
            viewModelScope.launch {
                mediaRepository.refreshMedia()
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            settingsDataStore.setOnboardingCompleted(true)
        }
    }

    fun acceptPrivacyPolicy(version: Int = PrivacyPolicyCatalog.CURRENT_POLICY_VERSION) {
        viewModelScope.launch {
            settingsDataStore.setAcceptedPrivacyPolicyVersion(version)
        }
    }

    fun togglePlayPause() = audioPlaybackManager.togglePlayPause()
    fun skipNext() = audioPlaybackManager.skipNext()
    fun skipPrevious() = audioPlaybackManager.skipPrevious()
    fun stopPlayback() = audioPlaybackManager.stop()
}
