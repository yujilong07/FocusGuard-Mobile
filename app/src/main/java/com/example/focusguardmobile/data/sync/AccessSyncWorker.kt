package com.example.focusguardmobile.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.focusguardmobile.data.local.AppDatabase
import com.example.focusguardmobile.data.network.GraphQLClient
import java.util.concurrent.TimeUnit

class AccessSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val database = AppDatabase.getDatabase(applicationContext)
        val dao = database.accessEventDao()
        val unsentEvents = dao.getUnsentEvents()

        if (unsentEvents.isEmpty()) {
            return Result.success()
        }

        val client = GraphQLClient()
        val syncedIds = client.syncEvents(unsentEvents)

        return if (syncedIds.isNotEmpty()) {
            dao.markEventsAsSent(syncedIds)
            Result.success()
        } else {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "AccessSyncWorker"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<AccessSyncWorker>(1, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
