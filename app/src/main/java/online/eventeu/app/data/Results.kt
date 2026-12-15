package online.eventeu.app.data

import kotlin.coroutines.cancellation.CancellationException

/**
 * Like [runCatching], but for code that suspends: cancellation is passed on instead of being
 * turned into a failure, so a cancelled screen or job really stops. Only ordinary exceptions
 * become [Result.failure]; errors such as OutOfMemoryError are not caught.
 */
inline fun <R> resultOf(block: () -> R): Result<R> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
