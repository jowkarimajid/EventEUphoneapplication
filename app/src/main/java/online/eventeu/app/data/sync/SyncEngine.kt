package online.eventeu.app.data.sync

import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.db.toEntity

/** The part of the API the sync engine needs (lets tests supply a fake server). */
interface SyncRemote {
    suspend fun bootstrap(country: String, pageToken: String?): BootstrapPageDto
    /** [opened]: someone has the app open, as opposed to a sync in the background. */
    suspend fun changes(country: String, cursor: Long, opened: Boolean): ChangesDto
    fun absoluteUrl(path: String?): String?
}

class ApiSyncRemote(private val api: EventEuApi) : SyncRemote {
    override suspend fun bootstrap(country: String, pageToken: String?) = api.bootstrap(country, null, pageToken, PAGE)
    override suspend fun changes(country: String, cursor: Long, opened: Boolean) = api.changes(country, cursor, opened = opened)
    override fun absoluteUrl(path: String?) = api.absoluteUrl(path)

    private companion object {
        /** The most the backend returns at once. */
        const val PAGE = 500
    }
}

data class SyncResult(val bootstrapped: Boolean, val upserts: Int, val deletions: Int, val expiredRemoved: Int)

/**
 * Offline synchronisation (spec §18):
 *  - the first download (bootstrap) covers every city of a country, page by page, and continues
 *    where it stopped when the connection breaks or the app is closed;
 *  - incremental sync downloads only changes after the stored cursor;
 *  - each batch is applied in one transaction together with its cursor, so the cursor never
 *    advances past changes that were not stored;
 *  - resync_required triggers a fresh bootstrap; the old listings stay visible until it is complete;
 *  - expired listings are removed locally even without network.
 */
class SyncEngine(
    private val db: AppDatabase,
    private val remote: SyncRemote,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val listings = db.listings()
    private val states = db.syncState()

    /** The open app and the background worker may both want to sync; one waits for the other. */
    private val lock = Mutex()

    /** Sets the country kept on the phone. Changing it discards the previous country's data. */
    suspend fun setScope(country: String) = db.withTransaction {
        for (s in states.all()) {
            if (s.countryCode != country) {
                listings.deleteSyncedCountry(s.countryCode)
                states.delete(s.countryCode)
            }
        }
        if (states.get(country) == null) states.put(SyncStateEntity(country))
    }

    suspend fun sync(
        country: String,
        opened: Boolean = false,
        maxBatches: Int = 50,
        onProgress: (downloaded: Int, total: Int) -> Unit = { _, _ -> },
    ): SyncResult = lock.withLock {
        // Expired rows are removed before (so they disappear even if the network fails) and after.
        val expiredBefore = cleanupExpired()
        val result = syncOnce(country, opened, maxBatches, onProgress)
        result.copy(expiredRemoved = expiredBefore + cleanupExpired())
    }

    private suspend fun syncOnce(
        country: String,
        opened: Boolean,
        maxBatches: Int,
        onProgress: (Int, Int) -> Unit,
    ): SyncResult {
        val state = states.get(country) ?: SyncStateEntity(country).also { states.put(it) }
        if (!state.bootstrapComplete || state.cursor == null) {
            val n = bootstrap(country, onProgress)
            val inc = incremental(country, opened, maxBatches)
            return SyncResult(true, n + inc.first, inc.second, 0)
        }
        val inc = incremental(country, opened, maxBatches)
        return if (inc.third) {
            // Change history no longer covers our cursor: start over.
            states.put(state.copy(cursor = null, bootstrapComplete = false).restarted())
            val n = bootstrap(country, onProgress)
            val again = incremental(country, opened, maxBatches)
            SyncResult(true, n + again.first, again.second, 0)
        } else {
            SyncResult(false, inc.first, inc.second, 0)
        }
    }

    private fun SyncStateEntity.restarted() = copy(pageToken = null, downloaded = 0, total = 0)

    /** Returns how many listings the download has. */
    private suspend fun bootstrap(country: String, onProgress: (Int, Int) -> Unit): Int {
        var state = states.get(country) ?: return 0
        if (state.pageToken == null) {
            state = state.copy(run = state.run + 1).restarted()
            states.put(state)
        } else {
            onProgress(state.downloaded, state.total)
        }
        while (true) {
            val page = try {
                remote.bootstrap(country, state.pageToken)
            } catch (e: ApiException) {
                // The server no longer understands where an interrupted download stopped.
                if (e.status == 400 && state.pageToken != null) states.put(state.restarted())
                throw e
            }
            val now = clock()
            val rows = page.items.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl).copy(syncRun = state.run) }
            val next = page.nextPageToken?.takeIf { page.hasMore && it.isNotBlank() }
            val downloaded = state.downloaded + rows.size
            state = state.copy(pageToken = next, downloaded = downloaded, total = maxOf(page.total ?: state.total, downloaded))
            db.withTransaction {
                // Another country may have been chosen while the page was on its way.
                if (states.get(country)?.run != state.run) throw CancellationException("the chosen country changed")
                listings.upsert(rows)
                if (next == null) {
                    // Complete: drop local synced rows that are not in the snapshot and store its cursor.
                    listings.deleteOtherRuns(country, state.run)
                    state = state.copy(cursor = page.snapshotCursor, bootstrapComplete = true, lastSyncedAt = now)
                }
                states.put(state)
            }
            onProgress(downloaded, state.total)
            if (next == null) return downloaded
        }
    }

    /** Returns (upserts, deletions, resyncRequired). */
    private suspend fun incremental(country: String, opened: Boolean, maxBatches: Int): Triple<Int, Int, Boolean> {
        var ups = 0
        var dels = 0
        repeat(maxBatches) {
            val state = states.get(country) ?: return Triple(ups, dels, false)
            val cursor = state.cursor ?: return Triple(ups, dels, true)
            val ch = remote.changes(country, cursor, opened)
            if (ch.resyncRequired) return Triple(ups, dels, true)
            val now = clock()
            db.withTransaction {
                if (states.get(country)?.run != state.run) throw CancellationException("the chosen country changed")
                ch.deletedIds.chunked(500).forEach { listings.deleteIds(it) }
                listings.upsert(
                    ch.upserts.map { it.toEntity(synced = true, now = now, resolveUrl = remote::absoluteUrl).copy(syncRun = state.run) },
                )
                states.put(state.copy(cursor = ch.nextCursor, lastSyncedAt = now))
            }
            ups += ch.upserts.size
            dels += ch.deletedIds.size
            if (!ch.hasMore || ch.nextCursor == cursor) return Triple(ups, dels, false)
        }
        return Triple(ups, dels, false)
    }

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
