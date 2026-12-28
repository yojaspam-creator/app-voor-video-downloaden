package nl.fidyo.app.engine

import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EngineSupportTest {
    @get:Rule val folder = TemporaryFolder()

    @Test
    fun `vindt de juiste checksum in de lijst van yt-dlp`() {
        val sums = "aaa  yt-dlp.exe\nbbb  yt-dlp\nccc *yt-dlp_macos\n"
        assertEquals("bbb", YtDlpRelease.checksumFor(sums, "yt-dlp"))
        assertEquals("ccc", YtDlpRelease.checksumFor(sums, "yt-dlp_macos"))
        assertNull(YtDlpRelease.checksumFor(sums, "yt-dlp_linux"))
    }

    @Test
    fun `een update is op elk moment af te breken zonder yt-dlp kwijt te raken`() {
        val file = folder.root.resolve("yt-dlp").apply { writeText("oud") }
        val staged = folder.root.resolve("download").apply { writeText("nieuw") }
        val backup = folder.root.resolve("yt-dlp.vorige")
        val incoming = folder.root.resolve("yt-dlp.nieuw")
        fun restart() = YtDlpBinary(file).recover()

        incoming.writeText("nie") // afgesloten tijdens het kopieren
        restart()
        assertEquals("oud", file.readText())
        assertFalse(incoming.exists())

        file.renameTo(backup) // afgesloten tussen de twee hernoemingen
        restart()
        assertEquals("oud", file.readText())

        YtDlpBinary(file).install(staged) // afgesloten voordat de nieuwe versie is gecontroleerd
        assertEquals("nieuw", file.readText())
        restart()
        assertEquals("oud", file.readText())

        YtDlpBinary(file).run { install(staged); confirm() }
        restart()
        assertEquals("nieuw", file.readText())
        assertFalse(backup.exists())
    }

    @Test
    fun `bijwerken wacht tot yt-dlp niet meer in gebruik is`() = runTest {
        val gate = EngineGate()
        val finish = CompletableDeferred<Unit>()
        val user = launch { gate.use { finish.await() } }
        testScheduler.runCurrent()
        assertNull(gate.tryExclusive { "bijgewerkt" })
        finish.complete(Unit)
        user.join()
        assertEquals("bijgewerkt", gate.tryExclusive { "bijgewerkt" })
    }

    /** Gebruikt het echte GitHub; draait alleen met FIDYO_LIVE=1 zodat CI niet van het netwerk afhangt. */
    @Test
    fun `haalt de nieuwste yt-dlp op en controleert de checksum`() {
        assumeTrue(System.getenv("FIDYO_LIVE") == "1")
        val target = File.createTempFile("yt-dlp", null)
        try {
            val release = YtDlpRelease()
            val version = release.latestVersion()
            release.download(version, target)
            println("LIVE yt-dlp $version, ${target.length()} bytes")
            assertTrue(target.length() > 1_000_000)
        } finally {
            target.delete()
        }
    }
}
