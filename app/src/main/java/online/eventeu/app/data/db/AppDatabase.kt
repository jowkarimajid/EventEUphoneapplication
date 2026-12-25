package online.eventeu.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ListingEntity::class, SyncStateEntity::class, TranslationEntity::class, ReferenceEntity::class, OutboxEntity::class],
    version = 5, // 5: whole countries, local search, listings waiting to be sent
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listings(): ListingDao
    abstract fun syncState(): SyncStateDao
    abstract fun translations(): TranslationDao
    abstract fun reference(): ReferenceDao
    abstract fun outbox(): OutboxDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE listings ADD COLUMN eventFormat TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN minimumAge INTEGER")
                db.execSQL("ALTER TABLE listings ADD COLUMN ageRestrictionNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN indoorOutdoor TEXT NOT NULL DEFAULT 'unknown'")
                db.execSQL("ALTER TABLE listings ADD COLUMN parkingAvailable INTEGER")
                db.execSQL("ALTER TABLE listings ADD COLUMN wheelchairAccessible INTEGER")
                db.execSQL("ALTER TABLE listings ADD COLUMN publicTransportInfo TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN venueFacilities TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN doorTime INTEGER")
                db.execSQL("ALTER TABLE listings ADD COLUMN salesStatus TEXT NOT NULL DEFAULT 'unknown'")
                db.execSQL("ALTER TABLE listings ADD COLUMN refundPolicy TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN contactEmail TEXT")
                db.execSQL("ALTER TABLE listings ADD COLUMN contactPhone TEXT")
                db.execSQL("ALTER TABLE listings ADD COLUMN contactWhatsApp TEXT")
                db.execSQL("ALTER TABLE listings ADD COLUMN remoteImageUrl TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN remoteImageAltText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN remoteImageCaption TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN imageAltText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN imageCaption TEXT NOT NULL DEFAULT ''")
            }
        }

        internal val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE listings ADD COLUMN regionName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN districtName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN neighborhood TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN streetName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN streetType TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN streetNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN buildingName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN blockName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN entrance TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN floorNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN unitNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN postalCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN poBox TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN landmark TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN landmarkDetails TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN directions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN accessInstructions TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN addressNotes TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN formattedAddress TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN addressLanguage TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN plusCode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN what3wordsAddress TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * Earlier versions could hold a single city and had no search text, so the country is
         * downloaded once more. What is there stays readable and searchable until then.
         */
        internal val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE listings ADD COLUMN searchText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE listings ADD COLUMN syncRun INTEGER NOT NULL DEFAULT 0")
                db.query(
                    "SELECT id, title, cityName, categoryName, subcategoryName, customSubcategoryName, organizerName, locationName, " +
                        "tags, address, regionName, districtName, description FROM listings",
                ).use { row ->
                    while (row.moveToNext()) {
                        val text = (1 until row.columnCount).mapNotNull { row.getString(it) }.joinToString("\n")
                        db.execSQL("UPDATE listings SET searchText = ? WHERE id = ?", arrayOf<Any>(foldForSearch(text), row.getString(0)))
                    }
                }
                db.execSQL("DROP TABLE sync_state")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS sync_state (`countryCode` TEXT NOT NULL, `cursor` INTEGER, `bootstrapComplete` INTEGER NOT NULL, " +
                        "`lastSyncedAt` INTEGER NOT NULL, `pageToken` TEXT, `run` INTEGER NOT NULL, `downloaded` INTEGER NOT NULL, " +
                        "`total` INTEGER NOT NULL, PRIMARY KEY(`countryCode`))",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS outbox (`id` TEXT NOT NULL, `userId` TEXT NOT NULL, `listingId` TEXT, `inputJson` TEXT NOT NULL, " +
                        "`imagePath` TEXT, `countryName` TEXT NOT NULL, `cityName` TEXT NOT NULL, `categoryName` TEXT NOT NULL, `rejection` TEXT, " +
                        "`rejectedFields` TEXT, `attempted` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))",
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "eventeu.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
