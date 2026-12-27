package online.eventeu.app.ui.account

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import online.eventeu.app.data.log.LoggedError
import online.eventeu.app.ui.theme.EventEuTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LogCenterTest {
    @get:Rule val compose = createComposeRule()
    private val now = System.currentTimeMillis()

    @Test
    fun `the page shows the code, what went wrong and what the app was doing`() {
        compose.setContent {
            EventEuTheme {
                LogCenterScreen(
                    listOf(
                        LoggedError(now, "E204", "E301", "HTTP 503 http_503"),
                        // A code from a newer version, after going back to this one.
                        LoggedError(now, "E999", "E999"),
                    ),
                    onBack = {},
                )
            }
        }
        for (text in listOf("E204", "The server has a problem", "Events could not be updated", "HTTP 503 http_503", "E999")) {
            compose.onNodeWithText(text).assertIsDisplayed()
        }
        compose.onNodeWithText("No errors today.").assertDoesNotExist()
    }

    @Test
    fun `yesterday's errors do not count as today's`() {
        compose.setContent {
            EventEuTheme { LogCenterScreen(listOf(LoggedError(now - 24 * 3_600_000L, "E301", "E301")), onBack = {}) }
        }
        compose.onNodeWithText("No errors today.").assertIsDisplayed()
        compose.onNodeWithText("E301").assertIsDisplayed()
    }

    @Test
    fun `the button opens the page`() {
        var opened = false
        compose.setContent { EventEuTheme { LogCenterSection(errorsToday = 2, onOpen = { opened = true }) } }
        compose.onNodeWithText("2").assertIsDisplayed()
        compose.onNodeWithText("Log center").performClick()
        assertTrue(opened)
    }
}
