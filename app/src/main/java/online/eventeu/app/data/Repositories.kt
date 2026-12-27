package online.eventeu.app.data

import online.eventeu.app.BuildConfig
import android.content.Context
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ApiJson
import online.eventeu.app.data.api.CategoryDto
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.LeavingFeedbackDto
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.api.ListingQuery
import online.eventeu.app.data.api.MetaDto
import online.eventeu.app.data.api.PageDto
import online.eventeu.app.data.api.ProfileDto
import online.eventeu.app.data.api.PrivateContactDto
import online.eventeu.app.data.api.PrivateContactInputDto
import online.eventeu.app.data.api.ProfileInputDto
import online.eventeu.app.data.api.ReportInputDto
import online.eventeu.app.data.api.SubcategoryDto
import online.eventeu.app.data.api.UpdateReportInputDto
import online.eventeu.app.data.auth.GoogleSignInClient
import online.eventeu.app.data.auth.GoogleSignInResult
import online.eventeu.app.data.auth.Session
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.parseInstantMillis
import online.eventeu.app.data.auth.signInNonce
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.DiscoverFilter
import online.eventeu.app.data.db.ListingEntity
import online.eventeu.app.data.db.MarkerRow
import online.eventeu.app.data.db.ReferenceEntity
import online.eventeu.app.data.db.toEntity
import online.eventeu.app.data.db.toMarkerSql
import online.eventeu.app.data.db.toSql
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.ErrorLog
import java.time.Instant
import java.time.ZoneId

