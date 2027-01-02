package online.eventeu.app.ads

import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdStockTest {
    private var now = 0L
    private val requests = ArrayDeque<(String?) -> Unit>()
    private val destroyed = mutableListOf<String>()
    private val stock = AdStock<String>(size = 2, maxAgeMillis = 1_000, clock = { now }, destroy = { destroyed += it }) { requests += it }

    private fun answer(ad: String?) = requests.removeFirst()(ad)

    private fun TestScope.takeLater() = async { stock.take() }.also { runCurrent() }

    @Test
    fun `ads are loaded one after another before anyone asks, up to the size`() {
        stock.fill()
        stock.fill()
        assertEquals("one request at a time", 1, requests.size)
        answer("a")
        answer("b")
        assertEquals(0, requests.size)
    }

    @Test
    fun `a place gets a waiting ad at once and the stock is filled again`() = runTest {
        stock.fill()
        answer("a")
        answer("b")
        assertEquals("a", stock.take())
        assertEquals(1, requests.size)
    }

    @Test
    fun `a place without a waiting ad gets the next one that arrives`() = runTest {
        val first = takeLater()
        val second = takeLater()
        answer("a")
        answer("b")
        assertEquals(listOf("a", "b"), listOf(first.await(), second.await()))
    }

    @Test
    fun `when no unit has an ad every waiting place is told and nothing is asked again`() = runTest {
        val first = takeLater()
        val second = takeLater()
        answer(null)
        assertNull(first.await())
        assertNull(second.await())
        assertEquals(0, requests.size)
    }

    @Test
    fun `a place that is gone leaves its ad for the next one`() = runTest {
        takeLater().cancelAndJoin()
        answer("a")
        assertEquals("a", stock.take())
    }

    @Test
    fun `an ad that arrives just before its place goes is kept for the next one`() = runTest {
        val place = takeLater()
        answer("a")
        place.cancelAndJoin()
        assertEquals("a", stock.take())
    }

    @Test
    fun `an ad that waited too long is destroyed and replaced`() = runTest {
        stock.fill()
        answer("old")
        answer("old too")
        now = 1_000
        val place = takeLater()
        assertEquals(listOf("old", "old too"), destroyed)
        answer("new")
        assertEquals("new", place.await())
    }
}
