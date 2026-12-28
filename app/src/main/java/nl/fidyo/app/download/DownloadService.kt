package nl.fidyo.app.download

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import nl.fidyo.app.FidyoApp

/** Houdt de app actief zolang er downloads lopen en toont de voortgang in een melding. */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val container get() = (application as FidyoApp).container
    private var worker: Job? = null
    private var newWork = false
    private var lastStartId = 0
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        lastStartId = startId
        if (!enterForeground()) {
            stopSelf()
        } else if (worker?.isActive == true) {
            newWork = true
        } else {
            worker = scope.launch { work() }
        }
        return START_NOT_STICKY
    }

    /** Alles hier draait op de hoofdthread, dus er kan geen opdracht tussen lus en afsluiten vallen. */
    private suspend fun work() {
        acquireWakeLock()
        val updates = scope.launch { showProgress() }
        do {
            newWork = false
            container.queue.processAll()
        } while (newWork)
        updates.cancel()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelfResult(lastStartId)
    }

    @OptIn(FlowPreview::class)
    private suspend fun showProgress() {
        container.queue.active.sample(NOTIFICATION_INTERVAL_MS).collect { active ->
            if (active.isNotEmpty()) container.notifications.updateProgress(active)
        }
    }

    private fun enterForeground(): Boolean = try {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
        } else {
            0
        }
        val notification = container.notifications.progress(container.queue.active.value)
        ServiceCompat.startForeground(this, Notifications.PROGRESS_ID, notification, type)
        true
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Android staat nu geen achtergronddienst toe", e)
        false
    }

    /** Android 15 en hoger stopt deze diensten na zes uur; de rest gaat verder als de app weer opent. */
    override fun onTimeout(startId: Int, fgsType: Int) {
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    private fun acquireWakeLock() {
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "fidyo:downloads")
            .apply {
                setReferenceCounted(false)
                acquire(TimeUnit.HOURS.toMillis(6))
            }
    }

    private fun releaseWakeLock() {
        wakeLock?.release()
        wakeLock = null
    }

    companion object {
        private const val TAG = "DownloadService"
        private const val NOTIFICATION_INTERVAL_MS = 1000L

        /** Vanaf de achtergrond kan Android dit weigeren; de wachtrij wordt dan bij het openen hervat. */
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, DownloadService::class.java))
            } catch (e: IllegalStateException) {
                Log.w(TAG, "Dienst kon niet starten", e)
            }
        }
    }
}

/** De knop "Annuleren" in de melding. */
class CancelReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, -1)
        val container = (context.applicationContext as FidyoApp).container
        container.scope.launch { container.queue.cancel(id) }
    }

    companion object {
        const val EXTRA_ID = "download_id"
    }
}
