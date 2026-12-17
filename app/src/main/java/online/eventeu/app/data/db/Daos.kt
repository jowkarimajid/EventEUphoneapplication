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

    @Query("DELETE FROM listings WHERE synced = 1 AND id NOT IN (SELECT listingId FROM listing_sync_scopes)")
    suspend fun deleteOrphanedSynced(): Int

    /** Legacy helper retained for tests and diagnostics. */
    @Query("SELECT id FROM listings WHERE synced = 1 AND countryCode = :country")
    suspend fun syncedIds(country: String): List<String>

    /** Offline expiry cleanup (spec §18): works without network. */
    @Query("DELETE FROM listings WHERE expiresAt IS NOT NULL AND expiresAt <= :now")
    suspend fun deleteExpired(now: Long): Int

    @Query("DELETE FROM listings WHERE synced = 0 AND cachedAt < :before")
    suspend fun deleteStaleCache(before: Long): Int

    @Query("SELECT COUNT(*) FROM listings WHERE synced = 1 AND countryCode = :country")
    fun observeSyncedCount(country: String): Flow<Int>
}

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE scopeKey = :scopeKey")
    suspend fun get(scopeKey: String): SyncStateEntity?

    @Query("SELECT * FROM sync_state")
    suspend fun all(): List<SyncStateEntity>

    @Query("SELECT * FROM sync_state WHERE scopeKey = :scopeKey")
    fun observe(scopeKey: String): Flow<SyncStateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(state: SyncStateEntity)

    @Query("DELETE FROM sync_state WHERE scopeKey = :scopeKey")
    suspend fun delete(scopeKey: String)
}

@Dao
interface ListingSyncScopeDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addAll(items: List<ListingSyncScopeEntity>)

    @Query("SELECT listingId FROM listing_sync_scopes WHERE scopeKey = :scopeKey")
    suspend fun idsForScope(scopeKey: String): List<String>

    @Query("DELETE FROM listing_sync_scopes WHERE scopeKey = :scopeKey AND listingId IN (:ids)")
    suspend fun remove(scopeKey: String, ids: List<String>)

    @Query("DELETE FROM listing_sync_scopes WHERE scopeKey = :scopeKey")
    suspend fun removeAll(scopeKey: String)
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
}
