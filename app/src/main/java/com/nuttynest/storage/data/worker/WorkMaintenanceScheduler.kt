package com.nuttynest.storage.data.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.nuttynest.storage.domain.repository.MaintenanceScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkMaintenanceScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : MaintenanceScheduler {
    override fun scheduleDailyMaintenance() {
        val request = PeriodicWorkRequestBuilder<HollowExpiryWorker>(24, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiresStorageNotLow(true)
                    .setRequiresCharging(true)
                    .setRequiresDeviceIdle(true)
                    .build(),
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            HOLLOW_EXPIRY_WORK,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    private companion object {
        const val HOLLOW_EXPIRY_WORK = "hollow-expiry-maintenance"
    }
}
