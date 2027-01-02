package online.eventeu.app.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {
    private val minute = 60_000L

    @Test fun interstitialOnEveryFourthTransitionOnly() {
        val pacer = InterstitialPacer(everyN = 4, minGapMillis = 10 * minute)
        val shown = (1..8).map { pacer.onTransition(it * 20 * minute).also { s -> if (s) pacer.onShown(it * 20 * minute) } }
        assertEquals(listOf(false, false, false, true, false, false, false, true), shown)
    }

    @Test fun oneAdBoxAfterEveryTenCards() {
        assertEquals(listOf(9, 19, 29), (0 until 35).filter(::adFollowsCard))
    }

    @Test fun interstitialRespectsMinimumGap() {
        val pacer = InterstitialPacer(everyN = 1, minGapMillis = 10 * minute)
        assertTrue(pacer.onTransition(0)); pacer.onShown(0)
        assertFalse(pacer.onTransition(5 * minute))
        assertTrue(pacer.onTransition(10 * minute))
    }

    @Test fun notShownIsNotCountedAsShown() {
        val pacer = InterstitialPacer(everyN = 1, minGapMillis = 10 * minute)
        assertTrue(pacer.onTransition(0)) // ad was not ready, so onShown is not called
        assertTrue(pacer.onTransition(minute))
    }

    @Test fun appOpenAdNeverFollowsAnotherFullScreenAd() {
        var now = 0L
        val gate = FullScreenAdGate(quietMillis = minute) { now }
        assertTrue(gate.allowsAppOpenAd())
        gate.onOpened()
        now = 5 * minute
        assertFalse(gate.allowsAppOpenAd())
        gate.onClosed()
        now += minute - 1
        assertFalse(gate.allowsAppOpenAd())
        now += 1
        assertTrue(gate.allowsAppOpenAd())
    }

    @Test fun preloadedAdExpires() {
        var now = 100 * minute
        val freshness = AdFreshness(AdFreshness.HOUR) { now }
        assertFalse(freshness.isFresh())
        freshness.onLoaded()
        now += AdFreshness.HOUR - 1
        assertTrue(freshness.isFresh())
        now += 1
        assertFalse(freshness.isFresh())
    }
}
