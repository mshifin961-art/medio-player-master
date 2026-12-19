package com.medio.player.ui.screens.stream

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medio.player.core.stream.M3uChannel
import com.medio.player.core.stream.M3uPlaylistParser
import com.medio.player.core.stream.SavedStream
import com.medio.player.core.stream.StreamSessionHeaders
import com.medio.player.core.stream.StreamType
import com.medio.player.core.stream.StreamUrlAnalyzer
import com.medio.player.data.local.datastore.SettingsDataStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class M3uPlaylistUiState(
    val channels: List<M3uChannel> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class StreamViewModel @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    val savedStreams: StateFlow<List<SavedStream>> = settingsDataStore.savedStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentStreams: StateFlow<List<SavedStream>> = settingsDataStore.recentStreams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _playlistState = MutableStateFlow(M3uPlaylistUiState())
    val playlistState: StateFlow<M3uPlaylistUiState> = _playlistState.asStateFlow()

    fun prepareAndRecordStream(
        url: String,
        title: String?,
        userAgent: String?,
        referer: String?
    ): StreamType {
        val cleanUrl = url.trim()
        val streamType = StreamUrlAnalyzer.analyze(cleanUrl)
        if (streamType == StreamType.INVALID) return StreamType.INVALID

        val headers = StreamUrlAnalyzer.buildHeaders(userAgent, referer)
        StreamSessionHeaders.put(cleanUrl, headers)

        val resolvedTitle = title?.takeIf { it.isNotBlank() }
            ?: cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { streamType.label }

        viewModelScope.launch {
            settingsDataStore.recordRecentStream(
                SavedStream(
                    url = cleanUrl,
                    title = resolvedTitle,
                    streamType = streamType,
                    userAgent = userAgent.orEmpty().trim(),
                    referer = referer.orEmpty().trim()
                )
            )
        }
        return streamType
    }

    fun saveStream(url: String, title: String?, userAgent: String?, referer: String?) {
        val cleanUrl = url.trim()
        val streamType = StreamUrlAnalyzer.analyze(cleanUrl)
        if (streamType == StreamType.INVALID) return
        val resolvedTitle = title?.takeIf { it.isNotBlank() }
            ?: cleanUrl.substringAfterLast('/').substringBefore('?').ifBlank { streamType.label }

        viewModelScope.launch {
            settingsDataStore.saveStream(
                SavedStream(
                    url = cleanUrl,
                    title = resolvedTitle,
                    streamType = streamType,
                    userAgent = userAgent.orEmpty().trim(),
                    referer = referer.orEmpty().trim()
                )
            )
        }
    }

    fun removeSavedStream(url: String) {
        viewModelScope.launch { settingsDataStore.removeSavedStream(url) }
    }

    fun clearRecentStreams() {
        viewModelScope.launch { settingsDataStore.clearRecentStreams() }
    }

    fun loadPlaylist(playlistUrl: String) {
        val cleanUrl = playlistUrl.trim()
        _playlistState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val headers = StreamSessionHeaders.get(cleanUrl)
            val result = withContext(Dispatchers.IO) {
                runCatching { M3uPlaylistParser.downloadAndParse(cleanUrl, headers) }
            }
            result.onSuccess { list ->
                _playlistState.update {
                    it.copy(channels = list, isLoading = false, errorMessage = null)
                }
            }.onFailure { err ->
                _playlistState.update {
                    it.copy(
                        channels = emptyList(),
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "Unable to load M3U playlist."
                    )
                }
            }
        }
    }
}
