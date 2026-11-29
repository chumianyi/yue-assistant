package com.yue.assistant.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "yue_settings")

/**
 * 本地配置中心。全部配置存于本机 DataStore，不上传。
 */
class SettingsDataStore(private val context: Context) {
    private val ds get() = context.settingsDataStore

    object Keys {
        val DISCLAIMER_ACCEPTED = booleanPreferencesKey("disclaimer_accepted")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val AUTO_TTS = booleanPreferencesKey("auto_tts")
        val TTS_RATE = floatPreferencesKey("tts_rate")
        val TTS_PITCH = floatPreferencesKey("tts_pitch")
        val ASR_ENABLED = booleanPreferencesKey("asr_enabled")
        val LOG_ENABLED = booleanPreferencesKey("log_enabled")
        val AUTO_INTROSPECTION = booleanPreferencesKey("auto_introspection")
        val INTROSPECTION_INTERVAL_HOURS = intPreferencesKey("introspection_interval_hours")
        val LOW_MEM_MODE = booleanPreferencesKey("low_mem_mode")
        val AUTO_LOW_MEM = booleanPreferencesKey("auto_low_mem")
        val SELECTED_AGENT_ID = stringPreferencesKey("selected_agent_id")
        val THEME_MODE = intPreferencesKey("theme_mode")
        val FORUM_BG_RUN = booleanPreferencesKey("forum_bg_run")
        val GROUP_BG_RUN = booleanPreferencesKey("group_bg_run")
        val AUTO_SCREEN_READ = booleanPreferencesKey("auto_screen_read")
        val SEARCH_ENABLED = booleanPreferencesKey("search_enabled")
        val BING_SUBSCRIPTION_KEY = stringPreferencesKey("bing_api_key")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val TTS_MODEL_PATH = stringPreferencesKey("tts_model_path")
        val ASR_MODEL_PATH = stringPreferencesKey("asr_model_path")
        val LOCAL_LLM_PATH = stringPreferencesKey("local_llm_path")
        val LOCAL_LLM_ENABLED = booleanPreferencesKey("local_llm_enabled")
        val API_TIMEOUT = intPreferencesKey("api_timeout")
    }

    suspend fun setBoolean(key: Preferences.Key<Boolean>, value: Boolean) {
        ds.edit { it[key] = value }
    }
    suspend fun setString(key: Preferences.Key<String>, value: String) {
        ds.edit { it[key] = value }
    }
    suspend fun setInt(key: Preferences.Key<Int>, value: Int) {
        ds.edit { it[key] = value }
    }
    suspend fun setFloat(key: Preferences.Key<Float>, value: Float) {
        ds.edit { it[key] = value }
    }
    suspend fun setLong(key: Preferences.Key<Long>, value: Long) {
        ds.edit { it[key] = value }
    }

    fun getBoolean(key: Preferences.Key<Boolean>, default: Boolean = false): Flow<Boolean> =
        ds.data.map { it[key] ?: default }
    fun getString(key: Preferences.Key<String>, default: String = ""): Flow<String> =
        ds.data.map { it[key] ?: default }
    fun getInt(key: Preferences.Key<Int>, default: Int = 0): Flow<Int> =
        ds.data.map { it[key] ?: default }
    fun getFloat(key: Preferences.Key<Float>, default: Float = 0f): Flow<Float> =
        ds.data.map { it[key] ?: default }
    fun getLong(key: Preferences.Key<Long>, default: Long = 0L): Flow<Long> =
        ds.data.map { it[key] ?: default }

    suspend fun <T> getOnce(key: Preferences.Key<T>, default: T): T {
        var result = default
        ds.data.collect { result = it[key] ?: default }
        return result
    }

    suspend fun clearAll() { ds.edit { it.clear() } }
}
