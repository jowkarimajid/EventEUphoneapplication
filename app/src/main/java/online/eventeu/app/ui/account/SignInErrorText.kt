package online.eventeu.app.ui.account

import android.app.Activity
import android.content.Context
import online.eventeu.app.AppContainer
import online.eventeu.app.BuildConfig
import online.eventeu.app.R
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInNoAnswer

/** Starts Google sign-in; progress and errors are in [AppContainer.signIn]. */
fun AppContainer.startSignIn(activity: Activity?) {
    if (activity == null) signIn.fail(IllegalStateException("no activity")) else signIn.start { auth.signIn(activity) }
}

/** What to show after a sign-in that did not succeed. Never empty: a tap must always have a visible result.
 *  The version is included because phones often still run an older one. */
fun signInErrorText(context: Context, error: Throwable?): String = when (error) {
    is SignInNoAnswer -> context.getString(R.string.sign_in_no_answer)
    is SignInCancelled -> context.getString(R.string.sign_in_not_completed) + "\n" + error.message.orEmpty()
    else -> context.getString(R.string.sign_in_failed) + "\n" + error?.message.orEmpty()
}.trim() + "\nEventEU ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
