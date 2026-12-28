package nl.fidyo.app.core

enum class Stage { PREPARING, VIDEO, AUDIO, PHOTO, PROCESSING, TRIMMING, SAVING }

/** [fraction] loopt van 0 tot 1 binnen de huidige [stage]; null betekent onbekend. */
data class DownloadProgress(
    val stage: Stage,
    val fraction: Float? = null,
    val bytesPerSecond: Long? = null,
    val etaSeconds: Long? = null,
)

object ProgressParser {
    fun parse(line: String): DownloadProgress? {
        val parts = line.trim().split('|')
        return when (parts.first()) {
            YtDlpArguments.PROGRESS_PREFIX -> download(parts)
            YtDlpArguments.POSTPROCESS_PREFIX -> DownloadProgress(Stage.PROCESSING)
            else -> null
        }
    }

    /** Bij het ophalen van een stuk meldt ffmpeg hoever het in dat stuk is. */
    fun parsePart(line: String, trim: Trim): Float? {
        val done = line.trim().removePrefix("out_time_us=").takeIf { it.length < line.trim().length }?.toLongOrNull()
        return done?.let { (it / 1000f / trim.lengthMs).coerceIn(0f, 1f) }
    }

    private fun download(parts: List<String>): DownloadProgress? {
        if (parts.size < 7) return null
        val done = parts[1].toDoubleOrNull()
        val total = parts[2].toDoubleOrNull() ?: parts[3].toDoubleOrNull()
        val fraction = if (done != null && total != null && total > 0) {
            (done / total).toFloat().coerceIn(0f, 1f)
        } else {
            null
        }
        return DownloadProgress(
            stage = if (parts[6] == "none") Stage.AUDIO else Stage.VIDEO,
            fraction = fraction,
            bytesPerSecond = parts[4].toDoubleOrNull()?.toLong(),
            etaSeconds = parts[5].toDoubleOrNull()?.toLong(),
        )
    }
}
