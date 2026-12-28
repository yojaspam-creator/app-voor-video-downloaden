package nl.fidyo.app.engine

import android.content.Context
import android.media.MediaMetadataRetriever
import android.util.Log
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.CollectionParser
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.ErrorClassifier
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaCollection
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.MediaInfoParser
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.ProgressParser
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.Trim
import nl.fidyo.app.core.YtDlpArguments

/** Voert yt-dlp uit op het toestel zelf, met de meegeleverde Python, ffmpeg en QuickJS. */
class YtDlpEngine(
    private val context: Context,
    private val gate: EngineGate,
    /** Zo lang mag het ophalen van een los stuk stilstaan. */
    private val stalledAfter: Duration = 60.seconds,
) : MediaEngine {
    private val initLock = Mutex()
    private var ready = false
    private val folder = File(context.noBackupFilesDir, "${YoutubeDL.baseName}/${YoutubeDL.ytdlpDirName}")
    private val ffmpeg = FfmpegRunner(context)
    private val cutter = MediaCutter(ffmpeg)
    private val tagger = AudioTagger(ffmpeg)
    val binary = YtDlpBinary(folder.resolve(YoutubeDL.ytdlpBin))

    /** Pakt bij de eerste start Python en ffmpeg uit; dat duurt enkele seconden. */
    suspend fun prepare() = initLock.withLock {
        if (ready) return@withLock
        withContext(Dispatchers.IO) {
            guarded {
                binary.recover()
                YoutubeDL.getInstance().init(context)
                FFmpeg.getInstance().init(context)
            }
        }
        ready = true
    }

    override suspend fun fetchInfo(url: String, item: Int?): MediaInfo {
        prepare()
        return gate.use { MediaInfoParser.parse(run(url, YtDlpArguments.info(item))) }
    }

    override suspend fun fetchCollection(url: String): MediaCollection {
        prepare()
        return gate.use { CollectionParser.parse(run(url, YtDlpArguments.collection()), url) }
    }

    override suspend fun measureDuration(info: MediaInfo): Int? {
        val stream = PreviewStreams.of(info.formats)?.video ?: return null
        return withContext(Dispatchers.IO) {
            durationMs { setDataSource(stream.url, stream.headers) }?.let { (it / 1000).toInt() }?.takeIf { it > 0 }
        }
    }

    override suspend fun download(
        url: String,
        options: DownloadOptions,
        directory: File,
        item: Int?,
        onProgress: (DownloadProgress) -> Unit,
    ): File {
        prepare()
        withContext(Dispatchers.IO) { directory.mkdirs() }
        if (options.format == MediaFormat.JPG) {
            onProgress(DownloadProgress(Stage.PHOTO))
            gate.use { run(url, YtDlpArguments.photo(item, directory.absolutePath)) }
            return directory.resolve("media.jpg").takeIf { it.length() > 0 }
                ?: throw FidyoException(FidyoError.NO_VIDEO, "yt-dlp leverde geen foto op")
        }
        val file = downloadMedia(url, options, directory, item, onProgress)
        val tags = options.tags?.takeIf { options.format == MediaFormat.MP3 } ?: return file
        onProgress(DownloadProgress(Stage.PROCESSING))
        return runInterruptible(Dispatchers.IO) { guarded { tagger.tag(file, tags) } }
    }

    private suspend fun downloadMedia(
        url: String,
        options: DownloadOptions,
        directory: File,
        item: Int?,
        onProgress: (DownloadProgress) -> Unit,
    ): File {
        val trim = options.trim
        if (trim != null) downloadPart(url, options, trim, directory.resolve("stuk"), item, onProgress)?.let { return it }
        gate.use {
            run(url, YtDlpArguments.download(options, directory.absolutePath, item)) { line ->
                ProgressParser.parse(line)?.let(onProgress)
            }
        }
        val file = directory.resolve("media.${options.format.extension}").takeIf { it.length() > 0 }
            ?: throw FidyoException(FidyoError.UNKNOWN, "yt-dlp leverde geen bestand op")
        if (trim == null) return file
        onProgress(DownloadProgress(Stage.TRIMMING))
        return runInterruptible(Dispatchers.IO) { guarded { cutter.cut(file, trim) { onProgress(DownloadProgress(Stage.TRIMMING, it)) } } }
    }

    /**
     * Haalt alleen het gekozen stuk op; dat scheelt veel tijd en data. Null als dat niet goed lukt: dan
     * wordt de hele video opgehaald en daarna geknipt.
     */
    private suspend fun downloadPart(
        url: String,
        options: DownloadOptions,
        trim: Trim,
        folder: File,
        item: Int?,
        onProgress: (DownloadProgress) -> Unit,
    ): File? {
        withContext(Dispatchers.IO) {
            folder.deleteRecursively()
            folder.mkdirs()
        }
        val stage = if (options.format == MediaFormat.MP3) Stage.AUDIO else Stage.VIDEO
        val lastMove = AtomicLong(System.nanoTime())
        var fraction = 0f
        val finished = try {
            gate.use {
                coroutineScope {
                    lastMove.set(System.nanoTime())
                    val work = async {
                        run(url, YtDlpArguments.downloadPart(options, trim, folder.absolutePath, item)) { line ->
                            val part = ProgressParser.parsePart(line, trim)
                            val moved = part != null && part > fraction
                            if (moved) {
                                fraction = part
                                onProgress(DownloadProgress(stage, part))
                            }
                            // ffmpeg blijft ook regels schrijven als er niets meer binnenkomt.
                            if (moved || !line.contains('=')) lastMove.set(System.nanoTime())
                        }
                    }
                    val watch = launch {
                        while ((System.nanoTime() - lastMove.get()).nanoseconds < stalledAfter) delay(1000)
                        work.cancel()
                    }
                    try {
                        work.await()
                        true
                    } catch (e: CancellationException) {
                        ensureActive()
                        false
                    } finally {
                        watch.cancel()
                    }
                }
            }
        } catch (e: FidyoException) {
            if (e.error.isDefinitive) throw e
            Log.w(TAG, "Alleen het stuk ophalen lukt niet; de hele video wordt opgehaald", e)
            false
        }
        val file = folder.resolve("media.${options.format.extension}")
        return withContext(Dispatchers.IO) {
            file.takeIf { finished && it.length() > 0 && abs((durationMs { setDataSource(it.path) } ?: 0) - trim.lengthMs) < PART_TOLERANCE_MS }
                .also { if (it == null) folder.deleteRecursively() }
        }
    }

    private fun durationMs(source: MediaMetadataRetriever.() -> Unit): Long? {
        val metadata = MediaMetadataRetriever()
        return try {
            metadata.source()
            metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        } catch (e: RuntimeException) {
            null
        } finally {
            metadata.release()
        }
    }

    /** Controleert of de geïnstalleerde yt-dlp echt start. */
    suspend fun installedVersion(): String {
        prepare()
        return runWithoutUrl("--version").trim()
    }

    /** Vervangt een beschadigde yt-dlp door de versie die met de app is meegeleverd. */
    suspend fun restoreBundled() = withContext(Dispatchers.IO) {
        guarded {
            binary.file.delete()
            YoutubeDL.getInstance().init_ytdlp(context, folder)
        }
    }

    private suspend fun runWithoutUrl(option: String) = execute(YoutubeDLRequest(emptyList<String>()).addOption(option))

    private suspend fun run(url: String, arguments: List<String>, onLine: ((String) -> Unit)? = null) =
        execute(YoutubeDLRequest(url).addCommands(arguments), onLine)

    /** Annuleren van de coroutine onderbreekt de thread, waarna de library het proces stopt. */
    private suspend fun execute(request: YoutubeDLRequest, onLine: ((String) -> Unit)? = null): String =
        runInterruptible(Dispatchers.IO) {
            guarded {
                val callback = onLine?.let { handler -> { _: Float, _: Long, line: String -> handler(line) } }
                YoutubeDL.getInstance().execute(request, null, callback).out
            }
        }

    private inline fun <T> guarded(block: () -> T): T = try {
        block()
    } catch (e: InterruptedException) {
        throw e
    } catch (e: CancellationException) {
        throw e
    } catch (e: FidyoException) {
        throw e
    } catch (e: YoutubeDLException) {
        throw FidyoException(ErrorClassifier.classify(e.message.orEmpty()), e.message, e)
    } catch (e: Exception) {
        throw FidyoException(FidyoError.UNKNOWN, e.message, e)
    }

    private companion object {
        const val TAG = "YtDlpEngine"
        const val PART_TOLERANCE_MS = 1500
    }
}
