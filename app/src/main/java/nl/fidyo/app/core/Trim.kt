package nl.fidyo.app.core

/** Het stuk dat bewaard blijft, in hele seconden vanaf het begin. */
data class Trim(val start: Int, val end: Int) {
    val seconds: Int get() = end - start

    companion object {
        /** Null als het geen geldig stuk van een video van [duration] seconden is. */
        fun of(start: Int?, end: Int?, duration: Int): Trim? =
            if (start != null && end != null && start >= 0 && start < end && end <= duration) Trim(start, end) else null

        /** Leest 75, 1:15 en 1:02:03. Een punt of komma mag ook: niet elk cijfertoetsenbord heeft een dubbele punt. */
        fun parseTime(text: String): Int? {
            val parts = text.trim().split(':', '.', ',').map { it.toIntOrNull() ?: return null }
            if (parts.size > 3 || parts.any { it < 0 } || parts.drop(1).any { it > 59 }) return null
            return parts.fold(0L) { total, part -> total * 60 + part }.takeIf { it <= Int.MAX_VALUE }?.toInt()
        }
    }
}
