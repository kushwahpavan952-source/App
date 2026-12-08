package com.creator.uploadtracker.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {

    @Query("SELECT * FROM channels ORDER BY scheduleTime ASC, name ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels")
    suspend fun getAllChannelsOnce(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE isActive = 1")
    suspend fun getActiveChannels(): List<ChannelEntity>

    @Query("SELECT * FROM channels WHERE id = :channelId LIMIT 1")
    suspend fun getChannelById(channelId: Long): ChannelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChannel(channel: ChannelEntity): Long

    @Update
    suspend fun updateChannel(channel: ChannelEntity)

    @Delete
    suspend fun deleteChannel(channel: ChannelEntity)

    @Query("SELECT * FROM upload_logs WHERE dateIso = :dateIso ORDER BY scheduledTime ASC")
    fun observeLogsForDate(dateIso: String): Flow<List<UploadLogEntity>>

    @Query("SELECT * FROM upload_logs ORDER BY dateIso DESC, scheduledTime ASC LIMIT 200")
    fun observeRecentLogs(): Flow<List<UploadLogEntity>>

    @Query("SELECT * FROM upload_logs")
    suspend fun getAllLogsOnce(): List<UploadLogEntity>

    @Query("SELECT * FROM upload_logs WHERE dateIso < :todayIso AND status = 'PENDING' ORDER BY dateIso DESC, scheduledTime ASC LIMIT 25")
    fun observeMissedLogs(todayIso: String): Flow<List<UploadLogEntity>>

    @Query("SELECT * FROM upload_logs WHERE channelId = :channelId AND dateIso = :dateIso LIMIT 1")
    suspend fun getLogForChannelAndDate(channelId: Long, dateIso: String): UploadLogEntity?

    @Query("SELECT * FROM upload_logs WHERE id = :logId LIMIT 1")
    suspend fun getLogById(logId: Long): UploadLogEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLog(log: UploadLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: UploadLogEntity): Long

    @Query("UPDATE upload_logs SET status = :status, updatedAt = :updatedAt WHERE id = :logId")
    suspend fun updateLogStatus(logId: Long, status: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE upload_logs SET scheduledTime = :scheduledTime, updatedAt = :updatedAt WHERE id = :logId")
    suspend fun updateLogScheduledTime(logId: Long, scheduledTime: String, updatedAt: Long = System.currentTimeMillis())

    @Query(
        "UPDATE upload_logs SET videoTitle = :title, description = :description, tags = :tags, videoUrl = :videoUrl, updatedAt = :updatedAt WHERE id = :logId"
    )
    suspend fun updateLogDetails(
        logId: Long,
        title: String,
        description: String,
        tags: String,
        videoUrl: String,
        updatedAt: Long = System.currentTimeMillis()
    )
}
