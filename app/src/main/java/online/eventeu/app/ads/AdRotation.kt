package online.eventeu.app.ads

import com.google.android.gms.ads.AdRequest
import online.eventeu.app.BuildConfig

/**
 * The ad units of one format, used in turn: every place starts with the unit after the one asked
 * last. A unit without an ad is skipped. A place asks each unit at most once and [MAX_TRIES] units in
 * all, and nobody asks a unit again within a minute after it failed, because Google wants retries
 * after a failed request to be limited. Call on the main thread.
 *
 * @param ids the unit IDs in their order, separated by commas
 */
class AdRotation(ids: String, private val clock: () -> Long = System::currentTimeMillis) {
    private val units = ids.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    private var upcoming = 0
    private val failedAt = mutableMapOf<String, Long>()

    /** One place that wants an ad. */
    fun start() = Turn()

    inner class Turn internal constructor() {
        private var index = upcoming
        private var unseen = units.size
        private var tries = MAX_TRIES
        private var asked: String? = null

        /** The unit to ask now; null when this place has asked enough. */
        fun next(): String? {
            while (unseen > 0 && tries > 0) {
                unseen--
                val unit = units[index]
                index = (index + 1) % units.size
                val failed = failedAt[unit]
                if (failed != null && clock() - failed < REST_MS) continue
                upcoming = index
                tries--
                asked = unit
                return unit
            }
            return null
        }

        /** The unit to ask after one failed with [errorCode]. Without a connection no other unit helps. */
        fun nextAfter(errorCode: Int): String? {
            if (errorCode == AdRequest.ERROR_CODE_NETWORK_ERROR) return null
            asked?.let { failedAt[it] = clock() }
            return next()
        }
    }

    /** Runs [ask] with one unit after another until one has an ad. [onResult] gets null when none has. */
    fun <T : Any> load(onResult: (T?) -> Unit, ask: (unit: String, onLoaded: (T) -> Unit, onFailed: (Int) -> Unit) -> Unit) {
        val turn = start()
        fun tryUnit(unit: String?) {
            if (unit == null) onResult(null) else ask(unit, onResult) { code -> tryUnit(turn.nextAfter(code)) }
        }
        tryUnit(turn.next())
    }

    private companion object {
        const val MAX_TRIES = 5
        const val REST_MS = 60_000L
    }
}

/** The app's ad units. Banner and native ads have many places, which share one turn. */
object AdUnits {
    val banner = AdRotation(BuildConfig.ADMOB_BANNER_UNIT_ID)
    val native = AdRotation(BuildConfig.ADMOB_NATIVE_UNIT_ID)
    val interstitial = AdRotation(BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID)
    val rewarded = AdRotation(BuildConfig.ADMOB_REWARDED_UNIT_ID)
    val rewardedInterstitial = AdRotation(BuildConfig.ADMOB_REWARDED_INTERSTITIAL_UNIT_ID)
    val appOpen = AdRotation(BuildConfig.ADMOB_APP_OPEN_UNIT_ID)
}
