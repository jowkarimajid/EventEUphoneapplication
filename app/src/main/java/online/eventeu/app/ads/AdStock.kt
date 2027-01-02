package online.eventeu.app.ads

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi

/**
 * Ads that are loaded before they are needed, so that a place in the list has one at once. Keeps
 * [size] ads ready and makes one [request] at a time. Call on the main thread.
 */
class AdStock<T : Any>(
    private val size: Int,
    private val maxAgeMillis: Long,
    private val clock: () -> Long = System::currentTimeMillis,
    private val destroy: (T) -> Unit,
    private val request: (onResult: (T?) -> Unit) -> Unit,
) {
    private class Kept<T>(val ad: T, val loadedAt: Long)

    private val ready = ArrayDeque<Kept<T>>()
    private val waiting = ArrayDeque<CompletableDeferred<Kept<T>?>>()
    private var loading = false

    /** Loads ads until [size] are ready, and replaces the ones that waited too long. */
    fun fill() {
        ready.filter { clock() - it.loadedAt >= maxAgeMillis }.forEach {
            ready.remove(it)
            destroy(it.ad)
        }
        if (loading || (ready.size >= size && waiting.isEmpty())) return
        loading = true
        request { ad ->
            loading = false
            if (ad == null) {
                // Asking again at once would only fail again; the next place or start of the app asks.
                while (waiting.isNotEmpty()) waiting.removeFirst().complete(null)
            } else {
                val kept = Kept(ad, clock())
                waiting.removeFirstOrNull()?.complete(kept) ?: ready.addLast(kept)
                fill()
            }
        }
    }

    /** An ad for one place, which must destroy it; null when none is available. Waits while one is loading. */
    @OptIn(ExperimentalCoroutinesApi::class)
    suspend fun take(): T? {
        fill()
        ready.removeFirstOrNull()?.let { kept ->
            fill()
            return kept.ad
        }
        val place = CompletableDeferred<Kept<T>?>()
        waiting.addLast(place)
        fill()
        try {
            return place.await()?.ad
        } catch (e: CancellationException) {
            // The place scrolled away; its ad goes to the next one.
            waiting.remove(place)
            if (place.isCompleted) place.getCompleted()?.let { ready.addFirst(it) }
            throw e
        }
    }
}
