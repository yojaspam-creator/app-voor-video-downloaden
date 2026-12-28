package nl.fidyo.app.engine

import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class EngineSupportTest {
    @Test
    fun `vindt de juiste checksum in de lijst van yt-dlp`() {
        val sums = "aaa  yt-dlp.exe\nbbb  yt-dlp\nccc *yt-dlp_macos\n"
        assertEquals("bbb", YtDlpRelease.checksumFor(sums, "yt-dlp"))
        assertEquals("ccc", YtDlpRelease.checksumFor(sums, "yt-dlp_macos"))
        assertNull(YtDlpRelease.checksumFor(sums, "yt-dlp_linux"))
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
