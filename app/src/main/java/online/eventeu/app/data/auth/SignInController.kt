package online.eventeu.app.data.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** [error] is set after every attempt that did not end in a session. */
data class SignInState(val busy: Boolean = false, val error: Throwable? = null)

/**
 * Runs sign-in outside the screens. Android may recreate the activity, or the person may leave the
 * screen, while Google's window is open; the answer must still be used and its error still shown.
 */
class SignInController(private val scope: CoroutineScope, store: SessionStore) {
    private val mutable = MutableStateFlow(SignInState())
    val state: StateFlow<SignInState> = mutable.asStateFlow()

    init {
        // A session the server refused must not just vanish from the screen.
        store.onRejected = { mutable.value = SignInState(error = it) }
    }

    fun start(attempt: suspend () -> Result<Session>) {
        if (mutable.value.busy) return
        mutable.value = SignInState(busy = true)
        scope.launch {
            val error = try {
                attempt().exceptionOrNull()
            } catch (e: CancellationException) {
                mutable.value = SignInState(error = e)
                throw e
            } catch (e: Exception) {
                e
            }
            mutable.value = SignInState(error = error)
        }
    }

    fun fail(error: Throwable) {
        mutable.value = SignInState(error = error)
    }
}
