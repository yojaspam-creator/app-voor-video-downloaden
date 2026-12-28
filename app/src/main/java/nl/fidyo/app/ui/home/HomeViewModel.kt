package nl.fidyo.app.ui.home

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import nl.fidyo.app.AppContainer
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.LinkParser
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaCollection
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.engine.MediaEngine
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes

sealed interface Preview {
    data object Empty : Preview
    data class Loading(val updating: Boolean) : Preview
    data class Ready(val url: String, val platform: Platform, val info: MediaInfo) : Preview
    /** Een afspeellijst of bericht met meerdere onderdelen. */
    data class Several(val platform: Platform, val collection: MediaCollection) : Preview
    data class Failed(val error: FidyoError) : Preview

    /** De gekozen video wordt gedownload. [download] ontbreekt tot hij in de wachtrij staat. */
    data class Started(val info: MediaInfo, val download: DownloadEntity? = null) : Preview
}

data class HomeState(
    val text: String = "",
    val preview: Preview = Preview.Empty,
    val options: DownloadOptions = DownloadOptions(),
    /** Aangevinkte onderdelen van [Preview.Several]. */
    val selected: Set<Int> = emptySet(),
)

class HomeViewModel(
    private val container: AppContainer,
    private val engine: MediaEngine = container.engine,
) : ViewModel() {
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
                val collection = if (link.several) engine.fetchCollection(link.url) else null
                val info = if (collection == null) engine.fetchInfo(link.url) else collection.single
                if (info == null) return@launch showCollection(link.platform, collection!!)
                if (info.isLive) throw FidyoException(FidyoError.LIVE_STREAM)
                val defaults = container.settings.settings.first().defaults
                _state.update {
                    it.copy(
                        preview = Preview.Ready(link.url, link.platform, info),
                        options = defaults.copy(videoQuality = info.closestQuality(defaults.videoQuality)),
                    )
                }
                // Instagram noemt de duur niet, en zonder duur valt er niets te knippen.
                if (info.durationSeconds == null) measureDuration(info)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                show(Preview.Failed((e as? FidyoException)?.error ?: FidyoError.UNKNOWN))
            }
        }
    }

    private suspend fun showCollection(platform: Platform, collection: MediaCollection) {
        val defaults = container.settings.settings.first().defaults
        // Uit een bericht wil je meestal alles, uit een lange afspeellijst een paar.
        val selected = if (collection.items.all { it.index != null }) collection.items.indices.toSet() else emptySet()
        _state.update { it.copy(preview = Preview.Several(platform, collection), options = defaults, selected = selected) }
    }

    private suspend fun measureDuration(info: MediaInfo) {
        val duration = engine.measureDuration(info) ?: return
        _state.update { current ->
            val ready = current.preview as? Preview.Ready
            if (ready?.info != info) return@update current
            current.copy(preview = ready.copy(info = info.copy(durationSeconds = duration)))
        }
    }

    /** Opent de afspeellijst waar de gekozen video in staat. */
    fun openPlaylist() {
        val url = (_state.value.preview as? Preview.Ready)?.url?.let(LinkParser::playlistOf) ?: return
        open(url)
    }

    fun toggleItem(index: Int) = _state.update {
        it.copy(selected = if (index in it.selected) it.selected - index else it.selected + index)
    }

    fun selectAll(all: Boolean) = _state.update {
        val count = (it.preview as? Preview.Several)?.collection?.items?.size ?: 0
        it.copy(selected = if (all) (0 until count).toSet() else emptySet())
    }

    suspend fun copyCover(image: Uri): String? = container.covers.copy(image)

    /** Bij de eerste start wordt yt-dlp eerst ververst; met de oude versie mislukken links vaak. */
    private suspend fun waitForUpdate() {
        if (!updating.value) return
        show(Preview.Loading(updating = true))
        withTimeoutOrNull(MAX_UPDATE_WAIT_MS) { updating.first { !it } }
    }

    fun setOptions(options: DownloadOptions) = _state.update { it.copy(options = options) }

    /** Geeft true terug als er meerdere downloads zijn gestart; die volg je bij Downloads. */
    fun download(): Boolean {
        val several = _state.value.preview as? Preview.Several
        if (several != null) return downloadSelected(several)
        downloadSingle()
        return false
    }

    private fun downloadSelected(several: Preview.Several): Boolean {
        val current = _state.value
        val items = current.selected.sorted().mapNotNull(several.collection.items::getOrNull)
        if (items.isEmpty()) return false
        if (container.library.needsStoragePermission) {
            show(Preview.Failed(FidyoError.STORAGE_PERMISSION))
            return false
        }
        loading?.cancel()
        _state.value = HomeState()
        container.scope.launch { container.queue.enqueueAll(items, several.platform, current.options) }
        return true
    }

    private fun downloadSingle() {
        val current = _state.value
        val ready = current.preview as? Preview.Ready ?: return
        if (container.library.needsStoragePermission) return show(Preview.Failed(FidyoError.STORAGE_PERMISSION))
        loading?.cancel()
        val info = current.options.tags?.takeIf { current.options.format == MediaFormat.MP3 }
            ?.let { ready.info.copy(title = it.title, uploader = it.artist) } ?: ready.info
        val options = if (current.options.format == MediaFormat.MP3) current.options else current.options.copy(tags = null)
        _state.update { it.copy(text = "", preview = Preview.Started(info)) }
        loading = viewModelScope.launch {
            // Wie snel een nieuwe link opent, stopt alleen het volgen; de download gaat door.
            val id = withContext(NonCancellable) {
                container.queue.enqueue(ready.url, ready.platform, info, options)
            }
            container.queue.observe(id).collect { download ->
                if (download == null) startNew() else show(Preview.Started(info, download))
            }
        }
    }

    /** Terug naar een leeg scherm; de gestarte download blijft te volgen bij Downloads. */
    fun startNew() {
        if (_state.value.preview !is Preview.Started) return
        loading?.cancel()
        _state.value = HomeState()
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
