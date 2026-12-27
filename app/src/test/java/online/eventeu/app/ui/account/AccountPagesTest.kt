package online.eventeu.app.ui.account

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import online.eventeu.app.data.api.LeavingFeedbackDto
import online.eventeu.app.ui.theme.ColorTheme
import online.eventeu.app.ui.theme.DarkMode
import online.eventeu.app.ui.theme.EventEuTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AccountPagesTest {
    @get:Rule
    val compose = createComposeRule()

    private var theme by mutableStateOf(ColorTheme.TEAL)
    private var mode by mutableStateOf(DarkMode.SYSTEM)
    private val sent = mutableListOf<LeavingFeedbackDto>()

    private fun top(text: String) = compose.onNodeWithText(text).getUnclippedBoundsInRoot().top

    private fun inDialog(text: String) = compose.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    @Test
    fun `a visitor picks a theme without signing in`() {
        compose.setContent {
            EventEuTheme(theme, mode) {
                AccountSignedOutScreen(
                    appearanceContent = { AppearanceSection(theme, mode, { theme = it }, { mode = it }) },
                    onOpenLanguage = {}, adsAllowed = false, signInBusy = false, signInError = null, onContinueWithGoogle = {},
                )
            }
        }
        compose.onNodeWithText("Dark").performScrollTo().performClick().assertIsSelected()
        compose.onNodeWithText("Midnight Electric").performScrollTo().performClick().assertIsSelected()
        assertEquals(ColorTheme.OCEAN to DarkMode.DARK, theme to mode)
    }

    @Test
    fun `privacy and account deletion come after everything else`() {
        compose.setContent {
            EventEuTheme {
                AccountSignedInScreen(
                    email = "a@example.test", displayName = "A", bio = "", websiteUrl = "", geographicScopeLabel = "", languageLabel = "",
                    autoTranslate = true, profileLoading = false, profileLoadError = null, onRetryProfile = {}, savingProfile = false,
                    message = null, adsAllowed = false,
                    appearanceContent = { AppearanceSection(theme, mode, { theme = it }, { mode = it }) },
                    onDisplayNameChange = {}, onBioChange = {}, onWebsiteChange = {}, onSaveProfile = {}, onPreviewProfile = {}, onSignOut = {},
                    onOpenGeographicScope = {}, onSyncOfflineData = {}, onOpenLanguage = {}, onAutoTranslateChange = {},
                    onOpenPrivacyPolicy = {}, onOpenTerms = {}, onOpenFutureAddress = {}, onOpenOfflineErrors = {}, onDeleteAccount = {},
                )
            }
        }
        assertTrue(top("Automatic translation") < top("Emerald Prestige"))
        assertTrue(top("Emerald Prestige") < top("Privacy Policy"))
        assertTrue(top("Privacy Policy") < top("Delete account"))
    }

    private fun showDeletion(result: Result<Unit>) = compose.setContent {
        EventEuTheme {
            DeleteAccountScreen(onBack = {}, onConfirmDelete = { sent += it; result }, onGoToDiscover = {}, adsAllowed = false)
        }
    }

    private fun openQuestion() {
        compose.onNodeWithText("I understand that my account, profile, and listings will be deleted.").performScrollTo().performClick()
        compose.onNodeWithText("Delete account").performScrollTo().performClick()
    }

    @Test
    fun `deleting asks for the reason first and thanks afterwards`() {
        showDeletion(Result.success(Unit))
        openQuestion()
        inDialog("Delete account").assertIsNotEnabled()
        assertTrue(sent.isEmpty())
        inDialog("Too many ads").performScrollTo().performClick().assertIsSelected()
        compose.onNode(hasSetTextAction()).performScrollTo().performTextInput("Fewer banners")
        inDialog("Delete account").performClick()
        compose.waitForIdle()
        assertEquals(listOf(LeavingFeedbackDto("too_many_ads", "Fewer banners")), sent)
        compose.onNodeWithText("Thank you for spending time with us").assertIsDisplayed()
    }

    @Test
    fun `keeping the account or a failure deletes and thanks nobody`() {
        showDeletion(Result.failure(IllegalStateException("No connection")))
        openQuestion()
        inDialog("Keep my account").performClick()
        assertTrue(sent.isEmpty())
        compose.onNodeWithText("Delete account").performScrollTo().performClick()
        inDialog("Prefer not to say").performScrollTo().performClick()
        inDialog("Delete account").performClick()
        compose.waitForIdle()
        assertEquals(1, sent.size)
        compose.onNodeWithText("No connection (E702)").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Thank you for spending time with us").assertDoesNotExist()
    }
}
