package nl.fidyo.app.engine

import android.content.Context
import android.util.Log
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.data.SettingsRepository

enum class UpdateResult { UPDATED, UP_TO_DATE, BUSY, FAILED }

class YtDlpUpdater(
    private val context: Context,
    private val engine: YtDlpEngine,
    private val gate: EngineGate,
    private val settings: SettingsRepository,
    private val release: YtDlpRelease = YtDlpRelease(),
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val lock = Mutex()
    private val _updating = MutableStateFlow(false)
    val updating: StateFlow<Boolean> = _updating.asStateFlow()

    suspend fun updateIfDue(): UpdateResult {
        val lastCheck = settings.lastUpdateCheck()
        return if (now() - lastCheck in 0 until CHECK_INTERVAL_MS) UpdateResult.UP_TO_DATE else update()
    }

    suspend fun update(): UpdateResult = lock.withLock {
        _updating.value = true
        try {
            install()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Bijwerken is nooit reden om te crashen: de huidige versie blijft gewoon werken.
            Log.w("YtDlpUpdater", "Bijwerken mislukt", e)
            UpdateResult.FAILED
        } finally {
            _updating.value = false
        }
    }

    private suspend fun install(): UpdateResult {
        val current = workingVersion() ?: return UpdateResult.BUSY
        settings.setYtDlpVersion(current)
        val latest = withContext(Dispatchers.IO) { release.latestVersion() }
        if (latest == current) {
            settings.setLastUpdateCheck(now())
            return UpdateResult.UP_TO_DATE
        }
        val staged = File(context.cacheDir, "yt-dlp-$latest")
        try {
            withContext(Dispatchers.IO) { release.download(latest, staged) }
            val result = gate.tryExclusive { swap(staged) } ?: UpdateResult.BUSY
            if (result == UpdateResult.UPDATED) settings.setYtDlpVersion(latest)
            // Ook als de nieuwe versie niet start: anders wordt die bij elke start opnieuw geprobeerd.
            if (result != UpdateResult.BUSY) settings.setLastUpdateCheck(now())
            return result
        } finally {
            withContext(Dispatchers.IO) { staged.delete() }
        }
    }

    /** De huidige versie. Start die niet, dan wordt eerst de meegeleverde versie teruggezet. */
    private suspend fun workingVersion(): String? = try {
        engine.installedVersion()
    } catch (e: FidyoException) {
        Log.w("YtDlpUpdater", "yt-dlp start niet en wordt hersteld", e)
        gate.tryExclusive { engine.restoreBundled() }?.let { engine.installedVersion() }
    }

    /** Zet de vorige versie terug als de nieuwe niet start, zodat de app altijd bruikbaar blijft. */
    private suspend fun swap(staged: File): UpdateResult {
        withContext(Dispatchers.IO) { engine.binary.install(staged) }
        var works = false
        try {
            works = engine.installedVersion().isNotEmpty()
        } catch (_: FidyoException) {
            // Wordt hieronder hersteld.
        } finally {
            withContext(NonCancellable + Dispatchers.IO) {
                if (works) engine.binary.confirm() else engine.binary.rollback()
            }
        }
        return if (works) UpdateResult.UPDATED else UpdateResult.FAILED
    }

    companion object {
        val CHECK_INTERVAL_MS: Long = TimeUnit.DAYS.toMillis(7)
    }
}
