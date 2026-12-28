package nl.fidyo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.fidyo.app.AppContainer
import nl.fidyo.app.R
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.update.CheckResult

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    val updating = container.updater.updating

    val appUpdate = container.appUpdater.update
    private val _checking = MutableStateFlow(false)
    val checking: StateFlow<Boolean> = _checking.asStateFlow()

    fun startAppUpdate() = container.appUpdater.start()

    fun checkAppUpdate(onMessage: (Int) -> Unit) = viewModelScope.launch {
        _checking.value = true
        val result = container.appUpdater.check()
        _checking.value = false
        when (result) {
            CheckResult.AVAILABLE -> Unit
            CheckResult.UP_TO_DATE -> onMessage(R.string.app_update_none)
            CheckResult.FAILED -> onMessage(R.string.app_update_check_failed)
        }
    }

    fun setDefaults(options: DownloadOptions) = viewModelScope.launch { container.settings.setDefaults(options) }
    fun setMobileData(allowed: Boolean) = viewModelScope.launch { container.settings.setAllowMobileData(allowed) }
    fun setTheme(theme: ThemeMode) = viewModelScope.launch { container.settings.setTheme(theme) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { container.settings.setDynamicColor(enabled) }

    private val _updateFailed = MutableStateFlow(false)
    val updateFailed: StateFlow<Boolean> = _updateFailed.asStateFlow()

    /** Een mislukte update blijft op het scherm staan; de andere uitkomsten zijn een korte melding. */
    fun update(onMessage: (Int) -> Unit) = viewModelScope.launch {
        val result = container.updater.update()
        _updateFailed.value = result == UpdateResult.FAILED
        if (result != UpdateResult.FAILED) onMessage(result.messageRes)
    }
}
