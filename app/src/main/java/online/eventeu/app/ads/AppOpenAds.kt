package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.appopen.AppOpenAd
import online.eventeu.app.BuildConfig

/** Shows an app-open ad on a later foreground return, never over the first launch/onboarding. */
class AppOpenAds(context: Context) {
    private val appContext = context.applicationContext
    private var ad: AppOpenAd? = null
    private var loading = false
    private var hasStarted = false
    private var showing = false

    fun onForeground(activity: Activity, adsAllowed: Boolean) {
        if (!hasStarted) {
            hasStarted = true
            if (adsAllowed) preload()
            return
        }
        if (!adsAllowed || showing) return
        val ready = ad
        if (ready == null) {
            preload()
            return
        }
        ad = null
        showing = true
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                showing = false
                preload()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                showing = false
                preload()
            }
        }
        ready.show(activity)
    }

    fun preload() {
        if (ad != null || loading || BuildConfig.ADMOB_APP_OPEN_UNIT_ID.isBlank()) return
        loading = true
        AppOpenAd.load(
            appContext,
            BuildConfig.ADMOB_APP_OPEN_UNIT_ID,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(loaded: AppOpenAd) {
                    ad = loaded
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    ad = null
                    loading = false
                }
            },
        )
    }
}
