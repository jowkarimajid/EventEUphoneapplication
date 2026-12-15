package online.eventeu.app.data

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.IOException

class ResultsTest {
    @Test fun successIsWrapped() {
        assertEquals(Result.success(3), resultOf { 1 + 2 })
    }

    @Test fun ordinaryExceptionsBecomeFailures() {
        val r = resultOf { throw IOException("offline") }
        assertTrue(r.exceptionOrNull() is IOException)
    }

    @Test fun cancellationIsRethrown() {
        try {
            resultOf { throw CancellationException("stop") }
            fail("expected CancellationException")
        } catch (_: CancellationException) {
        }
    }

    /** With runCatching the code after the cancelled call would still run; with resultOf it doesn't. */
    @Test fun cancelledJobStopsInsteadOfContinuing() = runTest {
        var continuedAfterCancel = false
        val job = launch(start = CoroutineStart.UNDISPATCHED) {
            resultOf { awaitCancellation() }
            continuedAfterCancel = true
        }
        job.cancel()
        job.join()
        assertFalse(continuedAfterCancel)
    }
}
