package nl.fidyo.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import nl.fidyo.app.data.Settings
import nl.fidyo.app.ui.FidyoScaffold
import nl.fidyo.app.ui.Tab
import nl.fidyo.app.ui.downloads.DownloadsRoute
import nl.fidyo.app.ui.downloads.DownloadsViewModel
import nl.fidyo.app.ui.home.HomeRoute
import nl.fidyo.app.ui.home.HomeViewModel
import nl.fidyo.app.ui.settings.SettingsRoute
import nl.fidyo.app.ui.settings.SettingsViewModel
import nl.fidyo.app.ui.theme.FidyoTheme
import nl.fidyo.app.ui.theme.isDark
import nl.fidyo.app.ui.update.UpdateBanner

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as FidyoApp).container }
    private val home by viewModels<HomeViewModel> { factory { HomeViewModel(container) } }
    private val downloads by viewModels<DownloadsViewModel> { factory { DownloadsViewModel(container) } }
    private val settings by viewModels<SettingsViewModel> { factory { SettingsViewModel(container) } }
    private var tab by mutableStateOf(Tab.HOME)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            handleIntent(intent)
        } else {
            tab = Tab.entries.getOrElse(savedInstanceState.getInt(KEY_TAB)) { Tab.HOME }
        }
        setContent { Content() }
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch { container.queue.resumePending() }
        // Android houdt de app vaak op de achtergrond actief; zoek daarom bij elk openen en niet alleen bij het starten.
        container.scope.launch { container.appUpdater.checkOnOpen() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, tab.ordinal)
    }

    private fun handleIntent(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_SEND -> {
                tab = Tab.HOME
                home.open(intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty())
            }
            ACTION_SHOW_DOWNLOADS -> tab = Tab.DOWNLOADS
            ACTION_SHOW_SETTINGS -> tab = Tab.SETTINGS
        }
    }

    /** Nieuw begint altijd leeg; een lopende download blijft te volgen bij Downloads. */
    private fun open(chosen: Tab) {
        if (chosen == Tab.HOME) home.startNew()
        tab = chosen
    }

    @Composable
    private fun Content() {
        val preferences by container.settings.settings.collectAsStateWithLifecycle(Settings())
        val dark = preferences.theme.isDark()
        val view = LocalView.current
        SideEffect {
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
        FidyoTheme(dark, preferences.dynamicColor) {
            val snackbar = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val resources = LocalResources.current
            fun message(text: Int) {
                scope.launch { snackbar.showSnackbar(resources.getString(text)) }
            }
            BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }
            val update by container.appUpdater.update.collectAsStateWithLifecycle()
            var dismissed by rememberSaveable { mutableStateOf<String?>(null) }
            FidyoScaffold(
                tab,
                onTab = ::open,
                snackbar = snackbar,
                banner = {
                    update?.takeIf { it.busy || it.release.version != dismissed }?.let {
                        UpdateBanner(it, container.appUpdater::start, onDismiss = { dismissed = it.release.version })
                    }
                },
            ) { padding ->
                Crossfade(tab, animationSpec = tween(180), label = "scherm") { shown ->
                    when (shown) {
                        Tab.HOME -> HomeRoute(home, downloads, padding, ::message, onShowDownloads = { tab = Tab.DOWNLOADS })
                        Tab.DOWNLOADS -> DownloadsRoute(downloads, padding, ::message, onNew = { open(Tab.HOME) })
                        Tab.SETTINGS -> SettingsRoute(settings, padding)
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_SHOW_SETTINGS = "nl.fidyo.app.SHOW_SETTINGS"
        const val ACTION_SHOW_DOWNLOADS = "nl.fidyo.app.SHOW_DOWNLOADS"
        private const val KEY_TAB = "tab"

        private inline fun <reified T : ViewModel> factory(crossinline create: () -> T): ViewModelProvider.Factory =
            viewModelFactory { initializer { create() } }
    }
}
