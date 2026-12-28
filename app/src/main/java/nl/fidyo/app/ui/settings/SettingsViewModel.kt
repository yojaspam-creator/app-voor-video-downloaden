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
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    val updating = container.updater.updating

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
