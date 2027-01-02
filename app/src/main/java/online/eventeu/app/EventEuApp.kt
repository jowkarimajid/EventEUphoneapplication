package online.eventeu.app

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.Application
import android.app.ApplicationExitInfo
import android.content.Context
import android.net.ConnectivityManager
import android.os.Build
import androidx.work.Configuration
import coil3.EventListener
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ErrorResult
import coil3.request.ImageRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import com.google.android.gms.ads.nativead.NativeAd
import online.eventeu.app.ads.AdFreshness
import online.eventeu.app.ads.AdStock
import online.eventeu.app.ads.AdsConsent
import online.eventeu.app.ads.AppOpenAds
import online.eventeu.app.ads.FullScreenAdGate
import online.eventeu.app.ads.InterstitialAds
import online.eventeu.app.ads.RewardedAds
import online.eventeu.app.ads.RewardedInterstitialAds
import online.eventeu.app.ads.loadNativeAd
import online.eventeu.app.data.AppSettings
import online.eventeu.app.data.AuthRepository
import online.eventeu.app.data.ListingRepository
import online.eventeu.app.data.ReferenceRepository
import online.eventeu.app.data.SettingsStore
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.api.ListingInputDto
import online.eventeu.app.data.auth.AuthInterceptor
import online.eventeu.app.data.auth.PLAY_SIGNING_SHA1
import online.eventeu.app.data.auth.RefreshAuthenticator
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.SignInController
import online.eventeu.app.data.auth.TokenRefresher
import online.eventeu.app.data.auth.installedSigningSha1
import online.eventeu.app.data.auth.signInErrorCode
import online.eventeu.app.data.auth.signInErrorDetail
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.ErrorLog
import online.eventeu.app.data.log.PhoneOfflineException
import online.eventeu.app.data.outbox.OutboxRemote
import online.eventeu.app.data.outbox.OutboxRepository
import online.eventeu.app.data.outbox.OutboxWorker
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.ApiSyncRemote
import online.eventeu.app.data.sync.SyncEngine
import online.eventeu.app.data.sync.SyncManager
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.translate.TranslationService
import online.eventeu.app.ui.components.localName
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class AppContainer(context: Context, private val scope: CoroutineScope, baseUrl: String = BuildConfig.API_BASE_URL) {
    private val userAgent = "EventEU-Android/${BuildConfig.VERSION_NAME}"

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
        .addInterceptor { chain ->
            try {
                chain.proceed(chain.request())
            } catch (e: IOException) {
                // Tells a phone without any network from a server that cannot be reached.
                val connectivity = context.getSystemService(ConnectivityManager::class.java)
                throw if (connectivity != null && connectivity.activeNetwork == null) PhoneOfflineException(e) else e
            }
        }
        .build()

    val errors = ErrorLog(File(context.noBackupFilesDir, "errors.json"), scope)
    val sessionStore = SessionStore(context).also { store ->
        store.loadFailure?.let { errors.record(ErrorCode.SESSION_UNREADABLE, it) }
    }
    private val refresher = TokenRefresher(sessionStore, baseUrl, baseClient)

    val httpClient: OkHttpClient = baseClient.newBuilder()
        .cache(Cache(File(context.cacheDir, "http"), 20L * 1024 * 1024))
        .addInterceptor(AuthInterceptor(refresher))
        .authenticator(RefreshAuthenticator(refresher))
        .build()

    val api = EventEuApi(baseUrl, httpClient)
    val db = AppDatabase.create(context)
    val settings = SettingsStore(context)
    val reference = ReferenceRepository(api, db) { errors.record(ErrorCode.PLACES_AND_CATEGORIES, it) }
    val listings = ListingRepository(api, db) { errors.record(ErrorCode.LOCAL_COPY, it) }
    val outbox = OutboxRepository(
        db = db,
        remote = object : OutboxRemote {
            override suspend fun uploadImage(bytes: ByteArray) = api.uploadImage(bytes)
            override suspend fun create(input: ListingInputDto, key: String) = api.createListing(input, key)
            override suspend fun update(id: String, input: ListingInputDto) = api.updateListing(id, input)
        },
        imageDir = File(context.filesDir, "outbox"),
        currentUser = { sessionStore.current?.userId },
        onSent = { saved -> sessionStore.current?.let { listings.published(it.userId, saved) } },
        report = errors::record,
    )
    val auth = AuthRepository(api, sessionStore, reference, { step, e -> errors.record(step, e) }) { userId ->
        outbox.removeAll(userId)
        listings.forgetMyListings(userId)
    }
    val signIn = SignInController(CoroutineScope(scope.coroutineContext + Dispatchers.Main.immediate), sessionStore) { error ->
        val installed = installedSigningSha1(context)
        signInErrorCode(error, installed, PLAY_SIGNING_SHA1.takeUnless { BuildConfig.DEBUG })
            .also { errors.add(it, detail = signInErrorDetail(error, installed)) }
    }
    val syncEngine = SyncEngine(db, ApiSyncRemote(api))
    val sync = SyncManager(
        scope = scope,
        engine = syncEngine,
        states = db.syncState(),
        country = { settings.settings.first().countryCode },
        afterSync = { country ->
            resultOf { reference.prepareOffline(country, forPublishing = sessionStore.current != null) }
        },
        report = errors::record,
    )
    val translation = TranslationService(db.translations())
    val adsConsent = AdsConsent(errors, ::preloadAds)
    private val adGate = FullScreenAdGate()
    val interstitials = InterstitialAds(context, adGate)
    val appOpenAds = AppOpenAds(context, adGate)
    val rewardedAds = RewardedAds(context, adGate, ::giveStar)
    val rewardedInterstitials = RewardedInterstitialAds(context, adGate, ::giveStar)

    /** Ads for the event list, ready before it is scrolled; native ads are good for one hour. */
    val feedAds = AdStock<NativeAd>(size = 2, maxAgeMillis = AdFreshness.HOUR, destroy = { it.destroy() }) { loadNativeAd(context, it) }

    /** Gets fresh ads as soon as the app is open. Only when consent allows ads. */
    fun preloadAds() {
        feedAds.fill()
        appOpenAds.preload()
    }

    private fun giveStar() {
        scope.launch { settings.addAdStar() }
    }

    val imageClient: OkHttpClient = baseClient

    suspend fun changeScope(country: CountryDto?, city: CityDto?) {
        if (country == null) {
            settings.setScope(AppSettings.ALL_COUNTRIES, "All", null, null)
            return
        }
        val before = settings.settings.first().country
        settings.setScope(country.code, country.localName(), city?.id, city?.name)
        // Every city of the country is on the phone, so another city only changes what is shown.
        if (before != country.code) sync.onCountryChanged()
    }
}

class EventEuApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, appScope)
        logCrashes()
        SyncWorker.schedulePeriodic(this)
        appScope.launch {
            resultOf { logEarlierExits() }
            resultOf { container.syncEngine.cleanupExpired() }.onFailure { container.errors.record(ErrorCode.CLEANUP, it) }
            resultOf { container.outbox.deleteUnusedImages() }.onFailure { container.errors.record(ErrorCode.CLEANUP, it) }
        }
        // Listings written without a connection, or before the session ended, go out after a sign-in.
        appScope.launch {
            container.sessionStore.session.map { it?.userId }.distinctUntilChanged().filterNotNull().collect { userId ->
                if (container.db.outbox().waiting(userId).isNotEmpty()) OutboxWorker.schedule(this@EventEuApp)
            }
        }
    }

    /** Notes a crash in the Log center; Android then closes the app as always. */
    private fun logCrashes() {
        val android = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try {
                container.errors.crashed(error)
            } finally {
                android?.uncaughtException(thread, error)
            }
        }
    }

    /** A frozen app and a crash in a native library (the map) end without a word to the app itself. */
    private fun logEarlierExits() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        for (exit in getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(null, 0, 10)) {
            val code = when (exit.reason) {
                ApplicationExitInfo.REASON_ANR -> ErrorCode.NOT_RESPONDING
                ApplicationExitInfo.REASON_CRASH_NATIVE -> ErrorCode.NATIVE_CRASH
                ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> ErrorCode.START_FAILED
                // In the background this is normal and nobody notices it.
                ApplicationExitInfo.REASON_LOW_MEMORY ->
                    if (exit.importance <= RunningAppProcessInfo.IMPORTANCE_VISIBLE) ErrorCode.CLOSED_BY_PHONE else continue
                else -> continue
            }
            container.errors.addEarlier(code, exit.timestamp, exit.description.orEmpty())
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.WARN).build()

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .eventListener(object : EventListener() {
                override fun onError(request: ImageRequest, result: ErrorResult) {
                    container.errors.record(ErrorCode.EVENT_PICTURE, result.throwable)
                }
            })
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.imageClient })) }
            .diskCache {
                DiskCache.Builder().directory(context.cacheDir.resolve("images")).maxSizeBytes(100L * 1024 * 1024).build()
            }
            .build()
}
