package online.eventeu.app.data.auth

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Plain XOR "encryption" so the test runs without the Android Keystore. */
private class FakeBox : SecretBox {
    override fun seal(plain: ByteArray) = plain.map { (it.toInt() xor 0x5A).toByte() }.toByteArray()
    override fun open(sealed: ByteArray) = seal(sealed)
}

@RunWith(RobolectricTestRunner::class)
class TokenRefresherTest {
    @get:Rule val tmp = TemporaryFolder()
    private lateinit var server: MockWebServer
    private lateinit var store: SessionStore

    private val expired = Session("u1", "me@example.com", "Me", "old-access", accessExpiresAtMillis = 0, refreshToken = "r1")

    @Before
    fun setUp() {
        server = MockWebServer().apply { start() }
        store = SessionStore(tmp.newFile("session.bin").also { it.delete() }, FakeBox())
    }

    @After
    fun tearDown() = server.shutdown()

    private fun refresher() = TokenRefresher(store, server.url("/").toString(), OkHttpClient())

    @Test
    fun `session survives a restart`() {
        store.save(expired)
        val reopened = SessionStore(java.io.File(tmp.root, "session.bin"), FakeBox())
        assertEquals(expired, reopened.current)
    }

    @Test
    fun `refresh rotates both tokens`() {
        store.save(expired)
        server.enqueue(MockResponse().setBody(
            """{"data":{"tokens":{"access_token":"new-access","access_expires_at":"2099-01-01T00:00:00Z","refresh_token":"r2","refresh_expires_at":"2099-02-01T00:00:00Z","token_type":"Bearer"}}}""",
        ))
        assertEquals("new-access", refresher().refresh("old-access"))
        assertEquals("r2", store.current?.refreshToken)
        val body = server.takeRequest().body.readUtf8()
        assertEquals("""{"refresh_token":"r1"}""", body)
    }

    @Test
    fun `revoked refresh token signs the user out`() {
        store.save(expired)
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"code":"invalid_refresh_token","message":"x"}}"""))
        var reason: Throwable? = null
        store.onRejected = { reason = it }
        assertNull(refresher().refresh("old-access"))
        assertNull(store.current)
        assertEquals("x", reason?.message)
    }

    @Test
    fun `network failure keeps the session`() {
        store.save(expired)
        server.shutdown()
        assertNull(refresher().refresh("old-access"))
        assertEquals("r1", store.current?.refreshToken)
    }

    @Test
    fun `interceptor adds the bearer token and retries once after 401`() {
        store.save(expired.copy(accessExpiresAtMillis = Long.MAX_VALUE))
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse().setBody(
            """{"data":{"tokens":{"access_token":"fresh","access_expires_at":"2099-01-01T00:00:00Z","refresh_token":"r2","refresh_expires_at":"2099-02-01T00:00:00Z"}}}""",
        ))
        server.enqueue(MockResponse().setBody("""{"data":{}}"""))
        val r = refresher()
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(r)).authenticator(RefreshAuthenticator(r)).build()

        client.newCall(Request.Builder().url(server.url("/api/v1/users/me")).build()).execute().use { assertEquals(200, it.code) }

        assertEquals("Bearer old-access", server.takeRequest().getHeader("Authorization"))
        assertEquals("/api/v1/auth/refresh", server.takeRequest().path)
        assertEquals("Bearer fresh", server.takeRequest().getHeader("Authorization"))
    }
}
