package online.eventeu.app.ui.apple

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import online.eventeu.app.ui.theme.EventEuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The own controls must answer taps and tell a screen reader their state, like the Material ones. */
@RunWith(RobolectricTestRunner::class)
class AppleControlsTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(content: @Composable () -> Unit) = compose.setContent { EventEuTheme { Column { content() } } }

    @Test
    fun `switch and check mark toggle`() {
        var switched by mutableStateOf(false)
        var checked by mutableStateOf(true)
        show {
            Switch(switched, { switched = it }, Modifier.testTag("switch"))
            Checkbox(checked, { checked = it }, Modifier.testTag("check"))
        }
        compose.onNodeWithTag("switch").assertIsOff().performClick().assertIsOn()
        compose.onNodeWithTag("check").assertIsOn().performClick().assertIsOff()
    }

    @Test
    fun `segmented control selects`() {
        var index by mutableIntStateOf(0)
        show { SegmentedControl(listOf("Light", "Dark", "System"), index, { index = it }) }
        compose.onNodeWithText("Light").assertIsSelected()
        compose.onNodeWithText("System").performClick().assertIsSelected()
        assertEquals(2, index)
    }

    @Test
    fun `a disabled button does nothing`() {
        var taps = 0
        show {
            Button(onClick = { taps++ }) { Text("Save") }
            OutlinedButton(onClick = { taps++ }, enabled = false) { Text("Cancel") }
        }
        compose.onNodeWithText("Save").performClick()
        compose.onNodeWithText("Cancel").assertIsNotEnabled().performClick()
        assertEquals(1, taps)
    }
}
