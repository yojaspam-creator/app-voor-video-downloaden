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
import nl.fidyo.app.core.DownloadOptions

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
                format = data.enum(FORMAT, standard.format),
                videoQuality = data.enum(VIDEO_QUALITY, standard.videoQuality),
                audioBitrate = data.enum(AUDIO_BITRATE, standard.audioBitrate),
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

    suspend fun notifiedVersion(): String? = store.data.first()[NOTIFIED_VERSION]
    suspend fun setNotifiedVersion(version: String) { store.edit { it[NOTIFIED_VERSION] = version } }

    private inline fun <reified T : Enum<T>> Preferences.enum(key: Preferences.Key<String>, default: T): T =
        enumValues<T>().firstOrNull { it.name == this[key] } ?: default

    private companion object {
        val standard = DownloadOptions()
        val FORMAT = stringPreferencesKey("formaat")
        // Tot en met 0.2.0 werd 1080p en 192 kbps ook bewaard als je alleen het formaat aanpaste.
        // Met nieuwe namen begint iedereen op de beste kwaliteit.
        val VIDEO_QUALITY = stringPreferencesKey("voorkeur_videokwaliteit")
        val AUDIO_BITRATE = stringPreferencesKey("voorkeur_audiokwaliteit")
        val MOBILE_DATA = booleanPreferencesKey("mobiel_netwerk")
        val THEME = stringPreferencesKey("thema")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamische_kleuren")
        val YTDLP_VERSION = stringPreferencesKey("ytdlp_versie")
        val NOTIFIED_VERSION = stringPreferencesKey("gemelde_versie")
        val LAST_UPDATE_CHECK = longPreferencesKey("laatste_updatecontrole")
    }
}
