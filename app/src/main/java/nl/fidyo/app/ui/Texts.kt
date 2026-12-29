package nl.fidyo.app.ui

import android.content.res.Resources
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import java.util.Locale
import kotlin.math.roundToInt
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.Trim
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.engine.UpdateResult

@get:StringRes
val FidyoError?.messageRes: Int
    get() = when (this) {
        FidyoError.INVALID_LINK -> R.string.error_invalid_link
        FidyoError.UNSUPPORTED_SITE -> R.string.error_unsupported_site
        FidyoError.NOT_A_SINGLE_VIDEO -> R.string.error_not_a_single_video
        FidyoError.NO_INTERNET -> R.string.error_no_internet
        FidyoError.MOBILE_DATA_OFF -> R.string.error_mobile_data_off
        FidyoError.PRIVATE_VIDEO -> R.string.error_private_video
        FidyoError.VIDEO_UNAVAILABLE -> R.string.error_video_unavailable
        FidyoError.LOGIN_REQUIRED -> R.string.error_login_required
        FidyoError.BOT_CHECK -> R.string.error_bot_check
        FidyoError.GEO_BLOCKED -> R.string.error_geo_blocked
        FidyoError.LIVE_STREAM -> R.string.error_live_stream
        FidyoError.NO_VIDEO -> R.string.error_no_video
        FidyoError.NO_AUDIO -> R.string.error_no_audio
        FidyoError.DRM_PROTECTED -> R.string.error_drm_protected
        FidyoError.RATE_LIMITED -> R.string.error_rate_limited
        FidyoError.NO_SPACE -> R.string.error_no_space
        FidyoError.STORAGE_PERMISSION -> R.string.error_storage_permission
        FidyoError.SAVE_FAILED -> R.string.error_save_failed
        FidyoError.OUTDATED -> R.string.error_outdated
        FidyoError.INTERRUPTED -> R.string.error_interrupted
        FidyoError.UNKNOWN, null -> R.string.error_unknown
    }

@get:StringRes
val UpdateResult.messageRes: Int
    get() = when (this) {
        UpdateResult.UPDATED -> R.string.update_done
        UpdateResult.UP_TO_DATE -> R.string.update_current
        UpdateResult.BUSY -> R.string.update_busy
        UpdateResult.FAILED -> R.string.update_failed
    }

@get:StringRes
val MediaFormat.labelRes: Int
    get() = when (this) {
        MediaFormat.MP4 -> R.string.format_mp4
        MediaFormat.MP3 -> R.string.format_mp3
        MediaFormat.JPG -> R.string.photo
    }

@get:DrawableRes
val MediaFormat.iconRes: Int
    get() = when (this) {
        MediaFormat.MP4 -> R.drawable.ic_video
        MediaFormat.MP3 -> R.drawable.ic_audio
        MediaFormat.JPG -> R.drawable.ic_photo
    }

fun Resources.progressText(progress: DownloadProgress): String {
    return listOfNotNull(
        getString(progress.stage.labelRes),
        progress.fraction?.let { getString(R.string.progress_percent, (it * 100).roundToInt()) },
        progress.bytesPerSecond?.let { getString(R.string.progress_speed, formatBytes(it)) },
        progress.etaSeconds?.let { getString(R.string.progress_eta, formatDuration(it)) },
    ).joinToString(" · ")
}

@get:StringRes
val Stage.labelRes: Int
    get() = when (this) {
        Stage.PREPARING -> R.string.stage_preparing
        Stage.VIDEO -> R.string.stage_video
        Stage.AUDIO -> R.string.stage_audio
        Stage.PHOTO -> R.string.stage_photo
        Stage.PROCESSING -> R.string.stage_processing
        Stage.TRIMMING -> R.string.stage_trimming
        Stage.SAVING -> R.string.stage_saving
    }

fun Resources.optionsText(options: DownloadOptions): String = listOfNotNull(
    if (options.format == MediaFormat.JPG) getString(R.string.photo) else options.format.name,
    qualityText(options),
    options.trim?.let(::trimText),
).joinToString(" · ")

fun Resources.qualityText(options: DownloadOptions): String? = when (options.format) {
    MediaFormat.MP4 -> qualityText(options.videoQuality)
    MediaFormat.MP3 -> bitrateText(options.audioBitrate)
    MediaFormat.JPG -> null
}

fun trimText(trim: Trim): String = "${formatTime(trim.startMs)} – ${formatTime(trim.endMs)}"

fun Resources.qualityText(quality: VideoQuality): String =
    quality.maxHeight?.let { getString(R.string.quality_height, it) } ?: getString(R.string.quality_best)

fun formatDuration(totalSeconds: Long): String {
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** Tot op een tiende seconde; een hele seconde blijft kort. */
fun formatTime(milliseconds: Int): String {
    val tenth = milliseconds / 100 % 10
    return formatDuration(milliseconds / 1000L) + if (tenth > 0) ",$tenth" else ""
}

fun formatBytes(bytes: Long): String {
    val dutch = Locale.forLanguageTag("nl")
    return when {
        bytes >= 1_000_000_000 -> String.format(dutch, "%.1f GB", bytes / 1e9)
        bytes >= 1_000_000 -> String.format(dutch, "%.1f MB", bytes / 1e6)
        else -> String.format(dutch, "%d kB", bytes / 1000)
    }
}

fun Resources.bitrateText(bitrate: AudioBitrate): String =
    if (bitrate == AudioBitrate.KBPS_320) getString(R.string.quality_best) else getString(R.string.bitrate_kbps, bitrate.kbps)
