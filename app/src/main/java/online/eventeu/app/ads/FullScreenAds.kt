package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import online.eventeu.app.BuildConfig

/**
 * Interstitials at natural transitions only (spec §3.2): when the person leaves a listing and goes
 * back to a list. [InterstitialPacer] keeps them rare. Call only on the main thread.
 */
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

    /** A natural transition happened; shows a preloaded interstitial if the pacing allows it. */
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

/** Rewarded interstitial: watching one to the end hides all ads for a day. Call on the main thread. */
class RewardedAds(context: Context) {
    private val appContext = context.applicationContext
    private var ad: RewardedInterstitialAd? = null

    /**
     * Loads a rewarded interstitial if needed and shows it. [onReward] runs only when the person
     * earns the reward, [onUnavailable] when no ad can be loaded or shown, and [onFinished] last.
     */
    fun loadAndShow(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit, onFinished: () -> Unit) {
        if (BuildConfig.ADMOB_REWARDED_UNIT_ID.isBlank()) {
            onUnavailable(); onFinished(); return
        }
        val ready = ad
        if (ready != null) {
            ad = null
            show(activity, ready, onReward, onUnavailable, onFinished)
            return
        }
        RewardedInterstitialAd.load(
            appContext,
            BuildConfig.ADMOB_REWARDED_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: RewardedInterstitialAd) {
                    if (activity.isFinishing || activity.isDestroyed) {
                        ad = loaded
                        onFinished()
                        return
                    }
                    show(activity, loaded, onReward, onUnavailable, onFinished)
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    onUnavailable()
                    onFinished()
                }
            },
        )
    }

    private fun show(
        activity: Activity,
        loaded: RewardedInterstitialAd,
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
        loaded.show(activity) { onReward() }
    }
}
