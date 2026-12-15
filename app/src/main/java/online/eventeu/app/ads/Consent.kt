package online.eventeu.app.ads

import android.app.Activity
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Google UMP consent (spec §3.3). Ads are requested only after UMP reports that ads may be
 * requested; the Mobile Ads SDK is initialised once, after consent has been gathered.
 */
class AdsConsent {
    private val initialised = AtomicBoolean(false)
    private val _canShowAds = MutableStateFlow(false)
    val canShowAds: StateFlow<Boolean> = _canShowAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    private lateinit var info: ConsentInformation

    fun gather(activity: Activity) {
        info = UserMessagingPlatform.getConsentInformation(activity)
        val params = ConsentRequestParameters.Builder().build()
        info.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ ->
                    update(activity)
                }
            },
            { _ -> update(activity) },
        )
        // Consent from a previous session allows ads immediately.
        update(activity)
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { _ -> update(activity) }
    }

    private fun update(activity: Activity) {
        _privacyOptionsRequired.value =
            info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (info.canRequestAds()) {
            if (initialised.compareAndSet(false, true)) {
                Thread { MobileAds.initialize(activity.applicationContext) {} }.start()
            }
            _canShowAds.value = true
        }
    }
}
