package online.eventeu.app.data.auth

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SignInControllerTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun store() = SessionStore(java.io.File(tmp.root, "s.bin"), object : SecretBox {
        override fun seal(plain: ByteArray) = plain
        override fun open(sealed: ByteArray) = sealed
    })

    @Test fun aFailedAttemptAlwaysLeavesAnError() = runTest {
        val controller = SignInController(this, store())
        controller.start { Result.failure(IllegalStateException("refused")) }
        assertTrue(controller.state.value.busy)
        runCurrent()
        assertEquals("refused", controller.state.value.error?.message)
        controller.start { throw IllegalStateException("thrown") }
        runCurrent()
        assertEquals("thrown", controller.state.value.error?.message)
        assertEquals(false, controller.state.value.busy)
    }

    @Test fun onlyOneAttemptRunsAndSuccessClearsTheError() = runTest {
        val controller = SignInController(this, store())
        controller.fail(IllegalStateException("old"))
        val google = CompletableDeferred<Unit>()
        var attempts = 0
        val session = Session("u", "e", "n", "a", 0, "r")
        repeat(2) { controller.start { attempts++; google.await(); Result.success(session) } }
        runCurrent()
        google.complete(Unit)
        runCurrent()
        assertEquals(1, attempts)
        assertNull(controller.state.value.error)
    }

    @Test fun aSessionTheServerEndedIsExplained() = runTest {
        val store = store()
        val controller = SignInController(this, store) { signInErrorCode(it, emptyList(), null) }
        store.reject(IllegalStateException("revoked"))
        assertEquals("revoked", controller.state.value.error?.message)
        assertEquals("E107", controller.state.value.code?.id)
    }
}
