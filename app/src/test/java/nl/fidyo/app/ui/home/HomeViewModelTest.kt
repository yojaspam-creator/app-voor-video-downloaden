package nl.fidyo.app.ui.home

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.Duration
import kotlinx.coroutines.launch
import nl.fidyo.app.AppContainer
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.engine.MediaEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(AndroidJUnit4::class)
class HomeViewModelTest {
    private val container = AppContainer(ApplicationProvider.getApplicationContext())
    private val engine = object : MediaEngine {
        override suspend fun fetchInfo(url: String, item: Int?) = MediaInfo("Berg", "Mila", 60, null, false, listOf(2160, 1080, 720))
        override suspend fun download(
            url: String,
            options: DownloadOptions,
            directory: File,
            item: Int?,
            onProgress: (DownloadProgress) -> Unit,
        ) = error("niet gebruikt")
    }
    private val viewModel = HomeViewModel(container, engine)
    private val state get() = viewModel.state.value

    private fun pause(milliseconds: Long) = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds))

    @Test
    fun `plakken haalt de link uit een hele zin en wacht op ophalen`() {
        assertTrue(viewModel.paste("Kijk deze eens https://youtu.be/jNQXAC9IVRw?si=abc leuk toch"))
        pause(5_000)
        assertEquals("https://www.youtube.com/watch?v=jNQXAC9IVRw", state.text)
        assertEquals(Preview.Empty, state.preview)
    }

    @Test
    fun `plakken zonder link laat het veld leeg`() {
        assertFalse(viewModel.paste("boodschappenlijst"))
        assertFalse(viewModel.paste(""))
        assertEquals(HomeState(), state)
    }

    @Test
    fun `een link van een andere site geeft direct uitleg`() {
        assertTrue(viewModel.paste("https://vimeo.com/1"))
        assertEquals(Preview.Failed(FidyoError.UNSUPPORTED_SITE), state.preview)
    }

    private fun goOnline() {
        val manager = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(ConnectivityManager::class.java)
        val internet = ShadowNetworkCapabilities.newInstance()
        shadowOf(internet).addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadowOf(manager).setNetworkCapabilities(manager.activeNetwork, internet)
    }

    /** De database en instellingen werken op eigen threads. */
    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            assertTrue("duurt te lang: $state", System.currentTimeMillis() < end)
            Thread.sleep(10)
            pause(10)
        }
    }

    @Test
    fun `zonder andere keuze geldt de beste kwaliteit en blijft de download in beeld`() {
        goOnline()
        viewModel.open("https://youtu.be/jNQXAC9IVRw")
        waitUntil { state.preview is Preview.Ready }
        assertEquals(DownloadOptions(MediaFormat.MP4, VideoQuality.BEST, AudioBitrate.KBPS_320), state.options)

        viewModel.download()
        assertTrue(state.preview is Preview.Started)
        waitUntil { (state.preview as Preview.Started).download != null }
        val download = (state.preview as Preview.Started).download!!
        assertEquals("Berg" to VideoQuality.BEST, download.title to download.videoQuality)

        container.scope.launch { container.queue.cancel(download.id) }
        waitUntil { (state.preview as Preview.Started).download?.status == DownloadStatus.CANCELLED }

        viewModel.startNew()
        assertEquals(HomeState(), state)
    }

    @Test
    fun `een verwijderde download maakt het scherm weer leeg`() {
        goOnline()
        viewModel.open("https://youtu.be/jNQXAC9IVRw")
        waitUntil { state.preview is Preview.Ready }
        viewModel.download()
        waitUntil { (state.preview as? Preview.Started)?.download != null }
        val download = (state.preview as Preview.Started).download!!
        container.scope.launch { container.queue.remove(download, deleteFile = false) }
        waitUntil { state == HomeState() }
    }

    @Test
    fun `typen geeft pas uitleg als het even stilvalt`() {
        viewModel.setText("https://you")
        pause(500)
        assertEquals(Preview.Empty, state.preview)
        viewModel.setText("https://youtube.com/")
        pause(1_500)
        assertEquals(Preview.Failed(FidyoError.NOT_A_SINGLE_VIDEO), state.preview)
        viewModel.setText("")
        pause(5_000)
        assertEquals(Preview.Empty, state.preview)
    }
}
