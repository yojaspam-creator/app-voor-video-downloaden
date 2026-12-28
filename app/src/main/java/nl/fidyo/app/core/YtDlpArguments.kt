package nl.fidyo.app.core

/** Vertaalt keuzes in de app naar argumenten voor yt-dlp. */
object YtDlpArguments {
    const val PROGRESS_PREFIX = "FIDYO-DL"
    const val POSTPROCESS_PREFIX = "FIDYO-PP"

    private val common = listOf(
        "--no-playlist",
        "--playlist-items", "1",
        "--socket-timeout", "20",
        "--color", "never",
    )

    fun info(): List<String> = common + listOf("--dump-json", "--skip-download")

    fun download(options: DownloadOptions, outputDir: String): List<String> =
        common + listOf(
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
        }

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
