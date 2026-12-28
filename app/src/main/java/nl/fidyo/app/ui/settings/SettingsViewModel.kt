package nl.fidyo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.fidyo.app.AppContainer
import nl.fidyo.app.R
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.update.UpdatesState
import nl.fidyo.app.update.CheckResult

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())

    private data class Search(val running: Boolean = false, val message: Int? = null, val failed: Boolean = false)

    private val search = MutableStateFlow(Search())
    val updates = combine(container.appUpdater.update, container.appUpdater.current, container.updater.updating, search) {
            app, current, updating, search ->
        UpdatesState(app, search.running || updating, current, search.message, search.failed)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UpdatesState())

    fun startAppUpdate() = container.appUpdater.start()

    /** Zoekt een nieuwe FIDYO en werkt meteen de downloader bij. */
    fun checkUpdates() = viewModelScope.launch {
        if (search.value.running) return@launch
        search.value = Search(running = true)
        val app = container.appUpdater.check()
        val downloader = container.updater.update()
        search.value = when {
            app == CheckResult.FAILED || downloader == UpdateResult.FAILED ->
                Search(message = R.string.updates_check_failed, failed = true)
            downloader == UpdateResult.BUSY -> Search(message = downloader.messageRes)
            else -> Search(message = R.string.updates_done)
        }
    }

    fun setDefaults(options: DownloadOptions) = viewModelScope.launch { container.settings.setDefaults(options) }
    fun setMobileData(allowed: Boolean) = viewModelScope.launch { container.settings.setAllowMobileData(allowed) }
    fun setTheme(theme: ThemeMode) = viewModelScope.launch { container.settings.setTheme(theme) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { container.settings.setDynamicColor(enabled) }
}
