package com.example.nasaexplorer

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.nasaexplorer.worker.NotificationWorker
import dagger.hilt.android.HiltAndroidApp
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class NasaApplication : Application() {

    companion object {
        private const val NOTIFICATION_WORK_NAME = "nasa_daily_notification"
    }

    override fun onCreate() {
        super.onCreate()

        // Schedule daily notification
        scheduleNotificationWork()
    }

    private fun scheduleNotificationWork() {
        // Create a periodic work request
        // Note: Minimum interval for PeriodicWorkRequest is 15 minutes
        // For testing, use 15 minutes. For production, use 24 hours.
        val notificationWorkRequest = PeriodicWorkRequestBuilder<NotificationWorker>(
            15, TimeUnit.MINUTES  // Change to (24, TimeUnit.HOURS) for daily notifications
        ).build()

        // Enqueue the work request
        // Using enqueueUniquePeriodicWork ensures only one instance runs
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            NOTIFICATION_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,  // Keep existing work if already scheduled
            notificationWorkRequest
        )
    }
}
