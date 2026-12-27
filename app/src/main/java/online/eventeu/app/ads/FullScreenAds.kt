package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import online.eventeu.app.BuildConfig

class InterstitialAds(
    context: Context,
    private val gate: FullScreenAdGate,
    private val pacer: InterstitialPacer = InterstitialPacer(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val appContext = context.applicationContext
    private var ad: InterstitialAd? = null
    private var loading = false
    private val freshness = AdFreshness(AdFreshness.HOUR)

    fun preload() {
        if (ad != null || loading || BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.isBlank()) return
        loading = true
        InterstitialAd.load(appContext, BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: InterstitialAd) { ad = loaded; loading = false; freshness.onLoaded() }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    ad = null
                    loading = false
                    appContext.logAdNotLoaded("interstitial", error)
                }
            })
    }

    fun onNaturalTransition(activity: Activity) {
        val now = clock()
        if (!pacer.onTransition(now)) return
        val ready = ad?.takeIf { freshness.isFresh() } ?: run { ad = null; preload(); return }
        ad = null
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { gate.onClosed(); preload() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                appContext.logAdNotShown("interstitial", error)
                gate.onClosed()
                preload()
            }
        }
        pacer.onShown(now)
        gate.onOpened()
        ready.show(activity)
    }
}
