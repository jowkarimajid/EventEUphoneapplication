package online.eventeu.app.data.log

import android.database.sqlite.SQLiteBlobTooBigException
import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteDiskIOException
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteFullException
import android.database.sqlite.SQLiteReadOnlyDatabaseException
import android.database.sqlite.SQLiteTableLockedException
import android.system.ErrnoException
import android.system.OsConstants
import androidx.annotation.StringRes
import androidx.datastore.core.CorruptionException
import online.eventeu.app.R
import online.eventeu.app.data.api.ApiException
import java.io.EOFException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.security.cert.CertificateException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLPeerUnverifiedException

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
    SESSION_UNREADABLE(108, R.string.err_108),
    SIGN_IN_NOT_CONFIGURED(109, R.string.err_109),
    GOOGLE_SERVICES_MISSING(110, R.string.err_110),
    SIGN_IN_INTERRUPTED(111, R.string.err_111),
    GOOGLE_ANSWER_UNREADABLE(112, R.string.err_112),
    SIGN_IN_EXPIRED(113, R.string.err_113),
    SESSION_NOT_SAVED(114, R.string.err_114),

    // 2xx: connection and server, whatever the app was doing
    NO_CONNECTION(201, R.string.err_201),
    TIMEOUT(202, R.string.err_202),
    SECURE_CONNECTION(203, R.string.err_203),
    SERVER_ERROR(204, R.string.err_204),
    SERVER_BUSY(205, R.string.err_205),
    BAD_ANSWER(206, R.string.err_206),
    SIGN_IN_NEEDED(207, R.string.err_207),
    PHONE_OFFLINE(208, R.string.err_208),
    SERVER_NOT_FOUND(209, R.string.err_209),
    SERVER_UNREACHABLE(210, R.string.err_210),
    CONNECTION_LOST(211, R.string.err_211),
    WIFI_LOGIN(212, R.string.err_212),
    SERVER_DATABASE(213, R.string.err_213),
    SERVER_UNAVAILABLE(214, R.string.err_214),
    SERVER_GATEWAY(215, R.string.err_215),
    NOT_ALLOWED(216, R.string.err_216),
    TOO_LARGE(217, R.string.err_217),
    CERTIFICATE(218, R.string.err_218),

    // 3xx: finding and reading events
    SYNC(301, R.string.err_301),
    OPEN_PAGE(302, R.string.err_302),
    SEARCH(303, R.string.err_303),
    MAP(304, R.string.err_304),
    TRANSLATION(305, R.string.err_305),
    PLACES_AND_CATEGORIES(306, R.string.err_306),
    FIRST_DOWNLOAD(307, R.string.err_307),
    NEXT_PAGE(308, R.string.err_308),
    PUBLISHER_PAGE(309, R.string.err_309),
    MAP_EVENTS(310, R.string.err_310),
    MAP_NOT_CONFIGURED(311, R.string.err_311),
    LANGUAGE_DOWNLOAD(312, R.string.err_312),
    EVENT_PICTURE(313, R.string.err_313),
    LINK(314, R.string.err_314),
    CITY_NOT_ADDED(315, R.string.err_315),

    // 6xx: publishing (4xx and 5xx are left out, because they look like HTTP statuses)
    LISTING_REFUSED(601, R.string.err_601),
    LISTING_NOT_SAVED(602, R.string.err_602),
    PICTURE(603, R.string.err_603),
    MY_LISTINGS(604, R.string.err_604),
    LISTING_FIELDS(605, R.string.err_605),
    LISTING_GONE(606, R.string.err_606),
    LISTING_CONFLICT(607, R.string.err_607),
    PICTURE_NOT_SENT(608, R.string.err_608),
    SEND_TIMEOUT(609, R.string.err_609),
    PICTURE_TOO_SMALL(610, R.string.err_610),
    PICTURE_UNREADABLE(611, R.string.err_611),
    PICTURE_FORMAT(612, R.string.err_612),
    PICTURE_NOT_STORED(613, R.string.err_613),
    EDIT_NOT_OPENED(614, R.string.err_614),
    LISTING_NOT_DELETED(615, R.string.err_615),
    LOCAL_COPY(616, R.string.err_616),
    STORED_PICTURE_LOST(617, R.string.err_617),

    // 7xx: account and reports
    PROFILE(701, R.string.err_701),
    DELETE_ACCOUNT(702, R.string.err_702),
    REPORT(703, R.string.err_703),
    PROFILE_NOT_SAVED(704, R.string.err_704),
    UPDATE_REPORT(705, R.string.err_705),
    TRANSLATION_REPORT(706, R.string.err_706),
    SIGN_OUT(707, R.string.err_707),
    ACCOUNT_SUSPENDED(708, R.string.err_708),
    ACCOUNT_DATA_LEFT(709, R.string.err_709),

    // 8xx: ads
    AD_NONE(801, R.string.err_801),
    AD_CONNECTION(802, R.string.err_802),
    AD_REQUEST(803, R.string.err_803),
    AD_INTERNAL(804, R.string.err_804),
    AD_APP_ID(805, R.string.err_805),
    AD_NOT_SHOWN(806, R.string.err_806),
    CONSENT_INFO(807, R.string.err_807),
    CONSENT_FORM(808, R.string.err_808),
    PRIVACY_OPTIONS(809, R.string.err_809),

    // 90x: the app and the phone
    CRASH(901, R.string.err_901),
    NOT_RESPONDING(902, R.string.err_902),
    STORAGE_FULL(903, R.string.err_903),
    OUT_OF_MEMORY(904, R.string.err_904),
    NATIVE_CRASH(905, R.string.err_905),
    START_FAILED(906, R.string.err_906),
    CLOSED_BY_PHONE(907, R.string.err_907),
    SETTINGS_FILE(908, R.string.err_908),
    CLEANUP(909, R.string.err_909),

    // 92x: the database on the phone
    DATABASE(920, R.string.err_920),
    DATABASE_DAMAGED(921, R.string.err_921),
    DATABASE_NOT_OPENED(922, R.string.err_922),
    DATABASE_LOCKED(923, R.string.err_923),
    DATABASE_IO(924, R.string.err_924),
    DATABASE_CONSTRAINT(925, R.string.err_925),
    DATABASE_READ_ONLY(926, R.string.err_926),
    DATABASE_TOO_BIG(927, R.string.err_927),
    DATABASE_UPGRADE(928, R.string.err_928),
    ;

    val id: String get() = "E$number"

    companion object {
        fun byId(id: String): ErrorCode? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Why [step] failed: the connection, the server, the database and the phone have codes of their
 * own; for everything else the code is that of the [step].
 */
fun errorCode(step: ErrorCode, error: Throwable?): ErrorCode {
    if (error is ApiException) {
        return if (error.isNetwork) connectionCode(error.cause) ?: ErrorCode.NO_CONNECTION else serverCode(step, error)
    }
    val chain = generateSequence(error) { it.cause }.take(MAX_CAUSES).toList()
    return chain.firstNotNullOfOrNull { phoneCode(it) ?: connectionCode(it) } ?: step
}

private fun connectionCode(error: Throwable?): ErrorCode? = when (error) {
    is PhoneOfflineException -> ErrorCode.PHONE_OFFLINE
    is SocketTimeoutException, is InterruptedIOException -> ErrorCode.TIMEOUT
    is SSLPeerUnverifiedException -> ErrorCode.CERTIFICATE
    is SSLException ->
        if (generateSequence<Throwable>(error) { it.cause }.take(MAX_CAUSES).any { it is CertificateException }) ErrorCode.CERTIFICATE
        else ErrorCode.SECURE_CONNECTION
    is UnknownHostException -> ErrorCode.SERVER_NOT_FOUND
    is ConnectException, is NoRouteToHostException -> ErrorCode.SERVER_UNREACHABLE
    is SocketException, is EOFException -> ErrorCode.CONNECTION_LOST
    else -> null
}

private fun serverCode(step: ErrorCode, error: ApiException): ErrorCode = when {
    error.code == ApiException.BAD_RESPONSE -> ErrorCode.BAD_ANSWER
    error.code == ApiException.HTML_RESPONSE -> ErrorCode.WIFI_LOGIN
    // The server names its own error, for example EU-API-LST-DB08 for one of its database.
    "-DB" in error.ref -> ErrorCode.SERVER_DATABASE
    error.status == 503 -> ErrorCode.SERVER_UNAVAILABLE
    error.status == 502 || error.status == 504 -> ErrorCode.SERVER_GATEWAY
    error.status >= 500 -> ErrorCode.SERVER_ERROR
    error.status == 429 -> ErrorCode.SERVER_BUSY
    error.status == 413 -> ErrorCode.TOO_LARGE
    error.status == 408 -> ErrorCode.TIMEOUT
    error.code == "account_suspended" -> ErrorCode.ACCOUNT_SUSPENDED
    error.code == "invalid_nonce" -> ErrorCode.SIGN_IN_EXPIRED
    // While signing in, 401 means that the server did not accept the Google account.
    error.isUnauthorized -> if (step == ErrorCode.SIGN_IN_REFUSED) step else ErrorCode.SIGN_IN_NEEDED
    error.status == 403 -> ErrorCode.NOT_ALLOWED
    step == ErrorCode.LISTING_REFUSED -> when {
        error.status == 404 -> ErrorCode.LISTING_GONE
        error.status == 409 -> ErrorCode.LISTING_CONFLICT
        error.fields.isNotEmpty() -> ErrorCode.LISTING_FIELDS
        else -> step
    }
    else -> step
}

private fun phoneCode(error: Throwable): ErrorCode? = when (error) {
    is SQLiteFullException -> ErrorCode.STORAGE_FULL
    is SQLiteDatabaseCorruptException -> ErrorCode.DATABASE_DAMAGED
    is SQLiteCantOpenDatabaseException -> ErrorCode.DATABASE_NOT_OPENED
    is SQLiteDatabaseLockedException, is SQLiteTableLockedException -> ErrorCode.DATABASE_LOCKED
    is SQLiteDiskIOException -> ErrorCode.DATABASE_IO
    is SQLiteConstraintException -> ErrorCode.DATABASE_CONSTRAINT
    is SQLiteReadOnlyDatabaseException -> ErrorCode.DATABASE_READ_ONLY
    is SQLiteBlobTooBigException -> ErrorCode.DATABASE_TOO_BIG
    is SQLiteException -> ErrorCode.DATABASE
    is ErrnoException -> if (error.errno == OsConstants.ENOSPC) ErrorCode.STORAGE_FULL else null
    is OutOfMemoryError -> ErrorCode.OUT_OF_MEMORY
    is CorruptionException -> ErrorCode.SETTINGS_FILE
    // Room has no exception type of its own for this.
    is IllegalStateException -> if (error.message?.contains("migration", ignoreCase = true) == true) ErrorCode.DATABASE_UPGRADE else null
    else -> null
}

private const val MAX_CAUSES = 10

/** The phone had no network at all when a request failed. */
class PhoneOfflineException(cause: IOException) : IOException("no network", cause)

/** The text of an error on the screen, with the code to tell support. */
fun String.withCode(code: ErrorCode?): String = if (code == null) this else "$this (${code.id})"
