package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class LinkParserTest {
    private fun assertValid(input: String, url: String, platform: Platform, several: Boolean = false) =
        assertEquals(input, LinkResult.Valid(url, platform, several), LinkParser.parse(input))

    private fun assertInvalid(input: String, error: FidyoError) =
        assertEquals(input, LinkResult.Invalid(error), LinkParser.parse(input))

    @Test
    fun `herkent alle vormen van YouTube-links`() {
        val expected = "https://www.youtube.com/watch?v=jNQXAC9IVRw"
        listOf(
            "https://www.youtube.com/watch?v=jNQXAC9IVRw",
            "https://youtu.be/jNQXAC9IVRw?si=abc123",
            "https://m.youtube.com/watch?app=desktop&v=jNQXAC9IVRw&t=10s",
            "https://music.youtube.com/watch?v=jNQXAC9IVRw&list=RDAMVM",
            "https://youtube.com/shorts/jNQXAC9IVRw?feature=share",
            "https://www.youtube.com/live/jNQXAC9IVRw",
            "https://www.youtube.com/embed/jNQXAC9IVRw",
            "youtu.be/jNQXAC9IVRw",
            "HTTPS://YOUTU.BE/jNQXAC9IVRw",
        ).forEach { assertValid(it, expected, Platform.YOUTUBE) }
    }

    @Test
    fun `herkent afspeellijsten en onthoudt ze bij een video`() {
        val list = "https://www.youtube.com/playlist?list=PL123"
        assertValid("https://m.youtube.com/playlist?list=PL123&si=x", list, Platform.YOUTUBE, several = true)
        val video = "https://www.youtube.com/watch?v=jNQXAC9IVRw&list=PL123"
        assertValid("$video&index=2", video, Platform.YOUTUBE)
        assertEquals(list, LinkParser.playlistOf(video))
        assertEquals(null, LinkParser.playlistOf("https://www.youtube.com/watch?v=jNQXAC9IVRw"))
    }

    @Test
    fun `herkent TikTok-links`() {
        assertValid(
            "https://www.tiktok.com/@maker.naam_1/video/7106594312292453675?is_from_webapp=1",
            "https://www.tiktok.com/@maker.naam_1/video/7106594312292453675",
            Platform.TIKTOK,
        )
        assertValid("https://vm.tiktok.com/ZMabc123/", "https://vm.tiktok.com/ZMabc123", Platform.TIKTOK)
        assertValid("https://vt.tiktok.com/ZSabc123/", "https://vt.tiktok.com/ZSabc123", Platform.TIKTOK)
        assertValid("https://www.tiktok.com/t/ZTabc123/", "https://www.tiktok.com/t/ZTabc123", Platform.TIKTOK)
    }

    @Test
    fun `herkent Instagram-links`() {
        val reel = "https://www.instagram.com/reel/Chunk8-jurw/"
        assertValid("https://www.instagram.com/reel/Chunk8-jurw/?igsh=MWx=", reel, Platform.INSTAGRAM)
        assertValid("https://instagram.com/maker/reel/Chunk8-jurw", reel, Platform.INSTAGRAM)
        assertValid("https://www.instagram.com/p/aye83DjauH/", "https://www.instagram.com/p/aye83DjauH/", Platform.INSTAGRAM, several = true)
        assertValid(
            "https://www.instagram.com/share/reel/BAabc12/",
            "https://www.instagram.com/share/reel/BAabc12/",
            Platform.INSTAGRAM,
        )
    }

    @Test
    fun `haalt de link uit een gedeelde zin`() {
        assertValid(
            "Bekijk dit! Zie ook voorbeeld.nl (https://youtu.be/jNQXAC9IVRw).",
            "https://www.youtube.com/watch?v=jNQXAC9IVRw",
            Platform.YOUTUBE,
        )
    }

    @Test
    fun `weigert tekst zonder link`() {
        listOf("", "   ", "hallo daar", "dit is.geen link", "http://", "https://?", "-o/tmp/x").forEach {
            assertInvalid(it, FidyoError.INVALID_LINK)
        }
    }

    @Test
    fun `weigert andere sites en namaakdomeinen`() {
        listOf(
            "https://vimeo.com/22439234",
            "https://nep-youtube.com/watch?v=jNQXAC9IVRw",
            "https://youtube.com.kwaad.nl/watch?v=jNQXAC9IVRw",
        ).forEach { assertInvalid(it, FidyoError.UNSUPPORTED_SITE) }
    }

    @Test
    fun `vraagt om een enkele video bij kanalen, profielen en afspeellijsten`() {
        listOf(
            "https://www.youtube.com/@kanaal",
            "https://www.youtube.com/playlist?list=WL",
            "https://www.youtube.com/watch?v=tekort",
            "https://www.tiktok.com/@maker",
            "https://www.instagram.com/maker/",
            "https://www.instagram.com/",
        ).forEach { assertInvalid(it, FidyoError.NOT_A_SINGLE_VIDEO) }
    }
}
