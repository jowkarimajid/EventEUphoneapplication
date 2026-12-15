package online.eventeu.app.ads

/** Pure ad rules, kept free of Android types so they can be unit tested on the JVM. */
object AdPolicy {
    /** How long one rewarded video hides all ads. */
    const val AD_FREE_MILLIS: Long = 24L * 60 * 60 * 1000

    fun isAdFree(adFreeUntil: Long, now: Long): Boolean = now < adFreeUntil

    /**
     * The new ad-free deadline after a reward. Watching again while already ad-free extends from
     * the current deadline, capped so that one sitting cannot buy more than two days.
     */
    fun extendAdFree(adFreeUntil: Long, now: Long): Long {
        val start = maxOf(adFreeUntil, now)
        return minOf(start + AD_FREE_MILLIS, now + 2 * AD_FREE_MILLIS)
    }
}

/**
 * Limits interstitials (spec §3.2: "limited", only at natural transitions). An interstitial may be
 * shown on every [everyN]th transition, and never twice within [minGapMillis]. The very first
 * transitions of a session never show one.
 */
class InterstitialPacer(
    private val everyN: Int = 4,
    private val minGapMillis: Long = 10L * 60 * 1000,
) {
    private var transitions = 0
    private var lastShownAt: Long? = null

    /** Records a transition and says whether an interstitial should be shown for it. */
    fun onTransition(now: Long): Boolean {
        transitions++
        if (transitions % everyN != 0) return false
        val last = lastShownAt
        return last == null || now - last >= minGapMillis
    }

    /** Call when an interstitial was actually shown. */
    fun onShown(now: Long) {
        lastShownAt = now
    }
}
