package nl.fidyo.app.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow
import nl.fidyo.app.core.AudioBitrate
import nl.fidyo.app.core.DownloadOptions
import nl.fidyo.app.core.FidyoError
import nl.fidyo.app.core.MediaFormat
import nl.fidyo.app.core.Platform
import nl.fidyo.app.core.VideoQuality

enum class DownloadStatus { QUEUED, RUNNING, DONE, FAILED, CANCELLED }

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val platform: Platform,
    val title: String,
    val uploader: String?,
    val durationSeconds: Int?,
    val thumbnailUrl: String?,
    val format: MediaFormat,
    val videoQuality: VideoQuality,
    val audioBitrate: AudioBitrate,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val error: FidyoError? = null,
    val fileUri: String? = null,
    val fileSize: Long? = null,
    val createdAt: Long,
) {
    val options: DownloadOptions get() = DownloadOptions(format, videoQuality, audioBitrate)
    val isActive: Boolean get() = status == DownloadStatus.QUEUED || status == DownloadStatus.RUNNING
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE id = :id")
    fun observe(id: Long): Flow<DownloadEntity?>

    @Query("SELECT * FROM downloads WHERE id = :id")
    suspend fun byId(id: Long): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE status = 'QUEUED' ORDER BY createdAt, id LIMIT 1")
    suspend fun nextQueued(): DownloadEntity?

    @Query("SELECT COUNT(*) FROM downloads WHERE status = 'QUEUED'")
    suspend fun queuedCount(): Int

    @Insert
    suspend fun insert(download: DownloadEntity): Long

    @Query("UPDATE downloads SET status = :status, error = :error WHERE id = :id")
    suspend fun setStatus(id: Long, status: DownloadStatus, error: FidyoError? = null)

    /** Alleen als de download nog wacht; een lopende download wordt via de service gestopt. */
    @Query("UPDATE downloads SET status = 'CANCELLED' WHERE id = :id AND status = 'QUEUED'")
    suspend fun cancelQueued(id: Long): Int

    @Query("UPDATE downloads SET status = 'DONE', error = NULL, fileUri = :uri, fileSize = :size WHERE id = :id")
    suspend fun setDone(id: Long, uri: String, size: Long)

    @Query("UPDATE downloads SET status = 'QUEUED', error = NULL, createdAt = :time WHERE id = :id")
    suspend fun requeue(id: Long, time: Long)

    /** Downloads die liepen toen de app werd afgesloten, komen terug in de wachtrij. */
    @Query("UPDATE downloads SET status = 'QUEUED' WHERE status = 'RUNNING'")
    suspend fun requeueInterrupted()

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun delete(id: Long)
}

@Database(entities = [DownloadEntity::class], version = 1)
abstract class FidyoDatabase : RoomDatabase() {
    abstract fun downloads(): DownloadDao

    companion object {
        fun create(context: Context) =
            Room.databaseBuilder(context, FidyoDatabase::class.java, "fidyo.db").build()
    }
}
