package nl.fidyo.app.update

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit
import nl.fidyo.app.FidyoApp

/** Dagelijkse controle, met één melding per nieuwe versie. */
class AppUpdateWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as FidyoApp).container
        if (container.appUpdater.check() != CheckResult.AVAILABLE) return Result.success()
        val version = container.appUpdater.update.value?.release?.version ?: return Result.success()
        if (container.settings.notifiedVersion() != version) {
            container.notifications.showUpdateAvailable(version)
            container.settings.setNotifiedVersion(version)
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<AppUpdateWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(1, TimeUnit.DAYS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("fidyo-update", ExistingPeriodicWorkPolicy.KEEP, request)
        }
    }
}
