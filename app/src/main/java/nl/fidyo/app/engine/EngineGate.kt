package nl.fidyo.app.engine

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Voorkomt dat yt-dlp wordt vervangen terwijl het draait. Gebruikers mogen naast elkaar werken;
 * een update krijgt alleen toegang als er niemand bezig is.
 */
class EngineGate {
    private val mutex = Mutex()
    private var users = 0

    suspend fun <T> use(block: suspend () -> T): T {
        mutex.withLock { users++ }
        try {
            return block()
        } finally {
            withContext(NonCancellable) { mutex.withLock { users-- } }
        }
    }

    /** Geeft null terug zonder iets te doen als yt-dlp in gebruik is. */
    suspend fun <T : Any> tryExclusive(block: suspend () -> T): T? = mutex.withLock {
        if (users > 0) null else block()
    }
}
