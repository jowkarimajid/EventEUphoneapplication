package online.eventeu.app.data.api

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import online.eventeu.app.data.auth.AuthInterceptor
import online.eventeu.app.data.auth.RefreshAuthenticator
import online.eventeu.app.data.auth.SecretBox
import online.eventeu.app.data.auth.Session
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.TokenRefresher
import online.eventeu.app.data.auth.parseInstantMillis
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.outbox.OutboxRemote
import online.eventeu.app.data.outbox.OutboxRepository
import online.eventeu.app.data.outbox.OutgoingListing
import online.eventeu.app.data.outbox.SendResult
import online.eventeu.app.data.sync.ApiSyncRemote
import online.eventeu.app.data.sync.SyncEngine
import online.eventeu.app.i18n.Languages
import online.eventeu.app.ui.publish.Draft
import online.eventeu.app.ui.publish.DraftValidator
import online.eventeu.app.ui.publish.Step
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * Runs the app's own API client against a real EventEU backend, so a renamed or newly required
 * field is noticed before users see it. Skipped unless EVENTEU_CONTRACT_URL is set.
 *
 * Only for a throwaway local backend with some imported events (eventeuctl seed apply): it creates
 * and deletes data.
 *
 *     psql "$EVENTEU_DATABASE_URL" -f tools/contract/sign_in.sql
 *     EVENTEU_CONTRACT_URL=http://127.0.0.1:8080 ./gradlew testDebugUnitTest --tests '*BackendContractTest'
 */
@RunWith(RobolectricTestRunner::class)
class BackendContractTest {
    private lateinit var api: EventEuApi
    private lateinit var store: SessionStore
    private lateinit var file: File
    private lateinit var email: String

    private object PlainBox : SecretBox {
        override fun seal(plain: ByteArray) = plain
        override fun open(sealed: ByteArray) = sealed
    }

    @Before
    fun setUp() {
        val url = System.getenv("EVENTEU_CONTRACT_URL").orEmpty()
        assumeTrue("EVENTEU_CONTRACT_URL is not set", url.isNotBlank())
        val host = java.net.URI(url).host
        check(host == "127.0.0.1" || host == "localhost") { "Only run this against a local backend, not $host" }

        file = File.createTempFile("session", ".bin").apply { delete() }
        store = SessionStore(file, PlainBox)
        val plain = OkHttpClient.Builder()
            .addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", "EventEU-Android/test").build()) }
            .build()
        val refresher = TokenRefresher(store, url, plain)
        api = EventEuApi(
            url,
            plain.newBuilder().addInterceptor(AuthInterceptor(refresher)).authenticator(RefreshAuthenticator(refresher)).build(),
        )
    }

    @After
    fun tearDown() {
        if (::file.isInitialized) file.delete()
    }

    /** Uses one of the accounts made by tools/contract/sign_in.sql: the first request rotates its refresh token. */
    private suspend fun signIn(account: Int) {
        email = "contract-$account@example.com"
        store.save(Session("", email, "", "expired", 0, "contract-$account"))
        val user = api.me().user
        assertEquals(email, user.email)
        store.save(store.current!!.copy(userId = user.id))
    }

    private suspend fun draft(): Draft {
        val category = api.categories().first { !it.isOther }
        val city = api.cities("CY").first()
        val day = LocalDate.now().plusDays(20)
        return Draft(
            categoryId = category.id, title = "Contract test evening", description = "Created by the app contract test.",
            startDate = day, startTime = LocalTime.of(19, 0), endDate = day, endTime = LocalTime.of(22, 0),
            timezone = "Europe/Nicosia", countryCode = "CY", cityId = city.id, latitude = 35.17, longitude = 33.36,
            websiteUrl = "https://example.com/tickets", tags = "Jazz, Chamber Music", venueFacilities = "Bar, Cloakroom",
            minimumAge = "18", parkingAvailable = "true", doorTime = LocalTime.of(18, 30), streetName = "Ledra",
            contactEmail = "box@example.com", indoorOutdoor = "indoor", salesStatus = "on_sale",
        )
    }

    private suspend fun failure(block: suspend () -> Unit): ApiException = try {
        block()
        throw AssertionError("the server accepted a request it should refuse")
    } catch (e: ApiException) {
        e
    }

