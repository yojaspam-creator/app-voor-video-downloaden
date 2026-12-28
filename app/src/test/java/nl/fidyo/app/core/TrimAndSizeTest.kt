package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TrimAndSizeTest {
    @Test
    fun `leest tijden zoals je ze typt`() {
        assertEquals(listOf(75, 75, 75, 3723), listOf("75", "1:15", "1.15", "1:02:03").map(Trim::parseTime))
        listOf("", "a", "1:75", "1:2:3:4", "-5", "99999999999").forEach { assertNull(it, Trim.parseTime(it)) }
    }

    @Test
    fun `accepteert alleen een stuk binnen de video`() {
        assertEquals(Trim(30, 60), Trim.of(30, 60, 60))
        listOf(30 to 30, 40 to 30, 0 to 61, null to 10).forEach { (a, b) -> assertNull(Trim.of(a, b, 60)) }
    }

    private val info = MediaInfoParser.parse(
        """{"title":"a","duration":100,"formats":[
        {"vcodec":"vp9","acodec":"none","width":3840,"height":2160,"fps":30,"filesize":9000},
        {"vcodec":"av01","acodec":"none","width":1920,"height":1080,"fps":30,"filesize":3000},
        {"vcodec":"avc1.6","acodec":"none","width":1920,"height":1080,"fps":30,"filesize_approx":4000},
        {"vcodec":"avc1.4","acodec":"mp4a.40.2","width":640,"height":360,"fps":30,"tbr":0.08},
        {"vcodec":"none","acodec":"opus","filesize":700},{"vcodec":"none","acodec":"mp4a.40.2","filesize":500}]}""".replace("\n", ""),
    )

    @Test
    fun `kiest een lichte versie om vooraf te bekijken`() {
        fun format(name: String, height: Int?, video: String?, audio: String?) =
            FormatInfo(height, 30.0, video, audio, 10, Stream(name))
        val apart = listOf(format("4k", 2160, "vp9", null), format("480", 480, "avc1", null), format("geluid", null, null, "mp4a.40.2"))
        assertEquals(PreviewStreams(Stream("480"), Stream("geluid")), PreviewStreams.of(apart))
        assertEquals(PreviewStreams(Stream("360")), PreviewStreams.of(apart + format("360", 360, "avc1", "mp4a.40.2")))
        assertNull(PreviewStreams.of(listOf(FormatInfo(720, 30.0, "avc1", "mp4a"))))
    }

    @Test
    fun `neemt adres, kopregels en cookies over maar geen streamlijsten`() {
        val formats = MediaInfoParser.parse(
            """{"title":"a","formats":[{"url":"https://a/v.mp4","protocol":"https","vcodec":"h264","acodec":"aac","http_headers":{"Referer":"https://t/"},"cookies":"tt=\"x y\"; Domain=.t.com; Path=/; Secure; Expires=99; b=2; Domain=.t.com"},{"url":"https://a/l.m3u8","protocol":"m3u8_native"}]}""",
        ).formats
        assertEquals(Stream("https://a/v.mp4", mapOf("Referer" to "https://t/", "Cookie" to "tt=\"x y\"; b=2")), formats[0].stream)
        assertNull(formats[1].stream)
    }

    @Test
    fun `schat de grootte van het formaat dat yt-dlp kiest`() {
        fun size(quality: VideoQuality) = info.estimatedSize(DownloadOptions(videoQuality = quality))
        assertEquals(9500L, size(VideoQuality.BEST))
        assertEquals(4500L, size(VideoQuality.P1080))
        assertEquals("beeld en geluid in een bestand", 1000L, size(VideoQuality.P480))
        assertEquals(4_000_000L, info.estimatedSize(DownloadOptions(MediaFormat.MP3)))
        assertEquals(1_000_000L, info.estimatedSize(DownloadOptions(MediaFormat.MP3, trim = Trim(10, 35))))
        assertNull(info.copy(formats = emptyList()).estimatedSize(DownloadOptions()))
    }
}
