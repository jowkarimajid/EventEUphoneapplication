package online.eventeu.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ListingEntity::class, SyncStateEntity::class, TranslationEntity::class, ReferenceEntity::class],
    version = 4, // 4: cache structured venue address fields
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

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "eventeu.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
