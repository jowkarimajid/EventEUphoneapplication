package online.eventeu.app.data

import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs a follow-up step that must not undo a server change that already succeeded, such as
 * caching a listing in Room after the server saved it. A failure is reported to [onError] and
 * swallowed; cancellation is always passed on.
 */
suspend fun bestEffort(onError: (Exception) -> Unit, block: suspend () -> Unit) {
    try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        onError(e)
    }
}
