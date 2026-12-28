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
            ),
        )
    }

    fun progress(active: ActiveDownload?): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(active?.title ?: context.getString(R.string.stage_preparing))
            .setContentIntent(openApp())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        val fraction = active?.progress?.fraction
        builder.setProgress(100, ((fraction ?: 0f) * 100).roundToInt(), fraction == null)
        if (active != null) {
            builder.setContentText(context.resources.progressText(active.progress))
            builder.addAction(0, context.getString(R.string.cancel), cancel(active.id))
        }
        return builder.build()
    }

    fun updateProgress(active: ActiveDownload) = notify(PROGRESS_ID, progress(active))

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

    private fun notify(id: Int, notification: Notification) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (allowed) manager.notify(id, notification)
    }

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java).setAction(MainActivity.ACTION_SHOW_DOWNLOADS),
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
        private const val FINISHED_ID_BASE = 1000
        private const val CHANNEL_PROGRESS = "voortgang"
        private const val CHANNEL_FINISHED = "klaar"
    }
}
