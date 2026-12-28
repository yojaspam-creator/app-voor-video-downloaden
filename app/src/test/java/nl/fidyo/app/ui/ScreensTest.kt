package nl.fidyo.app.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import coil3.ColorImage
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import java.io.File
import nl.fidyo.app.R
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.data.ThemeMode
import nl.fidyo.app.ui.home.TagDialog
import nl.fidyo.app.core.MediaCollection
import nl.fidyo.app.core.CollectionItem
import nl.fidyo.app.core.AudioTags
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FormatInfo
import nl.fidyo.app.core.LinkParser
import nl.fidyo.app.core.LinkResult
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.Stream
import nl.fidyo.app.core.Trim
import nl.fidyo.app.core.VideoQuality
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.data.Settings
import nl.fidyo.app.download.ActiveDownload
import nl.fidyo.app.ui.downloads.DeleteDialog
import nl.fidyo.app.ui.downloads.DownloadActions
import nl.fidyo.app.ui.downloads.DownloadsScreen
import nl.fidyo.app.ui.home.HomeActions
import nl.fidyo.app.ui.home.HomeScreen
import nl.fidyo.app.ui.home.HomeState
import nl.fidyo.app.ui.home.Preview
import nl.fidyo.app.ui.home.TrimDialog
import nl.fidyo.app.ui.settings.SettingsActions
import nl.fidyo.app.ui.settings.SettingsScreen
import nl.fidyo.app.ui.share.ShareSheet
import nl.fidyo.app.ui.theme.FidyoTheme
import nl.fidyo.app.ui.update.UpdateBanner
import nl.fidyo.app.ui.update.UpdatesState
import nl.fidyo.app.update.AppRelease
import nl.fidyo.app.update.AppUpdate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.robolectric.shadows.ShadowLooper
import androidx.compose.ui.test.onAllNodesWithText
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

/**
 * Tekent elk scherm uit het ontwerp in licht en donker en bewaart de afbeeldingen in app/build/schermen.
 * Het formaat is dat van de ontwerpen, zonder de status- en gebarenbalk.
 */
