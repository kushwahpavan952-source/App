package com.creator.uploadtracker.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.creator.uploadtracker.UploadTrackerApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val validActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
        if (intent.action !in validActions) return

        val app = context.applicationContext as? UploadTrackerApplication ?: return
        val pendingResult = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.ensureDailyQueueGenerated()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
