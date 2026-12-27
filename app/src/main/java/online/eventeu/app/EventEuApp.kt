package online.eventeu.app

import android.app.Application
import android.content.Context
import androidx.work.Configuration
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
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
import online.eventeu.app.ads.AdsConsent
import online.eventeu.app.ads.AppOpenAds
import online.eventeu.app.ads.FullScreenAdGate
import online.eventeu.app.ads.InterstitialAds
import online.eventeu.app.ads.RewardedAds
import online.eventeu.app.ads.RewardedInterstitialAds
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
import online.eventeu.app.data.auth.RefreshAuthenticator
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.SignInController
import online.eventeu.app.data.auth.TokenRefresher
import online.eventeu.app.data.db.AppDatabase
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
import java.util.concurrent.TimeUnit

class AppContainer(context: Context, private val scope: CoroutineScope, baseUrl: String = BuildConfig.API_BASE_URL) {
    private val userAgent = "EventEU-Android/${BuildConfig.VERSION_NAME}"

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .addInterceptor { chain -> chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build()) }
        .build()

    val sessionStore = SessionStore(context)
    private val refresher = TokenRefresher(sessionStore, baseUrl, baseClient)

    val httpClient: OkHttpClient = baseClient.newBuilder()
        .cache(Cache(File(context.cacheDir, "http"), 20L * 1024 * 1024))
        .addInterceptor(AuthInterceptor(refresher))
        .authenticator(RefreshAuthenticator(refresher))
        .build()

    val api = EventEuApi(baseUrl, httpClient)
    val db = AppDatabase.create(context)
    val settings = SettingsStore(context)
    val reference = ReferenceRepository(api, db)
    val listings = ListingRepository(api, db)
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
    )
    val auth = AuthRepository(api, sessionStore, reference) { userId ->
        outbox.removeAll(userId)
        listings.forgetMyListings(userId)
    }
    val signIn = SignInController(CoroutineScope(scope.coroutineContext + Dispatchers.Main.immediate), sessionStore)
    val syncEngine = SyncEngine(db, ApiSyncRemote(api))
    val sync = SyncManager(
        scope = scope,
        engine = syncEngine,
        states = db.syncState(),
        country = { settings.settings.first().countryCode },
        afterSync = { country ->
            resultOf { reference.prepareOffline(country, forPublishing = sessionStore.current != null) }
        },
    )
    val translation = TranslationService(db.translations())
    val adsConsent = AdsConsent()
    private val adGate = FullScreenAdGate()
    val interstitials = InterstitialAds(context, adGate)
    val appOpenAds = AppOpenAds(context, adGate)
    val rewardedAds = RewardedAds(context, adGate, ::giveStar)
    val rewardedInterstitials = RewardedInterstitialAds(context, adGate, ::giveStar)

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
        SyncWorker.schedulePeriodic(this)
        appScope.launch {
            resultOf { container.syncEngine.cleanupExpired() }
            resultOf { container.outbox.deleteUnusedImages() }
        }
        // Listings written without a connection, or before the session ended, go out after a sign-in.
        appScope.launch {
            container.sessionStore.session.map { it?.userId }.distinctUntilChanged().filterNotNull().collect { userId ->
                if (container.db.outbox().waiting(userId).isNotEmpty()) OutboxWorker.schedule(this@EventEuApp)
            }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setMinimumLoggingLevel(android.util.Log.WARN).build()

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.imageClient })) }
            .diskCache {
                DiskCache.Builder().directory(context.cacheDir.resolve("images")).maxSizeBytes(100L * 1024 * 1024).build()
            }
            .build()
}