    @Test
    fun `reference data matches what the app offers`() = runBlocking {
        val meta = api.meta()
        assertTrue(meta.googleClientId.isNotBlank())
        assertTrue(meta.map.styleUrl.isNotBlank() || meta.map.tileUrl.isNotBlank())
        assertTrue("fake_scam" in meta.reportReasons && "date_change" in meta.updateChangeTypes)
        assertTrue(Languages.contentChoices(meta.languages.map { it.code }).size >= meta.languages.size - 1) // nb and no are one
        val categories = api.categories()
        assertTrue(categories.isNotEmpty())
        assertTrue(api.subcategories(categories.first().id).isNotEmpty())
        assertTrue(api.countries().any { it.code == "CY" })
        assertTrue(api.cities("CY").isNotEmpty())
    }

    @Test
    fun `sign-in needs the server's own nonce`() = runBlocking {
        assertEquals(401, failure { api.loginWithGoogle("x.y.z", "made-up") }.status)
        assertEquals("invalid_id_token", failure { api.loginWithGoogle("x.y.z", api.googleNonce().nonce) }.code)
    }

    @Test
    fun `every filter is understood and pages do not overlap`() = runBlocking {
        val first = api.listings(ListingQuery(sort = "upcoming", limit = 50))
        assertEquals("50", first.nextCursor)
        val second = api.listings(ListingQuery(sort = "upcoming", limit = 50, offset = first.nextCursor!!.toInt()))
        assertTrue(first.items.map { it.id }.intersect(second.items.map { it.id }.toSet()).isEmpty())

        for (w in listOf("today", "tomorrow", "weekend", "week", "month")) {
            val narrowed = api.listings(ListingQuery(country = "AT", `when` = w, timezone = "Europe/Vienna", limit = 1)).total!!
            assertTrue(narrowed < api.listings(ListingQuery(country = "AT", limit = 1)).total!!)
        }
        assertTrue(api.listings(ListingQuery(free = true)).items.all { it.admissionType == "free" })
        assertTrue(api.listings(ListingQuery(q = "music", sort = "upcoming")).items.isNotEmpty())
        val box = doubleArrayOf(32.0, 34.0, 35.0, 36.0)
        val map = api.mapListings(ListingQuery(from = Instant.now().toString()), box)
        assertTrue(map.items.isNotEmpty() && map.items.all { it.longitude in 32.0..35.0 && it.latitude in 34.0..36.0 })
    }

    @Test
    fun `sync pages through a country and reports later changes`() = runBlocking {
        val ids = HashSet<String>()
        var token: String? = null
        var cursor: Long? = null
        do {
            val page = api.bootstrap("CY", null, token, limit = 40)
            if (cursor == null) cursor = page.snapshotCursor
            page.items.forEach { assertTrue(ids.add(it.id)) }
            token = page.nextPageToken
        } while (page.hasMore)
        assertEquals(api.listings(ListingQuery(country = "CY", limit = 1)).total, ids.size)

        signIn(1)
        val saved = api.createListing(draft().toInput())
        assertTrue(api.changes("CY", cursor!!).upserts.any { it.id == saved.id })
        api.deleteListing(saved.id)
        assertTrue(saved.id in api.changes("CY", cursor).deletedIds)
        assertTrue(api.changes("CY", Long.MAX_VALUE).resyncRequired)
        api.deleteAccount(LeavingFeedbackDto("no_answer"))
    }

    @Test
    fun `a country lives on the phone and a listing written there reaches the server once`() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        val engine = SyncEngine(db, ApiSyncRemote(api))
        var last = 0 to 0
        engine.sync("CY") { done, total -> last = done to total }
        val total = api.listings(ListingQuery(country = "CY", limit = 1)).total
        assertEquals(total to total, last)
        assertEquals(total, db.listings().syncedIds("CY").size)

