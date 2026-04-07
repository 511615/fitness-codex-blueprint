package com.example.workoutapp.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class SyncWorker
    @AssistedInject
    constructor(
        @Assisted appContext: Context,
        @Assisted workerParameters: WorkerParameters,
        private val processor: SyncQueueProcessor,
        private val notificationManager: SyncNotificationManager,
    ) : CoroutineWorker(appContext, workerParameters) {
        override suspend fun doWork(): Result {
            val result = processor.processQueue()
            notificationManager.notifySyncCompleted(
                successCount = result.successCount,
                failureCount = result.failureCount,
            )
            return if (result.failureCount > 0) {
                Result.retry()
            } else {
                Result.success()
            }
        }

        companion object {
            const val WORK_NAME: String = "data_and_device_sync"
        }
    }
