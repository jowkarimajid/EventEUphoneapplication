package online.eventeu.app.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import online.eventeu.app.ui.theme.EventEuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h740dp")
class BottomTabBarTest {
    @get:Rule
    val compose = createComposeRule()

    private var selected by mutableStateOf(Tab.DISCOVER)
    private val chosen = mutableListOf<Tab>()

    private fun show() = compose.setContent {
        EventEuTheme { BottomTabBar(selected, onSelect = { chosen += it; selected = it }) }
    }

    @Test
    fun `a tap reports the tab and moves the selection`() {
        show()
        compose.onNodeWithText("Discover").assertIsSelected()
        compose.onNodeWithText("Map").assertIsNotSelected().performClick()
        compose.onNodeWithText("Map").assertIsSelected()
        compose.onNodeWithText("Discover").assertIsNotSelected()
        assertEquals(listOf(Tab.MAP), chosen)
    }

    @Test
    fun `every destination can be reached`() {
        show()
        listOf("Share events", "Map", "Discover", "My Listings", "Account").forEach {
            compose.onNodeWithText(it).performClick()
        }
        assertEquals(Tab.entries, chosen)
    }

    @Test
    @Config(qualifiers = "fa-ldrtl-w360dp-h740dp")
    fun `a Persian phone shows every name in Persian`() {
        show()
        listOf("انتشار", "نقشه", "کشف", "آگهی‌های من", "حساب").forEach {
            compose.onNodeWithText(it).assertExists()
        }
    }
}
