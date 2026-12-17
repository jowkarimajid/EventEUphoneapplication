package online.eventeu.app.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.db.SyncStateEntity
import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/** Background sync is independent of push delivery and keeps weekend browsing cache-first. */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as EventEuApp).container
        val settings = container.settings.settings.first()
        val country = settings.country ?: return Result.success()
        val cityId = settings.cityId
        val state = container.db.syncState().get(SyncStateEntity.key(country, cityId))
        val needsBootstrap = state?.bootstrapComplete != true || state.cursor == null

        // A first-time city download can be large. On metered networks it is opt-in; once the
        // bootstrap is complete, the small incremental feed may use any connected network.
        if (needsBootstrap && !settings.allowMeteredDownloads && !isUnmetered(applicationContext)) {
            return Result.success()
        }

        return try {
            container.syncEngine.sync(country, cityId)
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (e.isNetwork || e.status >= 500 || e.status == 429) Result.retry() else Result.failure()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC = "eventeu-sync-periodic"
        private const val PRE_WEEKEND = "eventeu-sync-pre-weekend"
        private const val NOW = "eventeu-sync-now"

        private val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        fun isUnmetered(context: Context): Boolean {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
            return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }

        fun schedulePeriodic(context: Context) {
            val periodic = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC,
                ExistingPeriodicWorkPolicy.KEEP,
                periodic,
            )

            // An additional refresh is placed in the Friday afternoon window. The ordinary
            // six-hour job continues to apply incremental changes during the rest of the week.
            val now = ZonedDateTime.now()
            var friday = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
                .withHour(17).withMinute(0).withSecond(0).withNano(0)
            if (!friday.isAfter(now)) friday = friday.plusWeeks(1)
            val delay = Duration.between(now, friday).toMillis()
            val preWeekend = PeriodicWorkRequestBuilder<SyncWorker>(
                7, TimeUnit.DAYS, 12, TimeUnit.HOURS,
            )
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PRE_WEEKEND,
                ExistingPeriodicWorkPolicy.KEEP,
                preWeekend,
            )
        }

        fun syncNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
