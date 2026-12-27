package online.eventeu.app.data.log

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ApiJson
import java.io.File
import java.io.IOException

/** [code] and [step] are [ErrorCode.id]s: what went wrong, and what the app was doing. */
@Serializable
data class LoggedError(
    val time: Long,
    val code: String,
    val step: String,
    val detail: String = "",
    /** How often it happened in a row; [time] is the last time. */
    val count: Int = 1,
)

/**
 * The errors of the last days, for the Log center on the Account page. They stay on this phone and
 * hold no e-mail addresses, tokens or texts the person wrote. Safe to call from any thread.
 */
class ErrorLog(
    private val file: File,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val writing = Any()
    private val state = MutableStateFlow(load())

    /** Newest first. */
    val entries: StateFlow<List<LoggedError>> = state.asStateFlow()

    /** Logs that [step] failed because of [error]. Returns the code to show on the screen. */
    fun record(step: ErrorCode, error: Throwable): ErrorCode {
        val code = errorCode(step, error)
        add(code, step, describe(error))
        return code
    }

    fun add(code: ErrorCode, step: ErrorCode = code, detail: String = "") {
        put(LoggedError(clock(), code.id, step.id, redact(detail)))
        scope.launch(Dispatchers.IO) { save() }
    }

    /** The app is about to close, so this is written before it returns. */
    fun crashed(error: Throwable) {
        val origin = generateSequence(error) { it.cause }.take(MAX_CAUSES).last()
        val where = origin.stackTrace.take(3).joinToString("\n") { "at $it" }
        put(LoggedError(clock(), errorCode(ErrorCode.CRASH, error).id, ErrorCode.CRASH.id, redact(describe(origin)) + "\n" + where))
        save()
    }

    /** Something Android reports only at the next start; reporting it again changes nothing. */
    fun addEarlier(code: ErrorCode, time: Long, detail: String) {
        if (state.value.any { it.code == code.id && it.time == time }) return
        put(LoggedError(time, code.id, code.id, redact(detail)))
        scope.launch(Dispatchers.IO) { save() }
    }

    @Synchronized
    private fun put(new: LoggedError) {
        val old = state.value
        // Without a connection the same error comes again and again; it takes one line.
        val same = old.firstOrNull {
            it.code == new.code && it.step == new.step && it.detail == new.detail && new.time - it.time in 0..REPEAT_MS
        }
        val entry = if (same == null) new else new.copy(count = same.count + 1)
        state.value = (old - setOfNotNull(same) + entry).kept()
    }

    private fun List<LoggedError>.kept() =
        filter { it.time > clock() - KEEP_MS }.sortedByDescending { it.time }.take(MAX_ENTRIES)

    private fun load(): List<LoggedError> = try {
        if (file.exists()) ApiJson.decodeFromString(ENTRIES, file.readText()).kept() else emptyList()
    } catch (e: IOException) {
        unreadable(e)
    } catch (e: IllegalArgumentException) { // includes SerializationException
        unreadable(e)
    }

    private fun unreadable(e: Exception): List<LoggedError> {
        Log.w(TAG, "The stored error log is unreadable; starting a new one", e)
        return emptyList()
    }

    private fun save() = synchronized(writing) {
        try {
            val new = File(file.path + ".tmp")
            new.writeText(ApiJson.encodeToString(ENTRIES, state.value))
            if (!new.renameTo(file)) Log.w(TAG, "Could not replace the error log")
        } catch (e: IOException) {
            // For example a full phone. The entries stay visible until the app closes.
            Log.w(TAG, "Could not store the error log", e)
        }
    }

    companion object {
        private const val TAG = "ErrorLog"
        private const val DAY = 24L * 60 * 60 * 1000
        const val KEEP_MS = 7 * DAY
        const val REPEAT_MS = 10L * 60 * 1000
        const val MAX_ENTRIES = 200
        private const val MAX_DETAIL = 300
        private const val MAX_CAUSES = 10
        private val ENTRIES = ListSerializer(LoggedError.serializer())

        private val EMAIL = Regex("""[^\s"'<>:=]+@[^\s"'<>]+""")
        private val QUERY = Regex("""\?[^\s"']+""")
        private val TOKEN = Regex("""[A-Za-z0-9_\-.+/=]{60,}""")

        /** The technical line for support. */
        fun describe(error: Throwable): String = when {
            error is ApiException && error.isNetwork -> error.cause?.let(::describe) ?: error.message
            error is PhoneOfflineException -> error.cause?.let(::describe).orEmpty()
            error is ApiException -> buildString {
                append("HTTP ").append(error.status).append(' ').append(error.code)
                // The same code stands in the server's log.
                if (error.ref.isNotEmpty()) append(" (").append(error.ref).append(')')
                append(": ").append(error.message)
                if (error.fields.isNotEmpty()) append(" [").append(error.fields.keys.joinToString()).append(']')
            }
            else -> listOfNotNull(error.javaClass.simpleName, error.message).joinToString(": ")
        }

        /** Takes out what could be personal or secret: e-mail addresses, link parameters, tokens. */
        internal fun redact(text: String): String =
            text.replace(EMAIL, "[e-mail]").replace(QUERY, "?…").replace(TOKEN, "…").take(MAX_DETAIL)
    }
}
