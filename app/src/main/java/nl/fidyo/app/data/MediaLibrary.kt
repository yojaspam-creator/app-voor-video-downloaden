package nl.fidyo.app.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import nl.fidyo.app.core.ErrorClassifier
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.FidyoException
import nl.fidyo.app.core.FileNames
import nl.fidyo.app.core.MediaFormat

data class SavedMedia(val uri: Uri, val size: Long)

interface MediaStorage {
    /** Tot en met Android 9 is toestemming nodig om in de map Download te schrijven. */
    val needsStoragePermission: Boolean

    suspend fun save(source: File, title: String, format: MediaFormat): SavedMedia

    /** False als het bestand niet van deze installatie is en Android verwijderen weigert. */
    suspend fun delete(uri: Uri): Boolean
}

/** Zet voltooide downloads in Download/FIDYO, waar galerij en muziekspeler ze vinden. */
class MediaLibrary(private val context: Context) : MediaStorage {

    override val needsStoragePermission: Boolean
        get() = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q && ContextCompat.checkSelfPermission(
            context, Manifest.permission.WRITE_EXTERNAL_STORAGE,
        ) != PackageManager.PERMISSION_GRANTED

    override suspend fun save(source: File, title: String, format: MediaFormat): SavedMedia = withContext(Dispatchers.IO) {
        if (needsStoragePermission) throw FidyoException(FidyoError.STORAGE_PERMISSION)
        val name = FileNames.fromTitle(title, format)
        val size = source.length()
        val uri = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveWithMediaStore(source, name, format)
            } else {
                saveToFolder(source, name, format)
            }
        } catch (e: IOException) {
            val noSpace = ErrorClassifier.classify(e.message.orEmpty()) == FidyoError.NO_SPACE
            throw FidyoException(if (noSpace) FidyoError.NO_SPACE else FidyoError.SAVE_FAILED, e.message, e)
        } catch (e: RuntimeException) {
            // MediaStore meldt problemen per fabrikant met verschillende RuntimeExceptions.
            throw FidyoException(FidyoError.SAVE_FAILED, e.message, e)
        }
        SavedMedia(uri, size)
    }

    fun exists(uri: Uri): Boolean = try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
    } catch (_: Exception) {
        false
    }

    override suspend fun delete(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.delete(uri, null, null)
            true
        } catch (_: RuntimeException) {
            false
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun saveWithMediaStore(source: File, name: String, format: MediaFormat): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, format.mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/${format.folder}")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("MediaStore gaf geen locatie terug")
        try {
            resolver.openOutputStream(uri)?.use { output -> source.inputStream().use { it.copyTo(output) } }
                ?: throw IOException("Bestand kon niet worden geopend")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }

    @Suppress("DEPRECATION")
    private suspend fun saveToFolder(source: File, name: String, format: MediaFormat): Uri {
        val downloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val folder = File(downloads, format.folder)
        if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Map kon niet worden gemaakt")
        val target = uniqueFile(folder, name)
        try {
            source.copyTo(target)
        } catch (e: IOException) {
            target.delete()
            throw e
        }
        return scan(target, format.mimeType)
            ?: throw IOException("Bestand kon niet aan de mediabibliotheek worden toegevoegd")
    }

    private suspend fun scan(file: File, mimeType: String): Uri? = suspendCancellableCoroutine { continuation ->
        MediaScannerConnection.scanFile(context, arrayOf(file.path), arrayOf(mimeType)) { _, uri ->
            if (continuation.isActive) continuation.resume(uri)
        }
    }

    private fun uniqueFile(folder: File, name: String): File {
        val base = name.substringBeforeLast('.')
        val extension = name.substringAfterLast('.')
        return generateSequence(0) { it + 1 }
            .map { File(folder, if (it == 0) name else "$base ($it).$extension") }
            .first { !it.exists() }
    }

    private val MediaFormat.folder get() = when (this) {
        MediaFormat.MP4 -> "FIDYO/Video"
        MediaFormat.MP3 -> "FIDYO/Audio"
        MediaFormat.JPG -> "FIDYO/Foto"
    }
}
