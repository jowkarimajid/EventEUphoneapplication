package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import online.eventeu.app.BuildConfig

class InterstitialAds(
    context: Context,
    private val pacer: InterstitialPacer = InterstitialPacer(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val appContext = context.applicationContext
    private var ad: InterstitialAd? = null
    private var loading = false

    fun preload() {
        if (ad != null || loading || BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.isBlank()) return
        loading = true
        InterstitialAd.load(appContext, BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID, AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: InterstitialAd) { ad = loaded; loading = false }
                override fun onAdFailedToLoad(error: LoadAdError) { ad = null; loading = false }
            })
    }

    fun onNaturalTransition(activity: Activity) {
        val now = clock()
        if (!pacer.onTransition(now)) return
        val ready = ad ?: run { preload(); return }
        ad = null
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = preload()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = preload()
        }
        pacer.onShown(now)
        ready.show(activity)
    }
}

/** Standard rewarded video: a completed view grants the app's existing 24-hour ad-free reward. */
class RewardedAds(context: Context) {
    private val appContext = context.applicationContext
    private var ad: RewardedAd? = null
    private var loading = false

    fun loadAndShow(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit, onFinished: () -> Unit) {
        if (BuildConfig.ADMOB_REWARDED_UNIT_ID.isBlank() || loading) {
            onUnavailable()
            onFinished()
            return
        }
        val ready = ad
        if (ready != null) {
            ad = null
            show(activity, ready, onReward, onUnavailable, onFinished)
            return
        }
        loading = true
        RewardedAd.load(
            appContext,
            BuildConfig.ADMOB_REWARDED_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedAd) {
                    loading = false
                    if (activity.isFinishing || activity.isDestroyed) {
                        ad = loaded
                        onFinished()
                        return
                    }
                    show(activity, loaded, onReward, onUnavailable, onFinished)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                    onUnavailable()
                    onFinished()
                }
            },
        )
    }

    private fun show(
        activity: Activity,
        loaded: RewardedAd,
        onReward: () -> Unit,
        onUnavailable: () -> Unit,
        onFinished: () -> Unit,
    ) {
        loaded.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = onFinished()
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                onUnavailable()
                onFinished()
            }
        }
        loaded.show(activity) { _ -> onReward() }
    }
}
