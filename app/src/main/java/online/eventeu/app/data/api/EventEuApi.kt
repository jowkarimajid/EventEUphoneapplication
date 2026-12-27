package online.eventeu.app.data.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import kotlin.coroutines.resumeWithException

/** A failed API call. [status] is 0 for network failures. */
class ApiException(
    val status: Int,
    val code: String,
    override val message: String,
    val fields: Map<String, String> = emptyMap(),
    cause: Throwable? = null,
    /** The server's own error code, for example "EU-API-LST-VAL422"; empty when it named none. */
    val ref: String = "",
) : Exception(message, cause) {
    val isNetwork get() = status == 0
    val isUnauthorized get() = status == 401
    val isValidation get() = status == 422 || code == "validation_failed"

    companion object {
        /** [code] of an answer that arrived but is not what this app understands. */
        const val BAD_RESPONSE = "bad_response"

        /** A web page instead of data, usually the sign-in page of a public Wi-Fi. */
        const val HTML_RESPONSE = "html_response"
    }
}

val ApiJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
    encodeDefaults = true
}

/** Query filters shared by /listings, /search and /map/listings. */
data class ListingQuery(
    val q: String? = null,
    val country: String? = null,
    val city: String? = null,
    val category: String? = null,
    val type: String? = null,
    val admission: String? = null,
    val attendance: String? = null,
    val language: String? = null,
    val `when`: String? = null,
    val from: String? = null,
    val to: String? = null,
    val free: Boolean = false,
    val sort: String? = null,
    val timezone: String? = null,
    /** Only this ordinary publisher's listings (public profile). */
    val publisher: String? = null,
    val limit: Int = 30,
    val offset: Int = 0,
) {
    fun applyTo(b: HttpUrl.Builder) {
        fun p(name: String, v: String?) { if (!v.isNullOrBlank()) b.addQueryParameter(name, v) }
        p("q", q); p("country", country); p("city", city); p("category", category); p("type", type)
        p("admission", admission); p("attendance", attendance); p("language", language); p("when", `when`)
        p("from", from); p("to", to)
        p("sort", sort); p("tz", timezone); p("publisher", publisher)
        if (free) b.addQueryParameter("free", "1")
        b.addQueryParameter("limit", limit.toString())
        if (offset > 0) b.addQueryParameter("offset", offset.toString())
    }
}

/**
 * Thin client for the EventEU API v1. The [client] is expected to carry the bearer-token
 * interceptor and refresh authenticator (see [AuthInterceptor]).
 */
class EventEuApi(baseUrl: String, private val client: OkHttpClient) {
    private val base: HttpUrl = baseUrl.trimEnd('/').toHttpUrl()
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    /** Resolves relative URLs returned by the API (for example "/media/..."). */
    fun absoluteUrl(pathOrUrl: String?): String? {
        if (pathOrUrl.isNullOrBlank()) return null
        return base.resolve(pathOrUrl)?.toString()
    }

    // --- reference data ---
    suspend fun meta(): MetaDto = get(url("meta"), MetaDto.serializer())
    suspend fun categories(): List<CategoryDto> = get(url("categories"), PageDto.serializer(CategoryDto.serializer())).items
    suspend fun subcategories(categoryId: String): List<SubcategoryDto> =
        get(url("categories", categoryId, "subcategories"), PageDto.serializer(SubcategoryDto.serializer())).items
    suspend fun countries(): List<CountryDto> = get(url("countries"), PageDto.serializer(CountryDto.serializer())).items
    suspend fun cities(country: String): List<CityDto> =
        get(url("countries", country, "cities"), PageDto.serializer(CityDto.serializer())).items
    suspend fun createCity(country: String, name: String): CityDto =
        post(url("countries", country, "cities"), CityCreateInputDto(name), CityCreateInputDto.serializer(), CityDto.serializer())

