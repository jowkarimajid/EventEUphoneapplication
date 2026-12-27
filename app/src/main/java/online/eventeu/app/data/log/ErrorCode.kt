package online.eventeu.app.data.log

import android.database.sqlite.SQLiteFullException
import android.system.ErrnoException
import android.system.OsConstants
import androidx.annotation.StringRes
import online.eventeu.app.R
import online.eventeu.app.data.api.ApiException
import java.io.InterruptedIOException
import javax.net.ssl.SSLException

/**
 * The error codes people read to support. A code never changes its meaning and is never reused:
 * older versions of the app stay on phones. The full list is in docs/error-codes.md.
 */
enum class ErrorCode(val number: Int, @param:StringRes val title: Int) {
    // 1xx: Google sign-in and the session
    SIGN_IN_CANCELLED(101, R.string.err_101),
    SIGN_IN_NO_ANSWER(102, R.string.err_102),
    SIGN_IN_FAILED(103, R.string.err_103),
    /** This copy of the app is not signed with the key that Google Play uses, so Google refuses it. */
    SIGN_IN_WRONG_COPY(104, R.string.err_104),
    SIGN_IN_NO_ACCOUNT(105, R.string.err_105),
    SIGN_IN_REFUSED(106, R.string.err_106),
    SESSION_ENDED(107, R.string.err_107),

    // 2xx: connection and server, whatever the app was doing
    NO_CONNECTION(201, R.string.err_201),
    TIMEOUT(202, R.string.err_202),
    SECURE_CONNECTION(203, R.string.err_203),
    SERVER_ERROR(204, R.string.err_204),
    SERVER_BUSY(205, R.string.err_205),
    BAD_ANSWER(206, R.string.err_206),
    SIGN_IN_NEEDED(207, R.string.err_207),

    // 3xx: finding and reading events
    SYNC(301, R.string.err_301),
    OPEN_PAGE(302, R.string.err_302),
    SEARCH(303, R.string.err_303),
    MAP(304, R.string.err_304),
    TRANSLATION(305, R.string.err_305),
    PLACES_AND_CATEGORIES(306, R.string.err_306),

    // 6xx: publishing (4xx and 5xx are left out, because they look like HTTP statuses)
    LISTING_REFUSED(601, R.string.err_601),
    LISTING_NOT_SAVED(602, R.string.err_602),
    PICTURE(603, R.string.err_603),
    MY_LISTINGS(604, R.string.err_604),

    // 7xx: account and reports
    PROFILE(701, R.string.err_701),
    DELETE_ACCOUNT(702, R.string.err_702),
    REPORT(703, R.string.err_703),

    // 9xx: the app and the phone
    CRASH(901, R.string.err_901),
    NOT_RESPONDING(902, R.string.err_902),
    STORAGE_FULL(903, R.string.err_903),
    ;

    val id: String get() = "E$number"

    companion object {
        fun byId(id: String): ErrorCode? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Why [step] failed: the connection, the server and a full phone have codes of their own; for
 * everything else the code is that of the [step].
 */
fun errorCode(step: ErrorCode, error: Throwable?): ErrorCode = when {
    error is ApiException -> when {
        error.isNetwork -> when (error.cause) {
            is InterruptedIOException -> ErrorCode.TIMEOUT // includes SocketTimeoutException
            is SSLException -> ErrorCode.SECURE_CONNECTION
            else -> ErrorCode.NO_CONNECTION
        }
        error.code == ApiException.BAD_RESPONSE -> ErrorCode.BAD_ANSWER
        error.status >= 500 -> ErrorCode.SERVER_ERROR
        error.status == 429 -> ErrorCode.SERVER_BUSY
        // While signing in, 401 means that the server did not accept the Google account.
        error.isUnauthorized && step != ErrorCode.SIGN_IN_REFUSED -> ErrorCode.SIGN_IN_NEEDED
        else -> step
    }
    isStorageFull(error) -> ErrorCode.STORAGE_FULL
    else -> step
}

private fun isStorageFull(error: Throwable?): Boolean =
    error is SQLiteFullException || (error?.cause as? ErrnoException)?.errno == OsConstants.ENOSPC

/** The text of an error on the screen, with the code to tell support. */
fun String.withCode(code: ErrorCode?): String = if (code == null) this else "$this (${code.id})"
