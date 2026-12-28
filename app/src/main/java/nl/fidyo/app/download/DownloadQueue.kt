package nl.fidyo.app.download

import android.net.Uri
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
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
 * Beheert de wachtrij en geschiedenis. Downloads lopen één voor één. De [DownloadService] roept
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
) {
    val downloads: Flow<List<DownloadEntity>> = dao.observeAll()

    private val _active = MutableStateFlow<ActiveDownload?>(null)
    val active: StateFlow<ActiveDownload?> = _active.asStateFlow()

    private var currentId: Long? = null
    private var currentJob: Job? = null
    private var cancelledByUser = false

    private val recovery = scope.launch {
        dao.requeueInterrupted()
        withContext(Dispatchers.IO) {
            jobsDirectory.listFiles().orEmpty().forEach { folder ->
                val download = folder.name.toLongOrNull()?.let { dao.byId(it) }
                if (download?.isActive != true) folder.deleteRecursively()
            }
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

    private suspend fun add(
        url: String,
        platform: Platform,
        info: MediaInfo,
        options: DownloadOptions,
        infoPending: Boolean,
    ): Long {
        val id = dao.insert(
            DownloadEntity(
                url = url,
                platform = platform,
                title = info.title,
                uploader = info.uploader,
                durationSeconds = info.durationSeconds,
                thumbnailUrl = info.thumbnailUrl,
                format = options.format,
                videoQuality = options.videoQuality,
                audioBitrate = options.audioBitrate,
                createdAt = System.currentTimeMillis(),
                trimStart = options.trim?.start,
                trimEnd = options.trim?.end,
                infoPending = infoPending,
            ),
        )
        startService()
        return id
    }

    /** Hervat downloads die nog wachtten toen de app werd afgesloten. */
    suspend fun resumePending() {
        recovery.join()
        if (dao.queuedCount() > 0) startService()
    }

    suspend fun retry(id: Long) {
        dao.requeue(id, System.currentTimeMillis())
        startService()
    }

    suspend fun cancel(id: Long) = withContext(Dispatchers.Main.immediate) {
        if (dao.cancelQueued(id) == 0 && currentId == id) {
            cancelledByUser = true
            currentJob?.cancel()
        }
    }

    /** Geeft false terug als het bestand niet verwijderd kon worden; de download blijft dan in de lijst. */
    suspend fun remove(download: DownloadEntity, deleteFile: Boolean): Boolean {
        val uri = download.fileUri?.let(Uri::parse)
        val deleted = !deleteFile || uri == null || storage.delete(uri)
        if (deleted) dao.delete(download.id)
        return deleted
    }

    suspend fun processAll() = withContext(Dispatchers.Main.immediate) {
        recovery.join()
        while (true) {
            process(dao.nextQueued() ?: break)
        }
    }

    private suspend fun process(download: DownloadEntity) = coroutineScope {
        val job = launch(start = CoroutineStart.LAZY) { run(download) }
        currentId = download.id
        cancelledByUser = false
        currentJob = job
        try {
            job.join()
        } finally {
            currentId = null
            currentJob = null
            _active.value = null
        }
    }

    private suspend fun run(download: DownloadEntity) {
        val id = download.id
        var title = download.title
        val folder = jobsDirectory.resolve(id.toString())
        fun report(progress: DownloadProgress) {
            _active.value = ActiveDownload(id, title, progress)
        }
        var keepPartial = false
        try {
            dao.setStatus(id, DownloadStatus.RUNNING)
            report(DownloadProgress(Stage.PREPARING))
            checkConditions()
            if (download.infoPending) {
                val info = engine.fetchInfo(download.url)
                if (info.isLive) throw FidyoException(FidyoError.LIVE_STREAM)
                title = info.title
                dao.setInfo(id, title, info.uploader, info.durationSeconds, info.thumbnailUrl)
                report(DownloadProgress(Stage.PREPARING))
            }
            val file = engine.download(download.url, download.options, folder, ::report)
            report(DownloadProgress(Stage.SAVING))
            // Vanaf hier niet meer annuleren: anders blijft een half opgeslagen bestand achter.
            withContext(NonCancellable) {
                val saved = storage.save(file, title, download.format)
                dao.setDone(id, saved.uri.toString(), saved.size)
            }
        } catch (e: CancellationException) {
            withContext(NonCancellable) {
                // Gestopt door Android in plaats van de gebruiker: later opnieuw proberen.
                dao.setStatus(id, if (cancelledByUser) DownloadStatus.CANCELLED else DownloadStatus.QUEUED)
            }
            keepPartial = !cancelledByUser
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

    private companion object {
        const val MIN_FREE_BYTES = 50L * 1024 * 1024
    }
}
