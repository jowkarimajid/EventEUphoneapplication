package online.eventeu.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ListingEntity::class, SyncStateEntity::class, TranslationEntity::class, ReferenceEntity::class],
    version = 3, // 3: structured event detail fields
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listings(): ListingDao
    abstract fun syncState(): SyncStateDao
    abstract fun translations(): TranslationDao
    abstract fun reference(): ReferenceDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = listOf(
                    "eventFormat TEXT NOT NULL DEFAULT ''",
                    "minimumAge INTEGER",
                    "ageRestrictionNote TEXT NOT NULL DEFAULT ''",
                    "indoorOutdoor TEXT NOT NULL DEFAULT 'unknown'",
                    "parkingAvailable INTEGER",
                    "wheelchairAccessible INTEGER",
                    "publicTransportInfo TEXT NOT NULL DEFAULT ''",
                    "venueFacilities TEXT NOT NULL DEFAULT ''",
                    "doorTime INTEGER",
                    "salesStatus TEXT NOT NULL DEFAULT 'unknown'",
                    "refundPolicy TEXT NOT NULL DEFAULT ''",
                    "contactEmail TEXT NOT NULL DEFAULT ''",
                    "contactPhone TEXT NOT NULL DEFAULT ''",
                    "contactWhatsapp TEXT NOT NULL DEFAULT ''",
                    "remoteImageUrl TEXT",
                    "imageAltText TEXT NOT NULL DEFAULT ''",
                    "imageCaption TEXT NOT NULL DEFAULT ''",
                )
                columns.forEach { db.execSQL("ALTER TABLE listings ADD COLUMN $it") }
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "eventeu.db")
                .addMigrations(MIGRATION_2_3)
                // Local data is a cache of server data and can always be re-downloaded.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
