package nl.fidyo.app.core

object FileNames {
    private const val MAX_BYTES = 120
    private val forbidden = Regex("""[\\/:*?"<>|\p{Cntrl}]""")
    private val spaces = Regex("""\s+""")

    /** Maakt van een videotitel een bestandsnaam die op elk Android-toestel geldig is. */
    fun fromTitle(title: String, format: MediaFormat): String {
        val clean = title.replace(forbidden, " ").replace(spaces, " ").trim(' ', '.')
        val name = truncate(clean).trim(' ', '.').ifEmpty { "FIDYO" }
        return "$name.${format.extension}"
    }

    /** Bestandssystemen tellen bytes, geen tekens: een emoji is er vier. */
    private fun truncate(text: String): String {
        val result = StringBuilder()
        var bytes = 0
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val part = String(Character.toChars(codePoint))
            bytes += part.toByteArray().size
            if (bytes > MAX_BYTES) break
            result.append(part)
            index += part.length
        }
        return result.toString()
    }
}
