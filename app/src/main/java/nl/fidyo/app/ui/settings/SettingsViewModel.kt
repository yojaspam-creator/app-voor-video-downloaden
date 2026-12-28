package nl.fidyo.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import nl.fidyo.app.AppContainer
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.data.Settings
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.ui.messageRes

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settings = container.settings.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), Settings())
    val updating = container.updater.updating

    fun setDefaults(options: DownloadOptions) = viewModelScope.launch { container.settings.setDefaults(options) }
    fun setMobileData(allowed: Boolean) = viewModelScope.launch { container.settings.setAllowMobileData(allowed) }
    fun setTheme(theme: ThemeMode) = viewModelScope.launch { container.settings.setTheme(theme) }
    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch { container.settings.setDynamicColor(enabled) }

    fun update(onMessage: (Int) -> Unit) = viewModelScope.launch { onMessage(container.updater.update().messageRes) }
}
