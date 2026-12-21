package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import online.eventeu.app.EventEuApp

/** Ads are allowed only after UMP says that ad requests may be made. */
@Composable
fun rememberAdsAllowed(): Boolean {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val consent by c.adsConsent.canShowAds.collectAsStateWithLifecycle()
    return consent
}

/** The Activity behind a Compose context, which may be wrapped (for example by a locale). */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
