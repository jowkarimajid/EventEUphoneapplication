package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.CompletableDeferred
import online.eventeu.app.EventEuApp
import online.eventeu.app.R
import online.eventeu.app.ui.apple.AlertDialog
import online.eventeu.app.ui.apple.TextButton

/**
 * One full-screen ad that gives a reward when watched to the end; [onReward] runs exactly then.
 * AdMob requires that the person knows the reward and can refuse before [show] is called.
 * Call on the main thread.
 */
abstract class RewardingAd<T : Any>(private val gate: FullScreenAdGate, private val onReward: () -> Unit) {
    private var ad: T? = null
    private var loading: CompletableDeferred<Boolean>? = null
    private val freshness = AdFreshness(AdFreshness.HOUR)

    val isReady: Boolean get() = ad != null && freshness.isFresh()

    protected abstract fun request(onResult: (T?) -> Unit)
    protected abstract fun present(ad: T, activity: Activity, callback: FullScreenContentCallback)

    protected fun reward(activity: Activity) {
        onReward()
        Toast.makeText(activity, R.string.ad_star_received, Toast.LENGTH_LONG).show()
    }

    /** Waits until an ad is ready; false when none is available. */
    suspend fun load(): Boolean {
        if (isReady) return true
        loading?.let { return it.await() }
        val result = CompletableDeferred<Boolean>().also { loading = it }
        request { loaded ->
            ad = loaded
            if (loaded != null) freshness.onLoaded()
            loading = null
            result.complete(loaded != null)
        }
        return result.await()
    }

    /** Shows the loaded ad. [onFinished] runs when it is closed, or at once when it cannot be shown. */
    fun show(activity: Activity, onFinished: () -> Unit) {
        val ready = ad.takeIf { isReady }
        ad = null
        if (ready == null) return onFinished()
        gate.onOpened()
        present(ready, activity, object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = finish()
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                activity.logAdNotShown("rewarded", error)
                finish()
            }
            private fun finish() {
                gate.onClosed()
                onFinished()
            }
        })
    }
}

/** Rewarded video that the person starts with a button on the Account page. */
class RewardedAds(context: Context, gate: FullScreenAdGate, onReward: () -> Unit) : RewardingAd<RewardedAd>(gate, onReward) {
    private val appContext = context.applicationContext

    override fun request(onResult: (RewardedAd?) -> Unit) =
        AdUnits.rewarded.load(onResult) { unit, onLoaded, onFailed ->
            RewardedAd.load(appContext, unit, AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(loaded: RewardedAd) = onLoaded(loaded)
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appContext.logAdNotLoaded("rewarded video", unit, error)
                        onFailed(error.code)
                    }
                })
        }

    override fun present(ad: RewardedAd, activity: Activity, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
        ad.show(activity) { reward(activity) }
    }
}

/** Rewarded interstitial, offered after a listing was published (see [rememberRewardOffer]). */
class RewardedInterstitialAds(context: Context, gate: FullScreenAdGate, onReward: () -> Unit) :
    RewardingAd<RewardedInterstitialAd>(gate, onReward) {
    private val appContext = context.applicationContext

    override fun request(onResult: (RewardedInterstitialAd?) -> Unit) =
        AdUnits.rewardedInterstitial.load(onResult) { unit, onLoaded, onFailed ->
            RewardedInterstitialAd.load(appContext, unit, AdRequest.Builder().build(),
                object : RewardedInterstitialAdLoadCallback() {
                    override fun onAdLoaded(loaded: RewardedInterstitialAd) = onLoaded(loaded)
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        appContext.logAdNotLoaded("rewarded interstitial", unit, error)
                        onFailed(error.code)
                    }
                })
        }

    override fun present(ad: RewardedInterstitialAd, activity: Activity, callback: FullScreenContentCallback) {
        ad.fullScreenContentCallback = callback
        ad.show(activity) { reward(activity) }
    }
}

/**
 * Loads a rewarded interstitial while [enabled]. The returned function runs its argument, the way
 * out of the screen, after offering the ad; without a ready ad it runs it at once.
 */
@Composable
fun rememberRewardOffer(enabled: Boolean): (leave: () -> Unit) -> Unit {
    val context = LocalContext.current
    val ads = (context.applicationContext as? EventEuApp)?.container?.rewardedInterstitials
    var pending by remember { mutableStateOf<(() -> Unit)?>(null) }
    LaunchedEffect(enabled) { if (enabled) ads?.load() }
    pending?.let { leave ->
        RewardOfferDialog(
            onWatch = {
                pending = null
                val activity = context.findActivity()
                if (ads != null && activity != null) ads.show(activity, leave) else leave()
            },
            onDecline = {
                pending = null
                leave()
            },
        )
    }
    return { leave -> if (enabled && ads?.isReady == true) pending = leave else leave() }
}

/** The introduction that AdMob requires before a rewarded interstitial: the reward and a way to refuse. */
@Composable
fun RewardOfferDialog(onWatch: () -> Unit, onDecline: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDecline,
        title = { Text(stringResource(R.string.ad_offer_title)) },
        text = { Text(stringResource(R.string.ad_offer_body)) },
        confirmButton = { TextButton(onClick = onWatch) { Text(stringResource(R.string.ad_watch)) } },
        dismissButton = { TextButton(onClick = onDecline) { Text(stringResource(R.string.ad_offer_decline)) } },
    )
}
