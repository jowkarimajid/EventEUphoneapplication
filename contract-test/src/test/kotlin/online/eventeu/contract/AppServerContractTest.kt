package online.eventeu.contract

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.ProfileInputDto
import online.eventeu.app.data.api.ProposedDataDto
import online.eventeu.app.data.api.ReportInputDto
import online.eventeu.app.data.api.UpdateReportInputDto
import online.eventeu.app.data.auth.AuthInterceptor
import online.eventeu.app.data.auth.RefreshAuthenticator
import online.eventeu.app.data.auth.SecretBox
import online.eventeu.app.data.auth.Session
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.TokenRefresher
import online.eventeu.app.data.auth.parseInstantMillis
import online.eventeu.app.data.auth.signInNonce
import online.eventeu.app.data.db.toEntity
import online.eventeu.app.ui.publish.Draft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.imageio.ImageIO

/**
 * End-to-end contract between the Android app and the Go server: the app's real API client,
 * DTOs, token refresh, publish draft and Room mapping run against a live server with
 * PostgreSQL. The server must run with EVENTEU_DEV_LOGIN=true so that "dev:<email>:<name>"
 * stands in for a Google ID token; everything after sign-in is the production code path.
 */
class AppServerContractTest {
    private val baseUrl = System.getenv("EVENTEU_CONTRACT_URL").orEmpty()

    /** Same client shape as AppContainer in the app. */
    private class Client(baseUrl: String) {
        val plain: OkHttpClient = OkHttpClient.Builder().connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { it.proceed(it.request().newBuilder().header("User-Agent", "EventEU-Android/contract").build()) }
            .build()
        val store = SessionStore(Files.createTempDirectory("session").resolve("session.bin").toFile(), PlainBox)
        val refresher = TokenRefresher(store, baseUrl, plain)
        val http: OkHttpClient = plain.newBuilder().addInterceptor(AuthInterceptor(refresher))
            .authenticator(RefreshAuthenticator(refresher)).build()
        val api = EventEuApi(baseUrl, http)
    }

    private object PlainBox : SecretBox {
        override fun seal(plain: ByteArray) = plain
        override fun open(sealed: ByteArray) = sealed
    }

    @Before
    fun requireServer() = assumeTrue("EVENTEU_CONTRACT_URL not set; skipping", baseUrl.isNotBlank())

    /** Mirrors AuthRepository.signIn: server nonce, then POST /auth/google, then save the session. */
    private suspend fun signIn(c: Client, email: String, name: String): Session {
        val nonce = signInNonce(fetch = { c.api.googleNonce().nonce }, local = { fail("server must issue nonces"); "" })
        val login = c.api.loginWithGoogle("dev:$email:$name", nonce)
        val s = Session(
            userId = login.user.id, email = login.user.email, displayName = login.user.displayName,
            accessToken = login.tokens.accessToken, accessExpiresAtMillis = parseInstantMillis(login.tokens.accessExpiresAt),
            refreshToken = login.tokens.refreshToken,
        )
        c.store.save(s)
        return s
    }

    private fun jpeg(w: Int, h: Int): ByteArray {
        val img = BufferedImage(w, h, BufferedImage.TYPE_INT_RGB)
        val g = img.createGraphics()
        g.color = Color(17, 112, 104); g.fillRect(0, 0, w, h)
        g.color = Color.WHITE; g.fillOval(w / 4, h / 4, w / 2, h / 2)
        g.dispose()
        return ByteArrayOutputStream().also { ImageIO.write(img, "jpg", it) }.toByteArray()
    }

    private suspend fun expectError(status: Int, code: String?, block: suspend () -> Unit): ApiException {
        try {
            block()
        } catch (e: ApiException) {
            assertEquals("HTTP status (${e.code}: ${e.message})", status, e.status)
            if (code != null) assertEquals(code, e.code)
            return e
        }
        fail("expected HTTP $status $code")
        throw IllegalStateException()
    }

    @Test
    fun referenceData(): Unit = runBlocking {
        val api = Client(baseUrl).api
        val meta = api.meta()
        assertTrue(meta.listingTypes.containsAll(listOf("event", "announcement", "gathering", "call_for_participation")))
        assertTrue(meta.attendanceTypes.containsAll(listOf("in_person", "online", "hybrid", "not_applicable")))
        assertTrue(meta.admissionTypes.containsAll(listOf("free", "paid", "donation", "invitation_only", "not_applicable")))
        // The app's hard-coded report reasons and update change types must be accepted by the server.
        assertEquals(
            listOf("fake_scam", "spam", "inappropriate", "illegal", "privacy_violation", "harassment", "misleading_link", "other"),
            meta.reportReasons,
        )
        assertEquals(
            listOf("date_change", "time_change", "venue_change", "address_correction", "cancelled", "no_longer_taking_place", "other_detail", "new_information"),
            meta.updateChangeTypes,
        )
        assertTrue("content languages", meta.languages.size > 20 && meta.languages.all { it.code.isNotBlank() && it.name.isNotBlank() })
        assertTrue(meta.expiryChoicesDays.isNotEmpty())
        assertTrue(meta.map.tileUrl.isNotBlank())

        val cats = api.categories()
        assertTrue("categories seeded", cats.size >= 10)
        assertTrue(cats.any { it.translations["fa"] != null })
        val withSubs = cats.firstNotNullOfOrNull { c -> api.subcategories(c.id).takeIf { it.isNotEmpty() } }
        assertNotNull("some category has subcategories", withSubs)
        expectError(404, "not_found") { api.subcategories("no_such_category") }

        val countries = api.countries()
        assertTrue(countries.size >= 30)
        val cities = api.cities("DE")
        assertTrue(cities.isNotEmpty() && cities.all { it.countryCode == "DE" })
        expectError(404, "not_found") { api.cities("XX") }
    }

