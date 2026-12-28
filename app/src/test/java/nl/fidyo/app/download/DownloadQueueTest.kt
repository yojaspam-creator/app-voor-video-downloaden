package nl.fidyo.app.download

import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.Collections
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import nl.fidyo.app.core.AudioTags
import nl.fidyo.app.core.CollectionItem
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.DownloadProgress
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.MediaInfo
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.Trim
import nl.fidyo.app.data.DownloadEntity
import nl.fidyo.app.data.DownloadStatus
import nl.fidyo.app.data.FidyoDatabase
import nl.fidyo.app.data.MediaStorage
import nl.fidyo.app.data.SavedMedia
import nl.fidyo.app.engine.MediaEngine
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class DownloadQueueTest {
    @get:Rule val folder = TemporaryFolder()
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val scopeJob = Job()
    private lateinit var database: FidyoDatabase
    private var networkProblem: FidyoError? = null
    private val storage = FakeStorage()
    private val finished = mutableListOf<DownloadEntity>()
    private var serviceStarts = 0

    private class FakeStorage : MediaStorage {
        override var needsStoragePermission = false
        val deleted = mutableListOf<Uri>()
        override suspend fun save(source: File, title: String, format: MediaFormat) =
            SavedMedia(Uri.parse("content://test/$title"), source.length())
        var refusesDelete = false
        override suspend fun delete(uri: Uri) = !refusesDelete && deleted.add(uri)
    }

    private class FakeEngine(
        val action: suspend (url: String, onProgress: (DownloadProgress) -> Unit) -> Unit = { _, _ -> },
    ) : MediaEngine {
        val order: MutableList<String> = Collections.synchronizedList(mutableListOf())
        val items: MutableList<Int?> = Collections.synchronizedList(mutableListOf())
        override suspend fun fetchInfo(url: String, item: Int?) =
            MediaInfo("Echte titel", "Maker", 60, null, url.endsWith("live"), listOf(720))
        override suspend fun download(
            url: String,
            options: DownloadOptions,
            directory: File,
            item: Int?,
            onProgress: (DownloadProgress) -> Unit,
        ): File {
            order += url
            items += item
            directory.mkdirs()
            val file = directory.resolve("media.mp4").apply { writeText("inhoud") }
            action(url, onProgress)
            return file
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), FidyoDatabase::class.java)
            .allowMainThreadQueries().build()
    }

    @After
    fun tearDown() {
        scopeJob.cancel()
        database.close()
        Dispatchers.resetMain()
    }

    private fun queue(engine: MediaEngine) = DownloadQueue(
        dao = database.downloads(),
        engine = engine,
        storage = storage,
        networkProblem = { networkProblem },
        jobsDirectory = folder.root,
        scope = CoroutineScope(scopeJob + Dispatchers.IO),
        startService = { serviceStarts++ },
        onFinished = { finished += it },
    )

    private suspend fun DownloadQueue.add(name: String) =
        enqueue("https://$name", Platform.YOUTUBE, MediaInfo(name, null, 10, null, false, listOf(720)), DownloadOptions())

    private suspend fun DownloadQueue.byTitle(title: String) = downloads.first().single { it.title == title }

    @Test
    fun `verwerkt meerdere links op volgorde en bewaart ze in de geschiedenis`() = runBlocking {
        val engine = FakeEngine()
        val queue = queue(engine)
        listOf("a", "b", "c").forEach { queue.add(it) }
        queue.processAll()

        assertEquals(3, serviceStarts)
        assertEquals(setOf("https://a", "https://b", "https://c"), engine.order.toSet())
        val downloads = queue.downloads.first()
        assertTrue(downloads.all { it.status == DownloadStatus.DONE && it.fileSize == 6L })
        assertEquals("content://test/a", queue.byTitle("a").fileUri)
        assertEquals(3, finished.size)
        assertTrue(queue.active.value.isEmpty())
        assertTrue("tijdelijke bestanden zijn opgeruimd", folder.root.list().orEmpty().isEmpty())
    }

    @Test
    fun `voert drie downloads tegelijk uit en start de volgende zodra er een klaar is`() = runBlocking {
        val gates = listOf("a", "b", "c", "d").associateWith { CompletableDeferred<Unit>() }
        val queue = queue(FakeEngine { url, onProgress ->
            onProgress(DownloadProgress(nl.fidyo.app.core.Stage.VIDEO, 0.5f))
            gates.getValue(url.takeLast(1)).await()
        })
        gates.keys.forEach { queue.add(it) }
        val work = launch(Dispatchers.Default) { queue.processAll() }
        queue.active.first { it.size == 3 }
        assertEquals(DownloadStatus.QUEUED, queue.byTitle("d").status)
        gates.getValue("b").complete(Unit)
        assertEquals(listOf("a", "c", "d"), queue.active.first { list -> list.any { it.title == "d" } }.map { it.title })
        queue.cancel(queue.byTitle("a").id)
        gates.values.forEach { it.complete(Unit) }
        work.join()
        assertEquals(
            listOf(DownloadStatus.CANCELLED, DownloadStatus.DONE, DownloadStatus.DONE, DownloadStatus.DONE),
            gates.keys.map { queue.byTitle(it).status },
        )
    }

    @Test
    fun `onderdelen van een bericht houden hun plek en foto's worden jpg`() = runBlocking {
        val engine = FakeEngine()
        val queue = queue(engine)
        val items = listOf(
            CollectionItem("https://post", 2, "Strand (2)", "Mila", null, null),
            CollectionItem("https://post", 3, "Strand (3)", "Mila", null, "x", isPhoto = true),
            CollectionItem("https://los", null, "Eigen video", "Mila", 10, null),
        )
        queue.enqueueAll(items, Platform.INSTAGRAM, DownloadOptions(MediaFormat.MP3))
        assertEquals("één seintje aan de dienst", 1, serviceStarts)
        queue.processAll()
        assertEquals(setOf(2, 3, null), engine.items.toSet())
        assertEquals(MediaFormat.JPG, queue.byTitle("Strand (3)").format)
        assertEquals(MediaFormat.MP3, queue.byTitle("Strand (2)").format)
        assertEquals(DownloadStatus.DONE, queue.byTitle("Echte titel").status)
    }

    @Test
    fun `eigen titel en artiest blijven bij de download`() = runBlocking {
        val queue = queue(FakeEngine())
        val options = DownloadOptions(MediaFormat.MP3, tags = AudioTags("Nummer", "Zanger", ""))
        queue.enqueue("https://a", Platform.YOUTUBE, MediaInfo("Clip", "Kanaal", 9, null, false, emptyList()), options)
        queue.processAll()
        val done = queue.byTitle("Nummer")
        assertEquals("Zanger", done.uploader)
        assertEquals(options, done.options)
    }

    @Test
    fun `direct downloaden haalt de titel onderweg op`() = runBlocking {
        val queue = queue(FakeEngine())
        val options = DownloadOptions(trim = Trim(5_300, 20_000))
        val id = queue.enqueueDirect("https://a", Platform.TIKTOK, "Video van TikTok", options)
        val live = queue.enqueueDirect("https://live", Platform.YOUTUBE, "Video van YouTube", options)
        assertEquals("Video van TikTok", queue.observe(id).first()!!.title)
        queue.processAll()
        val done = queue.observe(id).first()!!
        assertEquals(DownloadStatus.DONE, done.status)
        assertEquals("Echte titel", done.title)
        assertFalse(done.infoPending)
        assertEquals(options, done.options)
        assertEquals("content://test/Echte titel", done.fileUri)
        assertEquals(FidyoError.LIVE_STREAM, queue.observe(live).first()!!.error)
    }

    @Test
    fun `een mislukte download houdt de rest niet tegen en kan opnieuw`() = runBlocking {
        var broken = true
        val queue = queue(FakeEngine { url, _ ->
            if (broken && url.endsWith("a")) throw FidyoException(FidyoError.PRIVATE_VIDEO)
        })
        queue.add("a")
        queue.add("b")
        queue.processAll()
        assertEquals(DownloadStatus.FAILED, queue.byTitle("a").status)
        assertEquals(FidyoError.PRIVATE_VIDEO, queue.byTitle("a").error)
        assertEquals(DownloadStatus.DONE, queue.byTitle("b").status)

        broken = false
        queue.retry(queue.byTitle("a").id)
        queue.processAll()
        assertEquals(DownloadStatus.DONE, queue.byTitle("a").status)
        assertNull(queue.byTitle("a").error)
    }

    @Test
    fun `een onverwachte fout laat de app niet crashen`() = runBlocking {
        val queue = queue(FakeEngine { _, _ -> throw IllegalStateException("onverwacht") })
        queue.add("a")
        queue.processAll()
        assertEquals(FidyoError.UNKNOWN, queue.byTitle("a").error)
    }

    @Test
    fun `annuleren stopt een lopende en een wachtende download en laat de rest doorgaan`() = runBlocking {
        val rest = CompletableDeferred<Unit>()
        val queue = queue(FakeEngine { url, _ -> if (url.endsWith("a")) awaitCancellation() else rest.await() })
        listOf("a", "b", "c", "d").forEach { queue.add(it) }
        val work = launch(Dispatchers.Default) { queue.processAll() }
        queue.active.first { it.size == 3 }
        queue.cancel(queue.byTitle("d").id)
        queue.cancel(queue.byTitle("a").id)
        rest.complete(Unit)
        work.join()
        assertEquals(DownloadStatus.CANCELLED, queue.byTitle("a").status)
        assertEquals(DownloadStatus.DONE, queue.byTitle("b").status)
        assertEquals(DownloadStatus.DONE, queue.byTitle("c").status)
        assertEquals(DownloadStatus.CANCELLED, queue.byTitle("d").status)
        assertTrue(folder.root.list().orEmpty().isEmpty())
    }

    @Test
    fun `stopt Android de dienst, dan komt de download terug in de wachtrij`() = runBlocking {
        val started = CompletableDeferred<Unit>()
        val queue = queue(FakeEngine { _, _ ->
            started.complete(Unit)
            awaitCancellation()
        })
        queue.add("a")
        val work = launch(Dispatchers.Default) { queue.processAll() }
        started.await()
        work.cancel()
        work.join()
        assertEquals(DownloadStatus.QUEUED, queue.byTitle("a").status)
    }

    @Test
    fun `hervat na het afsluiten van de app`() = runBlocking {
        val first = queue(FakeEngine())
        first.add("a")
        val id = first.byTitle("a").id
        database.downloads().setStatus(id, DownloadStatus.RUNNING)
        folder.newFolder("999")
        serviceStarts = 0

        val second = queue(FakeEngine())
        second.resumePending()
        assertEquals(1, serviceStarts)
        assertFalse("map van een onbekende taak is opgeruimd", File(folder.root, "999").exists())
        second.processAll()
        assertEquals(DownloadStatus.DONE, second.byTitle("a").status)
    }

    @Test
    fun `controleert netwerk en toestemming voor het downloaden`() = runBlocking {
        val engine = FakeEngine()
        val queue = queue(engine)
        networkProblem = FidyoError.MOBILE_DATA_OFF
        queue.add("a")
        queue.processAll()
        assertEquals(FidyoError.MOBILE_DATA_OFF, queue.byTitle("a").error)

        networkProblem = null
        storage.needsStoragePermission = true
        queue.add("b")
        queue.processAll()
        assertEquals(FidyoError.STORAGE_PERMISSION, queue.byTitle("b").error)
        assertTrue(engine.order.isEmpty())
    }

    @Test
    fun `verwijdert het bestand alleen als daarom wordt gevraagd`() = runBlocking {
        val queue = queue(FakeEngine())
        queue.add("a")
        queue.add("b")
        queue.processAll()
        assertTrue(queue.remove(queue.byTitle("a"), deleteFile = false))
        assertTrue(storage.deleted.isEmpty())
        assertTrue(queue.remove(queue.byTitle("b"), deleteFile = true))
        assertEquals(listOf(Uri.parse("content://test/b")), storage.deleted)
        assertTrue(queue.downloads.first().isEmpty())
    }

    @Test
    fun `houdt de download in de lijst als het bestand niet weg kan`() = runBlocking {
        val queue = queue(FakeEngine())
        queue.add("a")
        queue.processAll()
        storage.refusesDelete = true
        assertFalse(queue.remove(queue.byTitle("a"), deleteFile = true))
        assertTrue(queue.remove(queue.byTitle("a"), deleteFile = false))
        assertTrue(queue.downloads.first().isEmpty())
    }
}
