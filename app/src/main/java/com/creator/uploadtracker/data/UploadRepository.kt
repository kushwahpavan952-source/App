package com.creator.uploadtracker.data

import com.creator.uploadtracker.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class UploadRepository(
    private val dao: AppDao,
    private val scheduler: ReminderScheduler
) {

    fun observeAllChannels(): Flow<List<ChannelEntity>> = dao.observeAllChannels()

    fun observeLogsForDate(date: LocalDate = LocalDate.now()): Flow<List<UploadLogEntity>> =
        dao.observeLogsForDate(date.toString())

    fun observeRecentLogs(): Flow<List<UploadLogEntity>> = dao.observeRecentLogs()

    fun observeMissedLogs(today: LocalDate = LocalDate.now()): Flow<List<UploadLogEntity>> =
        dao.observeMissedLogs(today.toString())

    suspend fun ensureDailyQueueGenerated(date: LocalDate = LocalDate.now()) {
        val dateIso = date.toString()
        val dayOfWeek = date.dayOfWeek.value
        val activeChannels = dao.getActiveChannels()

        for (channel in activeChannels) {
            val scheduledDays = parseDays(channel.daysOfWeek)
            if (dayOfWeek in scheduledDays) {
                val existing = dao.getLogForChannelAndDate(channel.id, dateIso)
                if (existing == null) {
                    val insertedId = dao.insertLog(
                        UploadLogEntity(
                            channelId = channel.id,
                            dateIso = dateIso,
                            scheduledTime = channel.scheduleTime,
                            status = UploadStatus.PENDING
                        )
                    )
                    if (insertedId > 0L) {
                        dao.getLogById(insertedId)?.let { scheduler.scheduleRemindersForLog(it, channel) }
                    }
                } else if (existing.status == UploadStatus.PENDING) {
                    scheduler.scheduleRemindersForLog(existing, channel)
                }
            }
        }
        scheduler.scheduleNextMidnightRefresh()
    }

    suspend fun saveChannel(channel: ChannelEntity) {
        val channelId = if (channel.id == 0L) {
            dao.insertChannel(channel)
        } else {
            dao.updateChannel(channel)
            channel.id
        }
        val saved = dao.getChannelById(channelId) ?: return
        val today = LocalDate.now()
        val todayIso = today.toString()
        val existingTodayLog = dao.getLogForChannelAndDate(saved.id, todayIso)

        if (saved.isActive && today.dayOfWeek.value in parseDays(saved.daysOfWeek)) {
            if (existingTodayLog == null) {
                val newLogId = dao.insertLog(
                    UploadLogEntity(
                        channelId = saved.id,
                        dateIso = todayIso,
                        scheduledTime = saved.scheduleTime,
                        status = UploadStatus.PENDING
                    )
                )
                if (newLogId > 0L) {
                    dao.getLogById(newLogId)?.let { scheduler.scheduleRemindersForLog(it, saved) }
                }
            } else {
                scheduler.cancelRemindersForLog(existingTodayLog.id, parseReminderMinutes(saved.reminderMinutes))
                dao.updateLogScheduledTime(existingTodayLog.id, saved.scheduleTime, System.currentTimeMillis())
                if (existingTodayLog.status == UploadStatus.PENDING) {
                    scheduler.scheduleRemindersForLog(existingTodayLog.copy(scheduledTime = saved.scheduleTime), saved)
                }
            }
        } else if (existingTodayLog != null) {
            scheduler.cancelRemindersForLog(existingTodayLog.id, parseReminderMinutes(saved.reminderMinutes))
        }
    }

    suspend fun toggleChannelActive(channel: ChannelEntity, active: Boolean) {
        saveChannel(channel.copy(isActive = active))
    }

    suspend fun deleteChannel(channel: ChannelEntity) {
        val todayLog = dao.getLogForChannelAndDate(channel.id, LocalDate.now().toString())
        if (todayLog != null) {
            scheduler.cancelRemindersForLog(todayLog.id, parseReminderMinutes(channel.reminderMinutes))
        }
        dao.deleteChannel(channel)
    }

    suspend fun updateLogStatus(logId: Long, newStatus: String) {
        val log = dao.getLogById(logId) ?: return
        val channel = dao.getChannelById(log.channelId)
        dao.updateLogStatus(logId, newStatus, System.currentTimeMillis())

        if (channel != null) {
            val offsets = parseReminderMinutes(channel.reminderMinutes)
            if (newStatus == UploadStatus.UPLOADED || newStatus == UploadStatus.SKIPPED) {
                scheduler.cancelRemindersForLog(logId, offsets)
            } else if (newStatus == UploadStatus.PENDING && log.dateIso == LocalDate.now().toString()) {
                scheduler.scheduleRemindersForLog(log.copy(status = UploadStatus.PENDING), channel)
            }
        }
    }

    suspend fun updateLogDetails(
        logId: Long,
        title: String,
        description: String,
        tags: String,
        videoUrl: String
    ) {
        dao.updateLogDetails(logId, title.trim(), description.trim(), tags.trim(), videoUrl.trim(), System.currentTimeMillis())
    }

    suspend fun exportBackupJson(): String {
        val channels = dao.getAllChannelsOnce()
        val logs = dao.getAllLogsOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val channelsArr = JSONArray()
        for (c in channels) {
            channelsArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("platform", c.platform)
                    put("contentType", c.contentType)
                    put("scheduleTime", c.scheduleTime)
                    put("daysOfWeek", c.daysOfWeek)
                    put("reminderMinutes", c.reminderMinutes)
                    put("isActive", c.isActive)
                    put("createdAt", c.createdAt)
                }
            )
        }
        root.put("channels", channelsArr)

        val logsArr = JSONArray()
        for (l in logs) {
            logsArr.put(
                JSONObject().apply {
                    put("channelId", l.channelId)
                    put("dateIso", l.dateIso)
                    put("scheduledTime", l.scheduledTime)
                    put("status", l.status)
                    put("videoTitle", l.videoTitle)
                    put("description", l.description)
                    put("tags", l.tags)
                    put("videoUrl", l.videoUrl)
                    put("updatedAt", l.updatedAt)
                }
            )
        }
        root.put("logs", logsArr)
        return root.toString(2)
    }

    suspend fun importBackupJson(jsonText: String): Int {
        val root = JSONObject(jsonText)
        val channelsArr = root.optJSONArray("channels") ?: JSONArray()
        val logsArr = root.optJSONArray("logs") ?: JSONArray()

        val idMap = mutableMapOf<Long, Long>()
        var importedCount = 0

        for (i in 0 until channelsArr.length()) {
            val obj = channelsArr.getJSONObject(i)
            val oldId = obj.optLong("id", 0L)
            val newId = dao.insertChannel(
                ChannelEntity(
                    name = obj.optString("name", "Channel"),
                    platform = obj.optString("platform", PlatformType.YOUTUBE),
                    contentType = obj.optString("contentType", "Video"),
                    scheduleTime = obj.optString("scheduleTime", "18:00"),
                    daysOfWeek = obj.optString("daysOfWeek", "1,2,3,4,5,6,7"),
                    reminderMinutes = obj.optString("reminderMinutes", "60,30,10"),
                    isActive = obj.optBoolean("isActive", true),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            )
            if (oldId != 0L) idMap[oldId] = newId
            importedCount++
        }

        for (i in 0 until logsArr.length()) {
            val obj = logsArr.getJSONObject(i)
            val mappedChannelId = idMap[obj.optLong("channelId", -1L)] ?: continue
            dao.upsertLog(
                UploadLogEntity(
                    channelId = mappedChannelId,
                    dateIso = obj.optString("dateIso", LocalDate.now().toString()),
                    scheduledTime = obj.optString("scheduledTime", "18:00"),
                    status = obj.optString("status", UploadStatus.PENDING),
                    videoTitle = obj.optString("videoTitle", ""),
                    description = obj.optString("description", ""),
                    tags = obj.optString("tags", ""),
                    videoUrl = obj.optString("videoUrl", ""),
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                )
            )
        }

        ensureDailyQueueGenerated()
        return importedCount
    }

    suspend fun getLogById(logId: Long): UploadLogEntity? = dao.getLogById(logId)

    suspend fun getChannelById(channelId: Long): ChannelEntity? = dao.getChannelById(channelId)

    companion object {
        fun parseDays(daysCsv: String): Set<Int> {
            return daysCsv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
        }

        fun parseReminderMinutes(minutesCsv: String): List<Int> {
            return minutesCsv.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it >= 0 }
                .distinct()
                .sortedDescending()
        }
    }
}
