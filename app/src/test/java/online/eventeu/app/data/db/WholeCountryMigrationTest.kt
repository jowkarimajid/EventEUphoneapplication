package online.eventeu.app.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.Instant
import java.time.ZoneOffset

/** Opens a version 4 database, built from its exported schema, with the app's own database class. */
@RunWith(RobolectricTestRunner::class)
class WholeCountryMigrationTest {
    @Test
    fun `an installed app keeps its listings and downloads the whole country once`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val schema = Json.parseToJsonElement(File("schemas/online.eventeu.app.data.db.AppDatabase/4.json").readText())
            .jsonObject.getValue("database").jsonObject
        val path = context.getDatabasePath("eventeu.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
            for (entity in schema.getValue("entities").jsonArray.map { it.jsonObject }) {
                val table = entity.getValue("tableName").jsonPrimitive.content
                fun run(sql: String) = old.execSQL(sql.replace("\${TABLE_NAME}", table))
                run(entity.getValue("createSql").jsonPrimitive.content)
                entity["indices"]?.jsonArray?.forEach { run(it.jsonObject.getValue("createSql").jsonPrimitive.content) }
            }
            schema.getValue("setupQueries").jsonArray.forEach { old.execSQL(it.jsonPrimitive.content) }
            // Every required column of the listing, with a value that fits its type.
            val fields = schema.getValue("entities").jsonArray.map { it.jsonObject }
                .first { it.getValue("tableName").jsonPrimitive.content == "listings" }.getValue("fields").jsonArray.map { it.jsonObject }
                .filter { it["notNull"]?.jsonPrimitive?.content == "true" }
            val values = fields.associate { f ->
                val name = f.getValue("columnName").jsonPrimitive.content
                name to when {
                    f.getValue("affinity").jsonPrimitive.content != "TEXT" -> "1"
                    name == "title" -> "'Música Night'"
                    name == "countryCode" -> "'CY'"
                    else -> "'x'"
                }
            }
            old.execSQL("INSERT INTO listings (${values.keys.joinToString()}) VALUES (${values.values.joinToString()})")
            old.execSQL("INSERT INTO sync_state VALUES ('CY', 'nicosia', 5, 1, 9)")
            old.version = 4
        }

        val db = AppDatabase.create(context)
        try {
            // Room checks the migrated tables against its entities when it opens the file.
            val found = db.listings().query(DiscoverFilter(country = "CY", text = "MUSICA").toSql(Instant.EPOCH, ZoneOffset.UTC))
            assertEquals(listOf("Música Night"), found.map { it.title })
            assertTrue(db.syncState().all().isEmpty())
            assertTrue(db.outbox().all().isEmpty())
        } finally {
            db.close()
            context.deleteDatabase("eventeu.db")
        }
    }
}
