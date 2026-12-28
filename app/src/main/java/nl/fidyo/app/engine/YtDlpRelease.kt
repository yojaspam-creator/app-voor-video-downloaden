package nl.fidyo.app.engine

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/** Haalt officiële yt-dlp-versies op van GitHub en controleert ze met de meegeleverde checksums. */
class YtDlpRelease(private val baseUrl: String = "https://github.com/yt-dlp/yt-dlp/releases") {

    /** GitHub verwijst "latest" door naar de nieuwste versie; dat adres bevat het versienummer. */
    fun latestVersion(): String {
        val connection = open("$baseUrl/latest/download/$CHECKSUMS", followRedirects = false)
        try {
            val location = connection.getHeaderField("Location").orEmpty()
            return location.substringAfter("/download/", "").substringBefore('/').takeIf(versionPattern::matches)
                ?: throw IOException("Geen versienummer ontvangen (HTTP ${connection.responseCode})")
        } finally {
            connection.disconnect()
        }
    }

    fun download(version: String, target: File) {
        open("$baseUrl/download/$version/yt-dlp").useStream { input ->
            target.outputStream().use { input.copyTo(it) }
        }
        val sums = open("$baseUrl/download/$version/$CHECKSUMS").useStream { it.readBytes().decodeToString() }
        val expected = checksumFor(sums, "yt-dlp") ?: throw IOException("Checksum ontbreekt")
        if (!expected.equals(sha256(target), ignoreCase = true)) {
            target.delete()
            throw IOException("Checksum van yt-dlp klopt niet")
        }
    }

    private fun open(url: String, followRedirects: Boolean = true) =
        (URL(url).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = followRedirects
            connectTimeout = 15_000
            readTimeout = 30_000
        }

    private inline fun <T> HttpURLConnection.useStream(block: (java.io.InputStream) -> T): T = try {
        if (responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP $responseCode voor $url")
        inputStream.use(block)
    } finally {
        disconnect()
    }

    companion object {
        private const val CHECKSUMS = "SHA2-256SUMS"
        private val versionPattern = Regex("""\d{4}\.\d{2}\.\d{2}(\.\d+)?""")

        fun checksumFor(sums: String, fileName: String): String? = sums.lineSequence()
            .map { it.trim().split(Regex("""\s+\*?""")) }
            .firstOrNull { it.size == 2 && it[1] == fileName }
            ?.first()

        fun sha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
