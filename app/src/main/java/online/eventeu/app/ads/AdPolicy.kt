package online.eventeu.app.ads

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
