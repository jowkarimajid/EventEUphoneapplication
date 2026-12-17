package online.eventeu.app.data.sync

import androidx.room.withTransaction
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.ListingSyncScopeEntity
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.db.toEntity
import kotlinx.coroutines.sync.Mutex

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
 * Offline-first synchronization:
 *  - each country/city has an independent cursor and retained local cache;
 *  - the first bootstrap downloads every active, non-expired listing in that scope, page by page;
 *  - later runs download only country change-feed entries and apply the selected-city filter locally;
 *  - a listing can belong to multiple retained scopes without one scope deleting another's cache;
 *  - each change batch and its cursor are committed atomically;
 *  - resync_required triggers a fresh bootstrap without clearing the visible cache up front;
 *  - expiry cleanup works offline.
 *
 * The backend cursor is per-country. Each city keeps its own cursor into that same ordered feed,
 * so switching cities never skips changes needed by a previously cached city.
 */
class SyncEngine(
    private val db: AppDatabase,
    private val remote: SyncRemote,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val listings = db.listings()
    private val states = db.syncState()
    private val scopeLinks = db.listingSyncScopes()
    private val syncMutex = Mutex()

    /** Register a scope without discarding any previously downloaded city. */
    suspend fun setScope(country: String, cityId: String?) {
        val key = SyncStateEntity.key(country, cityId)
        if (states.get(key) == null) {
            states.put(SyncStateEntity(key, country, cityId, cursor = null, bootstrapComplete = false, lastSyncedAt = 0))
        }
    }

    suspend fun sync(country: String, cityId: String? = null, maxBatches: Int = 50): SyncResult {
        syncMutex.lock()
        try {
            setScope(country, cityId)
            val expiredBefore = cleanupExpired()
            val result = syncOnce(country, cityId, maxBatches)
            return result.copy(expiredRemoved = expiredBefore + cleanupExpired())
        } finally {
            syncMutex.unlock()
        }
    }

    private suspend fun syncOnce(country: String, cityId: String?, maxBatches: Int): SyncResult {
        val key = SyncStateEntity.key(country, cityId)
        val state = states.get(key) ?: return SyncResult(false, 0, 0, 0)
        if (!state.bootstrapComplete || state.cursor == null) {
            val n = bootstrap(state)
            val inc = incremental(state, maxBatches)
            if (inc.third) {
                val reset = state.copy(cursor = null, bootstrapComplete = false)
                states.put(reset)
                val refreshed = bootstrap(reset)
                val again = incremental(reset, maxBatches)
                return SyncResult(true, n + refreshed + again.first, inc.second + again.second, 0)
            }
            return SyncResult(true, n + inc.first, inc.second, 0)
        }
        val inc = incremental(state, maxBatches)
        return if (inc.third) {
            // Keep the previous local cache visible until the replacement snapshot is complete.
            val reset = state.copy(cursor = null, bootstrapComplete = false)
            states.put(reset)
            val n = bootstrap(reset)
            val again = incremental(reset, maxBatches)
            SyncResult(true, n + again.first, again.second, 0)
        } else {
            SyncResult(false, inc.first, inc.second, 0)
        }
    }

    private suspend fun bootstrap(state: SyncStateEntity): Int {
        val received = HashSet<String>()
        var token: String? = null
        var snapshot: Long? = null
        do {
            val page = remote.bootstrap(state.countryCode, state.cityId, token)
            if (snapshot == null) snapshot = page.snapshotCursor
            val now = clock()
            db.withTransaction {
                listings.upsert(page.items.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl) })
                scopeLinks.addAll(page.items.map { ListingSyncScopeEntity(it.id, state.scopeKey) })
            }
            page.items.mapTo(received) { it.id }
            token = page.nextPageToken
        } while (page.hasMore && !token.isNullOrBlank())

        // Remove only this scope's stale associations. Rows shared with another downloaded scope survive.
        db.withTransaction {
            val stale = scopeLinks.idsForScope(state.scopeKey).filterNot { it in received }
            stale.chunked(500).forEach { scopeLinks.remove(state.scopeKey, it) }
            listings.deleteOrphanedSynced()
            states.put(state.copy(cursor = snapshot ?: 0, bootstrapComplete = true, lastSyncedAt = clock()))
        }
        return received.size
    }

    /** Returns (upserts, deletions, resyncRequired). */
    private suspend fun incremental(initialState: SyncStateEntity, maxBatches: Int): Triple<Int, Int, Boolean> {
        var ups = 0
        var dels = 0
        val key = initialState.scopeKey
        repeat(maxBatches) {
            val state = states.get(key) ?: return Triple(ups, dels, false)
            val cursor = state.cursor ?: return Triple(ups, dels, true)
            val ch = remote.changes(state.countryCode, cursor)
            if (ch.resyncRequired) return Triple(ups, dels, true)

            val now = clock()
            val (inScope, outOfScope) = ch.upserts.partition { it.inScope(state) }
            val toUnlink = (ch.deletedIds + outOfScope.map { it.id }).distinct()
            db.withTransaction {
                toUnlink.chunked(500).forEach { scopeLinks.remove(key, it) }
                listings.upsert(inScope.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl) })
                scopeLinks.addAll(inScope.map { ListingSyncScopeEntity(it.id, key) })
                listings.deleteOrphanedSynced()
                states.put(state.copy(cursor = ch.nextCursor, lastSyncedAt = now))
            }
            ups += inScope.size
            dels += toUnlink.size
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
