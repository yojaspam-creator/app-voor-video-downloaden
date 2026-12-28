package nl.fidyo.app.core

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

/** Eén video of foto uit een afspeellijst of bericht. */
data class CollectionItem(
    val url: String,
    /** Plek binnen het bericht op [url], vanaf 1. Null als het item een eigen adres heeft. */
    val index: Int?,
    val title: String,
    val uploader: String?,
    val durationSeconds: Int?,
    val thumbnailUrl: String?,
    val isPhoto: Boolean = false,
)

data class MediaCollection(
    val title: String,
    val uploader: String?,
    val items: List<CollectionItem>,
    /** Hoeveel er in totaal zijn; meer dan [items] als de lijst heel lang is. */
    val total: Int,
    /** Gevuld als de link toch naar één gewone video gaat. */
    val single: MediaInfo? = null,
)

object CollectionParser {
    private val json = Json { ignoreUnknownKeys = true }

    /** YouTube noemt deze nog wel in de lijst, maar ze zijn niet op te halen. */
    private val hidden = setOf("[Private video]", "[Deleted video]")

    fun parse(output: String, url: String): MediaCollection {
        val line = output.lineSequence().firstOrNull { it.trimStart().startsWith("{") }
            ?: throw FidyoException(FidyoError.NO_VIDEO, "Geen gegevens in de uitvoer")
        val root = try {
            json.parseToJsonElement(line) as JsonObject
        } catch (e: Exception) {
            throw FidyoException(FidyoError.OUTDATED, "Gegevens niet leesbaar", e)
        }
        val isList = root.text("_type") == "playlist"
        val entries = if (isList) (root["entries"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>() else listOf(root)
        val only = entries.singleOrNull()
        if (only != null && only.hasVideo()) {
            val info = MediaInfoParser.parse(only)
            return MediaCollection(info.title, info.uploader, emptyList(), 1, info)
        }
        val items = entries.mapIndexedNotNull { position, entry -> item(entry, position + 1, url, entries.size) }
        if (items.isEmpty()) throw FidyoException(FidyoError.NO_VIDEO, "Lege lijst")
        return MediaCollection(
            title = MediaInfoParser.title(root),
            uploader = MediaInfoParser.uploader(root),
            items = items,
            total = maxOf(items.size, root.number("playlist_count")?.toInt() ?: 0),
        )
    }

    private fun item(entry: JsonObject, position: Int, url: String, count: Int): CollectionItem? {
        val own = entry.text("url")?.takeIf { entry.text("_type") in setOf("url", "url_transparent") }
        val photo = own == null && !entry.hasVideo()
        val thumbnail = entry.text("thumbnail") ?: thumbnails(entry).lastOrNull()
        if (entry.text("title") in hidden || photo && thumbnail == null) return null
        val title = MediaInfoParser.title(entry)
        return CollectionItem(
            url = own ?: url,
            index = if (own == null) position else null,
            // Alle delen van een bericht hebben dezelfde titel.
            title = if (own == null && count > 1) "$title ($position)" else title,
            uploader = MediaInfoParser.uploader(entry),
            durationSeconds = entry.number("duration")?.toInt()?.takeIf { it > 0 },
            thumbnailUrl = thumbnail,
            isPhoto = photo,
        )
    }

    private fun JsonObject.hasVideo() = (this["formats"] as? JsonArray).orEmpty().isNotEmpty()

    private fun thumbnails(entry: JsonObject) =
        (entry["thumbnails"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonObject)?.text("url") }

    private fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
    private fun JsonObject.number(key: String) = (this[key] as? JsonPrimitive)?.doubleOrNull
}
