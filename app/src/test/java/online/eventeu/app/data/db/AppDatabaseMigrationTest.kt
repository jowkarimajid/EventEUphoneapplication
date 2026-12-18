package online.eventeu.app.data.db

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Exercises the production 3 -> 4 migration against the complete Room v3 schema snapshot.
 * The v3 table definitions, indexes, and Room identity metadata below are generated from
 * app/schemas/online.eventeu.app.data.db.AppDatabase/3.json.
 */
@RunWith(RobolectricTestRunner::class)
class AppDatabaseMigrationTest {
    @Test
    fun migration3To4_preservesExistingListingAndAddsAddressDefaults() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "migration-3-4-test"
        val configuration = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(databaseName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                                db.execSQL(
                                    """
                                    CREATE TABLE IF NOT EXISTS listings (`id` TEXT NOT NULL, `slug` TEXT NOT NULL, `creatorType` TEXT NOT NULL, `lifecycle` TEXT NOT NULL, `listingType` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `subcategoryName` TEXT, `customSubcategoryName` TEXT, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `languageCode` TEXT NOT NULL, `countryCode` TEXT NOT NULL, `countryName` TEXT NOT NULL, `cityId` TEXT, `cityName` TEXT, `locationName` TEXT NOT NULL, `address` TEXT NOT NULL, `latitude` REAL, `longitude` REAL, `startAt` INTEGER, `endAt` INTEGER, `timezone` TEXT NOT NULL, `attendanceType` TEXT NOT NULL, `admissionType` TEXT NOT NULL, `websiteUrl` TEXT, `registrationUrl` TEXT, `ticketUrl` TEXT, `organizerName` TEXT, `publisherName` TEXT NOT NULL, `imageUrl` TEXT, `imageWidth` INTEGER NOT NULL, `imageHeight` INTEGER NOT NULL, `tags` TEXT NOT NULL, `expiresAt` INTEGER, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `occurrenceId` TEXT, `synced` INTEGER NOT NULL, `cachedAt` INTEGER NOT NULL, `publisherId` TEXT, `eventFormat` TEXT NOT NULL DEFAULT '', `minimumAge` INTEGER, `ageRestrictionNote` TEXT NOT NULL DEFAULT '', `indoorOutdoor` TEXT NOT NULL DEFAULT 'unknown', `parkingAvailable` INTEGER, `wheelchairAccessible` INTEGER, `publicTransportInfo` TEXT NOT NULL DEFAULT '', `venueFacilities` TEXT NOT NULL DEFAULT '', `doorTime` INTEGER, `salesStatus` TEXT NOT NULL DEFAULT 'unknown', `refundPolicy` TEXT NOT NULL DEFAULT '', `contactEmail` TEXT, `contactPhone` TEXT, `contactWhatsApp` TEXT, `remoteImageUrl` TEXT NOT NULL DEFAULT '', `remoteImageAltText` TEXT NOT NULL DEFAULT '', `remoteImageCaption` TEXT NOT NULL DEFAULT '', `imageAltText` TEXT NOT NULL DEFAULT '', `imageCaption` TEXT NOT NULL DEFAULT '', PRIMARY KEY(`id`))
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE INDEX IF NOT EXISTS `index_listings_countryCode_startAt` ON listings (`countryCode`, `startAt`)
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE INDEX IF NOT EXISTS `index_listings_countryCode_cityId` ON listings (`countryCode`, `cityId`)
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE INDEX IF NOT EXISTS `index_listings_expiresAt` ON listings (`expiresAt`)
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE INDEX IF NOT EXISTS `index_listings_categoryId` ON listings (`categoryId`)
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE TABLE IF NOT EXISTS sync_state (`countryCode` TEXT NOT NULL, `cityId` TEXT, `cursor` INTEGER, `bootstrapComplete` INTEGER NOT NULL, `lastSyncedAt` INTEGER NOT NULL, PRIMARY KEY(`countryCode`))
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE TABLE IF NOT EXISTS translations (`listingId` TEXT NOT NULL, `targetLanguage` TEXT NOT NULL, `sourceLanguage` TEXT NOT NULL, `sourceUpdatedAt` INTEGER NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, PRIMARY KEY(`listingId`, `targetLanguage`))
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE TABLE IF NOT EXISTS reference_cache (`key` TEXT NOT NULL, `json` TEXT NOT NULL, `fetchedAt` INTEGER NOT NULL, PRIMARY KEY(`key`))
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'e06215ed548b9a56f07936ff155aa999')
                                    """.trimIndent(),
                                )
                    
                                db.execSQL(
                                    """
                                    INSERT INTO listings (`id`, `slug`, `creatorType`, `lifecycle`, `listingType`, `categoryId`, `categoryName`, `title`, `description`, `languageCode`, `countryCode`, `countryName`, `locationName`, `address`, `timezone`, `attendanceType`, `admissionType`, `publisherName`, `imageWidth`, `imageHeight`, `tags`, `createdAt`, `updatedAt`, `synced`, `cachedAt`) VALUES ('legacy-1', 'legacy-slug', 'legacy-creatorType', 'legacy-lifecycle', 'legacy-listingType', 'legacy-categoryId', 'legacy-categoryName', 'legacy-title', 'legacy-description', 'legacy-languageCode', 'legacy-countryCode', 'legacy-countryName', 'legacy-locationName', 'legacy-address', 'legacy-timezone', 'legacy-attendanceType', 'legacy-admissionType', 'legacy-publisherName', 1, 1, 'legacy-tags', 1, 1, 1, 1)
                                    """.trimIndent(),
                                )
                }

                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    oldVersion: Int,
                    newVersion: Int,
                ) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(configuration)
        try {
            val database = helper.writableDatabase
            assertEquals(3, database.version)

            AppDatabase.MIGRATION_3_4.migrate(database)

            assertEquals(3, database.version) // Migration is invoked directly; Room updates this on open.
            database.query(
                "SELECT `title`, `address`, `regionName`, `districtName`, `neighborhood`, `streetName`, `streetType`, `streetNumber`, `buildingName`, `blockName`, `entrance`, `floorNumber`, `unitNumber`, `postalCode`, `poBox`, `landmark`, `landmarkDetails`, `directions`, `accessInstructions`, `addressNotes`, `formattedAddress`, `addressLanguage`, `plusCode`, `what3wordsAddress` FROM listings WHERE id = 'legacy-1'",
            ).use { cursor ->
                check(cursor.moveToFirst()) { "The pre-migration listing was lost" }
            assertEquals("legacy-title", cursor.getString(0))
            assertEquals("legacy-address", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals("", cursor.getString(3))
            assertEquals("", cursor.getString(4))
            assertEquals("", cursor.getString(5))
            assertEquals("", cursor.getString(6))
            assertEquals("", cursor.getString(7))
            assertEquals("", cursor.getString(8))
            assertEquals("", cursor.getString(9))
            assertEquals("", cursor.getString(10))
            assertEquals("", cursor.getString(11))
            assertEquals("", cursor.getString(12))
            assertEquals("", cursor.getString(13))
            assertEquals("", cursor.getString(14))
            assertEquals("", cursor.getString(15))
            assertEquals("", cursor.getString(16))
            assertEquals("", cursor.getString(17))
            assertEquals("", cursor.getString(18))
            assertEquals("", cursor.getString(19))
            assertEquals("", cursor.getString(20))
            assertEquals("", cursor.getString(21))
            assertEquals("", cursor.getString(22))
            assertEquals("", cursor.getString(23))
            }

            val migratedColumns = mutableSetOf<String>()
            database.query("PRAGMA table_info(listings)").use { cursor ->
                while (cursor.moveToNext()) migratedColumns += cursor.getString(1)
            }
            assertEquals(true, migratedColumns.containsAll(setOf("regionName","districtName","neighborhood","streetName","streetType","streetNumber","buildingName","blockName","entrance","floorNumber","unitNumber","postalCode","poBox","landmark","landmarkDetails","directions","accessInstructions","addressNotes","formattedAddress","addressLanguage","plusCode","what3wordsAddress")))
        } finally {
            helper.close()
            context.deleteDatabase(databaseName)
        }
    }
}
