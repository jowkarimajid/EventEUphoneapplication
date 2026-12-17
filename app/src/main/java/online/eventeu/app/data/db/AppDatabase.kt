package online.eventeu.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ListingEntity::class,
        SyncStateEntity::class,
        ListingSyncScopeEntity::class,
        TranslationEntity::class,
        ReferenceEntity::class,
    ],
    version = 4, // 4: independent retained offline scopes per country/city
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun listings(): ListingDao
    abstract fun syncState(): SyncStateDao
    abstract fun listingSyncScopes(): ListingSyncScopeDao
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
                db.execSQL("ALTER TABLE sync_state RENAME TO sync_state_v3")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS sync_state (
                        scopeKey TEXT NOT NULL PRIMARY KEY,
                        countryCode TEXT NOT NULL,
                        cityId TEXT,
                        cursor INTEGER,
                        bootstrapComplete INTEGER NOT NULL,
                        lastSyncedAt INTEGER NOT NULL
                    )""".trimIndent(),
                )
                db.execSQL(
                    """INSERT INTO sync_state (scopeKey, countryCode, cityId, cursor, bootstrapComplete, lastSyncedAt)
                        SELECT countryCode || ':' || COALESCE(cityId, '*'), countryCode, cityId, cursor, bootstrapComplete, lastSyncedAt
                        FROM sync_state_v3""".trimIndent(),
                )
                db.execSQL("DROP TABLE sync_state_v3")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sync_state_countryCode ON sync_state(countryCode)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS listing_sync_scopes (
                        listingId TEXT NOT NULL,
                        scopeKey TEXT NOT NULL,
                        PRIMARY KEY(listingId, scopeKey),
                        FOREIGN KEY(listingId) REFERENCES listings(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )""".trimIndent(),
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_listing_sync_scopes_scopeKey ON listing_sync_scopes(scopeKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_listing_sync_scopes_listingId ON listing_sync_scopes(listingId)")
                db.execSQL(
                    """INSERT OR IGNORE INTO listing_sync_scopes (listingId, scopeKey)
                        SELECT l.id, s.scopeKey
                        FROM listings l
                        JOIN sync_state s ON l.countryCode = s.countryCode AND (s.cityId IS NULL OR l.cityId = s.cityId)
                        WHERE l.synced = 1""".trimIndent(),
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "eventeu.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
