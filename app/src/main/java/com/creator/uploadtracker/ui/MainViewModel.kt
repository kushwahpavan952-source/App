package com.creator.uploadtracker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.creator.uploadtracker.data.ChannelEntity
import com.creator.uploadtracker.data.ChannelGapWarning
import com.creator.uploadtracker.data.UploadItemUi
import com.creator.uploadtracker.data.UploadRepository
import com.creator.uploadtracker.data.UploadStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class QueueFilter { ALL, PENDING, UPLOADED }

data class DashboardUiState(
    val todayItems: List<UploadItemUi> = emptyList(),
    val missedItems: List<UploadItemUi> = emptyList(),
    val historyItems: List<UploadItemUi> = emptyList(),
    val gapWarnings: List<ChannelGapWarning> = emptyList(),
    val channels: List<ChannelEntity> = emptyList(),
    val selectedFilter: QueueFilter = QueueFilter.ALL,
    val searchQuery: String = "",
    val totalToday: Int = 0,
    val uploadedToday: Int = 0
)

class MainViewModel(
    private val repository: UploadRepository
) : ViewModel() {

    private val filterFlow = MutableStateFlow(QueueFilter.ALL)
    private val searchFlow = MutableStateFlow("")

    val uiState: StateFlow<DashboardUiState> = combine(
        repository.observeAllChannels(),
        repository.observeLogsForDate(),
        repository.observeMissedLogs(),
        repository.observeRecentLogs(),
        combine(filterFlow, searchFlow) { f, q -> f to q }
    ) { channels, todayLogs, missedLogs, recentLogs, filterAndSearch ->
        val (filter, query) = filterAndSearch
        val channelMap = channels.associateBy { it.id }

        val allTodayItems = todayLogs.mapNotNull { log ->
            channelMap[log.channelId]?.let { UploadItemUi(log, it) }
        }
        val filteredToday = when (filter) {
            QueueFilter.ALL -> allTodayItems
            QueueFilter.PENDING -> allTodayItems.filter { it.log.status == UploadStatus.PENDING }
            QueueFilter.UPLOADED -> allTodayItems.filter { it.log.status == UploadStatus.UPLOADED }
        }
        val missedUi = missedLogs.mapNotNull { log ->
            channelMap[log.channelId]?.let { UploadItemUi(log, it) }
        }

        val qLower = query.trim().lowercase()
        val historyUi = recentLogs.mapNotNull { log ->
            channelMap[log.channelId]?.let { UploadItemUi(log, it) }
        }.filter { item ->
            if (qLower.isBlank()) true
            else item.channel.name.lowercase().contains(qLower) ||
                item.log.videoTitle.lowercase().contains(qLower) ||
                item.log.tags.lowercase().contains(qLower) ||
                item.log.dateIso.contains(qLower)
        }

        val today = LocalDate.now()
        val lastUploadedByChannel = recentLogs
            .filter { it.status == UploadStatus.UPLOADED }
            .groupBy { it.channelId }
            .mapValues { (_, logs) ->
                logs.mapNotNull { runCatching { LocalDate.parse(it.dateIso) }.getOrNull() }.maxOrNull()
            }

        val warnings = channels
            .filter { it.isActive }
            .mapNotNull { channel ->
                val lastDate = lastUploadedByChannel[channel.id]
                if (lastDate != null) {
                    val gap = ChronoUnit.DAYS.between(lastDate, today)
                    if (gap >= 3) ChannelGapWarning(channel, gap) else null
                } else {
                    null
                }
            }

        DashboardUiState(
            todayItems = filteredToday,
            missedItems = missedUi,
            historyItems = historyUi,
            gapWarnings = warnings,
            channels = channels,
            selectedFilter = filter,
            searchQuery = query,
            totalToday = allTodayItems.count { it.log.status != UploadStatus.SKIPPED },
            uploadedToday = allTodayItems.count { it.log.status == UploadStatus.UPLOADED }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    init {
        refreshDailyQueue()
    }

    fun refreshDailyQueue() {
        viewModelScope.launch {
            repository.ensureDailyQueueGenerated()
        }
    }

    fun setFilter(filter: QueueFilter) {
        filterFlow.value = filter
    }

    fun setSearchQuery(query: String) {
        searchFlow.value = query
    }

    fun saveChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.saveChannel(channel)
        }
    }

    fun toggleChannelActive(channel: ChannelEntity, active: Boolean) {
        viewModelScope.launch {
            repository.toggleChannelActive(channel, active)
        }
    }

    fun deleteChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            repository.deleteChannel(channel)
        }
    }

    fun markStatus(logId: Long, status: String) {
        viewModelScope.launch {
            repository.updateLogStatus(logId, status)
        }
    }

    fun updateLogDetails(
        logId: Long,
        title: String,
        description: String,
        tags: String,
        videoUrl: String
    ) {
        viewModelScope.launch {
            repository.updateLogDetails(logId, title, description, tags, videoUrl)
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Int = repository.importBackupJson(json)

    class Factory(private val repository: UploadRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
