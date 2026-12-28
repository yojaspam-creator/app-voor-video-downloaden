package nl.fidyo.app.engine

import java.io.File
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.MediaInfo

/** Alle functies melden problemen als [nl.fidyo.app.core.FidyoException]. */
interface MediaEngine {
    suspend fun fetchInfo(url: String): MediaInfo

    /** Downloadt naar [directory] en geeft het voltooide bestand terug. */
    suspend fun download(
        url: String,
        options: DownloadOptions,
        directory: File,
        onProgress: (DownloadProgress) -> Unit,
    ): File
}
