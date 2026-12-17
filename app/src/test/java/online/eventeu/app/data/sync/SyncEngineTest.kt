package online.eventeu.app.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.db.toSql
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Instant
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
class SyncEngineTest {
    private lateinit var db: AppDatabase
    private val remote = FakeRemote()
    private var now = Instant.parse("2026-12-15T12:00:00Z").toEpochMilli()
    private lateinit var engine: SyncEngine

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        engine = SyncEngine(db, remote) { now }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun ids(country: String = "CY", city: String? = null) =
        db.listingSyncScopes().idsForScope(SyncStateEntity.key(country, city)).sorted()

    @Test
    fun `paginated bootstrap stores the snapshot and cursor`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 100, listOf(listing("a"), listing("b")), nextPageToken = "p2", hasMore = true),
            BootstrapPageDto("CY", 100, listOf(listing("c")), hasMore = false),
        )

        val r = engine.sync("CY")

        assertTrue(r.bootstrapped)
        assertEquals(listOf("a", "b", "c"), ids())
        val state = db.syncState().get(SyncStateEntity.key("CY", null))!!
        assertEquals(100L, state.cursor)
        assertTrue(state.bootstrapComplete)
        assertEquals(listOf(null, "p2"), remote.pageTokens)
    }

    @Test
    fun `incremental sync applies upserts and tombstones and advances the cursor`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("a"), listing("b"))))
        engine.sync("CY")

        remote.changes.addAll(listOf(
            ChangesDto("CY", 10, 12, hasMore = true, upserts = listOf(listing("a", title = "A2")), deletedIds = listOf("b")),
            ChangesDto("CY", 12, 13, upserts = listOf(listing("d"))),
        ))
        val r = engine.sync("CY")

        assertFalse(r.bootstrapped)
        assertEquals(listOf("a", "d"), ids())
        assertEquals("A2", db.listings().byId("a")!!.title)
        assertEquals(13L, db.syncState().get(SyncStateEntity.key("CY", null))!!.cursor)
    }

    @Test
    fun `a failed batch does not advance the cursor`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("a"))))
        engine.sync("CY")

        remote.failChanges = true
        runCatching { engine.sync("CY") }
        assertEquals(10L, db.syncState().get(SyncStateEntity.key("CY", null))!!.cursor)
    }

    @Test
    fun `resync required replaces only the selected scope snapshot`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("a"), listing("old"))))
        engine.sync("CY")

        remote.pages = listOf(BootstrapPageDto("CY", 500, listOf(listing("a"), listing("new"))))
        remote.changes.addAll(listOf(ChangesDto("CY", 10, 400, resyncRequired = true)))
        val r = engine.sync("CY")

        assertTrue(r.bootstrapped)
        assertEquals(listOf("a", "new"), ids())
        assertEquals(500L, db.syncState().get(SyncStateEntity.key("CY", null))!!.cursor)
    }

    @Test
    fun `city scope removes moved listings from that scope`() = runTest {
        engine.setScope("CY", "nicosia")
        remote.pages = listOf(BootstrapPageDto("CY", 1, listOf(listing("a", city = "nicosia"))))
        remote.changes.addAll(listOf(
            ChangesDto("CY", 1, 3, upserts = listOf(listing("a", city = "limassol"), listing("b", city = "nicosia"))),
        ))
        engine.sync("CY", "nicosia")
        assertEquals("nicosia", remote.bootstrapCity)
        assertEquals(listOf("b"), ids("CY", "nicosia"))
        assertEquals(null, db.listings().byId("a"))
    }

    @Test
    fun `switching cities retains each completed offline cache and cursor`() = runTest {
        engine.setScope("CY", "nicosia")
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("nicosia-event", city = "nicosia"))))
        engine.sync("CY", "nicosia")

        engine.setScope("CY", "limassol")
        remote.pages = listOf(BootstrapPageDto("CY", 20, listOf(listing("limassol-event", city = "limassol"))))
        engine.sync("CY", "limassol")

        assertEquals(listOf("nicosia-event"), ids("CY", "nicosia"))
        assertEquals(listOf("limassol-event"), ids("CY", "limassol"))
        assertEquals("nicosia-event", db.listings().byId("nicosia-event")!!.id)
        assertEquals("limassol-event", db.listings().byId("limassol-event")!!.id)
        assertEquals(10L, db.syncState().get(SyncStateEntity.key("CY", "nicosia"))!!.cursor)
        assertEquals(20L, db.syncState().get(SyncStateEntity.key("CY", "limassol"))!!.cursor)
    }

    @Test
    fun `removing a listing from one scope preserves it when another scope still references it`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("shared", city = "nicosia"))))
        engine.sync("CY")

        engine.setScope("CY", "nicosia")
        remote.pages = listOf(BootstrapPageDto("CY", 20, listOf(listing("shared", city = "nicosia"))))
        engine.sync("CY", "nicosia")

        remote.changes.addAll(listOf(
            ChangesDto("CY", 20, 21, upserts = listOf(listing("shared", city = "limassol"))),
        ))
        engine.sync("CY", "nicosia")

        assertTrue(ids("CY").contains("shared"))
        assertTrue(ids("CY", "nicosia").isEmpty())
        assertEquals("limassol", db.listings().byId("shared")!!.cityId)
    }

    @Test
    fun `expired listings are removed offline and hidden from queries`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 1, listOf(
                listing("past", start = "2026-12-14T08:00:00Z", end = "2026-12-14T10:00:00Z"),
                listing("soon", start = "2026-12-15T11:00:00Z", end = "2026-12-15T13:00:00Z"),
            )),
        )
        engine.sync("CY")
        assertEquals(listOf("soon"), ids())

        now = Instant.parse("2026-12-15T14:00:00Z").toEpochMilli()
        assertEquals(1, engine.cleanupExpired())
        val visible = db.listings().query(DiscoverFilter(country = "CY").toSql(Instant.ofEpochMilli(now), ZoneOffset.UTC))
        assertTrue(visible.isEmpty())
    }

    private fun listing(
        id: String,
        title: String = id.uppercase(),
        city: String? = "nicosia",
        start: String = "2027-01-10T18:00:00Z",
        end: String = "2027-01-10T20:00:00Z",
        expires: String = end,
    ) = ListingDto(
        id = id, listingType = "event", categoryId = "music", title = title, countryCode = "CY", cityId = city,
        startAt = start, endAt = end, expiresAt = expires, timezone = "Europe/Nicosia", updatedAt = "2026-12-01T00:00:00Z",
    )

    private class FakeRemote : SyncRemote {
        var pages: List<BootstrapPageDto> = emptyList()
        /** Queued change batches; when empty the server reports "no changes". */
        val changes = ArrayDeque<ChangesDto>()
        var failChanges = false
        val pageTokens = mutableListOf<String?>()
        var bootstrapCity: String? = null
        private var pageIndex = 0

        override suspend fun bootstrap(country: String, city: String?, pageToken: String?): BootstrapPageDto {
            if (pageToken == null) pageIndex = 0
            pageTokens += pageToken
            bootstrapCity = city
            return pages[pageIndex++]
        }

        override suspend fun changes(country: String, cursor: Long): ChangesDto {
            if (failChanges) throw java.io.IOException("offline")
            return changes.removeFirstOrNull() ?: ChangesDto(country, cursor, cursor)
        }

        override fun absoluteUrl(path: String?) = path
    }
}
