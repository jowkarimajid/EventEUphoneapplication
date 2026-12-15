package online.eventeu.app.data.sync

import androidx.room.withTransaction
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.db.toEntity

/** The part of the API the sync engine needs (lets tests supply a fake server). */
interface SyncRemote {
    suspend fun bootstrap(country: String, city: String?, pageToken: String?): BootstrapPageDto
    suspend fun changes(country: String, cursor: Long): ChangesDto
    fun absoluteUrl(path: String?): String?
}

class ApiSyncRemote(private val api: EventEuApi) : SyncRemote {
    override suspend fun bootstrap(country: String, city: String?, pageToken: String?) = api.bootstrap(country, city, pageToken)
    override suspend fun changes(country: String, cursor: Long) = api.changes(country, cursor)
    override fun absoluteUrl(path: String?) = api.absoluteUrl(path)
}

data class SyncResult(val bootstrapped: Boolean, val upserts: Int, val deletions: Int, val expiredRemoved: Int)

/**
 * Offline synchronisation (spec §18):
 *  - bootstrap is paginated and scoped to a country (optionally one city);
 *  - incremental sync downloads only changes after the stored cursor;
 *  - each batch is applied in one transaction together with its cursor, so the cursor never
 *    advances past changes that were not stored;
 *  - resync_required triggers a fresh bootstrap;
 *  - expired listings are removed locally even without network.
 */
class SyncEngine(
    private val db: AppDatabase,
    private val remote: SyncRemote,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val listings = db.listings()
    private val states = db.syncState()

    /** Sets the offline scope. Changing it discards the previous scope's synced data. */
    suspend fun setScope(country: String, cityId: String?) {
        val current = states.all()
        db.withTransaction {
            for (s in current) {
                if (s.countryCode != country || s.cityId != cityId) {
                    listings.deleteSyncedCountry(s.countryCode)
                    states.delete(s.countryCode)
                }
            }
            if (states.get(country) == null) {
                states.put(SyncStateEntity(country, cityId, cursor = null, bootstrapComplete = false, lastSyncedAt = 0))
            }
        }
    }

    suspend fun sync(country: String, maxBatches: Int = 50): SyncResult {
        // Expired rows are removed before (so they disappear even if the network fails) and after.
        val expiredBefore = cleanupExpired()
        val result = syncOnce(country, maxBatches)
        return result.copy(expiredRemoved = expiredBefore + cleanupExpired())
    }

    private suspend fun syncOnce(country: String, maxBatches: Int): SyncResult {
        val state = states.get(country) ?: SyncStateEntity(country, null, null, false, 0).also { states.put(it) }
        if (!state.bootstrapComplete || state.cursor == null) {
            val n = bootstrap(state)
            val inc = incremental(country, maxBatches)
            return SyncResult(true, n + inc.first, inc.second, 0)
        }
        val inc = incremental(country, maxBatches)
        return if (inc.third) {
            // Change history no longer covers our cursor: start over.
            val reset = state.copy(cursor = null, bootstrapComplete = false)
            states.put(reset)
            val n = bootstrap(reset)
            val again = incremental(country, maxBatches)
            SyncResult(true, n + again.first, again.second, 0)
        } else {
            SyncResult(false, inc.first, inc.second, 0)
        }
    }

    private suspend fun bootstrap(state: SyncStateEntity): Int {
        val country = state.countryCode
        val received = HashSet<String>()
        var token: String? = null
        var snapshot: Long? = null
        do {
            val page = remote.bootstrap(country, state.cityId, token)
            if (snapshot == null) snapshot = page.snapshotCursor
            val now = clock()
            listings.upsert(page.items.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl) })
            page.items.mapTo(received) { it.id }
            token = page.nextPageToken
        } while (page.hasMore && !token.isNullOrBlank())

        // Complete: drop local synced rows that are not in the snapshot and store the cursor atomically.
        db.withTransaction {
            val stale = listings.syncedIds(country).filterNot { it in received }
            stale.chunked(500).forEach { listings.deleteIds(it) }
            states.put(state.copy(cursor = snapshot ?: 0, bootstrapComplete = true, lastSyncedAt = clock()))
        }
        return received.size
    }

    /** Returns (upserts, deletions, resyncRequired). */
    private suspend fun incremental(country: String, maxBatches: Int): Triple<Int, Int, Boolean> {
        var ups = 0
        var dels = 0
        repeat(maxBatches) {
            val state = states.get(country) ?: return Triple(ups, dels, false)
            val cursor = state.cursor ?: return Triple(ups, dels, true)
            val ch = remote.changes(country, cursor)
            if (ch.resyncRequired) return Triple(ups, dels, true)
            val now = clock()
            val (inScope, outOfScope) = ch.upserts.partition { it.inScope(state) }
            db.withTransaction {
                val toDelete = ch.deletedIds + outOfScope.map { it.id }
                toDelete.chunked(500).forEach { listings.deleteIds(it) }
                listings.upsert(inScope.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl) })
                states.put(state.copy(cursor = ch.nextCursor, lastSyncedAt = now))
            }
            ups += inScope.size
            dels += ch.deletedIds.size + outOfScope.size
            if (!ch.hasMore || ch.nextCursor == cursor) return Triple(ups, dels, false)
        }
        return Triple(ups, dels, false)
    }

    private fun ListingDto.inScope(state: SyncStateEntity) =
        countryCode == state.countryCode && (state.cityId == null || cityId == state.cityId)

    /** Removes expired listings, old online cache and orphaned translations. Works offline. */
    suspend fun cleanupExpired(): Int {
        val now = clock()
        val n = listings.deleteExpired(now)
        listings.deleteStaleCache(now - CACHE_TTL_MS)
        db.translations().deleteOrphans()
        return n
    }

    companion object {
        const val CACHE_TTL_MS = 3L * 24 * 60 * 60 * 1000
    }
}
