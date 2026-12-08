package com.creator.uploadtracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.creator.uploadtracker.UploadTrackerApplication
import com.creator.uploadtracker.data.UploadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? UploadTrackerApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_DAILY_REFRESH -> {
                        app.repository.ensureDailyQueueGenerated()
                    }
                    ACTION_SHOW_REMINDER -> {
                        val logId = intent.getLongExtra(EXTRA_LOG_ID, -1L)
                        val minutesBefore = intent.getIntExtra(EXTRA_MINUTES_BEFORE, 10)
                        if (logId != -1L) {
                            val log = app.repository.getLogById(logId)
                            if (log != null && log.status == UploadStatus.PENDING) {
                                val channel = app.repository.getChannelById(log.channelId)
                                if (channel != null && channel.isActive) {
                                    NotificationHelper.showUploadReminder(
                                        context = context,
                                        logId = log.id,
                                        channelName = channel.name,
                                        platform = channel.platform,
                                        scheduledTime = log.scheduledTime,
                                        minutesBefore = minutesBefore
                                    )
                                }
                            }
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "com.creator.uploadtracker.ACTION_SHOW_REMINDER"
        const val ACTION_DAILY_REFRESH = "com.creator.uploadtracker.ACTION_DAILY_REFRESH"
        const val EXTRA_LOG_ID = "extra_log_id"
        const val EXTRA_MINUTES_BEFORE = "extra_minutes_before"
    }
}
