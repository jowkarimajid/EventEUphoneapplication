package online.eventeu.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Upsert
import androidx.sqlite.db.SupportSQLiteQuery
import kotlinx.coroutines.flow.Flow

@Dao
interface ListingDao {
    @RawQuery(observedEntities = [ListingEntity::class])
    fun observe(query: SupportSQLiteQuery): Flow<List<ListingEntity>>

    @RawQuery
    suspend fun query(query: SupportSQLiteQuery): List<ListingEntity>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observeById(id: String): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE id = :id")
    suspend fun byId(id: String): ListingEntity?

    @Upsert
    suspend fun upsert(items: List<ListingEntity>)

    @Query("DELETE FROM listings WHERE id IN (:ids)")
    suspend fun deleteIds(ids: List<String>)

    @RawQuery
    suspend fun markers(query: SupportSQLiteQuery): List<MarkerRow>

    @Query("SELECT id FROM listings WHERE synced = 1 AND countryCode = :country")
    suspend fun syncedIds(country: String): List<String>

    /** Rows an earlier download left behind and [run] no longer delivered. */
    @Query("DELETE FROM listings WHERE synced = 1 AND countryCode = :country AND syncRun != :run")
    suspend fun deleteOtherRuns(country: String, run: Long)

    @Query("DELETE FROM listings WHERE synced = 1 AND countryCode = :country")
    suspend fun deleteSyncedCountry(country: String)

    /** Offline expiry cleanup (spec §18.5): works without network. */
    @Query("DELETE FROM listings WHERE expiresAt IS NOT NULL AND expiresAt <= :now")
    suspend fun deleteExpired(now: Long): Int

    @Query("DELETE FROM listings WHERE synced = 0 AND cachedAt < :before")
    suspend fun deleteStaleCache(before: Long): Int

    @Query("SELECT COUNT(*) FROM listings WHERE synced = 1 AND countryCode = :country")
    fun observeSyncedCount(country: String): Flow<Int>
}

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE countryCode = :country")
    suspend fun get(country: String): SyncStateEntity?

    @Query("SELECT * FROM sync_state")
    suspend fun all(): List<SyncStateEntity>

    @Query("SELECT * FROM sync_state WHERE countryCode = :country")
    fun observe(country: String): Flow<SyncStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(state: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE countryCode = :country")
    suspend fun delete(country: String)
}

@Dao
interface OutboxDao {
    @Query("SELECT * FROM outbox WHERE userId = :userId ORDER BY createdAt DESC")
    fun observe(userId: String): Flow<List<OutboxEntity>>

    @Query("SELECT * FROM outbox")
    suspend fun all(): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE userId = :userId AND rejection IS NULL ORDER BY createdAt")
    suspend fun waiting(userId: String): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE id = :id")
    suspend fun byId(id: String): OutboxEntity?

    @Query("SELECT * FROM outbox WHERE listingId = :listingId")
    suspend fun byListing(listingId: String): OutboxEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entry: OutboxEntity)

    @Query("DELETE FROM outbox WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM outbox WHERE userId = :userId AND listingId = :listingId")
    suspend fun deleteByListing(userId: String, listingId: String)
}

@Dao
interface TranslationDao {
    @Query("SELECT * FROM translations WHERE listingId = :listingId AND targetLanguage = :target")
    suspend fun get(listingId: String, target: String): TranslationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(t: TranslationEntity)

    @Query("DELETE FROM translations WHERE listingId NOT IN (SELECT id FROM listings)")
    suspend fun deleteOrphans(): Int
}

@Dao
interface ReferenceDao {
    @Query("SELECT * FROM reference_cache WHERE `key` = :key")
    suspend fun get(key: String): ReferenceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(e: ReferenceEntity)

    @Query("DELETE FROM reference_cache WHERE `key` = :key")
    suspend fun delete(key: String)
}
