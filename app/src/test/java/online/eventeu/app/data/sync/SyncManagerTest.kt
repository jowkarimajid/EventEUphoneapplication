package online.eventeu.app.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.errorCode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
class SyncManagerTest {
    private lateinit var db: AppDatabase
    private lateinit var manager: SyncManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val remote = Remote()
    @Volatile private var country: String? = "CY"
    @Volatile private var now = 1_000_000L
    private val finished = CopyOnWriteArrayList<String>()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val engine = SyncEngine(db, remote) { now }
        manager = SyncManager(scope, engine, db.syncState(), { country }, { finished += it }, { step, e -> errorCode(step, e) }) { now }
    }

    @After
    fun tearDown() {
        // Wait for the last query: one that outlives the database fails the next Compose test.
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
        db.close()
    }

    private suspend fun waitFor(condition: suspend () -> Boolean) = withTimeout(10_000) {
        while (!condition()) kotlinx.coroutines.delay(10)
    }

    @Test
    fun `opening the app downloads once, then asks only for changes`() = runBlocking {
        manager.onAppOpened()
        waitFor { finished.size == 1 }
        now += 5_000
        manager.onAppOpened() // back from a photo picker
        now += 3_600_000
        waitFor { manager.onAppOpened(); finished.size == 2 }
        assertEquals(listOf("CY"), remote.bootstraps)
        assertEquals(listOf(true, true), remote.changes)
    }

    @Test
    fun `a failed sync is reported and can be repeated`() = runBlocking {
        remote.offline = true
        manager.onAppOpened()
        assertEquals(ErrorCode.FIRST_DOWNLOAD, manager.state.first { it.failed }.code)
        remote.offline = false
        waitFor { manager.refresh(); finished.isNotEmpty() }
        assertEquals(1, db.listings().syncedIds("CY").size)
    }

    @Test
    fun `another country replaces the one that is still downloading`() = runBlocking {
        val gate = CompletableDeferred<Unit>()
        remote.gate = gate
        manager.onAppOpened()
        waitFor { remote.bootstraps.isNotEmpty() }
        remote.gate = null
        country = "GR"
        manager.onCountryChanged()
        waitFor { finished.isNotEmpty() }
        gate.complete(Unit)
        assertEquals(listOf("GR"), finished)
        assertEquals(listOf("GR"), db.syncState().all().map { it.countryCode })
        assertTrue(db.listings().syncedIds("CY").isEmpty())
    }

    private class Remote : SyncRemote {
        val bootstraps = CopyOnWriteArrayList<String>()
        val changes = CopyOnWriteArrayList<Boolean>()
        @Volatile var offline = false
        @Volatile var gate: CompletableDeferred<Unit>? = null

        override suspend fun bootstrap(country: String, pageToken: String?): BootstrapPageDto {
            if (offline) throw java.io.IOException("offline")
            bootstraps += country
            gate?.await()
            val listing = ListingDto(id = "$country-1", listingType = "event", categoryId = "music", title = "A", countryCode = country)
            return BootstrapPageDto(country, 1, listOf(listing), total = 1)
        }

        override suspend fun changes(country: String, cursor: Long, opened: Boolean): ChangesDto {
            changes += opened
            return ChangesDto(country, cursor, cursor)
        }

        override fun absoluteUrl(path: String?) = path
    }
}
