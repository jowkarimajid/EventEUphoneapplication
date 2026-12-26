package online.eventeu.app.data.api

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

class EventEuApiTest {
    private lateinit var server: MockWebServer
    private lateinit var api: EventEuApi

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        api = EventEuApi(server.url("/").toString(), OkHttpClient())
    }

    @After
    fun tearDown() = server.shutdown()

    private fun respond(code: Int, body: String) = server.enqueue(MockResponse().setResponseCode(code).setBody(body))

    @Test
    fun `parses a listings page in the data envelope`() = runTest {
        respond(200, """
            {"data":{"items":[{"id":"a1","slug":"jazz-night","creator_type":"admin","lifecycle":"occurrence",
              "listing_type":"event","category_id":"music_concerts","category_name":"Music & Concerts",
              "title":"Jazz night","description":"Live jazz","country_code":"CY","country_name":"Cyprus",
              "city_id":"c1","city_name":"Nicosia","location_name":"","address":"",
              "start_at":"2027-01-10T18:00:00Z","end_at":"2027-01-10T21:00:00+02:00","timezone":"Europe/Nicosia",
              "attendance_type":"in_person","admission_type":"free","language_code":"en","status":"active",
              "publisher_name":"EventEU","image":{"id":"i1","url":"/media/i1.jpg","width":800,"height":600},
              "tags":["jazz"],"created_at":"2026-12-01T10:00:00Z","updated_at":"2026-12-01T10:00:00Z",
              "unknown_future_field":42}],"next_cursor":"30"}}
        """.trimIndent())

        val page = api.listings(ListingQuery(country = "CY", `when` = "weekend", free = true, timezone = "Europe/Nicosia"))

        val req = server.takeRequest()
        assertEquals("/api/v1/listings", req.requestUrl!!.encodedPath)
        assertEquals("CY", req.requestUrl!!.queryParameter("country"))
        assertEquals("weekend", req.requestUrl!!.queryParameter("when"))
        assertEquals("1", req.requestUrl!!.queryParameter("free"))
        assertEquals("Europe/Nicosia", req.requestUrl!!.queryParameter("tz"))
        assertEquals(1, page.items.size)
        val l = page.items.single()
        assertEquals("admin", l.creatorType)
        assertEquals("/media/i1.jpg", l.image?.url)
        assertEquals("30", page.nextCursor)
    }

    @Test
    fun `deleting the account sends why the person leaves`() = runTest {
        respond(204, "")
        api.deleteAccount(LeavingFeedbackDto("missing_events", "More concerts"))
        val req = server.takeRequest()
        assertEquals("DELETE", req.method)
        assertEquals("/api/v1/users/me", req.requestUrl!!.encodedPath)
        assertEquals("""{"reason":"missing_events","suggestion":"More concerts"}""", req.body.readUtf8())
    }

    @Test
    fun `text queries use the search endpoint`() = runTest {
        respond(200, """{"data":{"items":[]}}""")
        api.listings(ListingQuery(q = "jazz"))
        assertEquals("/api/v1/search", server.takeRequest().requestUrl!!.encodedPath)
    }

    @Test
    fun `meta accepts languages with Go default field names`() = runTest {
        respond(200, """
            {"data":{"listing_types":["event"],"languages":[{"Code":"en","Name":"English"},{"code":"fa","name":"فارسی"}],
             "expiry_choices_days":[7,30],"max_future_days":365,"map":{"style_url":"https://tiles.example/style.json"},
             "google_client_id":"web-client.apps.googleusercontent.com"}}
        """.trimIndent())
        val meta = api.meta()
        assertEquals(listOf("en", "fa"), meta.languages.map { it.code })
        assertEquals(listOf(7, 30), meta.expiryChoicesDays)
        assertEquals("https://tiles.example/style.json", meta.map.styleUrl)
    }

    @Test
    fun `validation errors carry field messages`() = runTest {
        respond(422, """{"error":{"code":"validation_failed","message":"invalid listing","fields":{"start_at":"too far ahead"}}}""")
        try {
            api.createListing(
                ListingInputDto(listingType = "event", categoryId = "x", title = "t", description = "d", countryCode = "CY",
                    timezone = "Europe/Nicosia", attendanceType = "online", admissionType = "free", languageCode = "en"),
            )
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(422, e.status)
            assertTrue(e.isValidation)
            assertEquals("too far ahead", e.fields["start_at"])
        }
        // Null optional fields are omitted from the request body.
        val body = server.takeRequest().body.readUtf8()
        assertFalse(body.contains("city_id"))
        assertTrue(body.contains("\"listing_type\":\"event\""))
    }

    @Test
    fun `non JSON errors still produce an ApiException`() = runTest {
        respond(502, "<html>Bad gateway</html>")
        try {
            api.countries()
            fail("expected ApiException")
        } catch (e: ApiException) {
            assertEquals(502, e.status)
            assertEquals("http_502", e.code)
        }
    }

    @Test
    fun `sync responses are parsed`() = runTest {
        respond(200, """{"data":{"country":"CY","from_cursor":10,"next_cursor":12,"has_more":false,"upserts":[],"deleted_ids":["x"],"resync_required":false}}""")
        val ch = api.changes("CY", 10)
        val req = server.takeRequest().requestUrl!!
        assertEquals("10", req.queryParameter("cursor"))
        assertEquals(listOf("x"), ch.deletedIds)
        assertEquals(12, ch.nextCursor)
    }

    @Test
    fun `relative media URLs are resolved against the API host`() {
        val base = server.url("/").toString().trimEnd('/')
        assertEquals("$base/media/a.jpg", api.absoluteUrl("/media/a.jpg"))
        assertEquals("https://cdn.example/a.jpg", api.absoluteUrl("https://cdn.example/a.jpg"))
        assertNull(api.absoluteUrl(""))
    }

    @Test
    fun `google login always sends the nonce`() = runTest {
        respond(200, """
            {"data":{"tokens":{"access_token":"a","access_expires_at":"2026-12-15T17:00:00Z",
              "refresh_token":"r","refresh_expires_at":"2027-01-15T16:00:00Z"},"user":{"id":"u1"}}}
        """.trimIndent())

        api.loginWithGoogle("id-token", "n0nce")

        val body = server.takeRequest().body.readUtf8()
        val json = ApiJson.parseToJsonElement(body).jsonObject
        assertEquals("id-token", json["id_token"]!!.jsonPrimitive.content)
        assertEquals("n0nce", json["nonce"]!!.jsonPrimitive.content)
    }

    @Test
    fun `fetches a one-time sign-in nonce from the server`() = runTest {
        respond(200, """{"data":{"nonce":"abc123","expires_in":600}}""")

        val n = api.googleNonce()

        val req = server.takeRequest()
        assertEquals("POST", req.method)
        assertEquals("/api/v1/auth/nonce", req.requestUrl!!.encodedPath)
        assertEquals("abc123", n.nonce)
        assertEquals(600, n.expiresIn)
    }
}
