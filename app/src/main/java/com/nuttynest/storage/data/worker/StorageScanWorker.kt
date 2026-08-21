package com.nuttynest.storage.data.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.nuttynest.storage.MainActivity
import com.nuttynest.storage.R
import com.nuttynest.storage.data.scan.ScanEngine
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import javax.inject.Inject
import javax.inject.Singleton

@HiltWorker
class StorageScanWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParameters: WorkerParameters,
    private val scanEngine: ScanEngine,
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        setForeground(createForegroundInfo())
        val sessionId = inputData.getString(KEY_SESSION_ID) ?: id.toString()
        val outcome = scanEngine.scan(sessionId)
        return if (outcome.completed) {
            Result.success(workDataOf(KEY_INDEXED_COUNT to outcome.indexedCount))
        } else {
            Result.failure(
                workDataOf(
                    KEY_PERMISSION_MISSING to outcome.permissionMissing,
                    KEY_INDEXED_COUNT to outcome.indexedCount,
                ),
            )
        }
    }

    private fun createForegroundInfo(): ForegroundInfo {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    applicationContext.getString(R.string.scan_notification_channel),
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
        val launchIntent = Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(applicationContext.getString(R.string.scan_notification_title))
            .setContentText(applicationContext.getString(R.string.scan_notification_desc))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)
            .setProgress(0, 0, true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "storage-index-scan"
        const val KEY_SESSION_ID = "scan_session_id"
        const val KEY_INDEXED_COUNT = "indexed_count"
        const val KEY_PERMISSION_MISSING = "permission_missing"
        private const val CHANNEL_ID = "storage_scan"
        private const val NOTIFICATION_ID = 1001
    }
}

@Singleton
class ScanScheduler @Inject constructor(
    private val workManager: WorkManager,
) {
    fun start(sessionId: String) {
        val request = OneTimeWorkRequestBuilder<StorageScanWorker>()
            .setInputData(workDataOf(StorageScanWorker.KEY_SESSION_ID to sessionId))
            .addTag(StorageScanWorker.UNIQUE_WORK_NAME)
            .build()
        workManager.enqueueUniqueWork(
            StorageScanWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    fun cancel() {
        workManager.cancelUniqueWork(StorageScanWorker.UNIQUE_WORK_NAME)
    }
}