    // --- discovery ---
    suspend fun listings(query: ListingQuery): PageDto<ListingDto> {
        val endpoint = if (!query.q.isNullOrBlank()) "search" else "listings"
        val b = url(endpoint).newBuilder().also(query::applyTo)
        return get(b.build(), PageDto.serializer(ListingDto.serializer()))
    }

    suspend fun listing(id: String): ListingDto = get(url("listings", id), ListingDto.serializer())
    suspend fun publisher(id: String): PublisherDto = get(url("publishers", id), PublisherDto.serializer())

    suspend fun mapListings(query: ListingQuery, bbox: DoubleArray): MapResponse {
        val b = url("map", "listings").newBuilder().also(query.copy(limit = 1000)::applyTo)
        b.addQueryParameter("bbox", bbox.joinToString(","))
        return get(b.build(), MapResponse.serializer())
    }

    // --- auth and account ---
    /** One-time nonce for Google sign-in (valid once, for [NonceDto.expiresIn] seconds). */
    suspend fun googleNonce(): NonceDto =
        call(Request.Builder().url(url("auth", "nonce")).post(ByteArray(0).toRequestBody(jsonType)).build(), NonceDto.serializer())

    suspend fun loginWithGoogle(idToken: String, nonce: String): LoginResponse =
        post(url("auth", "google"), GoogleLoginInput(idToken, nonce), GoogleLoginInput.serializer(), LoginResponse.serializer())

    suspend fun logout(refreshToken: String) {
        send(Request.Builder().url(url("auth", "logout")).post(encode(RefreshInput(refreshToken), RefreshInput.serializer())).build())
    }

    suspend fun me(): MeResponse = get(url("users", "me"), MeResponse.serializer())
    suspend fun updateProfile(input: ProfileInputDto): ProfileDto =
        put(url("users", "me", "profile"), input, ProfileInputDto.serializer(), ProfileDto.serializer())
    suspend fun privateContact(): PrivateContactDto =
        get(url("users", "me", "contact"), PrivateContactDto.serializer())
    suspend fun updatePrivateContact(input: PrivateContactInputDto): PrivateContactDto =
        put(url("users", "me", "contact"), input, PrivateContactInputDto.serializer(), PrivateContactDto.serializer())
    suspend fun deleteAccount(feedback: LeavingFeedbackDto) {
        send(Request.Builder().url(url("users", "me")).delete(encode(feedback, LeavingFeedbackDto.serializer())).build())
    }
    suspend fun myListings(): List<ListingDto> =
        get(url("users", "me", "listings"), PageDto.serializer(ListingDto.serializer())).items

    // --- publishing ---
    /** With a [key] (a UUID) the server publishes the listing once, however often this is repeated. */
    suspend fun createListing(input: ListingInputDto, key: String? = null): ListingDto {
        val request = Request.Builder().url(url("listings")).post(encode(input, ListingInputDto.serializer()))
        key?.let { request.header("Idempotency-Key", it) }
        return call(request.build(), ListingDto.serializer())
    }
    suspend fun updateListing(id: String, input: ListingInputDto): ListingDto =
        put(url("listings", id), input, ListingInputDto.serializer(), ListingDto.serializer())
    suspend fun deleteListing(id: String) { send(Request.Builder().url(url("listings", id)).delete().build()) }

    suspend fun uploadImage(bytes: ByteArray, mimeType: String = "image/jpeg"): UploadedImageDto {
        val body = MultipartBody.Builder().setType(MultipartBody.FORM)
            .addFormDataPart("image", "upload.jpg", bytes.toRequestBody(mimeType.toMediaType()))
            .build()
        return call(Request.Builder().url(url("images")).post(body).build(), UploadedImageDto.serializer())
    }
    suspend fun deleteImage(id: String) { send(Request.Builder().url(url("images", id)).delete().build()) }

    // --- reports ---
    suspend fun report(input: ReportInputDto): SubmittedDto =
        post(url("reports"), input, ReportInputDto.serializer(), SubmittedDto.serializer())
    suspend fun updateReport(input: UpdateReportInputDto): SubmittedDto =
        post(url("event-update-reports"), input, UpdateReportInputDto.serializer(), SubmittedDto.serializer())

