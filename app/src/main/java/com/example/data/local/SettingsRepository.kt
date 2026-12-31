package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppLanguage
import com.example.data.model.AppSettings
import com.example.data.model.AudioQuality
import com.example.data.model.NetworkPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "video_download_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val NETWORK = stringPreferencesKey("network_preference")
        val DEFAULT_VIDEO_QUALITY = intPreferencesKey("default_video_quality")
        val DEFAULT_AUDIO_KBPS = intPreferencesKey("default_audio_kbps")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val ENGINE_VERSION = stringPreferencesKey("engine_version")
        val LAST_ENGINE_CHECK = longPreferencesKey("last_engine_check_millis")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            networkPreference = NetworkPreference.fromCode(
                prefs[Keys.NETWORK] ?: NetworkPreference.WIFI_AND_DATA.code
            ),
            defaultVideoQuality = prefs[Keys.DEFAULT_VIDEO_QUALITY] ?: 1080,
            defaultAudioQuality = AudioQuality.fromKbps(
                prefs[Keys.DEFAULT_AUDIO_KBPS] ?: AudioQuality.HIGH.kbps
            ),
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            language = AppLanguage.fromCode(
                prefs[Keys.LANGUAGE] ?: AppLanguage.KURDISH.code
            ),
            engineVersion = prefs[Keys.ENGINE_VERSION] ?: "yt-dlp",
            lastEngineUpdateCheckMillis = prefs[Keys.LAST_ENGINE_CHECK] ?: 0L
        )
    }

    suspend fun currentSettings(): AppSettings = settingsFlow.first()

    suspend fun setNetworkPreference(pref: NetworkPreference) {
        context.settingsDataStore.edit { it[Keys.NETWORK] = pref.code }
    }

    suspend fun setDefaultVideoQuality(height: Int) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_VIDEO_QUALITY] = height }
    }

    suspend fun setDefaultAudioQuality(quality: AudioQuality) {
        context.settingsDataStore.edit { it[Keys.DEFAULT_AUDIO_KBPS] = quality.kbps }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.settingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setEngineVersion(version: String, checkedAtMillis: Long) {
        context.settingsDataStore.edit {
            it[Keys.ENGINE_VERSION] = version
            it[Keys.LAST_ENGINE_CHECK] = checkedAtMillis
        }
    }

    suspend fun markEngineChecked(checkedAtMillis: Long) {
        context.settingsDataStore.edit {
            it[Keys.LAST_ENGINE_CHECK] = checkedAtMillis
        }
    }
}
