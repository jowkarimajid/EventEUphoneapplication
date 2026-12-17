package online.eventeu.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ListingEntity::class, SyncStateEntity::class, TranslationEntity::class, ReferenceEntity::class],
    version = 4, // 4: structured venue address fields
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

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val columns = listOf(
                    "regionName", "districtName", "wellKnownPlace", "streetType", "streetName", "streetNumber",
                    "buildingName", "blockTower", "entranceGate", "floor", "unitSuite", "postalCode", "poBox",
                    "nearbyLandmark", "landmarkDetails", "writtenDirections", "accessInstructions", "addressNotes",
                    "plusCode", "what3wordsAddress",
                )
                columns.forEach { column -> db.execSQL("ALTER TABLE listings ADD COLUMN $column TEXT NOT NULL DEFAULT ''") }
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "eventeu.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
