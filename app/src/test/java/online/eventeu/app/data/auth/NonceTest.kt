package online.eventeu.app.data.auth

import kotlinx.coroutines.test.runTest
import online.eventeu.app.data.api.ApiException
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class NonceTest {
    @Test fun usesTheServerNonce() = runTest {
        assertEquals("srv", signInNonce(fetch = { "srv" }, local = { fail("must not fall back"); "" }))
    }

    @Test fun fallsBackOnlyWhenTheEndpointIsMissing() = runTest {
        assertEquals("local", signInNonce(fetch = { throw ApiException(404, "not_found", "no route") }, local = { "local" }))
    }

    @Test fun otherErrorsStopSignIn() = runTest {
        for (status in listOf(0, 429, 500)) {
            try {
                signInNonce(fetch = { throw ApiException(status, "x", "x") }, local = { "local" })
                fail("status $status must not fall back")
            } catch (e: ApiException) {
                assertEquals(status, e.status)
            }
        }
    }
}
