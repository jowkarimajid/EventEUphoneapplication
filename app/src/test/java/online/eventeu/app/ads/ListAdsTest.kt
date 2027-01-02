package online.eventeu.app.ads

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ListAdsTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val destroyed = mutableListOf<String>()
    private val ads = ListAds<String> { destroyed += it }

    @Test
    fun `only a box that is off the screen is filled`() {
        assertEquals(0, ads.boxToFill(firstVisible = 0, lastVisible = -1, cards = 100))
        assertEquals(0, ads.boxToFill(0, 8, 100))
        assertEquals("the box under card 10 may be on the screen", 1, ads.boxToFill(5, 9, 100))
        assertEquals(2, ads.boxToFill(12, 19, 100))
        assertNull("fewer than ten cards", ads.boxToFill(0, 3, 9))
    }

    @Test
    fun `at the end of the list the box above is filled, unless it touches the screen`() {
        assertEquals(1, ads.boxToFill(25, 29, 30))
        assertNull(ads.boxToFill(20, 29, 30))
    }

    @Test
    fun `cards on the screen do not move when ads arrive, and a box keeps its ad`() {
        val list = LazyListState()
        val cards = List(60) { "card $it" }
        val arriving = Channel<String>(Channel.UNLIMITED)
        compose.setContent {
            LazyColumn(state = list) {
                cardsWithAds(cards, { it }, ads, 10.dp, adBox = { Box(Modifier.fillMaxWidth().height(300.dp)) }) { _, _ ->
                    Box(Modifier.fillMaxWidth().height(100.dp))
                }
            }
            LaunchedEffect(Unit) { ads.keepFilled(list, cards) { arriving.receive() } }
        }
        fun cardsOnScreen() = list.layoutInfo.visibleItemsInfo.filter { it.key in cards }.associate { it.key to it.offset }

        for (start in listOf(7, 18, 29, 38, 44, 20, 3)) {
            compose.runOnUiThread { list.requestScrollToItem(start, 30) }
            compose.waitForIdle()
            val before = cardsOnScreen()
            arriving.trySend("ad for $start")
            compose.waitForIdle()
            assertEquals("scrolled to $start", before, cardsOnScreen())
        }
        val filled = (0..5).filter { ads.adIn(it) != null }
        assertTrue("$filled", filled.size >= 4)
        val kept = filled.map { ads.adIn(it) }
        compose.runOnUiThread { list.requestScrollToItem(50) }
        compose.waitForIdle()
        assertEquals(kept, filled.map { ads.adIn(it) })
        assertEquals(emptyList<String>(), destroyed)
    }
}
