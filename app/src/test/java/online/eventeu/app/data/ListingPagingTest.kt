package online.eventeu.app.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.db.AppDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListingPagingTest {
    private val server = MockWebServer()
    private lateinit var db: AppDatabase
    private lateinit var repository: ListingRepository

    @Before
    fun setUp() {
        server.start()
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = ListingRepository(EventEuApi(server.url("/").toString(), OkHttpClient()), db)
    }

    @After
    fun tearDown() {
        db.close()
        server.shutdown()
    }

    private fun page(next: String?, vararg ids: String) {
        val items = ids.joinToString(",") {
            """{"id":"$it","listing_type":"event","category_id":"music_concerts","title":"$it","country_code":"CY"}"""
        }
        val cursor = if (next == null) "" else ""","next_cursor":"$next""""
        server.enqueue(MockResponse().setBody("""{"data":{"items":[$items]$cursor}}"""))
    }

    @Test
    fun `the next page keeps the filters and adds only new listings`() = runBlocking {
        page("2", "a", "b")
        page(null, "b", "c")

        val first = repository.fetch(ListingQuery(category = "music_concerts", limit = 2))
        val all = repository.fetchMore(first)

        assertEquals(listOf("a", "b", "c"), all.items.map { it.id })
        assertNull(all.nextOffset)
        assertEquals(all, repository.fetchMore(all)) // asks for nothing more
        assertEquals(2, server.requestCount)
        server.takeRequest()
        val url = server.takeRequest().requestUrl!!
        assertEquals("2", url.queryParameter("offset"))
        assertEquals("music_concerts", url.queryParameter("category"))
    }

    @Test
    fun `paging stops where the backend would start again`() = runBlocking {
        page("10050", "a")
        assertNull(repository.fetch(ListingQuery(offset = 10_000)).nextOffset)
    }
}
