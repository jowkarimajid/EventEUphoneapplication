package online.eventeu.app.ads

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import online.eventeu.app.ui.account.AdStarsCard
import online.eventeu.app.ui.theme.EventEuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RewardedAdsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val gate = FullScreenAdGate()
    private var rewards = 0

    /** Stands in for Google's ad: the test decides what loads and when it closes. */
    private inner class FakeAd : RewardingAd<String>(gate, { rewards++ }) {
        var requests = 0
        lateinit var deliver: (String?) -> Unit
        lateinit var callback: FullScreenContentCallback
        lateinit var watchToEnd: () -> Unit

        override fun request(onResult: (String?) -> Unit) {
            requests++
            deliver = onResult
        }

        override fun present(ad: String, activity: Activity, callback: FullScreenContentCallback) {
            this.callback = callback
            watchToEnd = { reward(activity) }
        }
    }

    @Test
    fun `the star comes only for an ad watched to the end`() = runTest {
        val ads = FakeAd()
        var finished = 0
        repeat(2) { round ->
            val loaded = async { ads.load() }
            testScheduler.runCurrent()
            ads.deliver("ad")
            assertTrue(loaded.await())
            ads.show(compose.activity) { finished++ }
            assertFalse(gate.allowsAppOpenAd())
            if (round == 1) ads.watchToEnd()
            ads.callback.onAdDismissedFullScreenContent()
            assertEquals(round, rewards)
            assertEquals(round + 1, finished)
            assertFalse("an ad is shown once", ads.isReady)
        }
    }

    @Test
    fun `waiting twice asks Google once and no ad still lets the person go on`() = runTest {
        val ads = FakeAd()
        val first = async { ads.load() }
        val second = async { ads.load() }
        testScheduler.runCurrent()
        ads.deliver(null)
        assertFalse(first.await() || second.await())
        assertEquals(1, ads.requests)
        var finished = false
        ads.show(compose.activity) { finished = true }
        assertTrue(finished)
        assertTrue(gate.allowsAppOpenAd())
    }

    @Test
    fun `the offer names the reward and can be refused`() {
        var answer = ""
        compose.setContent { EventEuTheme { RewardOfferDialog(onWatch = { answer = "watch" }, onDecline = { answer = "no" }) } }
        compose.onNodeWithText("Get 1 star").assertExists()
        compose.onNodeWithText("No, thanks").performClick()
        assertEquals("no", answer)
        compose.onNodeWithText("Watch ad").performClick()
        assertEquals("watch", answer)
    }

    @Test
    fun `the account card counts stars and waits for the ad`() {
        var busy by mutableStateOf(false)
        compose.setContent { EventEuTheme { AdStarsCard(stars = 3, busy = busy, unavailable = false, onWatch = { busy = true }) } }
        compose.onNodeWithText("Your stars: 3").assertExists()
        compose.onNodeWithText("Watch ad").assertIsEnabled().performClick()
        compose.onNodeWithText("Watch ad").assertIsNotEnabled()
    }

    @Test
    fun `a banner is as wide as its place`() {
        compose.setContent { Box(Modifier.width(320.dp).padding(horizontal = 16.dp)) { BannerAd() } }
        compose.waitForIdle()
        val banner = compose.activity.window.decorView.find<AdView>()!!
        assertEquals(288, banner.adSize!!.width)
    }

    @Test
    fun `a banner without an ad makes room for the next unit, a shown banner stays`() {
        compose.setContent { BannerAd(rotation = AdRotation("ca-app-pub-1/1,ca-app-pub-1/2,ca-app-pub-1/3")) }
        val noAd = LoadAdError(AdRequest.ERROR_CODE_NO_FILL, "No fill", "test", null, null)
        fun banner(): AdView {
            compose.waitForIdle()
            return compose.activity.window.decorView.find<AdView>()!!
        }
        assertEquals("ca-app-pub-1/1", banner().adUnitId)
        banner().let { compose.runOnUiThread { it.adListener.onAdFailedToLoad(noAd) } }
        assertEquals("ca-app-pub-1/2", banner().adUnitId)
        banner().let { compose.runOnUiThread { it.adListener.onAdLoaded() } }
        banner().let { compose.runOnUiThread { it.adListener.onAdFailedToLoad(noAd) } } // a later refresh found nothing
        assertEquals("ca-app-pub-1/2", banner().adUnitId)
    }

    @Test
    fun `a banner between cards has its full height at once, and again after it was scrolled away`() {
        val banner = AdView(compose.activity).apply { setAdSize(AdSize(288, 50)) }
        var onScreen by mutableStateOf(true)
        compose.setContent { if (onScreen) ListAdBox(ListAd.Banner(banner), "Advertisement", Modifier.testTag("box")) }
        repeat(2) {
            compose.onNodeWithTag("box").assertHeightIsEqualTo(50.dp)
            assertTrue(banner.isAttachedToWindow)
            compose.runOnUiThread { onScreen = false }
            compose.waitForIdle()
            assertFalse(banner.isAttachedToWindow)
            compose.runOnUiThread { onScreen = true }
        }
    }

    private inline fun <reified T : View> View.find(): T? = findView { it is T } as T?

    private fun View.findView(match: (View) -> Boolean): View? {
        if (match(this)) return this
        return (this as? ViewGroup)?.let { g -> (0 until g.childCount).firstNotNullOfOrNull { g.getChildAt(it).findView(match) } }
    }
}