    // --- sync ---
    suspend fun bootstrap(country: String, city: String?, pageToken: String?, limit: Int = 200): BootstrapPageDto {
        val b = url("sync", "bootstrap").newBuilder().addQueryParameter("country", country)
            .addQueryParameter("limit", limit.toString())
        if (!city.isNullOrBlank()) b.addQueryParameter("city", city)
        if (!pageToken.isNullOrBlank()) b.addQueryParameter("page_token", pageToken)
        return get(b.build(), BootstrapPageDto.serializer())
    }

    /** [opened] lets the server count people who use the app; its other requests are rare. */
    suspend fun changes(country: String, cursor: Long, limit: Int = 500, opened: Boolean = false): ChangesDto {
        val b = url("sync", "listings").newBuilder().addQueryParameter("country", country)
            .addQueryParameter("cursor", cursor.toString()).addQueryParameter("limit", limit.toString())
        val request = Request.Builder().url(b.build()).get()
        if (opened) request.header("X-EventEU-Open", "1")
        return call(request.build(), ChangesDto.serializer())
    }

    // --- plumbing ---
    private fun url(vararg segments: String): HttpUrl {
        val b = base.newBuilder().addPathSegment("api").addPathSegment("v1")
        segments.forEach { b.addPathSegment(it) }
        return b.build()
    }

    private fun <I> encode(body: I, ser: KSerializer<I>): RequestBody =
        ApiJson.encodeToString(ser, body).toRequestBody(jsonType)

    private suspend fun <T> get(url: HttpUrl, ser: KSerializer<T>): T = call(Request.Builder().url(url).get().build(), ser)
    private suspend fun <I, T> post(url: HttpUrl, body: I, inSer: KSerializer<I>, ser: KSerializer<T>): T =
        call(Request.Builder().url(url).post(encode(body, inSer)).build(), ser)
    private suspend fun <I, T> put(url: HttpUrl, body: I, inSer: KSerializer<I>, ser: KSerializer<T>): T =
        call(Request.Builder().url(url).put(encode(body, inSer)).build(), ser)

    private suspend fun <T> call(request: Request, ser: KSerializer<T>): T {
        val text = send(request)
        return withContext(Dispatchers.Default) {
            try {
                ApiJson.decodeFromString(Envelope.serializer(ser), text).data
            } catch (e: Exception) {
                val code = if (text.trimStart().startsWith("<")) ApiException.HTML_RESPONSE else ApiException.BAD_RESPONSE
                throw ApiException(500, code, "Unexpected server response", cause = e)
            }
        }
    }

    /** Executes the request and returns the body text of a 2xx response. */
    private suspend fun send(request: Request): String {
        val response = try {
            client.newCall(request).await()
        } catch (e: IOException) {
            throw ApiException(0, "network", e.message ?: "Network unavailable", cause = e)
        }
        return response.use { r ->
            val body = withContext(Dispatchers.IO) { r.body?.string().orEmpty() }
            if (!r.isSuccessful) throw parseError(r.code, body)
            body
        }
    }

    companion object {
        fun parseError(status: Int, body: String): ApiException {
            val err = runCatching { ApiJson.decodeFromString(ErrorEnvelope.serializer(), body).error }.getOrNull()
            return ApiException(
                status = status,
                code = err?.code?.ifBlank { null } ?: "http_$status",
                message = err?.message?.ifBlank { null } ?: "Request failed ($status)",
                fields = err?.fields.orEmpty(),
                ref = err?.ref.orEmpty(),
            )
        }
    }
}

/** Suspends until the call completes; cancels the HTTP call when the coroutine is cancelled. */
suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) {
            cont.resume(response) { _, _, _ -> response.close() }
        }

        override fun onFailure(call: Call, e: IOException) {
            if (!cont.isCancelled) cont.resumeWithException(e)
        }
    })
    cont.invokeOnCancellation { runCatching { cancel() } }
}
