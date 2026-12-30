package online.eventeu.app.data.auth

import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInFailed
import online.eventeu.app.data.SignInNoAnswer
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.log.ErrorCode
import org.junit.Assert.assertEquals
import org.junit.Test

class SignInErrorsTest {
    private val play = listOf(PLAY_SIGNING_SHA1.first())
    private val other = listOf("7C:57:FF:9D")
    private fun code(e: Throwable, installed: List<String> = play, expected: Set<String>? = PLAY_SIGNING_SHA1) =
        signInErrorCode(e, installed, expected).id

    @Test fun everyReasonHasItsOwnCode() {
        assertEquals("E101", code(SignInCancelled("activity is cancelled by the user.")))
        assertEquals("E102", code(SignInNoAnswer()))
        assertEquals("E103", code(SignInFailed("x", ErrorCode.SIGN_IN_FAILED)))
        assertEquals("E105", code(SignInFailed("x", ErrorCode.SIGN_IN_NO_ACCOUNT)))
        assertEquals("E106", code(ApiException(401, "invalid_token", "x")))
        assertEquals("E113", code(ApiException(401, "invalid_nonce", "x")))
        assertEquals("E708", code(ApiException(403, "account_suspended", "x")))
        assertEquals("E107", code(SessionEnded(ApiException(401, "x", "x"))))
        assertEquals("E201", code(ApiException(0, "network", "x")))
        assertEquals("E103", code(IllegalStateException("keystore")))
    }

    @Test fun aCopySignedWithAnotherKeyIsNamed() {
        assertEquals("E104", code(SignInCancelled("x"), other))
        assertEquals("E104", code(SignInFailed("x", ErrorCode.SIGN_IN_NO_ACCOUNT), other))
        // A key rotated by Google Play, an unreadable signature and a debug build are no reason to say so.
        assertEquals("E101", code(SignInCancelled("x"), other + play))
        // Google Play signs with two keys; a copy with either one comes from there.
        PLAY_SIGNING_SHA1.forEach { assertEquals("E101", code(SignInCancelled("x"), listOf(it))) }
        assertEquals("E101", code(SignInCancelled("x"), emptyList()))
        assertEquals("E101", code(SignInCancelled("x"), other, expected = null))
        // Nor is a phone that cannot keep the session.
        assertEquals("E114", code(SignInFailed("x", ErrorCode.SESSION_NOT_SAVED), other))
        // Nor is a missing connection.
        assertEquals("E201", code(ApiException(0, "network", "x"), other))
    }

    @Test fun theDetailShowsTheSignatureGoogleCompares() =
        assertEquals("cancelled\nSHA-1: 7C:57:FF:9D", signInErrorDetail(SignInCancelled("cancelled"), other))
}
