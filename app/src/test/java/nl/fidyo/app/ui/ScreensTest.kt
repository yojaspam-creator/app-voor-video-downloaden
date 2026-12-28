package nl.fidyo.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.data.Settings
import nl.fidyo.app.download.ActiveDownload
import nl.fidyo.app.ui.downloads.DownloadActions
import nl.fidyo.app.ui.downloads.DownloadsScreen
import nl.fidyo.app.ui.home.HomeScreen
import nl.fidyo.app.ui.home.HomeState
import nl.fidyo.app.ui.home.Preview
import nl.fidyo.app.ui.settings.SettingsScreen
import nl.fidyo.app.ui.theme.FidyoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Tekent elk scherm echt en bewaart de afbeeldingen in app/build/schermen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-420dpi")
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    private val info = MediaInfo("Me at the zoo", "jawed", 19, null, false, listOf(1080, 720, 480))

    private lateinit var view: View

    private fun show(tab: Tab, dark: Boolean = false, content: @Composable () -> Unit) = compose.setContent {
        view = LocalView.current
        FidyoTheme(dark, dynamicColor = false) {
            FidyoScaffold(tab, onTab = {}, snackbar = SnackbarHostState(), content = content)
        }
    }

    private fun save(name: String) {
        val folder = File("build/schermen").apply { mkdirs() }
        compose.runOnIdle {
            val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(image))
            File(folder, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun showHome(state: HomeState, onOptions: (DownloadOptions) -> Unit = {}, onDownload: () -> Unit = {}) =
        show(Tab.HOME) { HomeScreen(state, false, {}, {}, {}, {}, onOptions, onDownload) }

    private fun entity(id: Long, title: String, status: DownloadStatus, format: MediaFormat, error: FidyoError? = null) =
        DownloadEntity(
            id, "https://x", Platform.YOUTUBE, title, "Maker", 60, null, format, VideoQuality.P1080,
            AudioBitrate.KBPS_320, status, error,
            fileUri = if (status == DownloadStatus.DONE) "content://x/$id" else null,
            fileSize = if (status == DownloadStatus.DONE) 24_600_000 else null,
            createdAt = id,
        )

    @Test
    fun `leeg startscherm`() {
        showHome(HomeState())
        compose.onNodeWithText("Plakken").assertIsDisplayed()
        save("1-start")
    }

    @Test
    fun `gevonden video met keuzes`() {
        var chosen: DownloadOptions? = null
        var downloads = 0
        val state = HomeState("https://youtu.be/jNQXAC9IVRw", Preview.Ready("u", Platform.YOUTUBE, info))
        showHome(state, { chosen = it }, { downloads++ })
        compose.onNodeWithText("jawed · 0:19").assertIsDisplayed()
        save("2-video")
        compose.onNodeWithText("720p").performClick()
        assertEquals(VideoQuality.P720, chosen?.videoQuality)
        compose.onNodeWithText("Audio (MP3)").performClick()
        assertEquals(MediaFormat.MP3, chosen?.format)
        compose.onNodeWithText("Downloaden").performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun `verouderde downloader biedt direct bijwerken aan`() {
        showHome(HomeState("https://vm.tiktok.com/ZM1", Preview.Failed(FidyoError.OUTDATED)))
        compose.onNodeWithText("yt-dlp bijwerken").assertIsDisplayed()
        compose.onNodeWithText("Opnieuw proberen").assertIsDisplayed()
        save("3-fout")
    }

    @Test
    fun `wachtrij en geschiedenis`() {
        val list = listOf(
            entity(5, "Zonsondergang aan zee", DownloadStatus.QUEUED, MediaFormat.MP4),
            entity(4, "Recept in dertig seconden met een lange titel die niet op een regel past", DownloadStatus.RUNNING, MediaFormat.MP4),
            entity(3, "Akoestische sessie", DownloadStatus.DONE, MediaFormat.MP3),
            entity(2, "Besloten video", DownloadStatus.FAILED, MediaFormat.MP4, FidyoError.PRIVATE_VIDEO),
        )
        val active = ActiveDownload(4, "x", DownloadProgress(Stage.VIDEO, 0.45f, 2_500_000, 12))
        show(Tab.DOWNLOADS) { DownloadsScreen(list, active, false, DownloadActions()) }
        compose.onNodeWithText("Video downloaden · 45% · 2,5 MB/s · nog 0:12").assertIsDisplayed()
        save("4-downloads")
    }

    @Test
    fun `instellingen in donker thema`() {
        show(Tab.SETTINGS, dark = true) {
            SettingsScreen(Settings(ytDlpVersion = "2026.12.12"), false, {}, {}, {}, {}, {})
        }
        compose.onNodeWithText("Mobiel netwerk gebruiken").assertIsDisplayed()
        save("5-instellingen")
    }
}
