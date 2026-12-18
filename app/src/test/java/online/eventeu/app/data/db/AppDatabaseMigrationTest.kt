package online.eventeu.app.data.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {
    private val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory(),
    )

    @Test
    fun migration3To4_preservesExistingListingAndAddsAddressDefaults() {
        val databaseName = "migration-3-4-test"

        helper.createDatabase(databaseName, 3).apply {
            execSQL(
                """
                INSERT INTO listings (
                    id, slug, creatorType, lifecycle, listingType, categoryId, categoryName,
                    title, description, languageCode, countryCode, countryName, locationName,
                    address, timezone, attendanceType, admissionType, publisherName,
                    imageWidth, imageHeight, tags, createdAt, updatedAt, synced, cachedAt
                ) VALUES (
                    'legacy-1', 'legacy-event', 'user', 'active', 'event', 'music', 'Music',
                    'Legacy event', 'Existing description', 'en', 'CY', 'Cyprus', 'Old venue',
                    'Old address', 'Asia/Nicosia', 'in_person', 'free', 'Legacy publisher',
                    0, 0, '[]', 100, 200, 1, 300
                )
                """.trimIndent(),
            )
            close()
        }

        val migratedDb = helper.runMigrationsAndValidate(
            databaseName,
            4,
            true,
            AppDatabase.MIGRATION_3_4,
        )

        migratedDb.query(
            "SELECT title, address, neighborhood, landmark, formattedAddress FROM listings WHERE id = 'legacy-1'",
        ).use { cursor ->
            check(cursor.moveToFirst()) { "The pre-migration listing was lost" }
            assertEquals("Legacy event", cursor.getString(0))
            assertEquals("Old address", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
            assertEquals("", cursor.getString(4))
        }
        migratedDb.close()
    }
}
