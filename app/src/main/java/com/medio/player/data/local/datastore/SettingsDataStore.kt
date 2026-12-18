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
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "medio_v2_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val DOUBLE_TAP_SEEK_SEC = intPreferencesKey("double_tap_seek_sec")
        val GESTURES_ENABLED = booleanPreferencesKey("gestures_enabled")
        val DEFAULT_ORIENTATION = stringPreferencesKey("default_orientation")
        val SUBTITLE_FONT_SIZE = floatPreferencesKey("subtitle_font_size")
        val PIP_AUTO_ENTER = booleanPreferencesKey("pip_auto_enter")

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
    }

    val onboardingCompleted: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_COMPLETED] ?: false }
    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        runCatching { ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name) }.getOrDefault(ThemeMode.DARK)
    }
    val accentColor: Flow<AccentColorOption> = context.dataStore.data.map { prefs ->
        runCatching { AccentColorOption.valueOf(prefs[Keys.ACCENT_COLOR] ?: AccentColorOption.CYAN.name) }.getOrDefault(AccentColorOption.CYAN)
    }
    val autoResume: Flow<Boolean> = context.dataStore.data.map { it[Keys.AUTO_RESUME] ?: true }
    val defaultSpeed: Flow<Float> = context.dataStore.data.map { it[Keys.DEFAULT_SPEED] ?: 1.0f }
    val doubleTapSeekSeconds: Flow<Int> = context.dataStore.data.map { it[Keys.DOUBLE_TAP_SEEK_SEC] ?: 10 }
    val gesturesEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.GESTURES_ENABLED] ?: true }
    val defaultOrientation: Flow<String> = context.dataStore.data.map { it[Keys.DEFAULT_ORIENTATION] ?: "AUTO" }
    val subtitleFontSize: Flow<Float> = context.dataStore.data.map { it[Keys.SUBTITLE_FONT_SIZE] ?: 18f }
    val pipAutoEnter: Flow<Boolean> = context.dataStore.data.map { it[Keys.PIP_AUTO_ENTER] ?: true }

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

    suspend fun setOnboardingCompleted(completed: Boolean) = context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    suspend fun setAccentColor(color: AccentColorOption) = context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }
    suspend fun setAutoResume(enabled: Boolean) = context.dataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    suspend fun setDefaultSpeed(speed: Float) = context.dataStore.edit { it[Keys.DEFAULT_SPEED] = speed }
    suspend fun setDoubleTapSeekSeconds(sec: Int) = context.dataStore.edit { it[Keys.DOUBLE_TAP_SEEK_SEC] = sec }
    suspend fun setGesturesEnabled(enabled: Boolean) = context.dataStore.edit { it[Keys.GESTURES_ENABLED] = enabled }
    suspend fun setDefaultOrientation(orientation: String) = context.dataStore.edit { it[Keys.DEFAULT_ORIENTATION] = orientation }
    suspend fun setSubtitleFontSize(size: Float) = context.dataStore.edit { it[Keys.SUBTITLE_FONT_SIZE] = size }
    suspend fun setPipAutoEnter(enabled: Boolean) = context.dataStore.edit { it[Keys.PIP_AUTO_ENTER] = enabled }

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
}
