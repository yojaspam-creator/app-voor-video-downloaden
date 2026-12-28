package nl.fidyo.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import nl.fidyo.app.core.Trim
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MigrationTest {
    /** Maakt de database zoals 0.4 en 0.5 die achterlieten. */
    @Test
    fun `geschiedenis van 0_5 blijft bewaard`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val schema = Json.parseToJsonElement(File("schemas/nl.fidyo.app.data.FidyoDatabase/2.json").readText())
            .jsonObject["database"]!!.jsonObject
        val table = schema["entities"]!!.jsonArray.single().jsonObject
        val file = context.getDatabasePath("fidyo.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            db.execSQL(table["createSql"]!!.jsonPrimitive.content.replace("\${TABLE_NAME}", "downloads"))
            schema["setupQueries"]!!.jsonArray.forEach { db.execSQL(it.jsonPrimitive.content) }
            db.execSQL(
                "INSERT INTO downloads (url, platform, title, format, videoQuality, audioBitrate, status, createdAt, " +
                    "trimStart, trimEnd) VALUES ('u', 'YOUTUBE', 'Oud', 'MP4', 'BEST', 'KBPS_320', 'DONE', 1, 5, 20)",
            )
            db.version = 2
        }
        val database = FidyoDatabase.create(context)
        val old = database.downloads().observeAll().first().single()
        assertEquals("Oud" to Trim(5_000, 20_000), old.title to old.options.trim)
        assertEquals(null, old.options.tags)
        database.close()
    }
}
