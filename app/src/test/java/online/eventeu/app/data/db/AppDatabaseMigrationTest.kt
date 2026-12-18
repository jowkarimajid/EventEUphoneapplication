package online.eventeu.app.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {
    @Test
    fun migration3To4_preservesExistingListingAndAddsAddressDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name("migration-3-4-test")
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE listings (
                            id TEXT NOT NULL PRIMARY KEY,
                            title TEXT NOT NULL,
                            address TEXT NOT NULL
                        )
                        """.trimIndent(),
                    )
                    db.execSQL(
                        "INSERT INTO listings (id, title, address) VALUES ('legacy-1', 'Legacy event', 'Old address')",
                    )
                }

                override fun onUpgrade(
                    db: androidx.sqlite.db.SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        val database = helper.writableDatabase

        AppDatabase.MIGRATION_3_4.migrate(database)

        database.query(
            "SELECT title, address, neighborhood, landmark, formattedAddress FROM listings WHERE id = 'legacy-1'",
        ).use { cursor ->
            check(cursor.moveToFirst()) { "The pre-migration listing was lost" }
            assertEquals("Legacy event", cursor.getString(0))
            assertEquals("Old address", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
            assertEquals("", cursor.getString(4))
        }

        helper.close()
        context.deleteDatabase("migration-3-4-test")
    }
}
