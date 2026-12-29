package nl.fidyo.app.update

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.util.Log
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import nl.fidyo.app.BuildConfig
import nl.fidyo.app.core.FidyoError

enum class UpdateProblem { DOWNLOADS_RUNNING, NO_INTERNET, MOBILE_DATA_OFF, FAILED }

data class AppUpdate(
    val release: AppRelease,
    /** Voortgang van het ophalen; null als er niets loopt. */
    val fraction: Float? = null,
    val installing: Boolean = false,
    val problem: UpdateProblem? = null,
) {
    val busy: Boolean get() = fraction != null || installing
}

enum class CheckResult { AVAILABLE, UP_TO_DATE, FAILED }

/** Zoekt, haalt op en installeert nieuwe versies van FIDYO zelf. */
class AppUpdater(
    private val context: Context,
    private val scope: CoroutineScope,
    private val networkProblem: suspend () -> FidyoError?,
    private val downloadsRunning: () -> Boolean,
    private val source: AppReleaseSource = AppReleaseSource(),
    private val install: (File) -> Unit = ApkInstaller(context)::install,
    private val currentVersion: String = BuildConfig.VERSION_NAME,
    private val now: () -> Long = SystemClock::elapsedRealtime,
) {
    private val _update = MutableStateFlow<AppUpdate?>(null)
    val update: StateFlow<AppUpdate?> = _update.asStateFlow()

    private val _current = MutableStateFlow(false)

    /** Waar zodra bij het zoeken bleek dat dit de nieuwste versie is. */
    val current: StateFlow<Boolean> = _current.asStateFlow()

    @Volatile
    private var lastSuccess: Long? = null

    /** Slaat een nieuwe zoekactie over als er net nog een is gelukt, zoals bij heen en weer wisselen tussen apps. */
    suspend fun checkOnOpen() {
        val last = lastSuccess
        if (last == null || now() - last >= PAUSE_MS) check()
    }

    suspend fun check(): CheckResult {
        if (_update.value?.busy == true) return CheckResult.AVAILABLE
        val release = try {
            withContext(Dispatchers.IO) { source.latest(Build.SUPPORTED_ABIS.first()) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Zoeken naar een nieuwe versie mislukt", e)
            return CheckResult.FAILED
        }
        lastSuccess = now()
        if (release == null || !AppRelease.isNewer(release.version, currentVersion)) {
            _update.value = null
            _current.value = true
            return CheckResult.UP_TO_DATE
        }
        _current.value = false
        // Alleen bij een andere versie: anders zou een lopende installatie of foutmelding verdwijnen.
        if (_update.value?.release != release) _update.value = AppUpdate(release)
        return CheckResult.AVAILABLE
    }

    /** Loopt door als je naar een ander scherm gaat. */
    fun start() {
        val release = _update.value?.takeUnless { it.busy }?.release ?: return
        // Installeren sluit de app en zou lopende downloads afbreken.
        if (downloadsRunning()) return fail(release, UpdateProblem.DOWNLOADS_RUNNING)
        _update.value = AppUpdate(release, fraction = 0f)
        scope.launch { fetchAndInstall(release) }
    }

    private suspend fun fetchAndInstall(release: AppRelease) {
        val apk = File(context.cacheDir, "fidyo-update.apk")
        try {
            when (networkProblem()) {
                null -> Unit
                FidyoError.MOBILE_DATA_OFF -> return fail(release, UpdateProblem.MOBILE_DATA_OFF)
                else -> return fail(release, UpdateProblem.NO_INTERNET)
            }
            runInterruptible(Dispatchers.IO) {
                source.download(release, apk) { _update.value = AppUpdate(release, fraction = it) }
            }
            if (downloadsRunning()) return fail(release, UpdateProblem.DOWNLOADS_RUNNING)
            _update.value = AppUpdate(release, installing = true)
            withContext(Dispatchers.IO) { install(apk) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Bijwerken van FIDYO mislukt", e)
            fail(release, UpdateProblem.FAILED)
        } finally {
            withContext(Dispatchers.IO) { apk.delete() }
        }
    }

    fun onInstallEnded(cancelled: Boolean) {
        val release = _update.value?.release ?: return
        if (cancelled) _update.value = AppUpdate(release) else fail(release, UpdateProblem.FAILED)
    }

    private fun fail(release: AppRelease, problem: UpdateProblem) {
        _update.value = AppUpdate(release, problem = problem)
    }

    private companion object {
        const val TAG = "AppUpdater"
        const val PAUSE_MS = 60_000L
    }
}
