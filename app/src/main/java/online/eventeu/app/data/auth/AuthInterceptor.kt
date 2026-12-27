package online.eventeu.app.data.auth

import okhttp3.Authenticator
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import online.eventeu.app.data.api.ApiJson
import online.eventeu.app.data.api.Envelope
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.RefreshInput
import online.eventeu.app.data.api.RefreshResponse
import java.time.OffsetDateTime

private const val AUTH_HEADER = "Authorization"

/** Adds the access token to requests and refreshes it shortly before it expires. */
class AuthInterceptor(private val refresher: TokenRefresher) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        if (req.header(AUTH_HEADER) != null || req.url.encodedPath.contains("/auth/")) return chain.proceed(req)
        val session = refresher.store.current ?: return chain.proceed(req)
        val token = if (session.accessExpiresAtMillis - System.currentTimeMillis() < 30_000) {
            refresher.refresh(session.accessToken) ?: session.accessToken
        } else {
            session.accessToken
        }
        return chain.proceed(req.newBuilder().header(AUTH_HEADER, "Bearer $token").build())
    }
}

/** On HTTP 401, rotates the refresh token once and retries; signs out if rotation fails. */
class RefreshAuthenticator(private val refresher: TokenRefresher) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (response.request.url.encodedPath.contains("/auth/")) return null
        if (response.priorResponse != null) return null // already retried once
        val used = response.request.header(AUTH_HEADER)?.removePrefix("Bearer ") ?: return null
        val fresh = refresher.refresh(used) ?: return null
        return response.request.newBuilder().header(AUTH_HEADER, "Bearer $fresh").build()
    }
}

/**
 * Serialises refresh-token rotation. The backend revokes the whole session when a rotated
 * refresh token is reused, so only one refresh may run at a time.
 */
class TokenRefresher(
    val store: SessionStore,
    baseUrl: String,
    private val plainClient: OkHttpClient,
) {
    private val refreshUrl = baseUrl.trimEnd('/').toHttpUrl().newBuilder()
        .addPathSegments("api/v1/auth/refresh").build()

    /** Returns a valid access token, or null when the session ended. */
    @Synchronized
    fun refresh(staleAccessToken: String): String? {
        val session = store.current ?: return null
        // Another thread already refreshed.
        if (session.accessToken != staleAccessToken &&
            session.accessExpiresAtMillis - System.currentTimeMillis() > 30_000
        ) return session.accessToken

        val body = ApiJson.encodeToString(RefreshInput.serializer(), RefreshInput(session.refreshToken))
            .toRequestBody("application/json".toMediaType())
        var rejection: Throwable? = null
        val result = runCatching {
            plainClient.newCall(Request.Builder().url(refreshUrl).post(body).build()).execute().use { r ->
                if (r.code == 401) { // revoked or expired: sign out
                    rejection = EventEuApi.parseError(401, r.body?.string().orEmpty())
                    return@use null
                }
                if (!r.isSuccessful) throw IllegalStateException("refresh failed: ${r.code}")
                ApiJson.decodeFromString(Envelope.serializer(RefreshResponse.serializer()), r.body!!.string()).data.tokens
            }
        }
        if (result.isFailure) return null // network issue: keep the session, try again later
        val tokens = result.getOrNull()
        if (tokens == null) {
            store.reject(rejection ?: IllegalStateException("session ended"))
            return null
        }
        val updated = session.copy(
            accessToken = tokens.accessToken,
            accessExpiresAtMillis = parseInstantMillis(tokens.accessExpiresAt),
            refreshToken = tokens.refreshToken,
        )
        store.save(updated)
        return updated.accessToken
    }
}

fun parseInstantMillis(rfc3339: String): Long =
    OffsetDateTime.parse(rfc3339).toInstant().toEpochMilli()
