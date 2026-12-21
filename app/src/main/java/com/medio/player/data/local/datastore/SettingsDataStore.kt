package com.medio.player.data.local.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.medio.player.core.model.AccentColorOption
import com.medio.player.core.model.EqualizerPreset
import com.medio.player.core.model.ThemeMode
import com.medio.player.core.stream.SavedStream
import com.medio.player.core.stream.StreamType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "medio_v2_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val GESTURE_TUTORIAL_COMPLETED = booleanPreferencesKey("gesture_tutorial_completed")
        val ACCEPTED_PRIVACY_POLICY_VERSION = intPreferencesKey("accepted_privacy_policy_version")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DOUBLE_TAP_SEEK_SEC = intPreferencesKey("double_tap_seek_sec")
        val SWIPE_SEEK_SEC = intPreferencesKey("swipe_seek_sec")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val DEFAULT_ORIENTATION = stringPreferencesKey("default_orientation")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
        val PIP_AUTO_ENTER = booleanPreferencesKey("pip_auto_enter")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")

        // Audio Session Restoration
        val LAST_AUDIO_URI = stringPreferencesKey("last_audio_uri")
        val LAST_AUDIO_QUEUE = stringPreferencesKey("last_audio_queue")
        val LAST_AUDIO_POSITION_MS = androidx.datastore.preferences.core.longPreferencesKey("last_audio_position_ms")

        // Audio & Effects
        val AUDIO_SKIP_SILENCE = booleanPreferencesKey("audio_skip_silence")
        val AUDIO_GAPLESS = booleanPreferencesKey("audio_gapless")
        val AUDIO_CROSSFADE_SEC = intPreferencesKey("audio_crossfade_sec")
        val AUDIO_PITCH = floatPreferencesKey("audio_pitch")
        val AUDIO_SPEED = floatPreferencesKey("audio_speed")
        val AUDIO_VOLUME = floatPreferencesKey("audio_volume")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BAND_LEVELS = stringPreferencesKey("eq_band_levels")
        val BASS_BOOST_ENABLED = booleanPreferencesKey("bass_boost_enabled")
        val BASS_BOOST_STRENGTH = intPreferencesKey("bass_boost_strength")
        val VIRTUALIZER_ENABLED = booleanPreferencesKey("virtualizer_enabled")
        val VIRTUALIZER_STRENGTH = intPreferencesKey("virtualizer_strength")
        val LOUDNESS_ENABLED = booleanPreferencesKey("loudness_enabled")
        val LOUDNESS_GAIN_MB = intPreferencesKey("loudness_gain_mb")
        val SHOW_HIDDEN_FOLDERS = booleanPreferencesKey("show_hidden_folders")
        val SAVED_STREAMS = stringPreferencesKey("saved_streams")
        val RECENT_STREAMS = stringPreferencesKey("recent_streams")
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val gestureTutorialCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.GESTURE_TUTORIAL_COMPLETED] ?: false }
    val acceptedPrivacyPolicyVersion: Flow<Int> = context.dataStore.data.map { it[Keys.ACCEPTED_PRIVACY_POLICY_VERSION] ?: 0 }
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK)
    }
    val accentColor: Flow<AccentColorOption> = context.dataStore.data.map { prefs ->
        runCatching { AccentColorOption.valueOf(prefs[Keys.ACCENT_COLOR] ?: AccentColorOption.CYAN.name) }.getOrDefault(AccentColorOption.CYAN)
    }
    val autoResume: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTO_RESUME] ?: true }
    val defaultSpeed: Flow<Float> = context.dataStore.data.map { it[Keys.DEFAULT_SPEED] ?: 1.0f }
    val doubleTapSeekSeconds: Flow<Int> = context.dataStore.data.map { it[Keys.DOUBLE_TAP_SEEK_SEC] ?: 10 }
    val swipeSeekSeconds: Flow<Int> = context.dataStore.data.map { it[Keys.SWIPE_SEEK_SEC] ?: 15 }
    val gesturesEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.GESTURES_ENABLED] ?: true }
    val defaultOrientation: Flow<String> = context.dataStore.data.map { it[Keys.DEFAULT_ORIENTATION] ?: "AUTO" }
    val subtitleFontSize: Flow<Float> = context.dataStore.data.map { it[Keys.SUBTITLE_FONT_SIZE] ?: 18f }
    val pipAutoEnter: Flow<Boolean> = context.dataStore.data.map { it[Keys.PIP_AUTO_ENTER] ?: true }
    val autoPlayNext: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTO_PLAY_NEXT] ?: true }

    val lastAudioUri: Flow<String?> = context.dataStore.data.map { it[Keys.LAST_AUDIO_URI] }
    val lastAudioQueue: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.LAST_AUDIO_QUEUE]
        if (raw.isNullOrBlank()) emptyList() else raw.split("\u001F").filter { it.isNotBlank() }
    }
    val lastAudioPositionMs: Flow<Long> = context.dataStore.data.map { it[Keys.LAST_AUDIO_POSITION_MS] ?: 0L }

    val audioSkipSilence: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUDIO_SKIP_SILENCE] ?: false }
    val audioGapless: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUDIO_GAPLESS] ?: true }
    val audioCrossfadeSeconds: Flow<Int> = context.dataStore.data.map { it[Keys.AUDIO_CROSSFADE_SEC] ?: 0 }
    val audioPitch: Flow<Float> = context.dataStore.data.map { it[Keys.AUDIO_PITCH] ?: 1.0f }
    val audioSpeed: Flow<Float> = context.dataStore.data.map { it[Keys.AUDIO_SPEED] ?: 1.0f }
    val audioVolume: Flow<Float> = context.dataStore.data.map { it[Keys.AUDIO_VOLUME] ?: 1.0f }
    val equalizerEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.EQ_ENABLED] ?: false }
    val equalizerPreset: Flow<EqualizerPreset> = context.dataStore.data.map { prefs ->
        runCatching { EqualizerPreset.valueOf(prefs[Keys.EQ_PRESET] ?: EqualizerPreset.FLAT.name) }.getOrDefault(EqualizerPreset.FLAT)
    }
    val equalizerBandLevelsDb: Flow<List<Int>> = context.dataStore.data.map { prefs ->
        val raw = prefs[Keys.EQ_BAND_LEVELS]
        if (raw.isNullOrBlank()) emptyList()
        else raw.split(",").mapNotNull { it.toIntOrNull() }
    }
    val bassBoostEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.BASS_BOOST_ENABLED] ?: false }
    val bassBoostStrength: Flow<Int> = context.dataStore.data.map { it[Keys.BASS_BOOST_STRENGTH] ?: 500 }
    val virtualizerEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.VIRTUALIZER_ENABLED] ?: false }
    val virtualizerStrength: Flow<Int> = context.dataStore.data.map { it[Keys.VIRTUALIZER_STRENGTH] ?: 500 }
    val loudnessEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.LOUDNESS_ENABLED] ?: false }
    val loudnessGainMb: Flow<Int> = context.dataStore.data.map { it[Keys.LOUDNESS_GAIN_MB] ?: 400 }
    val showHiddenFolders: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_HIDDEN_FOLDERS] ?: false }
    val savedStreams: Flow<List<SavedStream>> = context.dataStore.data.map { decodeStreams(it[Keys.SAVED_STREAMS]) }
    val recentStreams: Flow<List<SavedStream>> = context.dataStore.data.map { decodeStreams(it[Keys.RECENT_STREAMS]) }

    suspend fun setOnboardingCompleted(completed: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    suspend fun setGestureTutorialCompleted(completed: Boolean) = context.dataStore.edit {
        it[Keys.GESTURE_TUTORIAL_COMPLETED] = completed
    }
    suspend fun setAcceptedPrivacyPolicyVersion(version: Int) = context.dataStore.edit {
        it[Keys.ACCEPTED_PRIVACY_POLICY_VERSION] = version
    }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentColor(color: AccentColorOption) = context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }
    suspend fun setAutoResume(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    suspend fun setDefaultSpeed(speed: Float) = context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    suspend fun setDoubleTapSeekSeconds(sec: Int) = context.dataStore.edit { it[Keys.DOUBLE_TAP_SEEK_SEC] = sec }
    suspend fun setSwipeSeekSeconds(sec: Int) = context.dataStore.edit { it[Keys.SWIPE_SEEK_SEC] = sec }
    suspend fun setGesturesEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.GESTURES_ENABLED] = enabled }
    suspend fun setDefaultOrientation(orientation: String) = context.dataStore.edit { it[Keys.DEFAULT_ORIENTATION] = orientation }
    suspend fun setSubtitleFontSize(size: Float) = context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = size }
    suspend fun setPipAutoEnter(enabled: Boolean) = context.dataStore.edit { it[Keys.PIP_AUTO_ENTER] = enabled }
    suspend fun setAutoPlayNext(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_PLAY_NEXT] = enabled }

    suspend fun saveLastAudioSession(uri: String?, queueUris: List<String>, positionMs: Long) = context.dataStore.edit {
        if (uri == null) it.remove(Keys.LAST_AUDIO_URI) else it[Keys.LAST_AUDIO_URI] = uri
        it[Keys.LAST_AUDIO_QUEUE] = queueUris.joinToString("\u001F")
        it[Keys.LAST_AUDIO_POSITION_MS] = positionMs.coerceAtLeast(0L)
    }

    suspend fun setAudioSkipSilence(enabled: Boolean) = context.dataStore.edit { it[Keys.AUDIO_SKIP_SILENCE] = enabled }
    suspend fun setAudioGapless(enabled: Boolean) = context.dataStore.edit { it[Keys.AUDIO_GAPLESS] = enabled }
    suspend fun setAudioCrossfadeSeconds(sec: Int) = context.dataStore.edit { it[Keys.AUDIO_CROSSFADE_SEC] = sec }
    suspend fun setAudioPitch(pitch: Float) = context.dataStore.edit { it[Keys.AUDIO_PITCH] = pitch }
    suspend fun setAudioSpeed(speed: Float) = context.dataStore.edit { it[Keys.AUDIO_SPEED] = speed }
    suspend fun setAudioVolume(volume: Float) = context.dataStore.edit { it[Keys.AUDIO_VOLUME] = volume }
    suspend fun setEqualizerEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.EQ_ENABLED] = enabled }
    suspend fun setEqualizerPreset(preset: EqualizerPreset) = context.dataStore.edit { it[Keys.EQ_PRESET] = preset.name }
    suspend fun setEqualizerBandLevelsDb(levels: List<Int>) = context.dataStore.edit {
        it[Keys.EQ_BAND_LEVELS] = levels.joinToString(",")
    }
    suspend fun setBassBoostEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.BASS_BOOST_ENABLED] = enabled }
    suspend fun setBassBoostStrength(strength: Int) = context.dataStore.edit { it[Keys.BASS_BOOST_STRENGTH] = strength }
    suspend fun setVirtualizerEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.VIRTUALIZER_ENABLED] = enabled }
    suspend fun setVirtualizerStrength(strength: Int) = context.dataStore.edit { it[Keys.VIRTUALIZER_STRENGTH] = strength }
    suspend fun setLoudnessEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.LOUDNESS_ENABLED] = enabled }
    suspend fun setLoudnessGainMb(gainMb: Int) = context.dataStore.edit { it[Keys.LOUDNESS_GAIN_MB] = gainMb }
    suspend fun setShowHiddenFolders(show: Boolean) = context.dataStore.edit { it[Keys.SHOW_HIDDEN_FOLDERS] = show }

    suspend fun saveStream(stream: SavedStream) = context.dataStore.edit { prefs ->
        val current = decodeStreams(prefs[Keys.SAVED_STREAMS]).filterNot { it.url == stream.url }
        prefs[Keys.SAVED_STREAMS] = encodeStreams((listOf(stream) + current).take(30))
    }

    suspend fun removeSavedStream(url: String) = context.dataStore.edit { prefs ->
        val updated = decodeStreams(prefs[Keys.SAVED_STREAMS]).filterNot { it.url == url }
        prefs[Keys.SAVED_STREAMS] = encodeStreams(updated)
    }

    suspend fun recordRecentStream(stream: SavedStream) = context.dataStore.edit { prefs ->
        val current = decodeStreams(prefs[Keys.RECENT_STREAMS]).filterNot { it.url == stream.url }
        prefs[Keys.RECENT_STREAMS] = encodeStreams((listOf(stream) + current).take(20))
    }

    suspend fun clearRecentStreams() = context.dataStore.edit { it.remove(Keys.RECENT_STREAMS) }

    private fun encodeStreams(items: List<SavedStream>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("type", item.streamType.name)
                    put("ua", item.userAgent)
                    put("ref", item.referer)
                    put("ts", item.timestampMs)
                }
            )
        }
        return array.toString()
    }

    private fun decodeStreams(raw: String?): List<SavedStream> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url").takeIf { it.isNotBlank() } ?: continue
                    val typeName = obj.optString("type", StreamType.HTTP_STREAM.name)
                    val streamType = runCatching { StreamType.valueOf(typeName) }.getOrDefault(StreamType.HTTP_STREAM)
                    add(
                        SavedStream(
                            url = url,
                            title = obj.optString("title").ifBlank { url },
                            streamType = streamType,
                            userAgent = obj.optString("ua"),
                            referer = obj.optString("ref"),
                            timestampMs = obj.optLong("ts", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }
}
