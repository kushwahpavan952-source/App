package com.creator.uploadtracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object PlatformType {
    const val YOUTUBE = "YOUTUBE"
    const val FACEBOOK = "FACEBOOK"
}

object UploadStatus {
    const val PENDING = "PENDING"
    const val UPLOADED = "UPLOADED"
    const val SKIPPED = "SKIPPED"
}

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val platform: String = PlatformType.YOUTUBE,
    val contentType: String = "Video",
    val scheduleTime: String = "18:00", // 24h HH:mm
    val daysOfWeek: String = "1,2,3,4,5,6,7", // 1=Mon..7=Sun
    val reminderMinutes: String = "60,30,10", // customizable minutes before upload
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "upload_logs",
    foreignKeys = [
        ForeignKey(
            entity = ChannelEntity::class,
            parentColumns = ["id"],
            childColumns = ["channelId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["channelId", "dateIso"], unique = true),
        Index(value = ["dateIso"])
    ]
)
data class UploadLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelId: Long,
    val dateIso: String, // yyyy-MM-dd
    val scheduledTime: String, // HH:mm
    val status: String = UploadStatus.PENDING,
    val videoTitle: String = "",
    val description: String = "",
    val tags: String = "",
    val videoUrl: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class UploadItemUi(
    val log: UploadLogEntity,
    val channel: ChannelEntity
)

data class ChannelGapWarning(
    val channel: ChannelEntity,
    val daysSinceLastUpload: Long
)
