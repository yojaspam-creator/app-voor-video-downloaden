package nl.fidyo.app.core

import java.util.Locale

/** Vertaalt keuzes in de app naar argumenten voor yt-dlp. */
object YtDlpArguments {
    const val PROGRESS_PREFIX = "FIDYO-DL"
    const val POSTPROCESS_PREFIX = "FIDYO-PP"

    private val common = listOf(
        "--no-playlist",
        "--socket-timeout", "20",
        "--color", "never",
    )

    /** [item] is de plek in een bericht met meerdere video's. */
    fun info(item: Int? = null): List<String> = common + item(item) + listOf("--dump-json", "--skip-download")

    private fun item(item: Int?) = listOf("--playlist-items", (item ?: 1).toString())

    /** Alles in een afspeellijst of bericht, zonder elke video apart op te vragen. Foto's hebben geen formaten. */
    fun collection(): List<String> = listOf(
        "--socket-timeout", "20",
        "--color", "never",
        "--yes-playlist",
        "--flat-playlist",
        "--dump-single-json",
        "--skip-download",
        "--ignore-no-formats-error",
        "--playlist-items", "1:$MAX_ITEMS",
    )

    const val MAX_ITEMS = 200

    /** Een foto staat bij yt-dlp als miniatuur van een bericht zonder video. */
    fun photo(item: Int?, outputDir: String): List<String> = common + item(item) + listOf(
        "--ignore-no-formats-error",
        "--skip-download",
        "--write-thumbnail",
        "--convert-thumbnails", "jpg",
        "-o", "$outputDir/media.%(ext)s",
    )

    fun download(options: DownloadOptions, outputDir: String, item: Int? = null): List<String> =
        common + item(item) + listOf(
            "--newline",
            "--no-mtime",
            "--retries", "10",
            "--fragment-retries", "10",
            "--concurrent-fragments", "4",
            "--embed-metadata",
            "--progress-template",
            "download:$PROGRESS_PREFIX|%(progress.downloaded_bytes)s|%(progress.total_bytes)s|" +
                "%(progress.total_bytes_estimate)s|%(progress.speed)s|%(progress.eta)s|%(info.vcodec)s",
            "--progress-template",
            "postprocess:$POSTPROCESS_PREFIX|%(progress.status)s|%(progress.postprocessor)s",
            // Een vaste korte naam voorkomt problemen met lange titels; de app geeft later de echte naam.
            "-o", "$outputDir/media.%(ext)s",
        ) + when (options.format) {
            MediaFormat.MP4 -> video(options.videoQuality)
            MediaFormat.MP3 -> audio(options.audioBitrate)
            MediaFormat.JPG -> error("Foto's gaan via photo()")
        }

    /**
     * Haalt alleen het gekozen stuk op. Beeld kan zonder opnieuw te coderen alleen bij een sleutelbeeld
     * beginnen; bij een later begin wordt het daarom opnieuw gecodeerd.
     */
    fun downloadPart(options: DownloadOptions, trim: Trim, outputDir: String, item: Int? = null): List<String> {
        val encode = options.format == MediaFormat.MP4 && trim.startMs > 0
        val output = buildList {
            add("-progress pipe:1 -nostats")
            if (options.format == MediaFormat.MP3) add("-vn")
            if (encode) add("-c:v libx264 -preset veryfast -crf 18 -pix_fmt yuv420p")
            add("-c:a copy -copypriorss:a 0")
        }
        return download(options, outputDir, item) +
            listOf("--download-sections", "*${seconds(trim.startMs)}-${seconds(trim.endMs)}") +
            (if (encode) listOf("--force-keyframes-at-cuts") else emptyList()) +
            listOf("--downloader-args", "ffmpeg_o:${output.joinToString(" ")}")
    }

    fun seconds(milliseconds: Int): String = "${milliseconds / 1000}.${"%03d".format(Locale.ROOT, milliseconds % 1000)}"

    private fun video(quality: VideoQuality) = listOf(
        "-f", "bv*+ba/b",
        "-S", formatSort(quality),
        "--merge-output-format", "mp4",
        "--remux-video", "mp4",
    )

    /**
     * Met een limiet gaat H.264 voor, zodat het bestand overal afspeelt. Bij "beste kwaliteit" gaat de
     * resolutie voor: boven 1080p levert YouTube geen H.264.
     */
    fun formatSort(quality: VideoQuality): String = when (val height = quality.maxHeight) {
        null -> "lang,res,fps,vcodec:h264,acodec:aac"
        else -> "vcodec:h264,lang,res:$height,fps,acodec:aac"
    }

    private fun audio(bitrate: AudioBitrate) = listOf(
        "-f", "ba/b",
        "--extract-audio",
        "--audio-format", "mp3",
        "--audio-quality", "${bitrate.kbps}K",
        "--embed-thumbnail",
        "--convert-thumbnails", "jpg",
    )
}
