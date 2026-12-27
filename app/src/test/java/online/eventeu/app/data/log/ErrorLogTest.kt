package online.eventeu.app.data.log

import android.database.sqlite.SQLiteFullException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import online.eventeu.app.data.api.ApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

@RunWith(RobolectricTestRunner::class)
class ErrorLogTest {
    @get:Rule val tmp = TemporaryFolder()
    private val scope = CoroutineScope(Job())
    private var now = 1_800_000_000_000L
    private val file by lazy { File(tmp.root, "errors.json") }
    private fun log() = ErrorLog(file, scope) { now }
    private fun written() = runBlocking { scope.coroutineContext.job.children.toList().joinAll() }

    private fun network(cause: Throwable) = ApiException(0, "network", "x", cause = cause)

    @Test
    fun `every code is unique and found by its id`() {
        assertEquals(30, ErrorCode.entries.map { it.id }.toSet().size)
        assertEquals(30, ErrorCode.entries.map { it.title }.toSet().size)
        ErrorCode.entries.forEach { assertEquals(it, ErrorCode.byId(it.id)) }
    }

    @Test
    fun `the code names the connection or the server before the step`() {
        fun code(e: Throwable, step: ErrorCode = ErrorCode.SYNC) = errorCode(step, e).id
        assertEquals("E201", code(network(UnknownHostException())))
        assertEquals("E202", code(network(SocketTimeoutException())))
        assertEquals("E203", code(network(SSLHandshakeException("x"))))
        assertEquals("E204", code(ApiException(503, "http_503", "x")))
        assertEquals("E205", code(ApiException(429, "rate", "x")))
        assertEquals("E206", code(ApiException(500, ApiException.BAD_RESPONSE, "x")))
        assertEquals("E207", code(ApiException(401, "unauthorized", "x")))
        assertEquals("E106", code(ApiException(401, "unauthorized", "x"), ErrorCode.SIGN_IN_REFUSED))
        assertEquals("E601", code(ApiException(422, "validation_failed", "x"), ErrorCode.LISTING_REFUSED))
        assertEquals("E903", code(SQLiteFullException()))
        assertEquals("E301", code(IllegalStateException()))
    }

    @Test
    fun `errors survive a restart, newest first, and disappear after a week`() {
        val log = log()
        log.record(ErrorCode.SYNC, network(UnknownHostException("eventeu.online")))
        now += 60_000
        log.record(ErrorCode.PROFILE, IllegalStateException("odd"))
        written()
        assertEquals(listOf("E701", "E201"), log().entries.value.map { it.code })
        assertEquals("E301", log().entries.value.last().step)
        now += ErrorLog.KEEP_MS - 30_000
        assertEquals(listOf("E701"), log().entries.value.map { it.code })
    }

    @Test
    fun `the same error again takes one line, a later one a new line`() {
        val log = log()
        repeat(3) { now += 1000; log.record(ErrorCode.SYNC, network(UnknownHostException())) }
        assertEquals(listOf(3), log.entries.value.map { it.count })
        assertEquals(now, log.entries.value.single().time)
        now += ErrorLog.REPEAT_MS + 1
        log.record(ErrorCode.SYNC, network(UnknownHostException()))
        assertEquals(listOf(1, 3), log.entries.value.map { it.count })
        written()
    }

    @Test
    fun `no address, token or link parameter is kept`() {
        val log = log()
        val token = "eyJhbGciOiJIUzI1NiJ9." + "a1B2".repeat(20)
        log.record(ErrorCode.PROFILE, IllegalStateException("for ann.b@example.test $token at https://x.test/s?key=abc"))
        val detail = log.entries.value.single().detail
        assertEquals("IllegalStateException: for [e-mail] … at https://x.test/s?…", detail)
        written()
        assertFalse(file.readText().contains("example.test"))
    }

    @Test
    fun `a crash is on the disk before the app closes`() {
        log().crashed(RuntimeException("outer", IllegalArgumentException("the cause")))
        val entry = log().entries.value.single()
        assertEquals("E901", entry.code)
        assertTrue(entry.detail, entry.detail.startsWith("IllegalArgumentException: the cause\nat online.eventeu.app"))
    }

    @Test
    fun `an exit that Android reports at every start is logged once`() {
        val log = log()
        repeat(2) { log.addEarlier(ErrorCode.NOT_RESPONDING, now - 5000, "Input dispatching timed out") }
        log.addEarlier(ErrorCode.NOT_RESPONDING, now - ErrorLog.KEEP_MS - 1, "old")
        assertEquals(listOf(1), log.entries.value.map { it.count })
        written()
    }

    @Test
    fun `an unreadable file does not stop the app`() {
        file.writeText("{broken")
        val log = log()
        assertTrue(log.entries.value.isEmpty())
        log.add(ErrorCode.MAP)
        written()
        assertEquals("E304", log().entries.value.single().code)
        runBlocking { scope.coroutineContext.job.cancelAndJoin() }
    }
}
