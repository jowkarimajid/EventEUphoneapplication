package online.eventeu.app.data.auth

import android.content.Context
import android.util.Base64
import kotlinx.coroutines.CancellationException
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import online.eventeu.app.data.resultOf
import java.security.SecureRandom

sealed interface GoogleSignInResult {
    data class Success(val idToken: String, val nonce: String) : GoogleSignInResult
    data object Cancelled : GoogleSignInResult
    data class Failed(val message: String) : GoogleSignInResult
}

/**
 * Google Sign-In through Credential Manager (no Firebase). [serverClientId] is the *web* OAuth
 * client ID that the backend accepts as audience (served by GET /api/v1/meta google_client_id).
 * The Android OAuth client (package name + signing SHA-1) must exist in the same Google Cloud
 * project, and its ID must be in the backend's EVENTEU_GOOGLE_CLIENT_IDS.
 */
class GoogleSignInClient(private val serverClientId: String) {

    /**
     * Shows the Google account chooser. [nonce] must be the one-time nonce issued by the server
     * (POST /api/v1/auth/nonce); Google embeds it in the ID token and the server checks it.
     */
    suspend fun signIn(activityContext: Context, nonce: String): GoogleSignInResult {
        if (serverClientId.isBlank()) return GoogleSignInResult.Failed("Google Sign-In is not configured on the server")
        val manager = CredentialManager.create(activityContext)
        // First try accounts already used with the app, then the full account chooser.
        val quick = GetGoogleIdOption.Builder()
            .setServerClientId(serverClientId)
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .setNonce(nonce)
            .build()
        return try {
            extract(manager.getCredential(activityContext, GetCredentialRequest(listOf(quick))), nonce)
        } catch (e: NoCredentialException) {
            // If no Google account is immediately available, show the explicit Google button flow.
            try {
                val button = GetSignInWithGoogleOption.Builder(serverClientId).setNonce(nonce).build()
                extract(manager.getCredential(activityContext, GetCredentialRequest(listOf(button))), nonce)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GetCredentialCancellationException) {
                GoogleSignInResult.Cancelled
            } catch (e: GetCredentialException) {
                GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: e.type)
            } catch (e: Exception) {
                GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: "Google sign-in could not be completed")
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            GoogleSignInResult.Cancelled
        } catch (e: GetCredentialException) {
            GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: e.type)
        } catch (e: Exception) {
            // Credential parsing can also fail after the provider returns a result.
            GoogleSignInResult.Failed(e.message?.takeIf(String::isNotBlank) ?: "Google sign-in could not be completed")
        }
    }

    private fun extract(response: androidx.credentials.GetCredentialResponse, nonce: String): GoogleSignInResult {
        val cred = response.credential
        if (cred is CustomCredential && cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            val google = GoogleIdTokenCredential.createFrom(cred.data)
            return GoogleSignInResult.Success(google.idToken, nonce)
        }
        return GoogleSignInResult.Failed("Unsupported credential")
    }

    suspend fun clear(context: Context) {
        resultOf { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
    }

    companion object {
        /** Only for servers that predate POST /api/v1/auth/nonce. */
        fun localNonce(): String {
            val bytes = ByteArray(24).also { SecureRandom().nextBytes(it) }
            return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        }
    }
}
