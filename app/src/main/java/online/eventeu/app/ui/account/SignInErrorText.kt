package online.eventeu.app.ui.account

import android.app.Activity
import android.content.Context
import online.eventeu.app.AppContainer
import online.eventeu.app.BuildConfig
import online.eventeu.app.R
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInNoAnswer
import online.eventeu.app.data.auth.SessionEnded
import online.eventeu.app.data.auth.installedSigningSha1
import online.eventeu.app.data.log.ErrorCode

/** Starts Google sign-in; progress and errors are in [AppContainer.signIn]. */
fun AppContainer.startSignIn(activity: Activity?) {
    if (activity == null) signIn.fail(IllegalStateException("no activity")) else signIn.start { auth.signIn(activity) }
}

/** What to show after a sign-in that did not succeed. Never empty: a tap must always have a visible result.
 *  The version is included because phones often still run an older one. */
fun signInErrorText(context: Context, error: Throwable?, code: ErrorCode?): String = when (error) {
    is SessionEnded -> context.getString(R.string.err_107)
    is SignInNoAnswer -> context.getString(R.string.sign_in_no_answer)
    is SignInCancelled -> context.getString(R.string.sign_in_not_completed) + "\n" + error.message.orEmpty()
    else -> context.getString(R.string.sign_in_failed) + "\n" + error?.message.orEmpty()
}.trim() + "\n" + identityText(context, error, code)

/**
 * What Google checks when it refuses an app: the package name and signing SHA-1 of the Android OAuth
 * client, which must be in the project whose number starts the web client ID. None of it is secret.
 */
private fun identityText(context: Context, error: Throwable?, code: ErrorCode?): String = buildList {
    code?.let { add(context.getString(R.string.log_center_code, it.id)) }
    add("EventEU ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
    if (error is SignInCancelled) {
        add("Package: ${context.packageName}")
        installedSigningSha1(context).forEach { add("SHA-1: $it") }
        if (error.clientId.isNotBlank()) add("Google project: ${error.clientId.substringBefore('-')}")
    }
}.joinToString("\n")
