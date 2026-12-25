package online.eventeu.app.data.sync

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.BootstrapPageDto
import online.eventeu.app.data.api.ChangesDto
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.MapArea
import online.eventeu.app.data.db.SyncStateEntity
import online.eventeu.app.data.db.toMarkerSql
import online.eventeu.app.data.db.toSql
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

    private suspend fun find(filter: DiscoverFilter) =
        db.listings().query(filter.toSql(Instant.ofEpochMilli(now), ZoneOffset.UTC)).map { it.id }.sorted()

    private suspend fun ids() = db.listings().syncedIds("CY").sorted()

    @Test
    fun `paginated bootstrap stores the snapshot and cursor`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 100, listOf(listing("a"), listing("b")), nextPageToken = "p2", hasMore = true),
            BootstrapPageDto("CY", 100, listOf(listing("c")), hasMore = false),
        )

        val r = engine.sync("CY")

        assertTrue(r.bootstrapped)
        assertEquals(listOf("a", "b", "c"), ids())
        val state = db.syncState().get("CY")!!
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
        assertEquals(13L, db.syncState().get("CY")!!.cursor)
    }

    @Test
    fun `a failed batch does not advance the cursor`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("a"))))
        engine.sync("CY")

        remote.failChanges = true
        runCatching { engine.sync("CY") }
        assertEquals(10L, db.syncState().get("CY")!!.cursor)
    }

    @Test
    fun `resync_required triggers a fresh bootstrap that drops stale rows`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 10, listOf(listing("a"), listing("old"))))
        engine.sync("CY")

        remote.pages = listOf(BootstrapPageDto("CY", 500, listOf(listing("a"), listing("new"))))
        remote.changes.addAll(listOf(ChangesDto("CY", 10, 400, resyncRequired = true)))
        val r = engine.sync("CY")

        assertTrue(r.bootstrapped)
        assertEquals(listOf("a", "new"), ids())
        assertEquals(500L, db.syncState().get("CY")!!.cursor)
    }

    @Test
    fun `an interrupted download continues where it stopped`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 100, listOf(listing("a"), listing("b")), nextPageToken = "p2", hasMore = true, total = 3),
            BootstrapPageDto("CY", 100, listOf(listing("c")), hasMore = false),
        )
        remote.failAtPage = 1
        assertTrue(runCatching { engine.sync("CY") }.isFailure)
        assertEquals(listOf("a", "b"), ids()) // already there to look at

        remote.failAtPage = null
        val progress = mutableListOf<Pair<Int, Int>>()
        engine.sync("CY") { done, total -> progress += done to total }

        assertEquals(listOf(null, "p2", "p2"), remote.pageTokens)
        assertEquals(listOf(2 to 3, 3 to 3), progress)
        assertEquals(listOf("a", "b", "c"), ids())
        assertEquals(100L, db.syncState().get("CY")!!.cursor)
    }

    @Test
    fun `a page token the server no longer accepts restarts the download`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 7, listOf(listing("a"))))
        db.syncState().put(SyncStateEntity("CY", pageToken = "old", run = 1, downloaded = 200, total = 300))
        remote.failure = ApiException(400, "invalid_page_token", "invalid page token")
        assertTrue(runCatching { engine.sync("CY") }.isFailure)

        remote.failure = null
        engine.sync("CY")
        assertEquals(listOf("old", null), remote.pageTokens)
        assertEquals(1, db.syncState().get("CY")!!.downloaded)
    }

    @Test
    fun `choosing another country stops a download that is under way`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 1, listOf(listing("a"))))
        remote.onBootstrap = { engine.setScope("GR") }
        assertTrue(runCatching { engine.sync("CY") }.exceptionOrNull() is CancellationException)
        assertTrue(ids().isEmpty())
        assertNull(db.syncState().get("CY"))
    }

    @Test
    fun `every city of the country is stored and the city only filters`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 1, listOf(listing("a", city = "nicosia"), listing("b", city = "limassol"))))
        engine.sync("CY")
        assertEquals(listOf("a", "b"), ids())
        assertEquals(listOf("b"), find(DiscoverFilter(country = "CY", cityId = "limassol")))
    }

    @Test
    fun `search looks for every word anywhere in the listing`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 1, listOf(
                listing("a", title = "Café Müller Jazz"),
                listing("b", title = "Αθήνα Rock").copy(description = "With 100% energy", tags = listOf("Open Air")),
            )),
        )
        engine.sync("CY")
        suspend fun search(text: String) = find(DiscoverFilter(country = "CY", text = text))
        assertEquals(listOf("a"), search("jazz CAFE"))
        assertEquals(listOf("a"), search("mull"))
        assertEquals(listOf("b"), search("αθηνα open"))
        assertEquals(listOf("b"), search("100%"))
        assertEquals(emptyList<String>(), search("jazz rock"))
    }

    @Test
    fun `the map gets markers inside its area and says when there are more`() = runTest {
        val here = listing("a").copy(latitude = 35.1, longitude = 33.3)
        remote.pages = listOf(
            BootstrapPageDto("CY", 1, listOf(here, here.copy(id = "b"), here.copy(id = "far", latitude = 40.0), listing("nowhere"))),
        )
        engine.sync("CY")
        val filter = DiscoverFilter(country = "CY", area = MapArea(33.0, 35.0, 34.0, 36.0))
        suspend fun markers(f: DiscoverFilter) = db.listings().markers(f.toMarkerSql(Instant.ofEpochMilli(now), ZoneOffset.UTC)).map { it.id }.sorted()
        assertEquals(listOf("a", "b"), markers(filter))
        val start = Instant.parse("2027-01-10T18:00:00Z").toEpochMilli()
        assertEquals(listOf("a", "b"), markers(filter.copy(range = start to start + 1)))
        assertEquals(emptyList<String>(), markers(filter.copy(range = 0L to start)))
    }

    @Test
    fun `changing scope removes the previous country`() = runTest {
        remote.pages = listOf(BootstrapPageDto("CY", 1, listOf(listing("a"))))
        engine.sync("CY")
        engine.setScope("GR")
        assertTrue(ids().isEmpty())
        assertNull(db.syncState().get("CY"))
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

    @Test
    fun `coming dates are listed first, then earlier ones from the most recent`() = runTest {
        remote.pages = listOf(
            BootstrapPageDto("CY", 1, listOf(
                listing("since-october", start = "2026-10-01T08:00:00Z", end = "2027-03-01T20:00:00Z"),
                listing("next-year", start = "2027-01-10T18:00:00Z", end = "2027-01-10T20:00:00Z"),
                listing("since-yesterday", start = "2026-12-14T08:00:00Z", end = "2026-12-20T20:00:00Z"),
                listing("tomorrow", start = "2026-12-16T18:00:00Z", end = "2026-12-16T20:00:00Z"),
                listing("this-morning", start = "2026-12-15T08:00:00Z", end = "2026-12-15T20:00:00Z"),
            )),
        )
        engine.sync("CY")

        val order = db.listings().query(DiscoverFilter(country = "CY").toSql(Instant.ofEpochMilli(now), ZoneOffset.UTC))
        assertEquals(listOf("this-morning", "tomorrow", "next-year", "since-yesterday", "since-october"), order.map { it.id })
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
        var failAtPage: Int? = null
        var failure: Exception? = null
        var onBootstrap: suspend () -> Unit = {}

        override suspend fun bootstrap(country: String, pageToken: String?): BootstrapPageDto {
            pageTokens += pageToken
            onBootstrap()
            failure?.let { throw it }
            val index = if (pageToken == null) 0 else pages.indexOfFirst { it.nextPageToken == pageToken } + 1
            if (index == failAtPage) throw java.io.IOException("offline")
            return pages[index]
        }

        override suspend fun changes(country: String, cursor: Long, opened: Boolean): ChangesDto {
            if (failChanges) throw java.io.IOException("offline")
            return changes.removeFirstOrNull() ?: ChangesDto(country, cursor, cursor)
        }

        override fun absoluteUrl(path: String?) = path
    }
}
