package nl.fidyo.app.engine

import android.content.Context
import com.yausername.youtubedl_android.YoutubeDL
import java.io.File
import java.util.concurrent.TimeUnit
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.Trim

/**
 * Knipt een stuk uit een bestand. Beeld kan zonder opnieuw te coderen alleen bij een sleutelbeeld beginnen,
 * vaak seconden te vroeg; daarom wordt het beeld bij een later begin opnieuw gecodeerd. De rest gaat
 * ongewijzigd over.
 */
class MediaCutter(private val context: Context) {
    /** Vervangt [file] door het gekozen stuk. Een onderbreking van de thread stopt ffmpeg. */
    fun cut(file: File, trim: Trim, onProgress: (Float) -> Unit): File {
        val part = file.resolveSibling("knip.${file.extension}")
        val log = file.resolveSibling("knip.log")
        val progress = file.resolveSibling("knip.voortgang")
        val packages = File(context.noBackupFilesDir, "${YoutubeDL.baseName}/packages")
        val process = ProcessBuilder(
            listOf(File(context.applicationInfo.nativeLibraryDir, "libffmpeg.so").path) + arguments(file, part, trim),
        ).redirectError(log).redirectOutput(progress).apply {
            environment()["LD_LIBRARY_PATH"] =
                listOf("python", "ffmpeg").joinToString(":") { packages.resolve("$it/usr/lib").path }
        }.start()
        try {
            while (!process.waitFor(500, TimeUnit.MILLISECONDS)) {
                val done = progress.useLines { lines -> lines.lastOrNull { it.startsWith("out_time_us=") } }
                    ?.substringAfter('=')?.toLongOrNull() ?: continue
                onProgress((done / 1_000_000f / trim.seconds).coerceIn(0f, 1f))
            }
        } finally {
            process.destroy()
        }
        if (process.exitValue() != 0 || part.length() == 0L || !part.renameTo(file)) {
            throw FidyoException(FidyoError.UNKNOWN, "Knippen mislukt: ${log.readText().takeLast(500)}")
        }
        return file
    }

    private fun arguments(input: File, output: File, trim: Trim): List<String> = buildList {
        addAll(listOf("-v", "error", "-nostdin", "-y", "-progress", "pipe:1"))
        addAll(listOf("-ss", trim.start.toString(), "-i", input.path, "-t", trim.seconds.toString()))
        addAll(listOf("-map", "0:v?", "-map", "0:a?", "-c", "copy"))
        if (input.extension == "mp3") {
            addAll(listOf("-id3v2_version", "3"))
        } else {
            if (trim.start > 0) {
                addAll(listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt", "yuv420p"))
            }
            addAll(listOf("-copypriorss:a", "0", "-movflags", "+faststart"))
        }
        add(output.path)
    }
}
