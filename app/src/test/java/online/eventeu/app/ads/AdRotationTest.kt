package online.eventeu.app.ads

import com.google.android.gms.ads.AdRequest.ERROR_CODE_NETWORK_ERROR
import com.google.android.gms.ads.AdRequest.ERROR_CODE_NO_FILL
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AdRotationTest {
    private val asked = mutableListOf<String>()
    private var now = 0L

    /** Fills one place; the units in [empty] have no ad. Returns the unit whose ad is shown. */
    private fun AdRotation.fill(vararg empty: String, error: Int = ERROR_CODE_NO_FILL): String? {
        var shown: String? = null
        load<String>({ shown = it }) { unit, onLoaded, onFailed ->
            asked += unit
            if (unit in empty) onFailed(error) else onLoaded(unit)
        }
        return shown
    }

    @Test
    fun `each place gets the next unit and after the last comes the first`() {
        val rotation = AdRotation("a,b,c")
        assertEquals(listOf("a", "b", "c", "a"), List(4) { rotation.fill() })
    }

    @Test
    fun `a unit without an ad is skipped and the next place goes on after the one that had an ad`() {
        val rotation = AdRotation("a,b,c")
        assertEquals("b", rotation.fill("a"))
        assertEquals("c", rotation.fill())
    }

    @Test
    fun `a place asks every unit once and then gives up`() {
        assertNull(AdRotation("a,b,c").fill("a", "b", "c"))
        assertEquals(listOf("a", "b", "c"), asked)
    }

    @Test
    fun `a place gives up after five units and the next place goes on with the sixth`() {
        val rotation = AdRotation("a,b,c,d,e,f,g")
        assertNull(rotation.fill("a", "b", "c", "d", "e"))
        assertEquals(listOf("a", "b", "c", "d", "e"), asked)
        assertEquals("f", rotation.fill())
    }

    @Test
    fun `a unit that had no ad is left alone for a minute`() {
        val rotation = AdRotation("a,b") { now }
        rotation.fill("a", "b")
        now = 59_999
        assertNull(rotation.fill())
        assertEquals(listOf("a", "b"), asked)
        now = 60_000
        assertEquals("a", rotation.fill())
    }

    @Test
    fun `without a connection the other units are not asked`() {
        assertNull(AdRotation("a,b").fill("a", error = ERROR_CODE_NETWORK_ERROR))
        assertEquals(listOf("a"), asked)
    }

    @Test
    fun `places that load at the same time ask different units first`() {
        val rotation = AdRotation("a,b,c")
        val failures = mutableListOf<(Int) -> Unit>()
        repeat(2) { rotation.load<String>({}) { unit, _, onFailed -> asked += unit; failures += onFailed } }
        failures[0](ERROR_CODE_NO_FILL)
        assertEquals(listOf("a", "b", "b"), asked)
    }

    @Test
    fun `no unit means no ad and no request`() {
        assertNull(AdRotation(" , ").fill())
        assertEquals(emptyList<String>(), asked)
    }
}
