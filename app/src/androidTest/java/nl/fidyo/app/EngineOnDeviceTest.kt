package nl.fidyo.app

import android.app.NotificationManager
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.MediaStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import nl.fidyo.app.core.AudioTags
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.PreviewStreams
import nl.fidyo.app.core.Stage
import nl.fidyo.app.core.Stream
import nl.fidyo.app.core.Trim
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.data.MediaLibrary
import nl.fidyo.app.data.SettingsRepository
import nl.fidyo.app.engine.EngineGate
import nl.fidyo.app.engine.UpdateResult
import nl.fidyo.app.engine.YtDlpEngine
import nl.fidyo.app.engine.YtDlpRelease
import nl.fidyo.app.engine.YtDlpUpdater
import nl.fidyo.app.ui.home.ClipPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Draait de echte yt-dlp, ffmpeg en Python op een toestel of emulator. Start eerst op de computer
 * tools/testserver.py; de emulator bereikt die via 10.0.2.2.
 */
@RunWith(AndroidJUnit4::class)
class EngineOnDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val server = InstrumentationRegistry.getArguments().getString("server", "http://10.0.2.2:8123")
    private val gate = EngineGate()
    // Een emulator zonder hardwareversnelling doet minuten over het starten van yt-dlp.
    private val engine = YtDlpEngine(context, gate, stalledAfter = 10.minutes)
    private val library = MediaLibrary(context)

    private fun download(format: MediaFormat, check: (File, Collection<DownloadProgress>) -> Unit) = runBlocking {
        val folder = File(context.noBackupFilesDir, "test-$format").apply { deleteRecursively() }
        val progress = ConcurrentLinkedQueue<DownloadProgress>()
        try {
            check(engine.download("$server/clip.mp4", DownloadOptions(format), folder, null, progress::add), progress)
        } finally {
            folder.deleteRecursively()
        }
    }

    @Test
    fun mp4DownloadenEnOpslaan() = download(MediaFormat.MP4) { file, progress ->
        assertTrue(progress.any { it.fraction == 1f })
        val saved = runBlocking { library.save(file, "FIDYO test: video?", MediaFormat.MP4) }
        try {
            context.contentResolver.query(
                saved.uri,
                arrayOf(MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.RELATIVE_PATH),
                null, null, null,
            )!!.use {
                assertTrue(it.moveToFirst())
                assertTrue(it.getString(0).startsWith("FIDYO test video"))
                assertEquals("Download/FIDYO/Video/", it.getString(1))
            }
            assertTrue(library.exists(saved.uri))
            val inGallery = context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI, null, "_display_name LIKE 'FIDYO test video%'", null, null,
            )!!.use { it.count }
            assertTrue("zichtbaar voor de galerij", inGallery > 0)
        } finally {
            assertTrue(runBlocking { library.delete(saved.uri) })
        }
        assertTrue(!library.exists(saved.uri))
    }

    @Test
    fun mp3MetTagsEnOpslaan() = download(MediaFormat.MP3) { file, progress ->
        assertTrue(progress.any { it.stage == Stage.PROCESSING })
        val metadata = MediaMetadataRetriever().apply { setDataSource(file.path) }
        assertEquals("audio/mpeg", metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE))
        assertNotNull(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE))
        val saved = runBlocking { library.save(file, "FIDYO test audio", MediaFormat.MP3) }
        try {
            val inMusic = context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, null, "_display_name LIKE 'FIDYO test audio%'", null, null,
            )!!.use { it.count }
            assertTrue("zichtbaar voor de muziekspeler", inMusic > 0)
        } finally {
            runBlocking { library.delete(saved.uri) }
        }
    }

    @Test
    fun knippenBewaartAlleenHetGekozenStuk() = runBlocking {
        for (format in MediaFormat.choices) {
            val folder = File(context.noBackupFilesDir, "test-knip-$format").apply { deleteRecursively() }
            val options = DownloadOptions(format, trim = Trim(2_300, 5_300))
            val file = engine.download("$server/clip.mp4", options, folder) {}
            val metadata = MediaMetadataRetriever().apply { setDataSource(file.path) }
            val duration = metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
            assertTrue("$format duurt $duration ms", duration in 2800..3400)
            assertNotNull(metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE))
            folder.deleteRecursively()
        }
        val folder = File(context.noBackupFilesDir, "test-knip-begin").apply { deleteRecursively() }
        val file = engine.download("$server/clip.mp4", DownloadOptions(trim = Trim(0, 3_000)), folder) {}
        val duration = MediaMetadataRetriever().apply { setDataSource(file.path) }
            .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)!!.toLong()
        assertTrue("vanaf het begin duurt $duration ms", duration in 2800..3400)
        folder.deleteRecursively()
        Unit
    }

    @Test
    fun alleenHetGekozenStukWordtOpgehaald() = runBlocking {
        val folder = File(context.noBackupFilesDir, "test-stuk").apply { deleteRecursively() }
        for (format in MediaFormat.choices) {
            val stages = ConcurrentLinkedQueue<Stage>()
            val file = engine.download("$server/clip.mp4", DownloadOptions(format, trim = Trim(1_500, 4_200)), folder) {
                stages += it.stage
            }
            assertEquals("niet via de hele video", "stuk", file.parentFile!!.name)
            assertTrue("$stages", Stage.TRIMMING !in stages)
        }
        folder.deleteRecursively()
        Unit
    }

    @Test
    fun eigenTitelArtiestEnHoes() = runBlocking {
        val folder = File(context.noBackupFilesDir, "test-gegevens").apply { deleteRecursively() }
        val cover = File(context.cacheDir, "hoes.jpg")
        cover.outputStream().use {
            Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 90, it)
        }
        for (path in listOf(cover.path, "")) {
            val options = DownloadOptions(MediaFormat.MP3, tags = AudioTags("Mijn \"nummer\"", "Zangér", path))
            val file = engine.download("$server/clip.mp4", options, folder) {}
            val metadata = MediaMetadataRetriever().apply { setDataSource(file.path) }
            assertEquals("Mijn \"nummer\"", metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE))
            assertEquals("Zangér", metadata.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST))
            assertEquals(path.isNotEmpty(), metadata.embeddedPicture != null)
        }
        folder.deleteRecursively()
        Unit
    }

    @Test
    fun voorbeeldSpeeltAlleenHetGekozenStuk() = runBlocking {
        val folder = File(context.noBackupFilesDir, "test-voorbeeld").apply { deleteRecursively() }
        val file = engine.download("$server/clip.mp4", DownloadOptions(), folder) {}
        withContext(Dispatchers.Main) {
            val player = ClipPlayer(context, PreviewStreams(Stream(Uri.fromFile(file).toString())))
            try {
                player.seek(2000)
                withTimeout(60_000) { while (player.loading) delay(50) }
                player.play(Trim(2_000, 4_000))
                assertTrue(player.playing)
                var highest = 0
                withTimeout(60_000) {
                    while (player.playing) {
                        player.update()
                        highest = maxOf(highest, player.positionMs)
                        delay(20)
                    }
                }
                assertTrue("mislukt", !player.failed)
                assertTrue("kwam tot $highest ms", highest in 3500..4000)
                assertEquals("staat weer aan het begin", 2000, player.positionMs)
            } finally {
                player.release()
            }
        }
        folder.deleteRecursively()
        Unit
    }

    @Test
    fun foutenGevenEenNetteUitleg() = runBlocking {
        val cases = mapOf(
            "$server/bestaat-niet.mp4" to FidyoError.VIDEO_UNAVAILABLE,
            "http://10.0.2.2:9/dicht.mp4" to FidyoError.NO_INTERNET,
        )
        for ((url, expected) in cases) {
            try {
                engine.fetchInfo(url)
                fail("Fout verwacht voor $url")
            } catch (e: FidyoException) {
                assertEquals(e.details, expected, e.error)
            }
        }
    }

    @Test
    fun annulerenStoptDirect() = runBlocking {
        engine.prepare()
        val folder = File(context.noBackupFilesDir, "test-annuleren")
        val job = launch(Dispatchers.Default) {
            engine.download("$server/langzaam.mp4", DownloadOptions(), folder) {}
        }
        delay(3000)
        val start = System.currentTimeMillis()
        job.cancelAndJoin()
        assertTrue(System.currentTimeMillis() - start < 5000)
        folder.deleteRecursively()
        Unit
    }

    /** De hele keten in de echte app: wachtrij, achtergronddienst, melding, opslag en geschiedenis. */
    @Test
    fun wachtrijLooptViaDeAchtergronddienst() = runBlocking {
        val queue = (context.applicationContext as FidyoApp).container.queue
        val title = "FIDYO dienst ${System.currentTimeMillis()}"
        val info = MediaInfo(title, null, 6, null, false, listOf(720))
        val id = withContext(Dispatchers.Main) {
            queue.enqueue("$server/clip.mp4", Platform.YOUTUBE, info, DownloadOptions())
        }
        val notifications = context.getSystemService(NotificationManager::class.java)
        withTimeout(60_000) { while (notifications.activeNotifications.none { it.isOngoing }) delay(200) }
        val result = withTimeout(600_000) {
            queue.observe(id).filterNotNull().first { !it.isActive }
        }
        assertEquals("fout: ${result.error}", DownloadStatus.DONE, result.status)
        assertTrue(library.exists(Uri.parse(result.fileUri)))
        withTimeout(60_000) { while (notifications.activeNotifications.any { it.isOngoing }) delay(200) }
        assertTrue(queue.remove(result, deleteFile = true))
        assertTrue(!library.exists(Uri.parse(result.fileUri)))
    }

    @Test
    fun beschadigdeYtDlpWordtHersteldEnBijgewerkt() = runBlocking {
        engine.prepare()
        engine.binary.file.writeText("beschadigd")
        val updater =
            YtDlpUpdater(context, engine, gate, SettingsRepository(context), YtDlpRelease("$server/goed"))
        assertEquals(UpdateResult.UPDATED, updater.update())
    }

    @Test
    fun bijwerkenVervangtYtDlpEnHersteltBijEenKapotteVersie() = runBlocking {
        fun updater(path: String) =
            YtDlpUpdater(context, engine, gate, SettingsRepository(context), YtDlpRelease("$server/$path"))

        val before = engine.installedVersion()
        assertEquals(UpdateResult.FAILED, updater("kapot").update())
        assertEquals("vorige versie is hersteld", before, engine.installedVersion())
        assertEquals(UpdateResult.FAILED, updater("verkeerde-checksum").update())
        assertEquals(before, engine.installedVersion())

        val first = updater("goed").update()
        assertTrue(first == UpdateResult.UPDATED || first == UpdateResult.UP_TO_DATE)
        assertEquals(UpdateResult.UP_TO_DATE, updater("goed").update())
    }
}