        signIn(5)
        val user = store.current!!.userId
        var loseAnswer = true
        val remote = object : OutboxRemote {
            override suspend fun uploadImage(bytes: ByteArray) = api.uploadImage(bytes)
            override suspend fun create(input: ListingInputDto, key: String): ListingDto {
                val saved = api.createListing(input, key)
                if (loseAnswer) throw ApiException(0, "network", "the answer got lost")
                return saved
            }
            override suspend fun update(id: String, input: ListingInputDto) = api.updateListing(id, input)
        }
        val dir = File.createTempFile("outbox", "").apply { delete() }
        val outbox = OutboxRepository(db, remote, dir, { user }, {})
        val jpeg = ByteArrayOutputStream().also {
            android.graphics.Bitmap.createBitmap(640, 480, android.graphics.Bitmap.Config.ARGB_8888)
                .compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it)
        }.toByteArray()
        fun outgoing(d: Draft) = OutgoingListing(d.toInput(), d.editingId, d.localImagePath?.let(::File), "Cyprus", "City", "Category")
        val written = draft().copy(localImagePath = outbox.storeImage(jpeg).path, imageAltText = "Stage")
        val entry = outbox.put(user, outgoing(written))
        assertEquals(SendResult.Waiting, outbox.send(entry))
        // The person changes the title before the phone learns that the first attempt arrived.
        outbox.put(user, outgoing(written.copy(title = "Contract test evening, corrected")), replaces = entry)
        loseAnswer = false
        assertTrue(outbox.sendAll())

        val mine = api.myListings().single()
        assertEquals("Contract test evening, corrected", mine.title)
        assertEquals("Stage", mine.image?.altText)
        engine.sync("CY", opened = true)
        assertTrue(mine.id in db.listings().syncedIds("CY"))

        api.deleteListing(mine.id)
        engine.sync("CY")
        assertTrue(mine.id !in db.listings().syncedIds("CY"))
        api.deleteAccount(LeavingFeedbackDto("no_answer"))
        db.close()
        assertTrue(dir.deleteRecursively())
    }

    @Test
    fun `publish, edit with an image, and delete`() = runBlocking {
        signIn(2)
        val jpeg = ByteArrayOutputStream().also {
            android.graphics.Bitmap.createBitmap(640, 480, android.graphics.Bitmap.Config.ARGB_8888)
                .compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, it)
        }.toByteArray()
        val image = api.uploadImage(jpeg)
        val created = api.createListing(draft().copy(imageId = image.id, imageAltText = "Stage").toInput())
        assertEquals("Stage", created.image?.altText)

        val mine = api.myListings().single()
        val loaded = Draft.from(mine, null)
        val again = api.updateListing(mine.id, loaded.copy(title = "Contract test evening, moved").toInput())
        assertEquals("Contract test evening, moved", again.title)
        // Editing one field keeps all the others.
        assertEquals(loaded.copy(title = again.title), Draft.from(again, null))
        assertNotNull(again.image)
        assertEquals(null, api.updateListing(mine.id, loaded.copy(removeImage = true).toInput()).image)

        // An undated announcement uses one of the offered periods.
        val days = api.meta().expiryChoicesDays.first()
        val undated = api.createListing(draft().copy(listingType = "announcement", hasDates = false, doorTime = null, expiryDays = days).toInput())
        assertEquals(days, undated.expiryDays)
        assertEquals(2, api.publisher(store.current!!.userId).activeListings)

        api.deleteListing(mine.id)
        assertEquals(404, failure { api.listing(mine.id) }.status)
        api.deleteAccount(LeavingFeedbackDto("no_answer"))
    }

    @Test
    fun `a refused listing names a field the app can jump to`() = runBlocking {
        signIn(3)
        val e = failure { api.createListing(draft().copy(countryCode = "*").toInput()) }
        assertTrue(e.isValidation)
        assertEquals(Step.PLACE, DraftValidator.stepOf(e.fields.keys.first()))
        api.deleteAccount(LeavingFeedbackDto("no_answer"))
    }

    @Test
    fun `profile, private contact, city, reports and token refresh`() = runBlocking {
        signIn(4)
        assertEquals("Contract Test", api.me().profile?.displayName)
        val profile = api.updateProfile(ProfileInputDto("New name", "About", "https://example.com"))
        assertEquals("New name", profile.displayName)

        val city = api.createCity("CY", "Contract ${('a'..'z').shuffled().take(8).joinToString("")}")
        val f = ""
        val contact = api.updatePrivateContact(
            PrivateContactInputDto(
                "A", "B", "+35799123456", "CY", city.id, "Region", f, f, "Street", "Ledra", "1", f, f, f, f, f, "1010", f, f, f, f, f, f, f, f,
            ),
        )
        assertEquals(city.id, contact.addressCityId)
        assertEquals(contact, api.privateContact())

        val target = api.listings(ListingQuery(country = "CY")).items.first { it.creatorType == "admin" }
        assertTrue(api.report(ReportInputDto(target.id, "other", null)).id.isNotBlank())
        assertEquals(409, failure { api.report(ReportInputDto(target.id, "other", null)) }.status)
        val change = UpdateReportInputDto(target.id, email, "+43 1 555 0192", "date_change", "It moved.", ProposedDataDto(startAt = "2027-01-02"))
        assertTrue(api.updateReport(change).id.isNotBlank())

        // An expired access token is replaced without the user noticing.
        val before = store.current!!
        store.save(before.copy(accessToken = "expired", accessExpiresAtMillis = 0))
        assertEquals("New name", api.me().profile?.displayName)
        assertNotEquals(before.refreshToken, store.current!!.refreshToken)
        api.logout(store.current!!.refreshToken)
    }
}
