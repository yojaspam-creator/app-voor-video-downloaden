package nl.fidyo.app.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

data class MediaInfo(
    val title: String,
    val uploader: String?,
    val durationSeconds: Int?,
    val thumbnailUrl: String?,
    val isLive: Boolean,
    /** Beschikbare beeldhoogtes (korte zijde), van hoog naar laag. Leeg als er geen beeld is. */
    val heights: List<Int>,
    val isPortrait: Boolean = false,
) {
    /** Kwaliteiten die zin hebben: 1080p tonen heeft geen nut als de video maar 720p is. */
    fun usefulQualities(): List<VideoQuality> {
        val best = heights.firstOrNull() ?: return listOf(VideoQuality.BEST)
        return VideoQuality.entries.filter { it.maxHeight == null || it.maxHeight <= best }
    }

    /** De voorkeur van de gebruiker, of het hoogste dat deze video wel heeft. */
    fun closestQuality(preferred: VideoQuality): VideoQuality {
        val useful = usefulQualities()
        return if (preferred in useful) preferred else useful.firstOrNull { it.maxHeight != null } ?: VideoQuality.BEST
    }
}

object MediaInfoParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(output: String): MediaInfo {
        val line = output.lineSequence().firstOrNull { it.trimStart().startsWith("{") }
            ?: throw FidyoException(FidyoError.NO_VIDEO, "Geen videogegevens in de uitvoer")
        val root = try {
            json.parseToJsonElement(line) as JsonObject
        } catch (e: Exception) {
            throw FidyoException(FidyoError.OUTDATED, "Videogegevens niet leesbaar", e)
        }
        val sizes = (root["formats"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()
            .filter { it.text("vcodec") != "none" }
            .map { it.number("width")?.toInt() to it.number("height")?.toInt() }
        return MediaInfo(
            title = root.text("title") ?: root.text("id") ?: "Video",
            uploader = root.text("channel") ?: root.text("uploader") ?: root.text("creator"),
            durationSeconds = root.number("duration")?.toInt()?.takeIf { it > 0 },
            thumbnailUrl = root.text("thumbnail"),
            isLive = root.text("live_status") in setOf("is_live", "is_upcoming"),
            heights = sizes.mapNotNull { (width, height) -> listOfNotNull(width, height).minOrNull() }
                .filter { it > 0 }
                .distinct()
                .sortedDescending(),
            isPortrait = sizes.any { (width, height) -> width != null && height != null && height > width },
        )
    }

    private fun JsonObject.text(key: String) =
        (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }

    private fun JsonObject.number(key: String) = (this[key] as? JsonPrimitive)?.doubleOrNull
}
