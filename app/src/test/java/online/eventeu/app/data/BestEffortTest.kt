package online.eventeu.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class BestEffortTest {
    @Test fun failureIsReportedAndSwallowed() = runTest {
        val errors = mutableListOf<Exception>()
        bestEffort({ errors += it }) { throw IOException("disk full") }
        assertEquals(1, errors.size)
        assertTrue(errors.single() is IOException)
    }

    @Test fun successReportsNothing() = runTest {
        var ran = false
        bestEffort({ fail("no error expected") }) { ran = true }
        assertTrue(ran)
    }

    @Test fun cancellationIsPassedOn() = runTest {
        try {
            bestEffort({ fail("cancellation must not be swallowed") }) { throw CancellationException("stop") }
            fail("expected CancellationException")
        } catch (_: CancellationException) {
        }
    }

    /** Mirrors ListingRepository.create: the server result is returned even if caching fails. */
    @Test fun serverResultSurvivesCacheFailure() = runTest {
        suspend fun create(): String = "listing-1".also { bestEffort({}) { error("SQLite failure") } }
        assertEquals("listing-1", create())
    }
}
