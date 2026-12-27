package online.eventeu.app.data.auth

import android.app.Activity
import androidx.credentials.CredentialOption
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInNoAnswer
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.ui.account.signInErrorText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class GoogleSignInTest {
    private val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
    private val asked = mutableListOf<CredentialOption>()

    private fun client(answer: suspend (CredentialOption) -> Nothing) = GoogleSignInClient("web-client") { _, request ->
        val option = request.credentialOptions.single()
        asked += option
        answer(option)
    }

    @Test fun aCancellationKeepsGooglesReasonAndIsNotRetried() = runTest {
        val result = client { throw GetCredentialCancellationException("[16] Account reauth failed.") }.signIn(activity, "n")
        assertEquals(GoogleSignInResult.Cancelled("[16] Account reauth failed."), result)
        assertTrue(asked.single() is GetSignInWithGoogleOption)
    }

    @Test fun theBottomSheetIsTriedAfterTheButtonFlow() = runTest {
        val result = client { option ->
            if (option is GetSignInWithGoogleOption) throw NoCredentialException("button")
            throw NoCredentialException("sheet")
        }.signIn(activity, "n")
        assertEquals(2, asked.size)
        assertTrue(asked[1] is GetGoogleIdOption)
        assertEquals(GoogleSignInResult.Failed("button", ErrorCode.SIGN_IN_NO_ACCOUNT), result)
    }

    @Test fun silenceEndsInsteadOfHanging() = runTest {
        assertNull(answerOrNull<String>(windowHidden = { true }) { awaitCancellation() })
    }

    @Test fun timeInGooglesWindowDoesNotCount() = runTest {
        assertEquals("ok", answerOrNull(windowHidden = { false }) { delay(300_000); "ok" })
    }

    @Test fun aRefusalNamesWhatGoogleCompares() {
        val text = signInErrorText(activity, SignInCancelled("cancelled", "887907974698-abc.apps.googleusercontent.com"), null)
        assertTrue(text, text.contains("Package: ${activity.packageName}\n"))
        assertTrue(text, text.endsWith("Google project: 887907974698"))
        assertEquals("A9:99:3E:36:47:06:81:6A:BA:3E:25:71:78:50:C2:6C:9C:D0:D8:9D", sha1Fingerprint("abc".toByteArray()))
    }

    @Test fun theInstalledCertificateIsRead() {
        val info = org.robolectric.Shadows.shadowOf(activity.packageManager).getInternalMutablePackageInfo(activity.packageName)
        val signing = android.content.pm.SigningInfo()
        org.robolectric.Shadows.shadowOf(signing).setSignatures(arrayOf(android.content.pm.Signature("abc".toByteArray())))
        info.signingInfo = signing
        assertEquals(listOf("A9:99:3E:36:47:06:81:6A:BA:3E:25:71:78:50:C2:6C:9C:D0:D8:9D"), installedSigningSha1(activity))
    }

    @Test fun everyFailureHasVisibleText() {
        assertTrue(signInErrorText(activity, SignInCancelled("[16] reason"), null).contains("[16] reason\nEventEU "))
        for (error in listOf(null, SignInCancelled(""), SignInNoAnswer(), IllegalStateException())) {
            assertTrue(signInErrorText(activity, error, null).isNotBlank())
        }
    }
}
