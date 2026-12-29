package nl.fidyo.app.update

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import nl.fidyo.app.engine.YtDlpRelease
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppUpdaterTest {
    private val content = ByteArray(300_000) { (it % 97).toByte() }
    private val checksum = File.createTempFile("apk", null).run { writeBytes(content); YtDlpRelease.sha256(this).also { delete() } }
    private var json = ""
    private val server = ServerSocket(0, 50, InetAddress.getByName("127.0.0.1"))
    private val base = "http://127.0.0.1:${server.localPort}"

    init {
        thread(isDaemon = true) {
            while (!server.isClosed) runCatching { server.accept().use(::answer) }
        }
    }

    private fun answer(socket: Socket) {
        val input = socket.getInputStream().bufferedReader()
        val path = input.readLine().split(' ')[1]
        while (input.readLine().isNotEmpty()) Unit
        val body = if (path == "/apk") content else json.encodeToByteArray()
        val status = if (body.isEmpty()) "404 Not Found" else "200 OK"
        socket.getOutputStream().run {
            write("HTTP/1.1 $status\r\nContent-Length: ${body.size}\r\nConnection: close\r\n\r\n".encodeToByteArray())
            write(body)
            flush()
        }
    }

    private var installed: ByteArray? = null
    private var running = false
    private var time = 0L

    @After fun stop() = server.close()

    private fun release(version: String, digest: String = checksum) = """{"tag_name":"v$version","body":"Nieuw","assets":[
        {"name":"FIDYO-$version-arm64.apk","size":300000,"digest":"sha256:$digest","browser_download_url":"$base/apk"},
        {"name":"FIDYO-$version-universeel.apk","size":300000,"digest":"sha256:$digest","browser_download_url":"$base/apk"}]}"""

    private fun updater() = ApplicationProvider.getApplicationContext<android.content.Context>().let { context ->
        AppUpdater(
            context, CoroutineScope(Dispatchers.IO), { null }, { running },
            AppReleaseSource("$base/latest"), { installed = it.readBytes() }, "0.6.0", { time },
        )
    }

    private suspend fun AppUpdater.await(condition: (AppUpdate?) -> Boolean) = withTimeout(10_000) { update.first(condition) }

    @Test
    fun `vergelijkt versies als getallen`() {
        assertTrue(AppRelease.isNewer("0.10.0", "0.9.9"))
        assertTrue(AppRelease.isNewer("1.0", "0.9"))
        assertFalse(AppRelease.isNewer("0.6.0", "0.6"))
        assertFalse(AppRelease.isNewer("0.5.9", "0.6.0"))
    }

    @Test
    fun `kiest de apk voor dit toestel`() {
        val arm = AppRelease.parse(release("0.7.0"), "arm64-v8a")!!
        assertEquals("0.7.0", arm.version)
        assertNull(AppRelease.parse("""{"tag_name":"v0.7.0","assets":[]}""", "arm64-v8a"))
    }

    @Test
    fun `haalt een nieuwe versie op en geeft die aan de installatie`() = runBlocking {
        json = release("0.7.0")
        val updater = updater()
        assertEquals(CheckResult.AVAILABLE, updater.check())
        updater.start()
        updater.await { it?.installing == true }
        withTimeout(5_000) { while (installed == null) kotlinx.coroutines.delay(10) }
        assertTrue(content.contentEquals(installed))
        updater.onInstallEnded(cancelled = true)
        assertEquals(AppUpdate(updater.update.value!!.release), updater.update.value)
    }

    @Test
    fun `beschadigd bestand en lopende downloads houden de installatie tegen`() = runBlocking {
        json = release("0.7.0", digest = "00")
        val updater = updater()
        updater.check()
        running = true
        updater.start()
        assertEquals(UpdateProblem.DOWNLOADS_RUNNING, updater.update.value?.problem)
        running = false
        updater.start()
        assertEquals(UpdateProblem.FAILED, updater.await { it?.problem == UpdateProblem.FAILED }?.problem)
        assertNull(installed)
    }

    @Test
    fun `zoekt opnieuw als de app later weer opengaat`() = runBlocking {
        json = "kapot"
        val updater = updater()
        updater.checkOnOpen()
        json = release("0.6.0")
        updater.checkOnOpen()
        assertTrue("na een mislukking direct opnieuw", updater.current.value)
        json = release("0.7.0")
        updater.checkOnOpen()
        assertNull("net gezocht", updater.update.value)
        time += 60_000
        updater.checkOnOpen()
        assertEquals("0.7.0", updater.update.value?.release?.version)
    }

    @Test
    fun `geen melding zonder nieuwere uitgave`() = runBlocking {
        val updater = updater()
        assertEquals(CheckResult.UP_TO_DATE, updater.check())
        json = release("0.6.0")
        assertEquals(CheckResult.UP_TO_DATE, updater.check())
        json = "kapot"
        assertEquals(CheckResult.FAILED, updater.check())
        assertNull(updater.update.value)
    }
}
