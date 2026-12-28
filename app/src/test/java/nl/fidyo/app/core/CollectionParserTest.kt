package nl.fidyo.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** De bestanden zijn ingekorte echte antwoorden van yt-dlp. */
class CollectionParserTest {
    private fun read(name: String) = javaClass.getResource("/$name")!!.readText()

    @Test
    fun `leest een afspeellijst`() {
        val list = CollectionParser.parse(read("afspeellijst.json"), "https://lijst")
        assertEquals("Select Lectures" to 2, list.title to list.total)
        val first = list.items.first()
        assertEquals("https://www.youtube.com/watch?v=0VH1Lim8gL8", first.url)
        assertEquals(null to 5261, first.index to first.durationSeconds)
    }

    @Test
    fun `leest een bericht met meerdere video's`() {
        val post = CollectionParser.parse(read("bericht.json"), "https://post")
        assertTrue(post.title, post.title.startsWith("Surprise!"))
        assertEquals(listOf(1, 2, 3), post.items.map { it.index })
        assertTrue(post.items.all { it.url == "https://post" && !it.isPhoto })
        assertEquals(3, post.items.map { it.title }.distinct().size)
    }

    @Test
    fun `herkent foto's, een enkele video en onzichtbare video's`() {
        val mixed = CollectionParser.parse(
            """{"_type":"playlist","title":"Post by x","entries":[
            {"title":"Video by x","description":"Strand","formats":[{"url":"https://v"}]},
            {"title":"Video by x","description":"Strand","formats":[],"thumbnails":[{"url":"klein"},{"url":"groot"}]}]}""".replace("\n", ""),
            "https://post",
        )
        assertEquals(listOf(false, true), mixed.items.map { it.isPhoto })
        assertEquals("groot", mixed.items[1].thumbnailUrl)

        val single = CollectionParser.parse("""{"title":"Video by x","formats":[{"url":"https://v"}]}""", "https://post")
        assertEquals("Video by x", single.single?.title)

        val hidden = """{"_type":"playlist","title":"a","entries":[{"_type":"url","url":"u","title":"[Private video]"}]}"""
        assertEquals(FidyoError.NO_VIDEO, assertThrows(FidyoException::class.java) { CollectionParser.parse(hidden, "l") }.error)
    }
}
