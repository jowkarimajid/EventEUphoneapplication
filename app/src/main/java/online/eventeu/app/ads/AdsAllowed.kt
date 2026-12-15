package online.eventeu.app.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import online.eventeu.app.EventEuApp

/**
 * True when ads may be shown: the person gave (or did not need) consent, and is not in an ad-free
 * period. Until the settings are read, ads are treated as not allowed so they never flash.
 */
@Composable
fun rememberAdsAllowed(): Boolean {
    val c = (LocalContext.current.applicationContext as EventEuApp).container
    val consent by c.adsConsent.canShowAds.collectAsStateWithLifecycle()
    val adFreeUntil by remember(c) { c.settings.settings.map { it.adFreeUntil } }
        .collectAsStateWithLifecycle(initialValue = Long.MAX_VALUE)
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(adFreeUntil) {
        now = System.currentTimeMillis()
        val wait = adFreeUntil - now
        if (wait > 0 && wait <= 2 * AdPolicy.AD_FREE_MILLIS) {
            delay(wait)
            now = System.currentTimeMillis()
        }
    }
    return consent && !AdPolicy.isAdFree(adFreeUntil, now)
}

/** The Activity behind a Compose context, which may be wrapped (for example by a locale). */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
