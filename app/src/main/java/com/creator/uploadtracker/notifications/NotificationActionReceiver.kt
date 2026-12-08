package com.creator.uploadtracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.creator.uploadtracker.UploadTrackerApplication
import com.creator.uploadtracker.data.UploadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? UploadTrackerApplication ?: return
        val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (logId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_MARK_UPLOADED -> {
                        app.repository.updateLogStatus(logId, UploadStatus.UPLOADED)
                        if (notificationId != -1) {
                            NotificationHelper.cancelNotification(context, notificationId)
                        }
                    }
                    ACTION_SNOOZE_10M -> {
                        app.reminderScheduler.scheduleSnoozeReminder(logId, 10)
                        if (notificationId != -1) {
                            NotificationHelper.cancelNotification(context, notificationId)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_MARK_UPLOADED = "com.creator.uploadtracker.ACTION_MARK_UPLOADED"
        const val ACTION_SNOOZE_10M = "com.creator.uploadtracker.ACTION_SNOOZE_10M"
        const val EXTRA_LOG_ID = "extra_log_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
