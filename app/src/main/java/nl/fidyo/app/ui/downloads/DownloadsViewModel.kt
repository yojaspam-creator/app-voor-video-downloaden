package nl.fidyo.app.ui.downloads

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.fidyo.app.AppContainer
import nl.fidyo.app.R
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.ui.messageRes

class DownloadsViewModel(private val container: AppContainer) : ViewModel() {
    /** Null zolang de lijst nog wordt geladen. */
    val downloads = container.queue.downloads
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    val active = container.queue.active
    val updating = container.updater.updating

    fun cancel(download: DownloadEntity) = viewModelScope.launch { container.queue.cancel(download.id) }

    fun retry(download: DownloadEntity) = viewModelScope.launch { container.queue.retry(download.id) }

    fun updateAndRetry(download: DownloadEntity, onMessage: (Int) -> Unit) = viewModelScope.launch {
        val result = container.updater.update()
        onMessage(result.messageRes)
        if (result == UpdateResult.UPDATED || result == UpdateResult.UP_TO_DATE) container.queue.retry(download.id)
    }

    fun remove(download: DownloadEntity, deleteFile: Boolean, onMessage: (Int) -> Unit) = viewModelScope.launch {
        if (!container.queue.remove(download, deleteFile)) onMessage(R.string.file_not_deleted)
    }

    /** Roept [action] alleen aan als het bestand nog bestaat. */
    fun withFile(download: DownloadEntity, onMessage: (Int) -> Unit, action: (Uri) -> Unit) = viewModelScope.launch {
        val uri = download.fileUri?.let(Uri::parse)
        val exists = uri != null && withContext(Dispatchers.IO) { container.library.exists(uri) }
        if (exists) action(uri) else onMessage(R.string.file_missing)
    }
}
