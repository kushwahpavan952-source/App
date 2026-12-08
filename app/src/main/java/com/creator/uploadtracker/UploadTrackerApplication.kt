package com.creator.uploadtracker

import android.app.Application
import com.creator.uploadtracker.data.AppDatabase
import com.creator.uploadtracker.data.UploadRepository
import com.creator.uploadtracker.notifications.NotificationHelper
import com.creator.uploadtracker.notifications.ReminderScheduler

class UploadTrackerApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val reminderScheduler: ReminderScheduler by lazy { ReminderScheduler(this) }
    val repository: UploadRepository by lazy {
        UploadRepository(database.appDao(), reminderScheduler)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }
}
