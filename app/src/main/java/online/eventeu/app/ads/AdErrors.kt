package online.eventeu.app.ads

import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.log.ErrorCode

/** The code for a [LoadAdError.getCode]. */
internal fun adLoadCode(code: Int): ErrorCode = when (code) {
    AdRequest.ERROR_CODE_NO_FILL, AdRequest.ERROR_CODE_MEDIATION_NO_FILL -> ErrorCode.AD_NONE
    AdRequest.ERROR_CODE_NETWORK_ERROR -> ErrorCode.AD_CONNECTION
    AdRequest.ERROR_CODE_INVALID_REQUEST, AdRequest.ERROR_CODE_REQUEST_ID_MISMATCH, AdRequest.ERROR_CODE_INVALID_AD_STRING ->
        ErrorCode.AD_REQUEST
    AdRequest.ERROR_CODE_APP_ID_MISSING -> ErrorCode.AD_APP_ID
    else -> ErrorCode.AD_INTERNAL
}

/** Puts an ad that did not load into the Log center; [format] is for example "banner", [unit] the ad unit's ID. */
internal fun Context.logAdNotLoaded(format: String, unit: String, error: LoadAdError) =
    logAd(adLoadCode(error.code), "$format ${unit.substringAfter('/')}: ${error.message} (${error.code})")

internal fun Context.logAdNotShown(format: String, error: AdError) =
    logAd(ErrorCode.AD_NOT_SHOWN, "$format: ${error.message} (${error.code})")

private fun Context.logAd(code: ErrorCode, detail: String) {
    (applicationContext as? EventEuApp)?.container?.errors?.add(code, detail = detail)
}
