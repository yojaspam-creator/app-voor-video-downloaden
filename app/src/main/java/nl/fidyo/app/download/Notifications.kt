package nl.fidyo.app.download

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import nl.fidyo.app.MainActivity
import nl.fidyo.app.R
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.ui.messageRes
import nl.fidyo.app.ui.progressText

class Notifications(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun createChannels() {
        manager.createNotificationChannelsCompat(
            listOf(
                NotificationChannelCompat.Builder(CHANNEL_PROGRESS, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.channel_progress)).build(),
                NotificationChannelCompat.Builder(CHANNEL_FINISHED, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.channel_finished)).build(),
                NotificationChannelCompat.Builder(CHANNEL_UPDATES, NotificationManagerCompat.IMPORTANCE_LOW)
                    .setName(context.getString(R.string.channel_updates)).build(),
            ),
        )
    }

    fun progress(active: List<ActiveDownload>): Notification {
        val single = active.singleOrNull()
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_download)
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        // Bij meerdere downloads telt een onbekende voortgang als nul.
        val fraction = if (single != null) {
            single.progress.fraction
        } else {
            active.takeIf { it.isNotEmpty() }?.map { it.progress.fraction ?: 0f }?.average()?.toFloat()
        }
        builder.setProgress(100, ((fraction ?: 0f) * 100).roundToInt(), fraction == null)
        when {
            active.isEmpty() -> builder.setContentTitle(context.getString(R.string.stage_preparing))
            single != null -> builder.setContentTitle(single.title)
                .setContentText(context.resources.progressText(single.progress))
                .addAction(0, context.getString(R.string.cancel), cancel(single.id))
            else -> builder.setContentTitle(context.getString(R.string.notification_several, active.size))
                .setContentText(active.joinToString(" · ") { it.title })
        }
        return builder.build()
    }

    fun updateProgress(active: List<ActiveDownload>) = notify(PROGRESS_ID, progress(active))

    fun showFinished(download: DownloadEntity) {
        val text = when (download.status) {
            DownloadStatus.DONE -> context.getString(R.string.notification_done)
            DownloadStatus.FAILED -> context.getString(download.error.messageRes)
            else -> return
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_FINISHED)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(download.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        notify(FINISHED_ID_BASE + (download.id % 100_000).toInt(), notification)
    }

    fun showUpdateAvailable(version: String) = showUpdate(
        context.getString(R.string.app_update_ready, version),
        context.getString(R.string.app_update_open),
        MainActivity.ACTION_SHOW_SETTINGS,
    )

    fun showUpdated() = showUpdate(
        context.getString(R.string.app_updated),
        context.getString(R.string.app_updated_open),
        Intent.ACTION_MAIN,
    )

    private fun showUpdate(title: String, text: String, action: String) = notify(
        UPDATE_ID,
        NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_update)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp(action))
            .setAutoCancel(true)
            .build(),
    )

    private fun notify(id: Int, notification: Notification) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) manager.notify(id, notification)
    }

    private fun openApp(action: String = MainActivity.ACTION_SHOW_DOWNLOADS): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun cancel(id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        id.toInt(),
        Intent(context, CancelReceiver::class.java).putExtra(CancelReceiver.EXTRA_ID, id),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    companion object {
        const val PROGRESS_ID = 1
        private const val UPDATE_ID = 2
        private const val CHANNEL_UPDATES = "updates"
        private const val FINISHED_ID_BASE = 1000
        private const val CHANNEL_PROGRESS = "voortgang"
        private const val CHANNEL_FINISHED = "klaar"
    }
}