@OptIn(ExperimentalCoilApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h743dp-xxhdpi")
class ScreensTest {
    @get:Rule val compose = createComposeRule()

    private val link = "https://youtu.be/jNQXAC9IVRw"
    private val landscape =
        MediaInfo("Wandelen in de Dolomieten", "Mila de Vries", 522, "x", false, listOf(2160, 1080, 720, 480), formats = listOf(
            FormatInfo(2160, 30.0, "vp9", null, 400_000_000), FormatInfo(1080, 30.0, "avc1", null, 90_000_000),
            FormatInfo(720, 30.0, "avc1", null, 40_000_000), FormatInfo(null, 0.0, null, "mp4a.40.2", 8_000_000),
        ))
    private val portrait = MediaInfo(
        "Met een luchtballon boven de bergen bij zonsopkomst in het hart van Cappadocië",
        "Noor op reis", 86, "x", false, listOf(1080, 720, 480), isPortrait = true,
    )

    private lateinit var view: View
    private var dark by mutableStateOf(false)

    private fun show(tab: Tab, content: @Composable (PaddingValues) -> Unit) = showAlone {
        FidyoScaffold(tab, onTab = {}, snackbar = SnackbarHostState(), content = content)
    }

    private fun showAlone(content: @Composable () -> Unit) = compose.setContent {
        view = LocalView.current
        CompositionLocalProvider(
            LocalInspectionMode provides true,
            LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler {
                ColorImage(androidx.compose.ui.graphics.Color(0xFF6F9BB0).toArgb(), 1600, 900)
            },
        ) {
            FidyoTheme(dark, dynamicColor = false, content = content)
        }
    }

    private fun save(name: String, source: () -> View = { view }) {
        for (theme in listOf("licht", "donker")) {
            dark = theme == "donker"
            compose.waitForIdle()
            compose.runOnIdle {
                val from = source()
                val image = Bitmap.createBitmap(from.width, from.height, Bitmap.Config.ARGB_8888)
                from.draw(Canvas(image))
                val file = File("build/schermen/$theme/$name.png").apply { parentFile!!.mkdirs() }
                file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
        }
        dark = false
        compose.waitForIdle()
    }

    private fun showHome(state: HomeState, actions: HomeActions = HomeActions()) =
        show(Tab.HOME) { HomeScreen(state, false, it, actions) }

    /** Zonder scrollen en niet half achter de navigatiebalk. */
    private fun assertFullyVisible(text: String) {
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        assertEquals(node.size.height.toFloat(), node.boundsInRoot.height, 1f)
    }

    private fun showStarted(
        info: MediaInfo,
        download: DownloadEntity?,
        active: ActiveDownload? = null,
        actions: DownloadActions = DownloadActions(),
    ) = show(Tab.HOME) {
        HomeScreen(HomeState(preview = Preview.Started(info, download)), false, it, HomeActions(), listOfNotNull(active), actions)
    }

    private fun showDownloads(
        list: List<DownloadEntity>,
        active: ActiveDownload? = null,
        actions: DownloadActions = DownloadActions(),
    ) = show(Tab.DOWNLOADS) { DownloadsScreen(list, listOfNotNull(active), false, it, actions) }

    private fun entity(id: Long, title: String, status: DownloadStatus, format: MediaFormat, error: FidyoError? = null) =
        DownloadEntity(
            id, "https://x", Platform.YOUTUBE, title, "Maker", 60, "x", format, VideoQuality.P1080,
            AudioBitrate.KBPS_320, status, error,
            fileUri = if (status == DownloadStatus.DONE) "content://x/$id" else null,
            fileSize = if (status == DownloadStatus.DONE) 24_600_000 else null,
            createdAt = id,
        )

    @Test
    fun `leeg startscherm`() {
        var pasted = 0
        showHome(HomeState(), HomeActions(paste = { pasted++ }))
        save("01-nieuw-leeg")
        compose.onNodeWithText("Video ophalen").assertIsNotEnabled()
        compose.onNodeWithText("Plakken").performClick()
        assertEquals(1, pasted)
    }

    @Test
    fun `geplakte link kan worden opgehaald en gewist`() {
        var loads = 0
        var text: String? = null
        showHome(HomeState(link), HomeActions(load = { loads++ }, changeText = { text = it }))
        save("02-link-geplakt")
        compose.onNodeWithText("Plakken").assertDoesNotExist()
        compose.onNodeWithText("Video ophalen").assertIsEnabled().performClick()
        assertEquals(1, loads)
        compose.onNodeWithContentDescription("Link wissen").performClick()
        assertEquals("", text)
    }

    @Test
    fun `foute link krijgt uitleg onder het veld`() {
        showHome(HomeState("https://vimeo.com/1", Preview.Failed(FidyoError.UNSUPPORTED_SITE)))
        compose.onNodeWithText("FIDYO werkt niet met links van deze website. Gebruik een link uit een andere videoapp.").assertIsDisplayed()
        compose.onNodeWithText("Opnieuw proberen").assertDoesNotExist()
        save("02b-foute-link")
    }

    @Test
    fun `video ophalen`() {
        showHome(HomeState(link, Preview.Loading(updating = false)))
        compose.onNodeWithText("We zoeken de beschikbare formaten.").assertIsDisplayed()
        save("03-ophalen")
    }

    @Test
    fun `eerst bijwerken`() {
        showHome(HomeState(link, Preview.Loading(updating = true)))
        compose.onNodeWithText("Downloader wordt eerst bijgewerkt…").assertIsDisplayed()
        save("04-bijwerken")
    }

    @Test
    fun `gevonden video met keuzes`() {
        var chosen: DownloadOptions? = null
        var downloads = 0
        showHome(
            HomeState(link, Preview.Ready("u", Platform.YOUTUBE, landscape)),
            HomeActions(changeOptions = { chosen = it }, download = { downloads++ }),
        )
        compose.onNodeWithText("08:42").assertIsDisplayed()
        save("05-video")
        assertFullyVisible("± 408,0 MB")
        assertFullyVisible("Knippen")
        compose.onNodeWithText("Beste").assertIsSelected()
        compose.onNodeWithText("720p").performScrollTo().performClick()
        assertEquals(VideoQuality.P720, chosen?.videoQuality)
        compose.onNodeWithText("Audio").performClick()
        assertEquals(MediaFormat.MP3, chosen?.format)
        compose.onNodeWithText("Downloaden", substring = true).performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun `staande video als mp3`() {
        showHome(HomeState(link, Preview.Ready("u", Platform.TIKTOK, portrait), DownloadOptions(MediaFormat.MP3)))
        compose.onNodeWithText("320 kbps").assertIsSelected()
        compose.onNodeWithText("1080p").assertDoesNotExist()
        save("06-audio")
    }

    @Test
    fun `voortgang staat direct bij de gestarte video`() {
        val chosen = mutableListOf<String>()
        showStarted(
            landscape,
            entity(4, landscape.title, DownloadStatus.RUNNING, MediaFormat.MP4),
            ActiveDownload(4, "x", DownloadProgress(Stage.VIDEO, 0.45f, 2_500_000, 12)),
            DownloadActions(cancel = { chosen += "annuleer ${it.id}" }, new = { chosen += "nieuw" }),
        )
        for (text in listOf("Video downloaden", "45%", "2,5 MB/s", "Nog 0:12")) {
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        save("20-status-bezig")
        compose.onNodeWithText("Annuleren").performClick()
        compose.onNodeWithText("Nieuwe download").performClick()
        assertEquals(listOf("annuleer 4", "nieuw"), chosen)
    }

    @Test
    fun `net gestart en nog zonder voortgang`() {
        showStarted(portrait, download = null)
        compose.onNodeWithText("Voorbereiden…").assertIsDisplayed()
        compose.onNodeWithText("Annuleren").assertIsNotEnabled()
        save("21-status-voorbereiden")
    }

    @Test
    fun `de laatste stand blijft staan tot de download klaar is`() {
        val saving = ActiveDownload(4, "x", DownloadProgress(Stage.SAVING))
        var active by mutableStateOf(listOf(saving))
        show(Tab.HOME) {
            val download = entity(4, landscape.title, DownloadStatus.RUNNING, MediaFormat.MP4)
            HomeScreen(HomeState(preview = Preview.Started(landscape, download)), false, it, HomeActions(), active)
        }
        compose.onNodeWithText("Opslaan…").assertIsDisplayed()
        active = emptyList()
        compose.onNodeWithText("Opslaan…").assertIsDisplayed()
    }

    @Test
    fun `wachten op een andere download`() {
        val queued = entity(5, landscape.title, DownloadStatus.QUEUED, MediaFormat.MP4)
        val others = List(3) { ActiveDownload(it + 10L, "x", DownloadProgress(Stage.VIDEO, 0.45f)) }
        show(Tab.HOME) {
            HomeScreen(HomeState(preview = Preview.Started(landscape, queued)), false, it, HomeActions(), others)
        }
        compose.onNodeWithText("In wachtrij").assertIsDisplayed()
        compose.onNodeWithText("45%").assertDoesNotExist()
        save("22-status-wachtrij")
    }

    @Test
    fun `klaar met openen en delen`() {
        val chosen = mutableListOf<String>()
        showStarted(
            landscape,
            entity(4, landscape.title, DownloadStatus.DONE, MediaFormat.MP4),
            actions = DownloadActions(open = { chosen += "open" }, share = { chosen += "deel" }),
        )
        compose.onNodeWithText("Download/FIDYO/Video · 24,6 MB").assertIsDisplayed()
        save("23-status-klaar")
        compose.onNodeWithText("Openen").performClick()
        compose.onNodeWithText("Delen").performClick()
        assertEquals(listOf("open", "deel"), chosen)
    }

    @Test
    fun `mislukt en geannuleerd kunnen direct opnieuw`() {
        var retried = 0
        var status by mutableStateOf(DownloadStatus.FAILED)
        show(Tab.HOME) {
            val download = entity(4, landscape.title, status, MediaFormat.MP4, FidyoError.NO_INTERNET)
            HomeScreen(
                HomeState(preview = Preview.Started(landscape, download)), false, it, HomeActions(),
                downloadActions = DownloadActions(retry = { retried++ }),
            )
        }
        compose.onNodeWithText("Downloaden mislukt").assertIsDisplayed()
        save("24-status-mislukt")
        compose.onNodeWithText("Opnieuw proberen").performScrollTo().performClick()
        status = DownloadStatus.CANCELLED
        compose.onNodeWithText("Geannuleerd").assertIsDisplayed()
        save("25-status-geannuleerd")
        compose.onNodeWithText("Opnieuw proberen").performClick()
        assertEquals(2, retried)
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xxhdpi")
    fun `status past zonder scrollen op een klein scherm`() {
        val download = entity(4, landscape.title, DownloadStatus.RUNNING, MediaFormat.MP4)
        val longTitle = landscape.copy(title = portrait.title.repeat(3))
        showStarted(longTitle, download, ActiveDownload(4, "x", DownloadProgress(Stage.VIDEO, 0.45f, 2_500_000, 12)))
        compose.onNodeWithText("45%").assertIsDisplayed()
        compose.onNodeWithText("Nog 0:12").assertIsDisplayed()
        save("26-status-klein-scherm")
    }

    @Test
    fun `verouderde downloader biedt direct bijwerken aan`() {
        showHome(HomeState("https://vm.tiktok.com/ZM1", Preview.Failed(FidyoError.OUTDATED)))
        compose.onNodeWithText("yt-dlp bijwerken").assertIsDisplayed()
        compose.onNodeWithText("Opnieuw proberen").assertIsDisplayed()
        save("07-fout")
    }

    @Test
    fun `bezig, wachtrij en geschiedenis`() {
        val list = listOf(
            entity(5, "Boven de wolken", DownloadStatus.QUEUED, MediaFormat.MP4),
            entity(4, "In de Dolomieten", DownloadStatus.RUNNING, MediaFormat.MP4),
            entity(3, "Akoestische sessie", DownloadStatus.DONE, MediaFormat.MP3),
            entity(2, "Zon boven de bergen", DownloadStatus.DONE, MediaFormat.MP4),
        )
        var cancelled: Long? = null
        val active = ActiveDownload(4, "x", DownloadProgress(Stage.VIDEO, 0.45f, 2_500_000, 12))
        showDownloads(list, active, DownloadActions(cancel = { cancelled = it.id }))
        compose.onNodeWithText("45%").assertIsDisplayed()
        compose.onNodeWithText("2,5 MB/s").assertIsDisplayed()
        compose.onNodeWithText("Nog 0:12").assertIsDisplayed()
        save("08-downloads")
        val details = compose.onNodeWithText("MP3 · 320 kbps · 24,6 MB", useUnmergedTree = true).fetchSemanticsNode()
        assertTrue("grootte past op één regel", details.size.height < 20 * 3)
        compose.onNodeWithContentDescription("Download van Boven de wolken annuleren").performClick()
        assertEquals(5L, cancelled)
    }

    @Test
    fun `gelukte download openen, delen en verwijderen`() {
        val list = listOf(
            entity(2, "Akoestische sessie", DownloadStatus.DONE, MediaFormat.MP3),
            entity(1, "Zon boven de bergen", DownloadStatus.DONE, MediaFormat.MP4),
        )
        val chosen = mutableListOf<String>()
        val actions = DownloadActions(
            open = { chosen += "open ${it.id}" }, share = { chosen += "deel ${it.id}" }, delete = { chosen += "wis ${it.id}" },
        )
        showDownloads(list, actions = actions)
        compose.onNodeWithText("Zon boven de bergen").performClick()
        compose.onNodeWithContentDescription("Acties voor Akoestische sessie").performClick()
        compose.onNodeWithText("Delen").performClick()
        compose.onNodeWithContentDescription("Acties voor Zon boven de bergen").performClick()
        compose.onNodeWithText("Verwijderen").performClick()
        assertEquals(listOf("open 1", "deel 2", "wis 1"), chosen)
    }

    @Test
    fun `mislukte en geannuleerde downloads kunnen opnieuw`() {
        val list = listOf(
            entity(4, "Akoestische sessie", DownloadStatus.DONE, MediaFormat.MP3),
            entity(3, "Bergtocht in de mist", DownloadStatus.FAILED, MediaFormat.MP4, FidyoError.PRIVATE_VIDEO),
            entity(2, "Boven de wolken", DownloadStatus.CANCELLED, MediaFormat.MP4),
        )
        var deleted: Long? = null
        showDownloads(list, actions = DownloadActions(delete = { deleted = it.id }))
        compose.onNodeWithText("Mislukt", substring = true).assertExists()
        save("09-geschiedenis")
        compose.onNodeWithContentDescription("Bergtocht in de mist verwijderen").performClick()
        assertEquals(3L, deleted)
    }

    @Test
    fun `verouderde downloader na een mislukte download`() {
        var retried = 0
        var updated = 0
        val failed = entity(1, "Recept", DownloadStatus.FAILED, MediaFormat.MP4, FidyoError.OUTDATED)
        showDownloads(listOf(failed), actions = DownloadActions(retry = { retried++ }, update = { updated++ }))
        compose.onNodeWithText("Opnieuw proberen").performClick()
        compose.onNodeWithText("yt-dlp bijwerken").performClick()
        assertEquals(1 to 1, retried to updated)
    }

    @Test
    fun `lege lijst`() {
        var opened = 0
        showDownloads(emptyList(), actions = DownloadActions(new = { opened++ }))
        save("10-leeg")
        compose.onNodeWithText("Nieuwe download").performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `verwijdervenster`() {
        val chosen = mutableListOf<String>()
        show(Tab.DOWNLOADS) {
            DeleteDialog("Akoestische sessie", { chosen += "bestand" }, { chosen += "lijst" }, { chosen += "niets" })
        }
        save("11-verwijderen") { ShadowDialog.getLatestDialog().window!!.decorView }
        compose.onNodeWithText("Bestand verwijderen").performClick()
        compose.onNodeWithText("Alleen uit lijst").performClick()
        compose.onNodeWithText("Annuleren").performClick()
        assertEquals(listOf("bestand", "lijst", "niets"), chosen)
    }

    private fun showSettings(
        settings: Settings = Settings(ytDlpVersion = "2026.12.12"),
        updates: UpdatesState = UpdatesState(current = true),
        actions: SettingsActions = SettingsActions(),
    ) = show(Tab.SETTINGS) { SettingsScreen(settings, updates, it, actions) }

    private fun saveSheet(name: String) = save(name) { ShadowDialog.getLatestDialog().window!!.decorView }

    @Test
    fun `instellingen passen op één scherm`() {
        var mobile: Boolean? = null
        showSettings(actions = SettingsActions(mobileData = { mobile = it }))
        save("12-instellingen")
        assertFullyVisible("Designed by Youssef Ja")
        compose.onNodeWithText("720p").assertDoesNotExist()
        compose.onNodeWithText("Mobiel netwerk").assertIsOn().performClick()
        assertEquals(false, mobile)
        compose.onNodeWithText("Over FIDYO").performClick()
        compose.onNodeWithText("GPL-3.0", substring = true).assertIsDisplayed()
        saveSheet("13-over")
    }

    @Test
    fun `thema kiezen`() {
        var theme: ThemeMode? = null
        var dynamic: Boolean? = null
        showSettings(actions = SettingsActions(theme = { theme = it }, dynamicColor = { dynamic = it }))
        compose.onNodeWithText("Thema").performClick()
        saveSheet("42-thema")
        compose.onNodeWithText("Kleuren van je achtergrond").performClick()
        compose.onNodeWithText("Donker").performClick()
        assertEquals(ThemeMode.DARK, theme)
        assertEquals(true, dynamic)
        compose.onNodeWithText("Donker").assertDoesNotExist()
    }

    @Test
    fun `zoeken naar updates`() {
        var searches = 0
        showSettings(actions = SettingsActions(checkUpdates = { searches++ }))
        compose.onNodeWithText("Bijgewerkt").assertIsDisplayed()
        compose.onNodeWithText("Updates").performClick()
        saveSheet("43-updates")
        compose.onNodeWithText("Zoeken naar updates").performClick()
        assertEquals(1, searches)
    }

    @Test
    fun `kiezen uit een afspeellijst`() {
        val toggled = mutableListOf<Int>()
        val items = listOf("In de Dolomieten", "Zon boven de bergen", "Een lange wandeling langs drie meren en een hut").mapIndexed { i, title ->
            CollectionItem("https://$i", null, title, "Mila de Vries", 300 + i * 71, "x")
        }
        val list = Preview.Several(Platform.YOUTUBE, MediaCollection("Zomer in de bergen", "Mila de Vries", items, 3))
        var downloads = 0
        showHome(
            HomeState("https://www.youtube.com/playlist?list=PL123", list, selected = setOf(1)),
            HomeActions(download = { downloads++ }, toggleItem = { toggled += it }, selectAll = { if (it) toggled += 99 }),
        )
        save("50-afspeellijst")
        compose.onNodeWithText("In de Dolomieten").performScrollTo().performClick()
        compose.onNodeWithText("Alles selecteren").performScrollTo().performClick()
        compose.onNodeWithText("1 downloaden").performClick()
        assertEquals(listOf(0, 99), toggled)
        assertEquals(1, downloads)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `bericht met foto's en grote letters`() {
        val items = List(3) { CollectionItem("https://p", it + 1, "Strand (${it + 1})", "mila", null, "x", isPhoto = it > 0) }
        val post = Preview.Several(Platform.INSTAGRAM, MediaCollection("Strand", "mila", items, 3))
        showHome(HomeState("https://www.instagram.com/p/abc/", post))
        save("51-bericht-grote-tekst")
        compose.onNodeWithText("Kies wat je wilt downloaden").assertIsNotEnabled()
    }

    @Test
    fun `titel, artiest en hoes aanpassen`() {
        val chosen = mutableListOf<AudioTags?>()
        val info = landscape.copy(title = "Mila - Bergen", uploader = "Kanaal")
        show(Tab.HOME) { TagDialog(info, null, { null }, { chosen += it }, {}) }
        save("52-mp3-gegevens") { ShadowDialog.getLatestDialog().window!!.decorView }
        compose.onNodeWithText("Bergen").performTextReplacement("Hoge bergen")
        compose.onNodeWithText("Geen hoes").performScrollTo().performClick()
        compose.onNodeWithText("Bewaren").performScrollTo().performClick()
        compose.onNodeWithText("Gegevens van de video gebruiken").performScrollTo().performClick()
        assertEquals(listOf(AudioTags("Hoge bergen", "Mila", ""), null), chosen)
    }

    @Test
    fun `mp3 met gegevens en link naar de afspeellijst`() {
        var opened = 0
        val url = "https://www.youtube.com/watch?v=jNQXAC9IVRw&list=PL123"
        showHome(
            HomeState(url, Preview.Ready(url, Platform.YOUTUBE, landscape), DownloadOptions(MediaFormat.MP3)),
            HomeActions(openPlaylist = { opened++ }),
        )
        save("53-mp3-afspeellijst")
        compose.onNodeWithText("Titel en hoes aanpassen").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hele afspeellijst bekijken").performScrollTo().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `drie downloads tegelijk`() {
        val list = List(3) { entity(it + 1L, "Video ${it + 1}", DownloadStatus.RUNNING, MediaFormat.MP4) }
        val active = list.map { ActiveDownload(it.id, it.title, DownloadProgress(Stage.VIDEO, it.id / 4f, 2_500_000, 12)) }
        show(Tab.DOWNLOADS) { DownloadsScreen(list, active, false, it, DownloadActions()) }
        save("54-tegelijk")
        compose.onNodeWithText("75%").assertIsDisplayed()
    }

    @Test
    fun `knippen met beeldjes en knoppen voor hier`() {
        // Een adres dat niet antwoordt: de speler blijft laden.
        val streams = PreviewStreams(Stream("http://10.255.255.1/v.mp4"))
        show(Tab.HOME) { TrimDialog(522_000, Trim(30_000, 75_000), {}, {}, streams) }
        save("33-knippen-hier") { ShadowDialog.getLatestDialog().window!!.decorView }
        compose.onNodeWithText("Stop hier").performScrollTo().performClick()
        compose.onNodeWithText("Dit stuk bewaren").performScrollTo().assertIsEnabled()
    }

    @Test
    fun `nieuwe versie in strook en bij instellingen`() {
        val chosen = mutableListOf<String>()
        val release = AppRelease("0.7.0", "Sneller en preciezer knippen.", "u", 65_000_000, null)
        var update by mutableStateOf(AppUpdate(release))
        showAlone {
            FidyoScaffold(
                Tab.HOME, {}, SnackbarHostState(),
                banner = { UpdateBanner(update, { chosen += "bijwerken" }, { chosen += "later" }) },
            ) { HomeScreen(HomeState(), false, it, HomeActions()) }
        }
        compose.onNodeWithText("Bijwerken").performClick()
        compose.onNodeWithContentDescription("Later bijwerken").performClick()
        assertEquals(listOf("bijwerken", "later"), chosen)
        save("40-update-strook")
        update = AppUpdate(release, fraction = 0.4f)
        compose.onNodeWithText("Update ophalen: 40%").assertIsDisplayed()
        compose.onNodeWithText("Bijwerken").assertDoesNotExist()
    }

    @Test
    fun `nieuwe versie bij instellingen`() {
        var started = 0
        val update = AppUpdate(AppRelease("0.8.0", "Sneller en preciezer knippen.", "u", 65_000_000, null))
        showSettings(updates = UpdatesState(update), actions = SettingsActions(updateApp = { started++ }))
        compose.onNodeWithText("0.8.0 klaar").performClick()
        saveSheet("41-update-instellingen")
        compose.onNodeWithText("Zoeken naar updates").assertDoesNotExist()
        compose.onNodeWithText("Bijwerken").performClick()
        assertEquals(1, started)
    }

    @Test
    fun `standaardkeuze aanpassen`() {
        val chosen = mutableListOf<DownloadOptions>()
        showSettings(actions = SettingsActions(defaults = { chosen += it }))
        compose.onNodeWithText("Videokwaliteit").performClick()
        saveSheet("44-kwaliteit")
        compose.onNodeWithText("720p").performClick()
        compose.onNodeWithText("Formaat").performClick()
        compose.onNodeWithText("Audio (MP3)").performClick()
        compose.onNodeWithText("Audiokwaliteit").performClick()
        compose.onNodeWithText("128 kbps").performClick()
        val expected = listOf(
            DownloadOptions(videoQuality = VideoQuality.P720),
            DownloadOptions(MediaFormat.MP3),
            DownloadOptions(audioBitrate = AudioBitrate.KBPS_128),
        )
        assertEquals(expected, chosen)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `instellingen bij grote letters`() {
        showSettings(updates = UpdatesState(checking = true))
        save("19-instellingen-grote-tekst")
        compose.onNodeWithText("Bezig…").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `mislukte update blijft zichtbaar`() {
        showSettings(updates = UpdatesState(message = R.string.updates_check_failed, failed = true))
        compose.onNodeWithText("Mislukt").performClick()
        compose.onNodeWithText("Zoeken mislukt.", substring = true).assertIsDisplayed()
        compose.onNodeWithText("Opnieuw proberen").assertIsDisplayed()
    }

    @Test
    fun `inhoud blijft vrij van de statusbalk, navigatiebalk en het toetsenbord`() {
        showHome(HomeState())
        fun apply(keyboard: Int) = compose.runOnIdle {
            val insets = WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 90, 0, 0))
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 144))
                .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, keyboard))
                .setVisible(WindowInsetsCompat.Type.ime(), keyboard > 0)
                .build()
            ViewCompat.dispatchApplyWindowInsets(view, insets)
        }
        fun bounds(text: String) = compose.onNodeWithText(text).fetchSemanticsNode().boundsInRoot
        val logo = compose.onNodeWithContentDescription("FIDYO")

        apply(keyboard = 0)
        assertTrue(logo.fetchSemanticsNode().boundsInRoot.top >= 90)
        // De navigatie-items eindigen boven de systeembalk van 144 pixels.
        assertEquals(view.height - 144f, bounds("Instellingen").bottom, 1f)
        save("16-systeembalken")

        apply(keyboard = 900)
        assertTrue(bounds("Video ophalen").bottom <= view.height - 900)
        // De navigatie blijft achter het toetsenbord, zodat de invoer alle ruimte houdt.
        assertEquals(view.height - 144f, bounds("Instellingen").bottom, 1f)
        save("17-toetsenbord")
    }

    @Test
    fun `grote tekst zet plakken onder het veld`() {
        RuntimeEnvironment.setFontScale(1.45f)
        showHome(HomeState())
        val field = compose.onNodeWithText("Videolink").fetchSemanticsNode().boundsInRoot
        val paste = compose.onNodeWithText("Plakken").assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        assertTrue(paste.top >= field.bottom)
        save("14-grote-tekst")
    }

    @Test
    @Config(qualifiers = "w320dp-h600dp-xhdpi")
    fun `dubbele tekstgrootte op een smal scherm blijft bedienbaar`() {
        RuntimeEnvironment.setFontScale(2f)
        var downloads = 0
        showHome(
            HomeState(link, Preview.Ready("u", Platform.INSTAGRAM, portrait)),
            HomeActions(download = { downloads++ }),
        )
        save("15-dubbele-tekst")
        compose.onNodeWithText("480p").performScrollTo().assertIsDisplayed()
        save("15b-dubbele-tekst-keuzes")
        compose.onNodeWithText("Downloaden").performClick()
        assertEquals(1, downloads)
    }

    @Test
    fun `stuk kiezen om te bewaren`() {
        val chosen = mutableListOf<Trim?>()
        show(Tab.HOME) { TrimDialog(522_000, Trim(30_000, 75_000), { chosen += it }, {}) }
        save("30-knippen") { ShadowDialog.getLatestDialog().window!!.decorView }
        compose.onNodeWithText("Je bewaart 0:45.").assertIsDisplayed()
        compose.onNodeWithText("Tot").performTextReplacement("9.00")
        compose.onNodeWithText("Dit stuk bewaren").assertIsNotEnabled()
        compose.onNodeWithText("Tot").performTextReplacement("1.10,1")
        compose.onNodeWithContentDescription("Tot: een tiende seconde later").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Van: een tiende seconde eerder").performScrollTo().performClick()
        compose.onNodeWithText("Dit stuk bewaren").performScrollTo().performClick()
        compose.onNodeWithText("Hele video").performScrollTo().performClick()
        assertEquals(listOf(Trim(29_900, 70_200), null), chosen)
    }

    @Test
    fun `knippen met voorbeeld dat niet laadt`() {
        val streams = PreviewStreams(Stream("file:///bestaat-niet.mp4"))
        show(Tab.HOME) { TrimDialog(522_000, Trim(30_000, 75_000), {}, {}, streams) }
        compose.waitUntil(10_000) {
            ShadowLooper.idleMainLooper()
            compose.onAllNodesWithText("Voorbeeld afspelen lukt niet", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        save("32-voorbeeld") { ShadowDialog.getLatestDialog().window!!.decorView }
        compose.onNodeWithText("Dit stuk bewaren").performScrollTo().assertIsEnabled()
    }

    @Test
    fun `venster vanuit het deelmenu`() {
        val chosen = mutableListOf<String>()
        var link by mutableStateOf<LinkResult>(LinkParser.parse(link))
        showAlone {
            ShareSheet(link, DownloadOptions(), false, { chosen += it.name }, { chosen += "meer" }, { chosen += "dicht" })
        }
        save("31-delen")
        compose.onNodeWithText("Video · Beste").performClick()
        compose.onNodeWithText("Audio · 320 kbps").performClick()
        compose.onNodeWithText("Knippen of kwaliteit kiezen").performClick()
        link = LinkParser.parse("https://vimeo.com/1")
        compose.onNodeWithText("FIDYO werkt niet met links van deze website. Gebruik een link uit een andere videoapp.").assertIsDisplayed()
        compose.onNodeWithText("Sluiten").performClick()
        assertEquals(listOf("MP4", "MP3", "meer", "dicht"), chosen)
    }
}
