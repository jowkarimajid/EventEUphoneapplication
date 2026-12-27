package online.eventeu.app.data.sync

import android.content.Context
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
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.first
import online.eventeu.app.EventEuApp
import online.eventeu.app.data.AppSettings
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.log.ErrorCode
import java.util.concurrent.TimeUnit

/** Background sync. Synchronisation never depends on push messages (spec §18.5). */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val container = (applicationContext as EventEuApp).container
        val country = container.settings.settings.first().country ?: return Result.success()
        if (country == AppSettings.ALL_COUNTRIES) return Result.success()
        return try {
            container.syncEngine.sync(country)
            Result.success()
        } catch (e: CancellationException) {
            currentCoroutineContext().ensureActive() // this job was stopped
            Result.success() // another country was chosen meanwhile
        } catch (e: ApiException) {
            container.errors.record(ErrorCode.SYNC, e)
            if (e.isNetwork || e.status >= 500 || e.status == 429) Result.retry() else Result.failure()
        } catch (e: Exception) {
            container.errors.record(ErrorCode.SYNC, e)
            throw e // WorkManager marks the job as failed
        }
    }

    companion object {
        private const val PERIODIC = "eventeu-sync-periodic"
        private const val NOW = "eventeu-sync-now"

        private val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()

        fun schedulePeriodic(context: Context) {
            val req = PeriodicWorkRequestBuilder<SyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, req)
        }

        fun syncNow(context: Context) {
            val req = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, req)
        }
    }
}
