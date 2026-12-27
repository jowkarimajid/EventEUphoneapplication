package online.eventeu.app.data.sync

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import online.eventeu.app.data.db.SyncStateDao
import online.eventeu.app.data.log.ErrorCode

/** [downloaded] of [total] listings arrived during a country's first download; [total] is 0 otherwise. */
data class SyncUi(
    val running: Boolean = false,
    val failed: Boolean = false,
    val lastSyncedAt: Long = 0,
    val downloaded: Int = 0,
    val total: Int = 0,
    /** Why the last sync [failed]. */
    val code: ErrorCode? = null,
)

/**
 * Keeps the chosen country's listings on the phone up to date while the app is open: a full
 * download once after choosing a country, then only the changes each time the app is opened.
 */
class SyncManager(
    private val scope: CoroutineScope,
    private val engine: SyncEngine,
    private val states: SyncStateDao,
    /** The chosen country, or null when none (or "all countries") is chosen. */
    private val country: suspend () -> String?,
    /** Runs after a successful sync. */
    private val afterSync: suspend (String) -> Unit = {},
    /** Logs why a sync failed and returns the code; the first argument is what failed. */
    private val report: (ErrorCode, Exception) -> ErrorCode? = { _, _ -> null },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val _state = MutableStateFlow(SyncUi())
    val state: StateFlow<SyncUi> = _state

    private val lock = Any()
    private var job: Job? = null

    /**
     * The app came to the foreground. That also happens after a photo picker or a sign-in window,
     * so a sync that has just finished is not repeated.
     */
    fun onAppOpened() = start(minAgeMs = REOPEN_MS)

    fun refresh() = start(minAgeMs = 0)

    private fun start(minAgeMs: Long) {
        synchronized(lock) {
            if (job?.isActive == true) return
            job = scope.launch { run(minAgeMs) }
        }
    }

    /** Call after another country was chosen: downloads that one instead of what is running now. */
    fun onCountryChanged() {
        synchronized(lock) {
            val previous = job
            job = scope.launch {
                previous?.cancelAndJoin()
                run(minAgeMs = 0)
            }
        }
    }

    private suspend fun run(minAgeMs: Long) {
        val code = country() ?: return
        engine.setScope(code)
        val before = states.get(code)
        val last = before?.lastSyncedAt ?: 0
        if (before?.bootstrapComplete == true && clock() - last in 0 until minAgeMs) {
            _state.update { it.copy(lastSyncedAt = last) }
            return
        }
        _state.value = SyncUi(running = true, lastSyncedAt = last)
        try {
            engine.sync(code, opened = true) { done, total -> _state.update { it.copy(downloaded = done, total = total) } }
            _state.value = SyncUi(lastSyncedAt = clock())
        } catch (e: CancellationException) {
            _state.value = SyncUi(lastSyncedAt = last)
            throw e
        } catch (e: Exception) {
            val step = if (before?.bootstrapComplete == true) ErrorCode.SYNC else ErrorCode.FIRST_DOWNLOAD
            _state.value = SyncUi(failed = true, lastSyncedAt = last, code = report(step, e))
            return
        }
        afterSync(code)
    }

    private companion object {
        const val REOPEN_MS = 60_000L
    }
}