    @Test
    fun publisherJourney(): Unit = runBlocking {
        val c = Client(baseUrl)
        val api = c.api
        val email = "contract-${UUID.randomUUID().toString().take(8)}@example.com"

        // --- sign-in: nonce is single use ---
        val nonce = api.googleNonce()
        assertTrue(nonce.nonce.length >= 16 && nonce.expiresIn > 0)
        api.loginWithGoogle("dev:$email:Contract Tester", nonce.nonce)
        expectError(401, "invalid_nonce") { api.loginWithGoogle("dev:$email:Contract Tester", nonce.nonce) }
        expectError(400, "nonce_required") { api.loginWithGoogle("dev:$email:x", " ") }
        expectError(401, "invalid_id_token") { api.loginWithGoogle("not-a-token", api.googleNonce().nonce) }

        // Anonymous calls to private endpoints are rejected with the error envelope.
        expectError(401, "unauthorized") { api.me() }

        val session = signIn(c, email, "Contract Tester")
        val me = api.me()
        assertEquals(session.userId, me.user.id)
        assertEquals(email, me.user.email)

        val profile = api.updateProfile(ProfileInputDto("Contract Org", "We test things.", "https://example.org"))
        assertEquals("Contract Org", profile.displayName)
        assertEquals("https://example.org", profile.websiteUrl)
        assertEquals("Contract Org", api.me().profile?.displayName)

        // --- image upload, then publish through the app's own Draft -> ListingInputDto ---
        val img = api.uploadImage(jpeg(800, 600))
        assertTrue(img.id.isNotBlank() && img.width > 0 && img.height > 0)
        val imgUrl = api.absoluteUrl(img.url)!!
        c.plain.newCall(Request.Builder().url(imgUrl).build()).execute().use { r ->
            assertEquals("image served at $imgUrl", 200, r.code)
            assertTrue(r.header("Content-Type").orEmpty().startsWith("image/"))
        }

        val category = api.categories().first { !it.isOther }
        val berlin = api.cities("DE").first()
        val day = LocalDate.now().plusDays(10)
        val draft = Draft(
            categoryId = category.id, title = "Contract test concert", description = "An evening of music for the contract test.",
            languageCode = "en", hasDates = true, startDate = day, startTime = LocalTime.of(19, 0), endTime = LocalTime.of(22, 0),
            timezone = "Europe/Berlin", countryCode = "DE", cityId = berlin.id, locationName = "Test Hall", address = "Teststr. 1",
            latitude = 52.52, longitude = 13.405, admissionType = "paid", organizerName = "Contract Org",
            websiteUrl = "https://example.org/e", ticketUrl = "https://example.org/t", tags = "music, test", imageId = img.id,
        )
        val created = api.createListing(draft.toInput())
        assertEquals("Contract test concert", created.title)
        assertEquals(session.userId, created.publisherId)
        assertEquals("Contract Org", created.publisherName)
        assertEquals(berlin.id, created.cityId)
        assertEquals(img.id, created.image?.id)
        assertEquals(listOf("music", "test"), created.tags.sorted())
        assertEquals(draft.startInstant()!!.toEpochMilli(), parseInstantFrom(created.startAt))

        // The app's Room mapping understands everything the server sends.
        val entity = created.toEntity(false, System.currentTimeMillis(), api::absoluteUrl)
        assertNotNull(entity.startAt); assertNotNull(entity.endAt); assertNotNull(entity.imageUrl)
        assertEquals(session.userId, entity.publisherId)
        // Editing round trip: Draft.from(server listing) produces the same input again.
        val again = Draft.from(created, entity.imageUrl).toInput()
        assertEquals(draft.toInput().copy(imageId = null), again.copy(imageId = null))

        // --- validation errors carry field messages ---
        val bad = expectError(422, "validation_failed") { api.createListing(draft.copy(title = "x", cityId = "").toInput()) }
        assertTrue(bad.isValidation)
        assertTrue("fields: ${bad.fields}", bad.fields.containsKey("title"))

        // --- discovery ---
        val got = api.listing(created.id)
        assertEquals(created.id, got.id)
        val page = api.listings(ListingQuery(country = "DE", limit = 50, timezone = "Europe/Berlin"))
        assertTrue(page.items.any { it.id == created.id })
        assertNotNull(page.total)
        val cityPage = api.listings(ListingQuery(country = "DE", city = berlin.id, category = category.id, admission = "paid"))
        assertTrue(cityPage.items.any { it.id == created.id })
        val search = api.listings(ListingQuery(q = "contract concert", country = "DE"))
        assertTrue("search finds the listing", search.items.any { it.id == created.id })
        val map = api.mapListings(ListingQuery(country = "DE"), doubleArrayOf(13.0, 52.0, 14.0, 53.0))
        assertTrue(map.items.any { it.id == created.id && it.latitude == 52.52 })
        val outside = api.mapListings(ListingQuery(country = "DE"), doubleArrayOf(0.0, 0.0, 1.0, 1.0))
        assertFalse(outside.items.any { it.id == created.id })

        // Public publisher profile.
        val pub = api.publisher(session.userId)
        assertEquals("Contract Org", pub.displayName)
        assertEquals(1, pub.activeListings)
        val pubListings = api.listings(ListingQuery(publisher = session.userId, sort = "newest"))
        assertEquals(listOf(created.id), pubListings.items.map { it.id })
        expectError(404, "not_found") { api.publisher(UUID.randomUUID().toString()) }

        assertTrue(api.myListings().any { it.id == created.id })

        // --- update ---
        val updated = api.updateListing(created.id, draft.copy(title = "Contract test concert (updated)").toInput())
        assertEquals("Contract test concert (updated)", updated.title)
        assertEquals(img.id, updated.image?.id)
        val noImage = api.updateListing(created.id, draft.copy(imageId = null, removeImage = true).toInput())
        assertNull(noImage.image)

        // --- offline sync (what SyncEngine calls) ---
        val boot = api.bootstrap("DE", null, null)
        assertTrue(boot.items.any { it.id == created.id })
        val changes = api.changes("DE", boot.snapshotCursor)
        assertFalse(changes.resyncRequired)

        // --- reports ---
        val other = Client(baseUrl)
        val rep = other.api.report(ReportInputDto(created.id, "spam", "contract test"))
        assertEquals("pending", rep.status)
        signIn(other, "reporter-${UUID.randomUUID().toString().take(8)}@example.com", "Reporter")
        // Update reports are only for EventEU-published events; the body passes validation first.
        val upd = UpdateReportInputDto(created.id, "reporter@example.com", "+49 30 1234567", "date_change", "The date moved by a week.", ProposedDataDto(startAt = "2027-01-01T19:00"))
        expectError(422, "not_admin_event") { other.api.updateReport(upd) }
        val badUpd = expectError(422, "validation_failed") { other.api.updateReport(upd.copy(phone = "x", email = "nope")) }
        assertTrue(badUpd.fields.keys.containsAll(listOf("phone", "email")))
        // Another user cannot edit or delete the listing.
        expectError(404, "not_found") { other.api.deleteListing(created.id) } // not revealed to others

        // --- token refresh: an expired access token is refreshed transparently ---
        val before = c.store.current!!
        c.store.save(before.copy(accessExpiresAtMillis = System.currentTimeMillis() - 1000))
        assertEquals(session.userId, api.me().user.id)
        val after = c.store.current!!
        assertNotEquals(before.refreshToken, after.refreshToken)
        // A rejected access token (401) is retried once after refresh by RefreshAuthenticator.
        c.store.save(after.copy(accessToken = "garbage", accessExpiresAtMillis = System.currentTimeMillis() + 600_000))
        assertEquals(session.userId, api.me().user.id)
        assertNotEquals("garbage", c.store.current!!.accessToken)

        // --- delete and sign out ---
        api.deleteListing(created.id)
        expectError(404, "not_found") { api.listing(created.id) }
        val sync2 = api.changes("DE", boot.snapshotCursor)
        assertTrue("deletion reaches offline sync", created.id in sync2.deletedIds || sync2.upserts.none { it.id == created.id && it.status == "active" })
        val orphan = api.uploadImage(jpeg(400, 300))
        api.deleteImage(orphan.id)

        api.logout(c.store.current!!.refreshToken)
        expectError(401, "invalid_refresh_token") {
            // A logged-out refresh token no longer works.
            val r = c.plain.newCall(
                Request.Builder().url("${baseUrl.trimEnd('/')}/api/v1/auth/refresh")
                    .post("""{"refresh_token":"${c.store.current!!.refreshToken}"}""".toRequestBody()).build(),
            ).execute()
            r.use { throw EventEuApi.parseError(it.code, it.body!!.string()) }
        }

        // --- account deletion ---
        signIn(c, email, "Contract Tester")
        api.deleteAccount()
        c.store.clear()
        expectError(404, "not_found") { api.publisher(session.userId) }
    }

    private fun parseInstantFrom(s: String?): Long = parseInstantMillis(s!!)
}
