package nl.fidyo.app

import android.app.Application
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.fidyo.app.data.CoverStore
import nl.fidyo.app.data.FidyoDatabase
import nl.fidyo.app.data.MediaLibrary
import nl.fidyo.app.data.NetworkMonitor
import nl.fidyo.app.data.SettingsRepository
import nl.fidyo.app.download.DownloadQueue
import nl.fidyo.app.download.DownloadService
import nl.fidyo.app.download.Notifications
import nl.fidyo.app.engine.EngineGate
import nl.fidyo.app.engine.UpdateWorker
import nl.fidyo.app.engine.YtDlpEngine
import nl.fidyo.app.engine.YtDlpUpdater
import nl.fidyo.app.update.AppUpdateWorker
import nl.fidyo.app.update.AppUpdater

class FidyoApp : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.notifications.createChannels()
        UpdateWorker.schedule(this)
        AppUpdateWorker.schedule(this)
        container.scope.launch { container.appUpdater.check() }
        // Ook bij de allereerste start: de meegeleverde yt-dlp is ouder dan de app zelf.
        container.scope.launch { container.updater.updateIfDue() }
    }
}

/** Maakt alle onderdelen één keer aan en koppelt ze aan elkaar. */
class AppContainer(context: Context) {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val gate = EngineGate()
    val settings = SettingsRepository(context)
    val engine = YtDlpEngine(context, gate)
    val updater = YtDlpUpdater(context, engine, gate, settings)
    val network = NetworkMonitor(context)
    val library = MediaLibrary(context)
    val notifications = Notifications(context)
    val covers = CoverStore(context)
    val queue = DownloadQueue(
        dao = FidyoDatabase.create(context).downloads(),
        engine = engine,
        storage = library,
        networkProblem = { network.problem(settings.settings.first().allowMobileData) },
        jobsDirectory = context.noBackupFilesDir.resolve("taken"),
        scope = scope,
        startService = { DownloadService.start(context) },
        onFinished = notifications::showFinished,
        cleanCovers = covers::keepOnly,
    )
    val appUpdater = AppUpdater(
        context = context,
        scope = scope,
        networkProblem = { network.problem(settings.settings.first().allowMobileData) },
        downloadsRunning = { queue.active.value.isNotEmpty() },
    )
}
