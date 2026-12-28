package nl.fidyo.app.engine

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLException
import com.yausername.youtubedl_android.YoutubeDLRequest
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.ErrorClassifier
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.MediaInfoParser
import nl.fidyo.app.core.ProgressParser
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.YtDlpArguments

/** Voert yt-dlp uit op het toestel zelf, met de meegeleverde Python, ffmpeg en QuickJS. */
class YtDlpEngine(private val context: Context, private val gate: EngineGate) : MediaEngine {
    private val initLock = Mutex()
    private var ready = false
    private val folder = File(context.noBackupFilesDir, "${YoutubeDL.baseName}/${YoutubeDL.ytdlpDirName}")
    private val cutter = MediaCutter(context)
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

    override suspend fun fetchInfo(url: String): MediaInfo {
        prepare()
        return gate.use { MediaInfoParser.parse(run(url, YtDlpArguments.info())) }
    }

    override suspend fun download(
        url: String,
        options: DownloadOptions,
        directory: File,
        onProgress: (DownloadProgress) -> Unit,
    ): File {
        prepare()
        withContext(Dispatchers.IO) { directory.mkdirs() }
        gate.use {
            run(url, YtDlpArguments.download(options, directory.absolutePath)) { line ->
                ProgressParser.parse(line)?.let(onProgress)
            }
        }
        val file = directory.resolve("media.${options.format.extension}").takeIf { it.length() > 0 }
            ?: throw FidyoException(FidyoError.UNKNOWN, "yt-dlp leverde geen bestand op")
        val trim = options.trim ?: return file
        onProgress(DownloadProgress(Stage.TRIMMING))
        return runInterruptible(Dispatchers.IO) { guarded { cutter.cut(file, trim) { onProgress(DownloadProgress(Stage.TRIMMING, it)) } } }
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
}
