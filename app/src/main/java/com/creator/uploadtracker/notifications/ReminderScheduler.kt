package com.creator.uploadtracker.notifications

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.creator.uploadtracker.data.ChannelEntity
import com.creator.uploadtracker.data.UploadLogEntity
import com.creator.uploadtracker.data.UploadRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class ReminderScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleRemindersForLog(log: UploadLogEntity, channel: ChannelEntity) {
        val offsets = UploadRepository.parseReminderMinutes(channel.reminderMinutes)
        val date = runCatching { LocalDate.parse(log.dateIso) }.getOrNull() ?: return
        val time = runCatching { LocalTime.parse(log.scheduledTime) }.getOrNull() ?: return
        val uploadDateTime = LocalDateTime.of(date, time)
        val nowMillis = System.currentTimeMillis()

        for (minutesBefore in offsets) {
            val triggerTime = uploadDateTime.minusMinutes(minutesBefore.toLong())
            val triggerMillis = triggerTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            if (triggerMillis <= nowMillis) continue

            val pendingIntent = buildReminderPendingIntent(
                logId = log.id,
                minutesBefore = minutesBefore
            )
            scheduleExactSafe(triggerMillis, pendingIntent)
        }
    }

    fun scheduleSnoozeReminder(logId: Long, minutesFromNow: Int = 10) {
        val triggerMillis = System.currentTimeMillis() + minutesFromNow * 60_000L
        val pendingIntent = buildReminderPendingIntent(
            logId = logId,
            minutesBefore = minutesFromNow,
            isSnooze = true
        )
        scheduleExactSafe(triggerMillis, pendingIntent)
    }

    fun cancelRemindersForLog(logId: Long, offsets: List<Int>) {
        val allOffsets = (offsets + listOf(120, 60, 30, 15, 10, 5, 0)).distinct()
        for (minutesBefore in allOffsets) {
            val pendingIntent = buildReminderPendingIntent(logId, minutesBefore)
            alarmManager.cancel(pendingIntent)
            NotificationHelper.cancelNotification(context, (logId * 100 + minutesBefore).toInt())
        }
        val snoozeIntent = buildReminderPendingIntent(logId, 10, isSnooze = true)
        alarmManager.cancel(snoozeIntent)
    }

    fun scheduleNextMidnightRefresh() {
        val tomorrowRefresh = LocalDate.now().plusDays(1).atTime(0, 5)
        val triggerMillis = tomorrowRefresh.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_DAILY_REFRESH
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            MIDNIGHT_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        scheduleExactSafe(triggerMillis, pendingIntent)
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleExactSafe(triggerMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        }
    }

    private fun buildReminderPendingIntent(
        logId: Long,
        minutesBefore: Int,
        isSnooze: Boolean = false
    ): PendingIntent {
        val requestCode = if (isSnooze) {
            (logId * 1000 + 999).toInt()
        } else {
            (logId * 1000 + minutesBefore).toInt()
        }
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ReminderReceiver.ACTION_SHOW_REMINDER
            putExtra(ReminderReceiver.EXTRA_LOG_ID, logId)
            putExtra(ReminderReceiver.EXTRA_MINUTES_BEFORE, minutesBefore)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val MIDNIGHT_REQUEST_CODE = 777001
    }
}
