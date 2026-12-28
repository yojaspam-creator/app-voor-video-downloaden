package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YtDlpArgumentsTest {
    private fun args(options: DownloadOptions) = YtDlpArguments.download(options, "/data/taak")
    private fun List<String>.after(option: String) = this[indexOf(option) + 1]

    @Test
    fun `mp4 met limiet kiest eerst H264 en daarna de resolutie`() {
        val limits = mapOf(VideoQuality.P1080 to 1080, VideoQuality.P720 to 720, VideoQuality.P480 to 480)
        limits.forEach { (quality, height) ->
            val args = args(DownloadOptions(MediaFormat.MP4, videoQuality = quality))
            assertEquals("vcodec:h264,lang,res:$height,fps,acodec:aac", args.after("-S"))
        }
    }

    @Test
    fun `beste kwaliteit laat resolutie voorgaan op H264`() {
        val sort = args(DownloadOptions(MediaFormat.MP4, videoQuality = VideoQuality.BEST)).after("-S")
        assertTrue(sort.indexOf("res") < sort.indexOf("vcodec"))
        assertFalse(sort.contains("res:"))
    }

    @Test
    fun `mp4 voegt beeld en geluid samen in een mp4-bestand`() {
        val args = args(DownloadOptions(MediaFormat.MP4))
        assertEquals("bv*+ba/b", args.after("-f"))
        assertEquals("mp4", args.after("--merge-output-format"))
        assertFalse(args.contains("--extract-audio"))
    }

    @Test
    fun `mp3 gebruikt de gekozen bitrate met tags en hoes`() {
        AudioBitrate.entries.forEach { bitrate ->
            val args = args(DownloadOptions(MediaFormat.MP3, audioBitrate = bitrate))
            assertEquals("mp3", args.after("--audio-format"))
            assertEquals("${bitrate.kbps}K", args.after("--audio-quality"))
            assertTrue(args.containsAll(listOf("--extract-audio", "--embed-metadata", "--embed-thumbnail")))
            assertFalse(args.contains("--merge-output-format"))
        }
    }

    @Test
    fun `downloadt altijd maar een video naar de eigen taakmap`() {
        val args = args(DownloadOptions())
        assertTrue(args.contains("--no-playlist"))
        assertEquals("1", args.after("--playlist-items"))
        assertEquals("/data/taak/media.%(ext)s", args.after("-o"))
    }
}
