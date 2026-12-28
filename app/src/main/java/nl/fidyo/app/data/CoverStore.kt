package nl.fidyo.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Kopieën van zelfgekozen hoezen: het origineel kan weg zijn als de download aan de beurt is. */
class CoverStore(private val context: Context) {
    private val folder = context.noBackupFilesDir.resolve("hoezen")

    /** Null als de afbeelding niet te lezen is. */
    suspend fun copy(image: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(image).use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = max(1, Integer.highestOneBit(max(1, max(bounds.outWidth, bounds.outHeight) / MAX_SIZE)))
            }
            val bitmap = resolver.openInputStream(image).use { BitmapFactory.decodeStream(it, null, options) }!!
            folder.mkdirs()
            folder.resolve("${UUID.randomUUID()}.jpg").also { file ->
                file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            }.path
        }.getOrNull()
    }

    /** Ruimt hoezen op waar geen download meer naar verwijst. */
    fun keepOnly(paths: Set<String>) {
        folder.listFiles().orEmpty().filter { it.path !in paths }.forEach(File::delete)
    }

    private companion object {
        const val MAX_SIZE = 1000
    }
}
