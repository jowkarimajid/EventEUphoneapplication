package online.eventeu.app.ads

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdPolicyTest {
    private val minute = 60_000L
    private val day = AdPolicy.AD_FREE_MILLIS

    @Test fun adFreeOnlyBeforeDeadline() {
        assertFalse(AdPolicy.isAdFree(0L, 1_000L))
        assertTrue(AdPolicy.isAdFree(2_000L, 1_000L))
        assertFalse(AdPolicy.isAdFree(1_000L, 1_000L))
    }

    @Test fun rewardGivesOneDayFromNow() {
        assertEquals(1_000L + day, AdPolicy.extendAdFree(0L, 1_000L))
    }

    @Test fun rewardWhileAdFreeExtendsButIsCapped() {
        val now = 1_000L
        assertEquals(now + day + day / 2, AdPolicy.extendAdFree(now + day / 2, now))
        assertEquals(now + 2 * day, AdPolicy.extendAdFree(now + 2 * day, now))
    }

    @Test fun interstitialOnEveryFourthTransitionOnly() {
        val pacer = InterstitialPacer(everyN = 4, minGapMillis = 10 * minute)
        val shown = (1..8).map { pacer.onTransition(it * 20 * minute).also { s -> if (s) pacer.onShown(it * 20 * minute) } }
        assertEquals(listOf(false, false, false, true, false, false, false, true), shown)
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
}
