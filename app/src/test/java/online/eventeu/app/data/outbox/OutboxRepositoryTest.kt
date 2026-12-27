package online.eventeu.app.data.outbox

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ImageInfoDto
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.api.ListingInputDto
import online.eventeu.app.data.api.UploadedImageDto
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.log.errorCode
import online.eventeu.app.ui.publish.Draft
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.time.LocalDate
import java.time.LocalTime

@RunWith(RobolectricTestRunner::class)
class OutboxRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var dir: File
    private lateinit var outbox: OutboxRepository
    private val server = FakeServer()
    private var user: String? = "me"
    private val sent = mutableListOf<String>()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        dir = File.createTempFile("outbox", "").apply { delete() }
        outbox = OutboxRepository(db, server, dir, { user }, { sent += it.id }, { step, e -> errorCode(step, e) })
    }

    @After
    fun tearDown() {
        db.close()
        dir.deleteRecursively()
    }

    private val draft = Draft(
        categoryId = "music", title = "Concert", description = "An evening of music.", timezone = "Europe/Nicosia",
        startDate = LocalDate.of(2027, 5, 1), startTime = LocalTime.of(19, 0), endTime = LocalTime.of(22, 0),
        countryCode = "CY", countryName = "Cyprus", cityId = "nicosia", cityName = "Nicosia", tags = "Jazz, Chamber Music",
        minimumAge = "18", parkingAvailable = "true", imageAltText = "Stage",
    )

    private fun Draft.outgoing() =
        OutgoingListing(toInput(), editingId, localImagePath?.let(::File), countryName, cityName, "Music")

    @Test
    fun `without a connection a listing waits on the phone and is sent later`() = runBlocking {
        val image = outbox.storeImage(byteArrayOf(1, 2, 3))
        server.failure = ApiException(0, "network", "offline")
        val id = outbox.put("me", draft.copy(localImagePath = image.path).outgoing())

        assertEquals(SendResult.Waiting, outbox.send(id))
        assertFalse(outbox.sendAll())
        assertEquals(id, outbox.observe("me").first().single().id)
        assertTrue(image.exists())

        server.failure = null
        assertTrue(outbox.sendAll())
        assertEquals("Concert", server.listings.values.single().title)
        assertEquals(1, server.uploads)
        assertEquals(server.listings.keys.toList(), sent)
        assertTrue(outbox.observe("me").first().isEmpty())
        assertFalse(image.exists())
    }

    @Test
    fun `a lost answer does not publish the listing twice, and later corrections still arrive`() = runBlocking {
        val id = outbox.put("me", draft.outgoing())
        server.loseAnswer = true
        assertEquals(SendResult.Waiting, outbox.send(id))
        assertEquals(1, server.listings.size)

        assertEquals(id, outbox.put("me", draft.copy(title = "Concert, moved").outgoing(), replaces = id))
        server.loseAnswer = false
        assertTrue(outbox.send(id) is SendResult.Sent)
        assertEquals("Concert, moved", server.listings.values.single().title)
    }

    @Test
    fun `a refused listing keeps the server's answer and does not hold up the next`() = runBlocking {
        val bad = outbox.put("me", draft.copy(title = "bad").outgoing())
        outbox.put("me", draft.outgoing())

        assertTrue(outbox.sendAll())
        assertEquals(listOf("Concert"), server.listings.values.map { it.title })
        val entry = outbox.observe("me").first().single()
        assertEquals(bad, entry.id)
        assertEquals("not allowed (E605)", entry.rejection)

        // It is sent again only after the person has corrected it.
        assertTrue(outbox.sendAll())
        assertEquals(1, server.listings.size)
        outbox.put("me", draft.copy(title = "Good").outgoing(), replaces = bad)
        assertNull(outbox.find(bad)!!.rejection)
        assertTrue(outbox.sendAll())
        assertEquals(2, server.listings.size)
    }

    @Test
    fun `the code tells a lost picture from one that the server refuses`() = runBlocking {
        suspend fun rejection(image: File): String {
            val id = outbox.put("me", draft.copy(localImagePath = image.path).outgoing())
            outbox.send(id)
            return outbox.find(id)!!.rejection!!
        }
        val lost = outbox.storeImage(byteArrayOf(1)).also { it.delete() }
        assertTrue(rejection(lost).endsWith("(E617)"))

        server.failure = ApiException(422, "image_invalid", "no picture")
        assertEquals("no picture (E608)", rejection(outbox.storeImage(byteArrayOf(1))))
        assertTrue(server.listings.isEmpty())
    }

    @Test
    fun `a listing is never sent under another account`() = runBlocking {
        val id = outbox.put("me", draft.outgoing())
        user = "someone else"
        assertTrue(outbox.sendAll())
        assertEquals(SendResult.Waiting, outbox.send(id))
        user = null
        assertTrue(outbox.sendAll())
        assertTrue(server.listings.isEmpty())
        user = "me"
        assertTrue(outbox.sendAll())
        assertEquals(1, server.listings.size)
    }

    @Test
    fun `a form that was open while its listing went out changes the published one`() = runBlocking {
        val id = outbox.put("me", draft.outgoing())
        outbox.send(id)
        outbox.put("me", draft.copy(title = "Later").outgoing(), replaces = id)
        outbox.sendAll()
        assertEquals("Later", server.listings.values.single().title)
    }

    @Test
    fun `only the last change of a published listing is kept`() = runBlocking {
        outbox.send(outbox.put("me", draft.outgoing()))
        val published = server.listings.keys.single()
        outbox.put("me", draft.copy(editingId = published, title = "One").outgoing())
        outbox.put("me", draft.copy(editingId = published, title = "Two").outgoing())
        assertEquals("Two", outbox.find(published)!!.toListing().title)
        assertEquals(1, outbox.observe("me").first().size)
        outbox.sendAll()
        assertEquals("Two", server.listings.values.single().title)
    }

    @Test
    fun `the form gets everything back from a waiting listing`() = runBlocking {
        val image = outbox.storeImage(byteArrayOf(1))
        val written = draft.copy(localImagePath = image.path)
        val listing = outbox.find(outbox.put("me", written.outgoing()))!!.toListing()

        assertEquals("Music", listing.categoryName)
        assertEquals(image.toURI().toString(), listing.image!!.url)
        val back = Draft.from(listing, null).copy(editingId = null, localImagePath = image.path)
        assertEquals(written.toInput(), back.toInput())
        assertEquals(written.cityName to written.countryName, back.cityName to back.countryName)
    }

    @Test
    fun `pictures are deleted with their listing or when no listing uses them`() = runBlocking {
        val used = outbox.storeImage(byteArrayOf(1))
        val unused = outbox.storeImage(byteArrayOf(2))
        val id = outbox.put("me", draft.copy(localImagePath = used.path).outgoing())
        outbox.discardImage(used)
        outbox.deleteUnusedImages()
        assertTrue(used.exists())
        assertFalse(unused.exists())
        outbox.remove(id)
        assertFalse(used.exists())
        assertNull(outbox.find(id))
    }

    private class FakeServer : OutboxRemote {
        val listings = LinkedHashMap<String, ListingDto>()
        private val byKey = HashMap<String, String>()
        var failure: ApiException? = null
        var loseAnswer = false
        var uploads = 0

        override suspend fun uploadImage(bytes: ByteArray): UploadedImageDto {
            failure?.let { throw it }
            return UploadedImageDto("image-${++uploads}", "/media/x.jpg")
        }

        override suspend fun create(input: ListingInputDto, key: String): ListingDto {
            failure?.let { throw it }
            byKey[key]?.let { return listings.getValue(it) }
            if (input.title == "bad") throw ApiException(422, "validation_failed", "not allowed", mapOf("title" to "bad word"))
            val id = "listing-${listings.size + 1}"
            byKey[key] = id
            listings[id] = input.toDto(id)
            if (loseAnswer) throw ApiException(0, "network", "connection lost")
            return listings.getValue(id)
        }

        override suspend fun update(id: String, input: ListingInputDto): ListingDto {
            failure?.let { throw it }
            return input.toDto(id).also { listings[id] = it }
        }

        private fun ListingInputDto.toDto(id: String) = ListingDto(
            id = id, listingType = listingType, categoryId = categoryId, title = title, countryCode = countryCode,
            image = imageId?.let { ImageInfoDto(it, "/media/x.jpg") },
        )
    }
}
