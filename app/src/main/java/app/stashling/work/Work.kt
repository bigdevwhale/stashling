package app.stashling.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.stashling.store
import java.util.concurrent.TimeUnit

/** Reads the pages of new links in the background, a dozen at a time, and comes back while there are more. */
class FetchWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val n = applicationContext.store.fetchSome(12)
        if (n >= 12) fetchSoon(applicationContext)
        return Result.success()
    }
}

/** Once a week walks round old links and turns the dead ones to stone. */
class CheckWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        applicationContext.store.checkSome(40)
        return Result.success()
    }
}

private val online = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

fun fetchSoon(ctx: Context) {
    WorkManager.getInstance(ctx).enqueueUniqueWork(
        "fetch", ExistingWorkPolicy.APPEND_OR_REPLACE,
        OneTimeWorkRequestBuilder<FetchWorker>().setConstraints(online).build(),
    )
}

fun scheduleChecks(ctx: Context) {
    WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(
        "check", ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<CheckWorker>(7, TimeUnit.DAYS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build()).build(),
    )
}
