package nl.fidyo.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import nl.fidyo.app.AppContainer
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.LinkParser
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes

sealed interface Preview {
    data object Empty : Preview
    data class Loading(val updating: Boolean) : Preview
    data class Ready(val url: String, val platform: Platform, val info: MediaInfo) : Preview
    data class Failed(val error: FidyoError) : Preview
}

data class HomeState(
    val text: String = "",
    val preview: Preview = Preview.Empty,
    val options: DownloadOptions = DownloadOptions(),
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()
    val updating = container.updater.updating
    private var loading: Job? = null

    /** Het lopende werk stopt en een fout in de link verschijnt pas als het typen even stilvalt. */
    fun setText(text: String) {
        loading?.cancel()
        _state.update { it.copy(text = text, preview = Preview.Empty) }
        val error = (LinkParser.parse(text) as? LinkResult.Invalid)?.error
        if (text.isBlank() || error == null) return
        loading = viewModelScope.launch {
            delay(LINK_ERROR_DELAY_MS)
            show(Preview.Failed(error))
        }
    }

    /** Vult het veld met de link uit [text]. Geeft false terug als er geen link in staat. */
    fun paste(text: String): Boolean {
        when (val result = LinkParser.parse(text)) {
            is LinkResult.Valid -> setText(result.url)
            is LinkResult.Invalid -> {
                if (result.error == FidyoError.INVALID_LINK) return false
                setText(text.trim())
                loading?.cancel()
                show(Preview.Failed(result.error))
            }
        }
        return true
    }

    /** Een gedeelde link wordt meteen opgehaald. */
    fun open(text: String) {
        if (!paste(text)) setText(text.trim())
        load()
    }

    fun load() {
        loading?.cancel()
        val link = when (val result = LinkParser.parse(_state.value.text)) {
            is LinkResult.Invalid -> return show(Preview.Failed(result.error))
            is LinkResult.Valid -> result
        }
        loading = viewModelScope.launch {
            try {
                if (!container.network.isOnline) throw FidyoException(FidyoError.NO_INTERNET)
                waitForUpdate()
                show(Preview.Loading(updating = false))
                val info = container.engine.fetchInfo(link.url)
                if (info.isLive) throw FidyoException(FidyoError.LIVE_STREAM)
                val defaults = container.settings.settings.first().defaults
                _state.update {
                    it.copy(
                        preview = Preview.Ready(link.url, link.platform, info),
                        options = defaults.copy(videoQuality = info.closestQuality(defaults.videoQuality)),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show(Preview.Failed((e as? FidyoException)?.error ?: FidyoError.UNKNOWN))
            }
        }
    }

    /** Bij de eerste start wordt yt-dlp eerst ververst; met de oude versie mislukken links vaak. */
    private suspend fun waitForUpdate() {
        if (!updating.value) return
        show(Preview.Loading(updating = true))
        withTimeoutOrNull(MAX_UPDATE_WAIT_MS) { updating.first { !it } }
    }

    fun setOptions(options: DownloadOptions) = _state.update { it.copy(options = options) }

    fun download() {
        val current = _state.value
        val ready = current.preview as? Preview.Ready ?: return
        if (container.library.needsStoragePermission) return show(Preview.Failed(FidyoError.STORAGE_PERMISSION))
        _state.value = HomeState()
        viewModelScope.launch {
            container.queue.enqueue(ready.url, ready.platform, ready.info, current.options)
        }
    }

    fun updateAndRetry(onMessage: (Int) -> Unit) {
        viewModelScope.launch {
            val result = container.updater.update()
            if (result == UpdateResult.UPDATED || result == UpdateResult.UP_TO_DATE) {
                load()
            } else {
                onMessage(result.messageRes)
            }
        }
    }

    private fun show(preview: Preview) = _state.update { it.copy(preview = preview) }

    private companion object {
        const val MAX_UPDATE_WAIT_MS = 60_000L
        const val LINK_ERROR_DELAY_MS = 1_000L
    }
}
