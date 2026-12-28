package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsersTest {
    @Test
    fun `leest voortgang van beeld en geluid`() {
        assertEquals(
            DownloadProgress(Stage.VIDEO, 0.5f, 1048576, 12),
            ProgressParser.parse("FIDYO-DL|500|1000|NA|1048576.5|12|avc1.64001f"),
        )
        assertEquals(
            DownloadProgress(Stage.AUDIO, 0.25f, null, null),
            ProgressParser.parse("FIDYO-DL|250|NA|1000.0|NA|NA|none"),
        )
        assertEquals(DownloadProgress(Stage.PROCESSING), ProgressParser.parse("FIDYO-PP|started|Merger"))
        assertNull(ProgressParser.parse("FIDYO-DL|250|NA|NA|NA|NA|none")!!.fraction)
        assertNull(ProgressParser.parse("[download] Destination: x.mp4"))
        assertNull(ProgressParser.parse("FIDYO-DL|kapot"))
    }

    @Test
    fun `leest videogegevens en slaat andere uitvoer over`() {
        val info = MediaInfoParser.parse(
            """
            [info] iets
            {"title":"Mijn video","channel":"Maker","duration":61.7,"thumbnail":"https://x/y.jpg","live_status":"not_live","formats":[{"vcodec":"none","height":null},{"vcodec":"avc1","width":1280,"height":720},{"vcodec":"vp9","width":640,"height":360},{"vcodec":"vp9","width":1280,"height":720}]}
            """.trimIndent(),
        )
        assertEquals(MediaInfo("Mijn video", "Maker", 61, "https://x/y.jpg", false, listOf(720, 360)), info.copy(formats = emptyList()))
        assertEquals(listOf(VideoQuality.BEST, VideoQuality.P720, VideoQuality.P480), info.usefulQualities())
    }

    @Test
    fun `kiest de dichtstbijzijnde beschikbare kwaliteit`() {
        fun info(vararg heights: Int) = MediaInfo("a", null, null, null, false, heights.toList())
        assertEquals(VideoQuality.P1080, info(2160, 1080).closestQuality(VideoQuality.P1080))
        assertEquals(VideoQuality.P720, info(720).closestQuality(VideoQuality.P1080))
        assertEquals(VideoQuality.BEST, info(720).closestQuality(VideoQuality.BEST))
        assertEquals(VideoQuality.BEST, info(240).closestQuality(VideoQuality.P480))
        assertEquals(VideoQuality.BEST, info().closestQuality(VideoQuality.P480))
    }

    @Test
    fun `staande video telt de korte zijde als kwaliteit`() {
        val info = MediaInfoParser.parse("""{"title":"a","formats":[{"vcodec":"h264","width":1080,"height":1920}]}""")
        assertEquals(listOf(1080), info.heights)
        assertTrue(info.isPortrait)
        assertTrue(VideoQuality.P1080 in info.usefulQualities())
    }

    @Test
    fun `ontbrekende of kapotte gegevens geven een nette fout`() {
        val bare = MediaInfoParser.parse("""{"id":"abc","live_status":"is_live"}""")
        assertEquals("abc", bare.title)
        assertTrue(bare.isLive)
        assertEquals(listOf(VideoQuality.BEST), bare.usefulQualities())
        assertEquals(FidyoError.NO_VIDEO, assertThrows(FidyoException::class.java) { MediaInfoParser.parse("") }.error)
        assertEquals(
            FidyoError.OUTDATED,
            assertThrows(FidyoException::class.java) { MediaInfoParser.parse("{kapot") }.error,
        )
    }

    @Test
    fun `maakt veilige bestandsnamen`() {
        assertEquals("Wat is dit AC DC live.mp4", FileNames.fromTitle("Wat is dit?? AC/DC: \"live\"", MediaFormat.MP4))
        assertEquals("FIDYO.mp3", FileNames.fromTitle(" ... ", MediaFormat.MP3))
        assertEquals("etc passwd.mp4", FileNames.fromTitle("../../etc/passwd", MediaFormat.MP4).removePrefix(".. "))
        val emoji = FileNames.fromTitle("\uD83D\uDE00".repeat(100), MediaFormat.MP4)
        assertTrue(emoji.toByteArray().size <= 124)
        assertFalse(emoji.contains('\uFFFD'))
    }
}
