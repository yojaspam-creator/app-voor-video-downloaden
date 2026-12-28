package nl.fidyo.app.core

/** Het stuk dat bewaard blijft, in milliseconden vanaf het begin. De app kiest in tienden van seconden. */
data class Trim(val startMs: Int, val endMs: Int) {
    val lengthMs: Int get() = endMs - startMs

    companion object {
        const val MINIMUM_MS = 500

        /** Null als het geen geldig stuk van een video van [durationMs] is. */
        fun of(startMs: Int?, endMs: Int?, durationMs: Int): Trim? =
            if (startMs != null && endMs != null && startMs >= 0 && endMs - startMs >= MINIMUM_MS && endMs <= durationMs) {
                Trim(startMs, endMs)
            } else {
                null
            }

        private val tenths = Regex("""(.*\d)[.,](\d)""")

        /**
         * Leest 75, 1:15, 1:02:03 en 1:15,3. Een punt of komma mag ook als scheiding: niet elk
         * cijfertoetsenbord heeft een dubbele punt. Eén los cijfer achteraan is een tiende seconde.
         */
        fun parseTime(text: String): Int? {
            val clean = text.trim()
            val match = tenths.matchEntire(clean)
            val parts = (match?.groupValues?.get(1) ?: clean).split(':', '.', ',').map { it.toIntOrNull() ?: return null }
            if (parts.size > 3 || parts.any { it < 0 } || parts.drop(1).any { it > 59 }) return null
            val seconds = parts.fold(0L) { total, part -> total * 60 + part }
            val tenth = match?.groupValues?.get(2)?.toInt() ?: 0
            return (seconds * 1000 + tenth * 100).takeIf { it <= Int.MAX_VALUE }?.toInt()
        }
    }
}
