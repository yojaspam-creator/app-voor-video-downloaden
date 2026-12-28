package nl.fidyo.app.core

enum class Platform { YOUTUBE, TIKTOK, INSTAGRAM }

enum class MediaFormat(val extension: String, val mimeType: String) {
    MP4("mp4", "video/mp4"),
    MP3("mp3", "audio/mpeg"),
}

/** [maxHeight] is de korte zijde van het beeld; null betekent geen limiet. */
enum class VideoQuality(val maxHeight: Int?) {
    BEST(null),
    P1080(1080),
    P720(720),
    P480(480),
}

enum class AudioBitrate(val kbps: Int) {
    KBPS_128(128),
    KBPS_192(192),
    KBPS_320(320),
}

data class DownloadOptions(
    val format: MediaFormat = MediaFormat.MP4,
    val videoQuality: VideoQuality = VideoQuality.BEST,
    val audioBitrate: AudioBitrate = AudioBitrate.KBPS_320,
    /** Null bewaart de hele video. */
    val trim: Trim? = null,
)
