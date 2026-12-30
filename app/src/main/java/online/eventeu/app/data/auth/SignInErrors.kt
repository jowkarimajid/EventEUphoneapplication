package online.eventeu.app.data.auth

import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInFailed
import online.eventeu.app.data.SignInNoAnswer
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.ErrorLog
import online.eventeu.app.data.log.errorCode

/**
 * The code of a sign-in that did not succeed. Google does not say when it refuses the app's
 * signature, so a copy signed with another key than [expectedSha1] (null: any key) is named here.
 */
fun signInErrorCode(error: Throwable, installedSha1: List<String>, expectedSha1: Set<String>?): ErrorCode {
    val otherKey = expectedSha1 != null && installedSha1.isNotEmpty() && expectedSha1.none { it in installedSha1 }
    return when (error) {
        is SessionEnded -> ErrorCode.SESSION_ENDED
        is SignInNoAnswer -> ErrorCode.SIGN_IN_NO_ANSWER
        is SignInCancelled -> if (otherKey) ErrorCode.SIGN_IN_WRONG_COPY else ErrorCode.SIGN_IN_CANCELLED
        is SignInFailed ->
            // These two do not depend on the signature.
            if (otherKey && error.code != ErrorCode.SESSION_NOT_SAVED && error.code != ErrorCode.SIGN_IN_NOT_CONFIGURED) {
                ErrorCode.SIGN_IN_WRONG_COPY
            } else {
                error.code
            }
        is ApiException -> errorCode(ErrorCode.SIGN_IN_REFUSED, error)
        else -> errorCode(ErrorCode.SIGN_IN_FAILED, error)
    }
}

/** The technical line of a sign-in error, with the signature that Google compares. */
fun signInErrorDetail(error: Throwable, installedSha1: List<String>): String = when (error) {
    is SessionEnded -> ErrorLog.describe(error.cause ?: error)
    is SignInCancelled, is SignInFailed ->
        (listOf(error.message.orEmpty()) + installedSha1.map { "SHA-1: $it" }).joinToString("\n")
    else -> ErrorLog.describe(error)
}
