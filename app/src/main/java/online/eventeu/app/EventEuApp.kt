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
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import online.eventeu.app.ads.AdsConsent
import online.eventeu.app.ads.InterstitialAds
import online.eventeu.app.ads.RewardedAds
import online.eventeu.app.data.AuthRepository
import online.eventeu.app.data.ListingRepository
import online.eventeu.app.data.ReferenceRepository
import online.eventeu.app.data.SettingsStore
import online.eventeu.app.data.api.CityDto
import online.eventeu.app.data.api.CountryDto
import online.eventeu.app.data.api.EventEuApi
import online.eventeu.app.data.auth.AuthInterceptor
import online.eventeu.app.data.auth.RefreshAuthenticator
import online.eventeu.app.data.auth.SessionStore
import online.eventeu.app.data.auth.TokenRefresher
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.resultOf
import online.eventeu.app.data.sync.ApiSyncRemote
import online.eventeu.app.data.sync.SyncEngine
import online.eventeu.app.data.sync.SyncWorker
import online.eventeu.app.translate.TranslationService
import online.eventeu.app.ui.components.localName
import java.io.File
import java.util.concurrent.TimeUnit

/** Manual dependency container (no DI framework needed at this size). */
class AppContainer(context: Context, baseUrl: String = BuildConfig.API_BASE_URL) {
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
    val auth = AuthRepository(api, sessionStore, reference)
    val syncEngine = SyncEngine(db, ApiSyncRemote(api))
    val translation = TranslationService(db.translations())
    val adsConsent = AdsConsent()
    val interstitials = InterstitialAds(context)
    val rewardedAds = RewardedAds(context)

    /** Image client without the auth interceptor: media is public. */
    val imageClient: OkHttpClient = baseClient

    /** Changes the offline scope; the previous scope's synced data is dropped. */
    suspend fun changeScope(country: CountryDto?, city: CityDto?) {
        if (country == null) {
            // A sentinel distinguishes the explicit all-countries scope from an unset onboarding scope.
            settings.setScope("*", "All", null, null)
            return
        }
        syncEngine.setScope(country.code, city?.id) // first, so a sync triggered by the setting uses the new scope
        settings.setScope(country.code, country.localName(), city?.id, city?.name)
    }
}

class EventEuApp : Application(), Configuration.Provider, SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        SyncWorker.schedulePeriodic(this)
        // Local expiry cleanup must also work offline.
        appScope.launch { resultOf { container.syncEngine.cleanupExpired() } }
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