/** Countries, cities, categories and enumerations: fetched online, cached for offline use. */
class ReferenceRepository(
    private val api: EventEuApi,
    private val db: AppDatabase,
    /** Told when a list could not be loaded and the phone has no copy of it either. */
    private val onError: (Exception) -> Unit = {},
) {
    private val dao = db.reference()
    @Volatile private var metaMemo: MetaDto? = null

    private suspend fun <T> cached(key: String, ser: KSerializer<T>, maxAgeMs: Long, fetch: suspend () -> T): T {
        val hit = dao.get(key)
        val now = System.currentTimeMillis()
        if (hit != null && now - hit.fetchedAt < maxAgeMs) {
            runCatching { return ApiJson.decodeFromString(ser, hit.json) }
        }
        return try {
            fetch().also { dao.put(ReferenceEntity(key, ApiJson.encodeToString(ser, it), now)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            hit?.let { runCatching { ApiJson.decodeFromString(ser, it.json) }.getOrNull() } ?: throw e.also(onError)
        }
    }

    suspend fun meta(): MetaDto = metaMemo ?: cached("meta", MetaDto.serializer(), HOUR) { api.meta() }.also { metaMemo = it }
    suspend fun countries(): List<CountryDto> = cached("countries", ListSerializer(CountryDto.serializer()), DAY) { api.countries() }
    suspend fun cities(country: String): List<CityDto> =
        cached("cities:$country", ListSerializer(CityDto.serializer()), DAY) { api.cities(country) }
    /** Creates or resolves a city in the server's shared reference catalogue and refreshes the local cache. */
    suspend fun addCity(country: String, name: String): CityDto {
        val city = api.createCity(country, name.trim())
        val key = "cities:$country"
        val current = runCatching {
            dao.get(key)?.json?.let { ApiJson.decodeFromString(ListSerializer(CityDto.serializer()), it) }
        }.getOrNull().orEmpty()
        val merged = (current.filterNot { it.id == city.id } + city).sortedBy { it.name.lowercase() }
        dao.put(ReferenceEntity(key, ApiJson.encodeToString(ListSerializer(CityDto.serializer()), merged), System.currentTimeMillis()))
        return city
    }
    suspend fun categories(): List<CategoryDto> =
        cached("categories", ListSerializer(CategoryDto.serializer()), DAY) { api.categories() }.sortedBy { it.sortOrder }
    suspend fun subcategories(categoryId: String): List<SubcategoryDto> =
        cached("subcategories:$categoryId", ListSerializer(SubcategoryDto.serializer()), WEEK) { api.subcategories(categoryId) }
            .sortedBy { it.sortOrder }

    /** Gets the lists the filters need without a connection, and those of the publishing form if [forPublishing]. */
    suspend fun prepareOffline(country: String, forPublishing: Boolean) {
        meta()
        countries()
        cities(country)
        val categories = categories()
        if (forPublishing) categories.forEach { subcategories(it.id) }
    }

    companion object {
        private const val HOUR = 60L * 60 * 1000
        private const val DAY = 24 * HOUR
        private const val WEEK = 7 * DAY
    }
}

/** Online results loaded so far. [nextOffset] is null when the server has no more. */
data class SearchResults(val query: ListingQuery, val items: List<ListingEntity>, val nextOffset: Int?)

class ListingRepository(
    private val api: EventEuApi,
    private val db: AppDatabase,
    /** Told when the server saved a change but the copy on the phone could not follow. */
    private val onCacheError: (Exception) -> Unit = {},
) {
    private val dao = db.listings()

    fun observe(filter: DiscoverFilter, zone: ZoneId = ZoneId.systemDefault()): Flow<List<ListingEntity>> =
        dao.observe(filter.toSql(Instant.now(), zone))

    /** Listings with a place inside the filter's area, and whether there are more than its limit. */
    suspend fun markers(filter: DiscoverFilter, zone: ZoneId = ZoneId.systemDefault()): Pair<List<MarkerRow>, Boolean> {
        val rows = dao.markers(filter.copy(limit = filter.limit + 1).toMarkerSql(Instant.now(), zone))
        return rows.take(filter.limit) to (rows.size > filter.limit)
    }

    /** True when every listing of the country has arrived on the phone. */
    suspend fun isDownloaded(country: String): Boolean = db.syncState().get(country)?.bootstrapComplete == true

    /** True for a listing that the sync keeps up to date, so opening it needs no request. */
    suspend fun isSynced(id: String): Boolean = dao.byId(id)?.synced == true

    fun observeListing(id: String): Flow<ListingEntity?> = dao.observeById(id)

    /** First page of an online search; results are cached so that they stay readable offline for a while. */
    suspend fun fetch(query: ListingQuery): SearchResults {
        val page = api.listings(query)
        return SearchResults(query, cache(page.items), page.nextOffset(query.offset))
    }

    /** [results] with the server's next page added; unchanged when there is none. */
    suspend fun fetchMore(results: SearchResults): SearchResults {
        val offset = results.nextOffset ?: return results
        val page = api.listings(results.query.copy(offset = offset))
        // The list on the server can shift between two requests, so a listing may come twice.
        val items = (results.items + cache(page.items)).distinctBy { it.id }
        return SearchResults(results.query, items, page.nextOffset(offset))
    }

    /** The backend starts again from the first result beyond [MAX_OFFSET], so paging stops there. */
    private fun PageDto<*>.nextOffset(current: Int): Int? =
        nextCursor?.toIntOrNull()?.takeIf { it in (current + 1)..MAX_OFFSET }

    suspend fun refreshListing(id: String): ListingEntity? = cache(listOf(api.listing(id))).firstOrNull()

    /** Removes a listing that the server reports as gone (deleted or expired). */
    suspend fun forget(id: String) = dao.deleteIds(listOf(id))

    private suspend fun cache(items: List<ListingDto>): List<ListingEntity> {
        val now = System.currentTimeMillis()
        val entities = items.map { dto ->
            val existing = dao.byId(dto.id)
            dto.toEntity(synced = existing?.synced == true, now = now, resolveUrl = api::absoluteUrl)
                .copy(syncRun = existing?.syncRun ?: 0)
        }
        dao.upsert(entities)
        return entities
    }

    // --- publisher ---
    /** The person's own listings from the server; a copy stays on the phone for [savedMyListings]. */
    suspend fun myListings(userId: String): List<ListingDto> = api.myListings().also { saveMyListings(userId, it) }

    /** The person's own listings as last seen online, or null when they never were. */
    suspend fun savedMyListings(userId: String): List<ListingDto>? = db.reference().get(mineKey(userId))
        ?.let { runCatching { ApiJson.decodeFromString(ListSerializer(ListingDto.serializer()), it.json) }.getOrNull() }

    suspend fun forgetMyListings(userId: String) = db.reference().delete(mineKey(userId))

    suspend fun myListing(userId: String, id: String): ListingDto = try {
        myListings(userId).firstOrNull { it.id == id } ?: api.listing(id)
    } catch (e: ApiException) {
        savedMyListings(userId)?.firstOrNull { it.id == id }?.takeIf { e.isNetwork } ?: throw e
    }

    private suspend fun saveMyListings(userId: String, items: List<ListingDto>) = bestEffort(::logCacheFailure) {
        db.reference().put(
            ReferenceEntity(mineKey(userId), ApiJson.encodeToString(ListSerializer(ListingDto.serializer()), items), System.currentTimeMillis()),
        )
    }

    private fun mineKey(userId: String) = "my-listings:$userId"

    /** Shows a listing the server has just accepted from this phone, without waiting for the next sync. */
    suspend fun published(userId: String, saved: ListingDto) {
        cache(listOf(saved))
        savedMyListings(userId)?.let { mine -> saveMyListings(userId, listOf(saved) + mine.filterNot { it.id == saved.id }) }
    }

    // The server is the source of truth: once it has accepted a change, a failing local cache
    // write (disk full, SQLite error) must not turn the change into an error for the user.
    // The next sync repairs the cache.
    suspend fun delete(id: String) {
        api.deleteListing(id)
        bestEffort(::logCacheFailure) { dao.deleteIds(listOf(id)) }
    }

    private fun logCacheFailure(e: Exception) {
        Log.w("ListingRepository", "Server change succeeded but the local cache update failed", e)
        onCacheError(e)
    }

    // --- reports ---
    suspend fun report(input: ReportInputDto) = api.report(input)
    suspend fun updateReport(input: UpdateReportInputDto) = api.updateReport(input)

    /** Also accepts pictures that are still on the phone ("file:..."). */
    fun absoluteUrl(path: String?) = if (path?.startsWith("file:") == true) path else api.absoluteUrl(path)

    private companion object {
        /** Deepest offset the backend serves (listings::service::MAX_OFFSET). */
        const val MAX_OFFSET = 10_000
    }
}

class AuthRepository(
    private val api: EventEuApi,
    private val store: SessionStore,
    private val reference: ReferenceRepository,
    /** Told about steps that failed without stopping what the person asked for. */
    private val onError: (ErrorCode, Throwable) -> Unit,
    /** Removes what the phone keeps for an account that was deleted. */
    private val forgetUser: suspend (userId: String) -> Unit,
) {
    val session: StateFlow<Session?> = store.session

    suspend fun signIn(activityContext: Context): Result<Session> {
        // The server's value wins, so the client can be rotated without an app update; the built-in
        // web client ID covers a server that does not report one yet.
        val clientId = resultOf { reference.meta().googleClientId }.getOrDefault("")
            .ifBlank { BuildConfig.GOOGLE_SERVER_CLIENT_ID }
        val google = GoogleSignInClient(clientId)
        // A fresh server-issued nonce for every attempt: it works once and expires, so a captured
        // ID token cannot be replayed.
        val nonce = try {
            signInNonce(fetch = { api.googleNonce().nonce }, local = GoogleSignInClient::localNonce)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return Result.failure(e)
        }
        return try {
            when (val r = google.signIn(activityContext, nonce)) {
                is GoogleSignInResult.Success -> resultOf {
                    val login = api.loginWithGoogle(r.idToken, r.nonce)
                    Session(
                        userId = login.user.id,
                        email = login.user.email,
                        displayName = login.user.displayName,
                        accessToken = login.tokens.accessToken,
                        accessExpiresAtMillis = parseInstantMillis(login.tokens.accessExpiresAt),
                        refreshToken = login.tokens.refreshToken,
                    ).also(::keep)
                }
                is GoogleSignInResult.Cancelled -> Result.failure(SignInCancelled(r.detail, clientId))
                GoogleSignInResult.NoAnswer -> Result.failure(SignInNoAnswer())
                is GoogleSignInResult.Failed -> Result.failure(SignInFailed(r.message, r.code))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Credential Manager may throw runtime exceptions as well as typed credential errors.
            Result.failure(e)
        }
    }

    private fun keep(session: Session) = try {
        store.save(session)
    } catch (e: Exception) {
        throw SignInFailed(ErrorLog.describe(e), ErrorCode.SESSION_NOT_SAVED, e)
    }

    suspend fun signOut(context: Context) {
        store.current?.let { s -> resultOf { api.logout(s.refreshToken) }.onFailure { onError(ErrorCode.SIGN_OUT, it) } }
        store.clear()
        GoogleSignInClient("").clear(context)
    }

    suspend fun profile(): ProfileDto? = api.me().profile

    suspend fun updateProfile(input: ProfileInputDto): ProfileDto {
        val p = api.updateProfile(input)
        store.current?.let { store.save(it.copy(displayName = p.displayName)) }
        return p
    }

    suspend fun privateContact(): PrivateContactDto = api.privateContact()

    suspend fun updatePrivateContact(input: PrivateContactInputDto): PrivateContactDto =
        api.updatePrivateContact(input)

    suspend fun deleteAccount(context: Context, feedback: LeavingFeedbackDto) {
        val userId = store.current?.userId
        api.deleteAccount(feedback)
        userId?.let { id -> resultOf { forgetUser(id) }.onFailure { onError(ErrorCode.ACCOUNT_DATA_LEFT, it) } }
        store.clear()
        GoogleSignInClient("").clear(context)
    }
}

/** Sign-in ended without an account; [message] is what Google reported. */
class SignInCancelled(detail: String, val clientId: String = "") : Exception(detail)

/** Sign-in failed at Google or on the phone; [code] says how. */
class SignInFailed(message: String, val code: ErrorCode, cause: Throwable? = null) : Exception(message, cause)

/** Google opened no window and gave no answer. */
class SignInNoAnswer : Exception("no answer from Google")
