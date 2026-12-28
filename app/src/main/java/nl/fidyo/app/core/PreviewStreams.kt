package nl.fidyo.app.core

data class Stream(val url: String, val headers: Map<String, String> = emptyMap())

/** Een lichte versie om vooraf te bekijken. [audio] ontbreekt als het geluid al bij het beeld zit. */
data class PreviewStreams(val video: Stream, val audio: Stream? = null) {
    companion object {
        private const val HEIGHT = 480

        /** Null als de site geen los bestand aanbiedt dat direct is af te spelen. */
        fun of(formats: List<FormatInfo>): PreviewStreams? {
            val playable = formats.filter { it.stream != null }
            // Zo dicht mogelijk bij 480p en bij voorkeur H.264: dat start snel en speelt overal.
            val light = compareBy<FormatInfo>({ !it.isH264 }, { kotlin.math.abs((it.height ?: 0) - HEIGHT) }, { it.bytes })
            playable.filter { it.videoCodec != null && it.audioCodec != null }.minWithOrNull(light)
                ?.let { return PreviewStreams(it.stream!!) }
            val video = playable.filter { it.videoCodec != null }.minWithOrNull(light) ?: return null
            val audio = playable.filter { it.videoCodec == null && it.audioCodec != null }
                .minWithOrNull(compareBy({ !it.audioCodec!!.startsWith("mp4a") }, { it.bytes }))
            return PreviewStreams(video.stream!!, audio?.stream)
        }

        /** yt-dlp levert cookies met hun kenmerken erbij; een server verwacht alleen naam en waarde. */
        fun cookieHeader(cookies: String): String = cookies.split(';').map { it.trim() }
            .filter { it.contains('=') && it.substringBefore('=').lowercase() !in cookieAttributes }
            .joinToString("; ")

        private val cookieAttributes = setOf("domain", "path", "expires", "max-age", "version", "samesite")
    }
}
