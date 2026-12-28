package nl.fidyo.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.VideoQuality

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class Settings(
    val defaults: DownloadOptions = DownloadOptions(),
    val allowMobileData: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val ytDlpVersion: String? = null,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
    name = "instellingen",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

class SettingsRepository(context: Context) {
    private val store = context.dataStore

    val settings: Flow<Settings> = store.data.map { data ->
        Settings(
            defaults = DownloadOptions(
                format = data.enum(FORMAT, MediaFormat.MP4),
                videoQuality = data.enum(VIDEO_QUALITY, VideoQuality.P1080),
                audioBitrate = data.enum(AUDIO_BITRATE, AudioBitrate.KBPS_192),
            ),
            allowMobileData = data[MOBILE_DATA] ?: true,
            theme = data.enum(THEME, ThemeMode.SYSTEM),
            dynamicColor = data[DYNAMIC_COLOR] ?: false,
            ytDlpVersion = data[YTDLP_VERSION],
        )
    }

    suspend fun setDefaults(options: DownloadOptions) {
        store.edit {
            it[FORMAT] = options.format.name
            it[VIDEO_QUALITY] = options.videoQuality.name
            it[AUDIO_BITRATE] = options.audioBitrate.name
        }
    }

    suspend fun setAllowMobileData(allowed: Boolean) { store.edit { it[MOBILE_DATA] = allowed } }
    suspend fun setTheme(theme: ThemeMode) { store.edit { it[THEME] = theme.name } }
    suspend fun setDynamicColor(enabled: Boolean) { store.edit { it[DYNAMIC_COLOR] = enabled } }
    suspend fun setYtDlpVersion(version: String) { store.edit { it[YTDLP_VERSION] = version } }

    suspend fun lastUpdateCheck(): Long = store.data.first()[LAST_UPDATE_CHECK] ?: 0
    suspend fun setLastUpdateCheck(time: Long) { store.edit { it[LAST_UPDATE_CHECK] = time } }

    private inline fun <reified T : Enum<T>> Preferences.enum(key: Preferences.Key<String>, default: T): T =
        enumValues<T>().firstOrNull { it.name == this[key] } ?: default

    private companion object {
        val FORMAT = stringPreferencesKey("formaat")
        val VIDEO_QUALITY = stringPreferencesKey("videokwaliteit")
        val AUDIO_BITRATE = stringPreferencesKey("audiobitrate")
        val MOBILE_DATA = booleanPreferencesKey("mobiel_netwerk")
        val THEME = stringPreferencesKey("thema")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamische_kleuren")
        val YTDLP_VERSION = stringPreferencesKey("ytdlp_versie")
        val LAST_UPDATE_CHECK = longPreferencesKey("laatste_updatecontrole")
    }
}
