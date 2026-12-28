package nl.fidyo.app.update

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import nl.fidyo.app.BuildConfig
import nl.fidyo.app.engine.YtDlpRelease

/** Een uitgebrachte versie van FIDYO met de APK die bij dit toestel past. */
data class AppRelease(val version: String, val notes: String, val url: String, val size: Long, val sha256: String?) {
    companion object {
        /** Null als de uitgave geen APK voor dit toestel heeft. */
        fun parse(json: String, abi: String): AppRelease? {
            val root = Json.parseToJsonElement(json).jsonObject
            fun JsonObject.text(key: String) = get(key)?.jsonPrimitive?.contentOrNull
            val files = root["assets"]?.jsonArray.orEmpty().map { it.jsonObject }
            val kind = if (abi == "arm64-v8a") "arm64" else "universeel"
            val apk = files.firstOrNull { it.text("name").orEmpty().endsWith("-$kind.apk") } ?: return null
            return AppRelease(
                version = root.text("tag_name")?.removePrefix("v") ?: return null,
                notes = root.text("body").orEmpty().trim(),
                url = apk.text("browser_download_url") ?: return null,
                size = apk["size"]?.jsonPrimitive?.longOrNull ?: 0,
                sha256 = apk.text("digest")?.removePrefix("sha256:"),
            )
        }

        fun isNewer(candidate: String, current: String): Boolean {
            val new = numbers(candidate)
            val old = numbers(current)
            for (i in 0 until maxOf(new.size, old.size)) {
                val difference = (new.getOrElse(i) { 0 }).compareTo(old.getOrElse(i) { 0 })
                if (difference != 0) return difference > 0
            }
            return false
        }

        private fun numbers(version: String) = version.split('.').map { it.toIntOrNull() ?: 0 }
    }
}

/** Leest update.json, dat tools/uitgave.py bij elke uitgave op GitHub zet. Er gaat niets over de gebruiker of het toestel mee. */
class AppReleaseSource(
    private val latestUrl: String = BuildConfig.UPDATE_URL,
) {
    /** Null als er nog niets is uitgebracht. */
    fun latest(abi: String): AppRelease? = open(latestUrl) { connection ->
        when (connection.responseCode) {
            HttpURLConnection.HTTP_OK ->
                AppRelease.parse(connection.inputStream.use { it.readBytes().decodeToString() }, abi)
            HttpURLConnection.HTTP_NOT_FOUND -> null
            else -> throw IOException("HTTP ${connection.responseCode}")
        }
    }

    /** Android controleert daarna zelf of de APK met dezelfde sleutel is ondertekend. */
    fun download(release: AppRelease, target: File, onProgress: (Float) -> Unit) = open(release.url) { connection ->
        if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
        val total = connection.contentLengthLong.takeIf { it > 0 } ?: release.size
        connection.inputStream.use { input ->
            target.outputStream().use { output ->
                val buffer = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (Thread.interrupted()) throw InterruptedException()
                    output.write(buffer, 0, count)
                    done += count
                    if (total > 0) onProgress((done.toFloat() / total).coerceAtMost(1f))
                }
            }
        }
        if (release.sha256 != null && !release.sha256.equals(YtDlpRelease.sha256(target), ignoreCase = true)) {
            target.delete()
            throw IOException("Checksum van de update klopt niet")
        }
    }

    private inline fun <T> open(url: String, block: (HttpURLConnection) -> T): T {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        return try {
            block(connection)
        } finally {
            connection.disconnect()
        }
    }
}
