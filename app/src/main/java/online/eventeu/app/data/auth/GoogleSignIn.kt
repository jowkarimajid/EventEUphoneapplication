package online.eventeu.app.data.auth

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.CredentialOption
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import online.eventeu.app.ads.findActivity
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.resultOf
import java.security.SecureRandom

sealed interface GoogleSignInResult {
    data class Success(val idToken: String, val nonce: String) : GoogleSignInResult
    /**
     * Closed by the person, or by Google: a wrong OAuth setup (for example a signing SHA-1 without
     * an Android client) is reported as a cancellation too, so [detail] must reach the screen.
     */
    data class Cancelled(val detail: String) : GoogleSignInResult
    /** Google neither opened a window nor answered. */
    data object NoAnswer : GoogleSignInResult
    data class Failed(val message: String, val code: ErrorCode = ErrorCode.SIGN_IN_FAILED) : GoogleSignInResult
}

/**
 * Google Sign-In through Credential Manager (no Firebase). [serverClientId] is the *web* OAuth
 * client ID that the backend accepts as audience (served by GET /api/v1/meta google_client_id).
 * The Android OAuth client (package name + signing SHA-1) must exist in the same Google Cloud
 * project; the ID token still carries the web client ID as its audience.
 */
class GoogleSignInClient(
    private val serverClientId: String,
    private val getCredential: suspend (Context, GetCredentialRequest) -> GetCredentialResponse =
        { context, request -> CredentialManager.create(context).getCredential(context, request) },
) {

    /**
     * Shows the Google account chooser. [nonce] must be the one-time nonce issued by the server
     * (POST /api/v1/auth/nonce); Google embeds it in the ID token and the server checks it.
     */
    suspend fun signIn(activityContext: Context, nonce: String): GoogleSignInResult {
        if (serverClientId.isBlank()) return GoogleSignInResult.Failed("Google Sign-In is not configured on the server", ErrorCode.SIGN_IN_NOT_CONFIGURED)
        // The person tapped a button, so the button flow comes first: unlike the bottom sheet it is
        // not hidden by Google's "sign-in prompts" setting or by earlier dismissals.
        val button = GetSignInWithGoogleOption.Builder(serverClientId).setNonce(nonce).build()
        val sheet = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setNonce(nonce)
            .build()
        val first = request(activityContext, button, nonce)
        // A cancellation is never retried: the person may have meant it.
        if (first is GoogleSignInResult.Success || first is GoogleSignInResult.Cancelled) return first
        val second = request(activityContext, sheet, nonce)
        // Without an account for the sheet, the first answer says more.
        return if (second is GoogleSignInResult.Failed && first is GoogleSignInResult.Failed) first else second
    }

    private suspend fun request(context: Context, option: CredentialOption, nonce: String): GoogleSignInResult = try {
        val response = answerOrNull(
            windowHidden = { context.findActivity()?.hasWindowFocus() != false },
        ) { getCredential(context, GetCredentialRequest(listOf(option))) }
        if (response == null) GoogleSignInResult.NoAnswer else extract(response, nonce)
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialCancellationException) {
        GoogleSignInResult.Cancelled(e.message?.takeIf(String::isNotBlank) ?: e.type)
    } catch (e: GetCredentialException) {
        GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: e.type, codeOf(e))
    } catch (e: GoogleIdTokenParsingException) {
        GoogleSignInResult.Failed(e.message.orEmpty(), ErrorCode.GOOGLE_ANSWER_UNREADABLE)
    } catch (e: Exception) {
        // Credential parsing can also fail after the provider returns a result.
        GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: "Google sign-in could not be completed")
    }

    private fun codeOf(e: GetCredentialException): ErrorCode = when (e) {
        is NoCredentialException -> ErrorCode.SIGN_IN_NO_ACCOUNT
        is GetCredentialProviderConfigurationException, is GetCredentialUnsupportedException -> ErrorCode.GOOGLE_SERVICES_MISSING
        is GetCredentialInterruptedException -> ErrorCode.SIGN_IN_INTERRUPTED
        else -> ErrorCode.SIGN_IN_FAILED
    }

    private fun extract(response: GetCredentialResponse, nonce: String): GoogleSignInResult {
        val cred = response.credential
        if (cred is CustomCredential && cred.type in TOKEN_TYPES) {
            val google = GoogleIdTokenCredential.createFrom(cred.data)
            return GoogleSignInResult.Success(google.idToken, nonce)
        }
        return GoogleSignInResult.Failed("Unsupported credential: ${cred.type}", ErrorCode.GOOGLE_ANSWER_UNREADABLE)
    }

    suspend fun clear(context: Context) {
        resultOf { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    companion object {
        /** The button flow has a type of its own, which some providers answer with. */
        private val TOKEN_TYPES = setOf(
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL,
            GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_SIWG_CREDENTIAL,
        )

        /** Only for servers that predate POST /api/v1/auth/nonce. */
        fun localNonce(): String {
            val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }
    }
}

/**
 * Runs [ask], or returns null when it gives no answer while [windowHidden] stays true (the app is
 * still in front, so Google shows nothing) for [quietSeconds] in a row. Time the person spends in
 * Google's own window does not count.
 */
internal suspend fun <T : Any> answerOrNull(
    quietSeconds: Int = 12,
    windowHidden: () -> Boolean,
    ask: suspend () -> T,
): T? = coroutineScope {
    var gaveUp = false
    val answer = async { ask() }
    val watchdog = launch {
        var quiet = 0
        while (quiet < quietSeconds) {
            delay(1_000)
            quiet = if (windowHidden()) quiet + 1 else 0
        }
        gaveUp = true
        answer.cancel()
    }
    try {
        answer.await()
    } catch (e: CancellationException) {
        if (gaveUp) null else throw e
    } finally {
        watchdog.cancel()
    }
}
