package online.eventeu.app.data.log

import android.database.sqlite.SQLiteBlobTooBigException
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteReadOnlyDatabaseException
import android.system.ErrnoException
import android.system.OsConstants
import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import online.eventeu.app.ads.adLoadCode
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
import java.io.IOException
import java.net.ConnectException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertificateException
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
        assertEquals(100, ErrorCode.entries.map { it.id }.toSet().size)
        assertEquals(100, ErrorCode.entries.map { it.title }.toSet().size)
        ErrorCode.entries.forEach { assertEquals(it, ErrorCode.byId(it.id)) }
    }

    @Test
    fun `the code names the connection or the server before the step`() {
        fun code(e: Throwable, step: ErrorCode = ErrorCode.SYNC) = errorCode(step, e).id
        assertEquals("E201", code(network(IOException())))
        assertEquals("E208", code(network(PhoneOfflineException(UnknownHostException()))))
        assertEquals("E209", code(network(UnknownHostException())))
        assertEquals("E210", code(network(ConnectException())))
        assertEquals("E211", code(network(SocketException("Connection reset"))))
        assertEquals("E218", code(network(SSLHandshakeException("x").apply { initCause(CertificateException()) })))
        // Pictures are loaded without the API client.
        assertEquals("E209", code(UnknownHostException(), ErrorCode.EVENT_PICTURE))
        assertEquals("E313", code(IOException("bad file"), ErrorCode.EVENT_PICTURE))
        assertEquals("E202", code(network(SocketTimeoutException())))
        assertEquals("E203", code(network(SSLHandshakeException("x"))))
        assertEquals("E204", code(ApiException(500, "internal", "x", ref = "EU-API-LST-INT01")))
        assertEquals("E213", code(ApiException(500, "internal", "x", ref = "EU-API-LST-DB08")))
        assertEquals("E214", code(ApiException(503, "maintenance", "x")))
        assertEquals("E215", code(ApiException(502, "http_502", "x")))
        assertEquals("E212", code(ApiException(500, ApiException.HTML_RESPONSE, "x")))
        assertEquals("E216", code(ApiException(403, "forbidden", "x")))
        assertEquals("E217", code(ApiException(413, "image_too_large", "x"), ErrorCode.PICTURE_NOT_SENT))
        assertEquals("E608", code(ApiException(422, "image_invalid", "x"), ErrorCode.PICTURE_NOT_SENT))
        assertEquals("E205", code(ApiException(429, "rate", "x")))
        assertEquals("E206", code(ApiException(500, ApiException.BAD_RESPONSE, "x")))
        assertEquals("E207", code(ApiException(401, "unauthorized", "x")))
        assertEquals("E106", code(ApiException(401, "unauthorized", "x"), ErrorCode.SIGN_IN_REFUSED))
        assertEquals("E601", code(ApiException(422, "validation_failed", "x"), ErrorCode.LISTING_REFUSED))
        assertEquals("E605", code(ApiException(422, "x", "x", mapOf("title" to "x")), ErrorCode.LISTING_REFUSED))
        assertEquals("E606", code(ApiException(404, "x", "x"), ErrorCode.LISTING_REFUSED))
        assertEquals("E607", code(ApiException(409, "x", "x"), ErrorCode.LISTING_REFUSED))
        assertEquals("E301", code(IllegalStateException()))
    }

    @Test
    fun `the database and the phone have their own codes, also as a cause`() {
        fun code(e: Throwable) = errorCode(ErrorCode.SYNC, RuntimeException("outer", e)).id
        assertEquals("E903", code(SQLiteFullException()))
        assertEquals("E903", code(IOException("write failed", ErrnoException("write", OsConstants.ENOSPC))))
        assertEquals("E904", code(OutOfMemoryError()))
        assertEquals("E908", code(CorruptionException("x")))
        assertEquals("E920", code(SQLiteException()))
        assertEquals("E921", code(SQLiteDatabaseCorruptException()))
        assertEquals("E922", code(SQLiteCantOpenDatabaseException()))
        assertEquals("E923", code(SQLiteDatabaseLockedException()))
        assertEquals("E924", code(SQLiteDiskIOException()))
        assertEquals("E925", code(SQLiteConstraintException()))
        assertEquals("E926", code(SQLiteReadOnlyDatabaseException()))
        assertEquals("E927", code(SQLiteBlobTooBigException()))
        assertEquals("E928", code(IllegalStateException("A migration from 5 to 6 was required but not found.")))
    }

    @Test
    fun `every kind of ad failure has its code`() =
        assertEquals(
            listOf("E804", "E803", "E802", "E801", "E805", "E801"),
            listOf(0, 1, 2, 3, 8, 9).map { adLoadCode(it).id },
        )

    @Test
    fun `the support guide explains every code`() {
        val guide = File("../docs/error-codes.md").readText()
        assertEquals(emptyList<String>(), ErrorCode.entries.map { it.id }.filter { "| $it |" !in guide })
    }

    @Test
    fun `the server's own code is in the technical line`() = assertEquals(
        "HTTP 422 validation_failed (EU-API-LST-VAL422): bad [title]",
        ErrorLog.describe(ApiException(422, "validation_failed", "bad", mapOf("title" to "secret"), ref = "EU-API-LST-VAL422")),
    )

    @Test
    fun `errors survive a restart, newest first, and disappear after a week`() {
        val log = log()
        log.record(ErrorCode.SYNC, network(UnknownHostException("eventeu.online")))
        now += 60_000
        log.record(ErrorCode.PROFILE, IllegalStateException("odd"))
        written()
        assertEquals(listOf("E701", "E209"), log().entries.value.map { it.code })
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
