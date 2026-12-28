package nl.fidyo.app.download

import android.net.Uri
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.CollectionItem
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.Stage
import nl.fidyo.app.data.DownloadDao
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.data.MediaStorage
import nl.fidyo.app.engine.MediaEngine

data class ActiveDownload(val id: Long, val title: String, val progress: DownloadProgress)

/**
 * Beheert de wachtrij en geschiedenis. Er lopen er hooguit [MAX_PARALLEL] tegelijk. De [DownloadService] roept
 * [processAll] aan en houdt de app intussen actief op de achtergrond.
 */
class DownloadQueue(
    private val dao: DownloadDao,
    private val engine: MediaEngine,
    private val storage: MediaStorage,
    private val networkProblem: suspend () -> FidyoError?,
    private val jobsDirectory: File,
    scope: CoroutineScope,
    private val startService: () -> Unit,
    private val onFinished: (DownloadEntity) -> Unit,
    private val cleanCovers: (Set<String>) -> Unit = {},
) {
    val downloads: Flow<List<DownloadEntity>> = dao.observeAll()

    private val _active = MutableStateFlow<List<ActiveDownload>>(emptyList())

    /** In volgorde van starten. */
    val active: StateFlow<List<ActiveDownload>> = _active.asStateFlow()

    private class Running {
        var job: Job? = null
        var cancelledByUser = false
    }

    /** Alleen gebruikt op de hoofdthread. */
    private val running = mutableMapOf<Long, Running>()

    /** Seint dat er een plek vrij is of een download bij kwam. */
    private val changes = Channel<Unit>(Channel.CONFLATED)

    private val recovery = scope.launch {
        dao.requeueInterrupted()
        withContext(Dispatchers.IO) {
            jobsDirectory.listFiles().orEmpty().forEach { folder ->
                val download = folder.name.toLongOrNull()?.let { dao.byId(it) }
                if (download?.isActive != true) folder.deleteRecursively()
            }
            cleanCovers(dao.covers().toSet())
        }
    }

    /** Geeft null zodra de download uit de lijst is verwijderd. */
    fun observe(id: Long): Flow<DownloadEntity?> = dao.observe(id)

    /** Geeft het id van de nieuwe download terug. */
    suspend fun enqueue(url: String, platform: Platform, info: MediaInfo, options: DownloadOptions): Long =
        add(url, platform, info, options, infoPending = false)

    /** Zonder te wachten op de videogegevens; tot die er zijn, staat [title] in de lijst. */
    suspend fun enqueueDirect(url: String, platform: Platform, title: String, options: DownloadOptions): Long =
        add(url, platform, MediaInfo(title, null, null, null, false, emptyList()), options, infoPending = true)

    /** Meerdere onderdelen van een afspeellijst of bericht, in de volgorde van de lijst. */
    suspend fun enqueueAll(items: List<CollectionItem>, platform: Platform, options: DownloadOptions) {
        for (item in items) {
            val info = MediaInfo(item.title, item.uploader, item.durationSeconds, item.thumbnailUrl, false, emptyList())
            val chosen = if (item.isPhoto) DownloadOptions(MediaFormat.JPG) else options.copy(trim = null, tags = null)
            // Van een video met een eigen adres is nog niet bekend of het een livestream is.
            add(item.url, platform, info, chosen, infoPending = item.index == null, item.index, start = false)
        }
        started()
    }

    private fun started() {
        changes.trySend(Unit)
        startService()
    }

    private suspend fun add(
        url: String,
        platform: Platform,
        info: MediaInfo,
        options: DownloadOptions,
        infoPending: Boolean,
        item: Int? = null,
        start: Boolean = true,
    ): Long {
        val id = dao.insert(
            DownloadEntity(
                url = url,
                platform = platform,
                title = options.tags?.title ?: info.title,
                uploader = options.tags?.artist ?: info.uploader,
                durationSeconds = info.durationSeconds,
                thumbnailUrl = info.thumbnailUrl,
                format = options.format,
                videoQuality = options.videoQuality,
                audioBitrate = options.audioBitrate,
                createdAt = System.currentTimeMillis(),
                trimStart = options.trim?.startMs,
                trimEnd = options.trim?.endMs,
                infoPending = infoPending,
                itemIndex = item,
                tagTitle = options.tags?.title,
                tagArtist = options.tags?.artist,
                tagCover = options.tags?.cover,
            ),
        )
        if (start) started()
        return id
    }

    /** Hervat downloads die nog wachtten toen de app werd afgesloten. */
    suspend fun resumePending() {
        recovery.join()
        if (dao.queuedCount() > 0) startService()
    }

    suspend fun retry(id: Long) {
        dao.requeue(id, System.currentTimeMillis())
        started()
    }

    suspend fun cancel(id: Long) = withContext(Dispatchers.Main.immediate) {
        if (dao.cancelQueued(id) == 0) {
            running[id]?.run {
                cancelledByUser = true
                job?.cancel()
            }
        }
    }

    /** Geeft false terug als het bestand niet verwijderd kon worden; de download blijft dan in de lijst. */
    suspend fun remove(download: DownloadEntity, deleteFile: Boolean): Boolean {
        val uri = download.fileUri?.let(Uri::parse)
        val deleted = !deleteFile || uri == null || storage.delete(uri)
        if (deleted) dao.delete(download.id)
        return deleted
    }

    /** Loopt tot alles klaar is; downloads die er intussen bij komen, gaan mee. */
    suspend fun processAll() = withContext(Dispatchers.Main.immediate) {
        recovery.join()
        coroutineScope {
            while (true) {
                while (running.size < MAX_PARALLEL) {
                    val next = dao.nextQueued() ?: break
                    dao.setStatus(next.id, DownloadStatus.RUNNING)
                    launchDownload(next)
                }
                if (running.isEmpty()) break
                changes.receive()
            }
        }
    }

    private fun CoroutineScope.launchDownload(download: DownloadEntity) {
        val current = Running()
        running[download.id] = current
        // Zonder uitstel: ook een download die direct wordt geannuleerd, ruimt zichzelf dan op.
        current.job = launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                run(download, current)
            } finally {
                running.remove(download.id)
                _active.update { list -> list.filter { it.id != download.id } }
                changes.trySend(Unit)
            }
        }
    }

    private suspend fun run(download: DownloadEntity, current: Running) {
        val id = download.id
        var title = download.title
        val folder = jobsDirectory.resolve(id.toString())
        fun report(progress: DownloadProgress) {
            val entry = ActiveDownload(id, title, progress)
            _active.update { list ->
                if (list.any { it.id == id }) list.map { if (it.id == id) entry else it } else list + entry
            }
        }
        var keepPartial = false
        try {
            report(DownloadProgress(Stage.PREPARING))
            checkConditions()
            if (download.infoPending) {
                val info = engine.fetchInfo(download.url, download.itemIndex)
                if (info.isLive) throw FidyoException(FidyoError.LIVE_STREAM)
                title = info.title
                dao.setInfo(id, title, info.uploader, info.durationSeconds, info.thumbnailUrl)
                report(DownloadProgress(Stage.PREPARING))
            }
            val file = engine.download(download.url, download.options, folder, download.itemIndex, ::report)
            report(DownloadProgress(Stage.SAVING))
            // Vanaf hier niet meer annuleren: anders blijft een half opgeslagen bestand achter.
            withContext(NonCancellable) {
                val saved = storage.save(file, title, download.format)
                dao.setDone(id, saved.uri.toString(), saved.size)
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                // Gestopt door Android in plaats van de gebruiker: later opnieuw proberen.
                dao.setStatus(id, if (current.cancelledByUser) DownloadStatus.CANCELLED else DownloadStatus.QUEUED)
            }
            keepPartial = !current.cancelledByUser
            throw e
        } catch (e: Exception) {
            val error = (e as? FidyoException)?.error ?: FidyoError.UNKNOWN
            keepPartial = error == FidyoError.NO_INTERNET
            dao.setStatus(id, DownloadStatus.FAILED, error)
        } finally {
            if (!keepPartial) withContext(NonCancellable + Dispatchers.IO) { folder.deleteRecursively() }
        }
        dao.byId(id)?.let(onFinished)
    }

    private suspend fun checkConditions() {
        networkProblem()?.let { throw FidyoException(it) }
        if (storage.needsStoragePermission) throw FidyoException(FidyoError.STORAGE_PERMISSION)
        val freeBytes = withContext(Dispatchers.IO) {
            jobsDirectory.mkdirs()
            jobsDirectory.usableSpace
        }
        if (freeBytes < MIN_FREE_BYTES) throw FidyoException(FidyoError.NO_SPACE)
    }

    companion object {
        const val MAX_PARALLEL = 3
        private const val MIN_FREE_BYTES = 50L * 1024 * 1024
    }
}
