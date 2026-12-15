package online.eventeu.app.data.auth

import online.eventeu.app.data.api.ApiException

/**
 * The nonce for one Google sign-in attempt, issued by the server (POST /api/v1/auth/nonce).
 * Only a server that predates that endpoint (404) gets a nonce made on the device, which such
 * a server still accepts. Every other error is passed on, so sign-in fails instead of
 * continuing without a valid nonce.
 */
suspend fun signInNonce(fetch: suspend () -> String, local: () -> String): String = try {
    fetch()
} catch (e: ApiException) {
    if (e.status == 404) local() else throw e
}
