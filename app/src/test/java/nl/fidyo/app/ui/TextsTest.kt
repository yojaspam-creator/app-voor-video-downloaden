package nl.fidyo.app.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.Stage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TextsTest {
    private val resources = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun `elke fout heeft een eigen Nederlandse uitleg`() {
        val messages = FidyoError.entries.map { resources.getString(it.messageRes) }
        assertEquals(messages.size, messages.toSet().size)
        assertTrue(messages.all { it.length > 20 })
    }

    @Test
    fun `voortgang toont procenten, snelheid en resterende tijd`() {
        assertEquals(
            "Video downloaden · 45% · 2,5 MB/s · nog 1:05",
            resources.progressText(DownloadProgress(Stage.VIDEO, 0.45f, 2_500_000, 65)),
        )
        assertEquals("Bestand verwerken…", resources.progressText(DownloadProgress(Stage.PROCESSING)))
    }

    @Test
    fun `tijd en grootte`() {
        assertEquals("0:09", formatDuration(9))
        assertEquals("1:02:03", formatDuration(3723))
        assertEquals("1,5 GB", formatBytes(1_500_000_000))
        assertEquals("12 kB", formatBytes(12_345))
    }
}
