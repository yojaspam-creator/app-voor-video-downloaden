package nl.fidyo.app.core

/** Eén beeld- of geluidsspoor dat de site aanbiedt. */
data class FormatInfo(
    val height: Int?,
    val fps: Double = 0.0,
    val videoCodec: String? = null,
    val audioCodec: String? = null,
    val bytes: Long? = null,
    /** Alleen als het één bestand is dat direct is af te spelen. */
    val stream: Stream? = null,
) {
    val isH264: Boolean get() = videoCodec?.startsWith("avc") == true || videoCodec == "h264"
}

/** Verwachte grootte van het bestand; null als de site te weinig vertelt. Volgt [YtDlpArguments.formatSort]. */
fun MediaInfo.estimatedSize(options: DownloadOptions): Long? {
    val full = when (options.format) {
        MediaFormat.MP3 -> durationSeconds?.let { it * options.audioBitrate.kbps * 125L }
        MediaFormat.JPG -> null
        MediaFormat.MP4 -> videoSize(options.videoQuality.maxHeight)
    } ?: return null
    val trim = options.trim ?: return full
    val duration = durationSeconds ?: return null
    return full * trim.lengthMs / (duration * 1000L)
}

private fun MediaInfo.videoSize(limit: Int?): Long? {
    val videos = formats.filter { it.videoCodec != null }
    // Zonder kleinere versie kiest yt-dlp de kleinste die er wel is.
    fun rank(format: FormatInfo): Int {
        val height = format.height ?: 0
        return if (limit == null || height <= limit) height else -height
    }
    val order = if (limit == null) {
        compareBy<FormatInfo>({ rank(it) }, { it.fps }, { it.isH264 }, { it.bytes ?: 0 })
    } else {
        compareBy({ it.isH264 }, { rank(it) }, { it.fps }, { it.bytes ?: 0 })
    }
    val video = videos.maxWithOrNull(order) ?: return null
    val bytes = video.bytes ?: return null
    if (video.audioCodec != null) return bytes
    val audio = formats.filter { it.videoCodec == null && it.audioCodec != null }
        .maxWithOrNull(compareBy({ it.audioCodec!!.startsWith("mp4a") }, { it.bytes ?: 0 }))
    return bytes + (audio?.bytes ?: 0)
}
