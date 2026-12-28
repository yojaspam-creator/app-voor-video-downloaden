package nl.fidyo.app.core

import java.net.URI

sealed interface LinkResult {
    data class Valid(
        val url: String,
        val platform: Platform,
        /** Er kunnen meerdere video's achter zitten: een afspeellijst of een bericht. */
        val several: Boolean = false,
    ) : LinkResult
    data class Invalid(val error: FidyoError) : LinkResult
}

/**
 * Haalt een bruikbare videolink uit ingevoerde of gedeelde tekst. Apps delen vaak een hele zin
 * met de link ergens erin, dus alle links in de tekst worden bekeken.
 */
object LinkParser {
    private val urlPattern =
        Regex("""(https?://)?((?:[a-z0-9-]+\.)+[a-z]{2,})(?::\d+)?(/[^\s<>"']*)?""", RegexOption.IGNORE_CASE)
    private val youtubeId = Regex("[A-Za-z0-9_-]{11}")
    private val idSegment = Regex("[A-Za-z0-9_.-]+")

    fun parse(text: String): LinkResult {
        var firstError: FidyoError? = null
        for (match in urlPattern.findAll(text)) {
            val hasScheme = match.groupValues[1].isNotEmpty()
            val raw = match.value.trimEnd('.', ',', ';', ':', '!', ')', ']', '}')
            val uri = runCatching { URI(if (hasScheme) raw else "https://$raw") }.getOrNull() ?: continue
            when (val result = classify(uri)) {
                is LinkResult.Valid -> return result
                is LinkResult.Invalid -> {
                    val isRealLink = hasScheme || result.error != FidyoError.UNSUPPORTED_SITE ||
                        match.groupValues[3].isNotEmpty()
                    if (firstError == null && isRealLink) firstError = result.error
                }
            }
        }
        return LinkResult.Invalid(firstError ?: FidyoError.INVALID_LINK)
    }

    private fun classify(uri: URI): LinkResult {
        val host = uri.host?.lowercase() ?: return LinkResult.Invalid(FidyoError.INVALID_LINK)
        val segments = uri.path.orEmpty().split('/').filter { it.isNotEmpty() }
        return when {
            host.isDomain("youtube.com") || host.isDomain("youtube-nocookie.com") ->
                youtube(youtubeIdFrom(uri, segments), listFrom(uri), segments.firstOrNull() == "playlist")
            host.isDomain("youtu.be") -> youtube(segments.firstOrNull())
            host.isDomain("tiktok.com") -> tiktok(host, segments)
            host.isDomain("instagram.com") -> instagram(segments)
            else -> LinkResult.Invalid(FidyoError.UNSUPPORTED_SITE)
        }
    }

    private fun youtubeIdFrom(uri: URI, segments: List<String>): String? = when (segments.firstOrNull()) {
        "watch" -> uri.rawQuery.orEmpty().split('&').firstOrNull { it.startsWith("v=") }?.removePrefix("v=")
        "shorts", "live", "embed", "v" -> segments.getOrNull(1)
        else -> null
    }

    /** Mixen (RD), Later bekijken (WL) en Vind ik leuk (LL) zijn eindeloos of alleen voor jezelf. */
    private fun listFrom(uri: URI): String? = uri.rawQuery.orEmpty().split('&')
        .firstOrNull { it.startsWith("list=") }?.removePrefix("list=")
        ?.takeIf { idSegment.matches(it) && !it.startsWith("RD") && it !in setOf("WL", "LL") }

    /** De afspeellijst waarin de video van deze link is geopend. */
    fun playlistOf(url: String): String? = runCatching { URI(url) }.getOrNull()
        ?.takeIf { it.host?.isDomain("youtube.com") == true && it.path == "/watch" }
        ?.let(::listFrom)?.let(::playlistUrl)

    private fun playlistUrl(list: String) = "https://www.youtube.com/playlist?list=$list"

    private fun youtube(id: String?, list: String? = null, isPlaylist: Boolean = false): LinkResult =
        if (isPlaylist && list != null) {
            LinkResult.Valid(playlistUrl(list), Platform.YOUTUBE, several = true)
        } else if (id != null && youtubeId.matches(id)) {
            val rest = list?.let { "&list=$it" }.orEmpty()
            LinkResult.Valid("https://www.youtube.com/watch?v=$id$rest", Platform.YOUTUBE)
        } else {
            LinkResult.Invalid(FidyoError.NOT_A_SINGLE_VIDEO)
        }

    private fun tiktok(host: String, segments: List<String>): LinkResult {
        val path = when {
            host == "vm.tiktok.com" || host == "vt.tiktok.com" -> segments.take(1)
            segments.firstOrNull() == "t" && segments.size >= 2 -> segments.take(2)
            segments.size >= 3 && segments[0].startsWith("@") && segments[1] in setOf("video", "photo") ->
                segments.take(3)
            else -> emptyList()
        }
        if (path.isEmpty() || !path.all { idSegment.matches(it.removePrefix("@")) || it == "@" }) {
            return LinkResult.Invalid(FidyoError.NOT_A_SINGLE_VIDEO)
        }
        val cleanHost = if (host.startsWith("v")) host else "www.tiktok.com"
        return LinkResult.Valid("https://$cleanHost/${path.joinToString("/")}", Platform.TIKTOK)
    }

    private fun instagram(segments: List<String>): LinkResult {
        // Zowel /reel/ID als /gebruiker/reel/ID en /share/reel/ID komen voor.
        val index = segments.indexOfFirst { it in setOf("reel", "reels", "p", "tv", "share", "stories") }
        val path = if (index in 0..1) segments.drop(index) else emptyList()
        if (path.size < 2 || !path.all(idSegment::matches)) {
            return LinkResult.Invalid(FidyoError.NOT_A_SINGLE_VIDEO)
        }
        val several = path.none { it in setOf("reel", "reels", "tv") }
        return LinkResult.Valid("https://www.instagram.com/${path.take(3).joinToString("/")}/", Platform.INSTAGRAM, several)
    }

    /** Exacte domeincontrole, zodat bijvoorbeeld "nep-youtube.com" niet wordt geaccepteerd. */
    private fun String.isDomain(domain: String) = this == domain || endsWith(".$domain")
}
