package online.eventeu.app.ads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/**
 * The ad boxes of one list of cards, one after every [CARDS_PER_AD] cards. A box gets its ad only
 * while its place is off the screen and then keeps it, so the cards never move under the finger.
 */
class ListAds<A : Any>(private val destroy: (A) -> Unit) {
    /** The ad of each box; box 0 follows the tenth card. */
    private val boxes = mutableStateMapOf<Int, A>()

    fun adIn(box: Int): A? = boxes[box]

    /**
     * The empty box to fill next: below the cards [firstVisible] to [lastVisible] if there is one
     * within reach, else above them. [lastVisible] is -1 while no card is on the screen.
     */
    fun boxToFill(firstVisible: Int, lastVisible: Int, cards: Int): Int? {
        val below = (lastVisible + 1) / CARDS_PER_AD
        val ahead = (below until below + BOXES_AHEAD).filter { box ->
            // The card above the box is below the screen, so the box is too.
            val cardAbove = (box + 1) * CARDS_PER_AD - 1
            cardAbove > lastVisible && cardAbove < cards
        }
        // The card under the box must be above the screen, not only the box.
        val above = firstVisible / CARDS_PER_AD - 1
        val behind = listOf(above).filter { it >= 0 && (it + 1) * CARDS_PER_AD < firstVisible }
        return (ahead + behind).firstOrNull { it !in boxes }
    }

    /** Loads ads with [load] for the boxes near the screen, until cancelled. [cards] are the keys of the cards. */
    suspend fun keepFilled(list: LazyListState, cards: List<Any>, load: suspend () -> A?) {
        val indexes = cards.withIndex().associate { (index, key) -> key to index }
        val open = snapshotFlow {
            val visible = list.layoutInfo.visibleItemsInfo.mapNotNull { indexes[it.key] }
            boxToFill(visible.minOrNull() ?: 0, visible.maxOrNull() ?: -1, cards.size)
        }.filterNotNull()
        while (true) {
            open.first()
            val ad = load()
            if (ad == null) {
                delay(RETRY_MS)
                continue
            }
            // The list moved on while the ad was loading.
            val box = try {
                open.first()
            } catch (e: CancellationException) {
                destroy(ad)
                throw e
            }
            boxes[box] = ad
        }
    }

    fun destroyAll() {
        boxes.values.forEach(destroy)
        boxes.clear()
    }

    private companion object {
        const val BOXES_AHEAD = 2
        const val RETRY_MS = 20_000L
    }
}

/**
 * The cards of a list with the boxes of [ads] between them, [spacing] apart. A box belongs to the
 * list item of the card above it, so the position that the list remembers does not depend on ads.
 */
fun <T : Any, A : Any> LazyListScope.cardsWithAds(
    cards: List<T>,
    key: (T) -> Any,
    ads: ListAds<A>,
    spacing: Dp,
    adBox: @Composable (A) -> Unit,
    card: @Composable (index: Int, T) -> Unit,
) = itemsIndexed(cards, key = { _, item -> key(item) }) { index, item ->
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        card(index, item)
        if ((index + 1) % CARDS_PER_AD == 0) ads.adIn(index / CARDS_PER_AD)?.let { adBox(it) }
    }
}
