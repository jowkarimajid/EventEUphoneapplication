package online.eventeu.app.ads

/** mk's fixed rule (2027-01-02): one ad box after every 10 cards of a list. */
const val CARDS_PER_AD = 10

/** Whether an ad box follows the card at [index], counted from 0. */
fun adFollowsCard(index: Int): Boolean = (index + 1) % CARDS_PER_AD == 0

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

/**
 * Keeps the app-open ad from following another full-screen ad. Closing any full-screen ad brings
 * the app back to the foreground, which would otherwise count as opening the app.
 */
class FullScreenAdGate(
    private val quietMillis: Long = 60_000,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var showing = false
    private var closedAt: Long? = null

    fun onOpened() {
        showing = true
    }

    fun onClosed() {
        showing = false
        closedAt = clock()
    }

    fun allowsAppOpenAd(): Boolean = !showing && closedAt.let { it == null || clock() - it >= quietMillis }
}

/** Google stops paying for a preloaded ad after a while: one hour, or four for app-open ads. */
class AdFreshness(private val maxAgeMillis: Long, private val clock: () -> Long = System::currentTimeMillis) {
    private var loadedAt = 0L

    fun onLoaded() {
        loadedAt = clock()
    }

    fun isFresh(): Boolean = clock() - loadedAt < maxAgeMillis

    companion object {
        const val HOUR = 60L * 60 * 1000
    }
}
