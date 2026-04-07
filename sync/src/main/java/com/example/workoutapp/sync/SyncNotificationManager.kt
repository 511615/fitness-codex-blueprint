package com.example.workoutapp.sync

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SyncNotificationManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        fun notifySyncCompleted(
            successCount: Int,
            failureCount: Int,
        ) {
            if (!canNotify()) return
            ensureChannel()
            val notification =
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle(context.getString(R.string.sync_notification_title))
                    .setContentText(
                        if (failureCount > 0) {
                            context.getString(R.string.sync_notification_partial_body, successCount, failureCount)
                        } else {
                            context.getString(R.string.sync_notification_success_body, successCount)
                        },
                    ).setAutoCancel(true)
                    .build()
            context.getSystemService(NotificationManager::class.java).notify(SYNC_NOTIFICATION_ID, notification)
        }

        fun notifyExportCompleted(
            fileName: String,
            succeeded: Boolean,
        ) {
            if (!canNotify()) return
            ensureChannel()
            val notification =
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_sys_upload_done)
                    .setContentTitle(context.getString(R.string.sync_export_title))
                    .setContentText(
                        if (succeeded) {
                            context.getString(R.string.sync_export_success_body, fileName)
                        } else {
                            context.getString(R.string.sync_export_failed_body, fileName)
                        },
                    ).setAutoCancel(true)
                    .build()
            context.getSystemService(NotificationManager::class.java).notify(EXPORT_NOTIFICATION_ID, notification)
        }

        private fun canNotify(): Boolean =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED

        private fun ensureChannel() {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java)
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.sync_notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ),
            )
        }

        private companion object {
            const val CHANNEL_ID: String = "sync_and_export"
            const val SYNC_NOTIFICATION_ID: Int = 1001
            const val EXPORT_NOTIFICATION_ID: Int = 1002
        }
    }
