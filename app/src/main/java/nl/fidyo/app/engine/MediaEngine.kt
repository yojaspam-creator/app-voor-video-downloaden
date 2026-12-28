package nl.fidyo.app.engine

import java.io.File
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.MediaCollection
import nl.fidyo.app.core.MediaInfo

/** Alle functies melden problemen als [nl.fidyo.app.core.FidyoException]. */
interface MediaEngine {
    /** [item] is de plek in een bericht met meerdere video's; null is de eerste. */
    suspend fun fetchInfo(url: String, item: Int? = null): MediaInfo

    /** Alles achter een afspeellijst of bericht. */
    suspend fun fetchCollection(url: String): MediaCollection = throw UnsupportedOperationException()

    /** Leest de duur uit de video zelf als de site die niet noemt; null als dat niet lukt. */
    suspend fun measureDuration(info: MediaInfo): Int? = null

    /** Downloadt naar [directory] en geeft het voltooide bestand terug. */
    suspend fun download(
        url: String,
        options: DownloadOptions,
        directory: File,
        item: Int? = null,
        onProgress: (DownloadProgress) -> Unit,
    ): File
}
