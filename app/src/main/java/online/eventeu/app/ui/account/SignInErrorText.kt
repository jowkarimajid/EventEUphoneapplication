package online.eventeu.app.ui.account

import android.content.Context
import online.eventeu.app.R
import online.eventeu.app.data.SignInCancelled
import online.eventeu.app.data.SignInNoAnswer

/** What to show after a sign-in that did not succeed. Never empty: a tap must always have a visible result. */
fun signInErrorText(context: Context, error: Throwable?): String = when (error) {
    is SignInNoAnswer -> context.getString(R.string.sign_in_no_answer)
    is SignInCancelled -> context.getString(R.string.sign_in_not_completed) + "\n" + error.message.orEmpty()
    else -> context.getString(R.string.sign_in_failed) + "\n" + error?.message.orEmpty()
}.trim()
