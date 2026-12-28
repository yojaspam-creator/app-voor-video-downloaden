package nl.fidyo.app.engine

import java.io.File
import java.io.IOException

/**
 * Het uitvoerbare yt-dlp-bestand. Android kan de app op elk moment afsluiten, dus elke stap is een
 * ondeelbare hernoeming. Zolang [backup] bestaat, is een update niet afgerond.
 */
class YtDlpBinary(val file: File) {
    private val backup = File(file.path + ".vorige")
    private val incoming = File(file.path + ".nieuw")

    /** Zet na een onderbroken update de vorige versie terug. */
    fun recover() {
        incoming.delete()
        if (backup.exists()) rollback()
    }

    /** Neemt [staged] in gebruik. Sluit altijd af met [confirm] of [rollback]. */
    fun install(staged: File) {
        staged.copyTo(incoming, overwrite = true)
        move(file, backup)
        move(incoming, file)
    }

    fun confirm() {
        backup.delete()
    }

    fun rollback() = move(backup, file)

    private fun move(from: File, to: File) {
        if (!from.renameTo(to)) throw IOException("Hernoemen naar ${to.name} is mislukt")
    }
}
