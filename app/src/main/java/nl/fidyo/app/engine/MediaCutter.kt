package nl.fidyo.app.engine

import java.io.File
import nl.fidyo.app.core.Trim
import nl.fidyo.app.core.YtDlpArguments

/**
 * Knipt een stuk uit een bestand. Beeld kan zonder opnieuw te coderen alleen bij een sleutelbeeld beginnen,
 * vaak seconden te vroeg; daarom wordt het beeld bij een later begin opnieuw gecodeerd. De rest gaat
 * ongewijzigd over.
 */
class MediaCutter(private val ffmpeg: FfmpegRunner) {
    /** Vervangt [file] door het gekozen stuk. */
    fun cut(file: File, trim: Trim, onProgress: (Float) -> Unit): File =
        ffmpeg.replace(file, "knip", arguments(file, trim)) { onProgress((it / 1000f / trim.lengthMs).coerceIn(0f, 1f)) }

    private fun arguments(input: File, trim: Trim): List<String> = buildList {
        addAll(listOf("-ss", YtDlpArguments.seconds(trim.startMs), "-i", input.path, "-t", YtDlpArguments.seconds(trim.lengthMs)))
        addAll(listOf("-map", "0:v?", "-map", "0:a?", "-c", "copy"))
        if (input.extension == "mp3") {
            addAll(listOf("-id3v2_version", "3"))
        } else {
            if (trim.startMs > 0) {
                addAll(listOf("-c:v", "libx264", "-preset", "veryfast", "-crf", "18", "-pix_fmt", "yuv420p"))
            }
            addAll(listOf("-copypriorss:a", "0", "-movflags", "+faststart"))
        }
    }
}
