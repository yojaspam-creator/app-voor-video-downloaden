package nl.fidyo.app.engine

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import java.io.File
import java.util.concurrent.TimeUnit
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException

/** Voert de meegeleverde ffmpeg uit. Een onderbreking van de thread stopt het proces. */
class FfmpegRunner(private val context: Context) {
    /** Bewerkt [file] en vervangt het pas als dat is gelukt. [onProgress] krijgt de verwerkte microseconden. */
    fun replace(file: File, name: String, arguments: List<String>, onProgress: (Long) -> Unit): File {
        val part = file.resolveSibling("$name.${file.extension}")
        val log = file.resolveSibling("$name.log")
        val progress = file.resolveSibling("$name.voortgang")
        val packages = File(context.noBackupFilesDir, "${YoutubeDL.baseName}/packages")
        val process = ProcessBuilder(
            listOf(File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").path) +
                listOf("-v", "error", "-nostdin", "-y", "-progress", "pipe:1") + arguments + part.path,
        ).redirectError(log).redirectOutput(progress).apply {
            environment()["LD_LIBRARY_PATH"] =
                listOf("python", "ffmpeg").joinToString(":") { packages.resolve("$it/usr/lib").path }
        }.start()
        try {
            while (!process.waitFor(500, TimeUnit.MILLISECONDS)) {
                progress.useLines { lines -> lines.lastOrNull { it.startsWith("out_time_us=") } }
                    ?.substringAfter('=')?.toLongOrNull()?.let(onProgress)
            }
        } finally {
            process.destroy()
        }
        if (process.exitValue() != 0 || part.length() == 0L || !part.renameTo(file)) {
            throw FidyoException(FidyoError.UNKNOWN, "ffmpeg ($name) mislukt: ${log.readText().takeLast(500)}")
        }
        return file
    }
}
