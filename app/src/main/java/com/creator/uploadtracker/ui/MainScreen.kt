@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package com.creator.uploadtracker.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.creator.uploadtracker.data.ChannelEntity
import com.creator.uploadtracker.data.PlatformType
import com.creator.uploadtracker.data.UploadItemUi
import com.creator.uploadtracker.data.UploadRepository
import com.creator.uploadtracker.data.UploadStatus
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UploadTrackerAppScreen(
    viewModel: MainViewModel,
    canScheduleExactAlarms: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingChannel by remember { mutableStateOf<ChannelEntity?>(null) }
    var showChannelDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<UploadItemUi?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = when (selectedTab) {
                                0 -> "Today's Uploads"
                                1 -> "History & Vault"
                                else -> "Channels & Rules"
                            },
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Today, contentDescription = "Today") },
                    label = { Text("Today") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Tune, contentDescription = "Channels") },
                    label = { Text("Channels") }
                )
            }
        },
        floatingActionButton = {
            if (selectedTab != 1) {
                FloatingActionButton(
                    onClick = {
                        editingChannel = null
                        showChannelDialog = true
                    }
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Channel")
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> TodayDashboardContent(
                state = state,
                canScheduleExactAlarms = canScheduleExactAlarms,
                onOpenExactAlarmSettings = onOpenExactAlarmSettings,
                onFilterChange = viewModel::setFilter,
                onMarkStatus = viewModel::markStatus,
                onEditDetails = { editingLog = it },
                onAddFirstChannel = {
                    editingChannel = null
                    showChannelDialog = true
                },
                modifier = Modifier.padding(innerPadding)
            )
            1 -> HistoryVaultContent(
                state = state,
                onSearchChange = viewModel::setSearchQuery,
                onEditDetails = { editingLog = it },
                modifier = Modifier.padding(innerPadding)
            )
            else -> ChannelsListContent(
                channels = state.channels,
                onToggleActive = viewModel::toggleChannelActive,
                onEditChannel = {
                    editingChannel = it
                    showChannelDialog = true
                },
                onDeleteChannel = viewModel::deleteChannel,
                onExportBackup = onExportBackup,
                onImportBackup = onImportBackup,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }

    if (showChannelDialog) {
        ChannelEditorDialog(
            initial = editingChannel,
            onDismiss = { showChannelDialog = false },
            onSave = { saved ->
                viewModel.saveChannel(saved)
                showChannelDialog = false
            }
        )
    }

    editingLog?.let { item ->
        LogDetailsDialog(
            item = item,
            onDismiss = { editingLog = null },
            onSave = { title, desc, tags, url ->
                viewModel.updateLogDetails(item.log.id, title, desc, tags, url)
                editingLog = null
            }
        )
    }
}

@Composable
private fun TodayDashboardContent(
    state: DashboardUiState,
    canScheduleExactAlarms: Boolean,
    onOpenExactAlarmSettings: () -> Unit,
    onFilterChange: (QueueFilter) -> Unit,
    onMarkStatus: (Long, String) -> Unit,
    onEditDetails: (UploadItemUi) -> Unit,
    onAddFirstChannel: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!canScheduleExactAlarms) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exact Alarm Permission Needed",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "60m / 30m / 10m exact reminders ke liye allow karein.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        TextButton(onClick = onOpenExactAlarmSettings) {
                            Text("Allow")
                        }
                    }
                }
            }
        }

        item {
            ProgressSummaryCard(
                uploaded = state.uploadedToday,
                total = state.totalToday
            )
        }

        if (state.gapWarnings.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PendingAmber.copy(alpha = 0.12f))
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = PendingAmber, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Channel Inactivity Alert", fontWeight = FontWeight.Bold, color = PendingAmber)
                        }
                        state.gapWarnings.forEach { warn ->
                            Text(
                                text = "• ${warn.channel.name} par ${warn.daysSinceLastUpload} din se video upload nahi hui hai.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }

        if (state.missedItems.isNotEmpty()) {
            item {
                Text(
                    text = "Missed Uploads (${state.missedItems.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PendingAmber
                )
            }
            items(state.missedItems, key = { "missed_${it.log.id}" }) { item ->
                UploadTaskCard(
                    item = item,
                    isMissed = true,
                    onMarkUploaded = { onMarkStatus(item.log.id, UploadStatus.UPLOADED) },
                    onMarkSkipped = { onMarkStatus(item.log.id, UploadStatus.SKIPPED) },
                    onMarkPending = { onMarkStatus(item.log.id, UploadStatus.PENDING) },
                    onEditDetails = { onEditDetails(item) }
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.selectedFilter == QueueFilter.ALL,
                    onClick = { onFilterChange(QueueFilter.ALL) },
                    label = { Text("All") }
                )
                FilterChip(
                    selected = state.selectedFilter == QueueFilter.PENDING,
                    onClick = { onFilterChange(QueueFilter.PENDING) },
                    label = { Text("Pending") }
                )
                FilterChip(
                    selected = state.selectedFilter == QueueFilter.UPLOADED,
                    onClick = { onFilterChange(QueueFilter.UPLOADED) },
                    label = { Text("Uploaded") }
                )
            }
        }

        if (state.channels.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Abhi koi channel add nahi hai",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Apne YouTube channels aur Facebook pages ek baar add karein. Roz ka schedule aur reminders apne aap ban jayenge.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onAddFirstChannel) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add First Channel")
                        }
                    }
                }
            }
        } else if (state.todayItems.isEmpty()) {
            item {
                Text(
                    text = "Is filter me aaj koi upload pending nahi hai.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
        } else {
            items(state.todayItems, key = { it.log.id }) { item ->
                UploadTaskCard(
                    item = item,
                    isMissed = false,
                    onMarkUploaded = { onMarkStatus(item.log.id, UploadStatus.UPLOADED) },
                    onMarkSkipped = { onMarkStatus(item.log.id, UploadStatus.SKIPPED) },
                    onMarkPending = { onMarkStatus(item.log.id, UploadStatus.PENDING) },
                    onEditDetails = { onEditDetails(item) }
                )
            }
        }

        item { Spacer(Modifier.height(72.dp)) }
    }
}

@Composable
private fun HistoryVaultContent(
    state: DashboardUiState,
    onSearchChange: (String) -> Unit,
    onEditDetails: (UploadItemUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    Column(modifier = modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = onSearchChange,
            label = { Text("Search channel, title, tags, date...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        if (state.historyItems.isEmpty()) {
            Text(
                text = "Abhi koi history record nahi mila.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.historyItems, key = { "hist_${it.log.id}" }) { item ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.channel.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${item.log.dateIso} • ${formatTime12h(item.log.scheduledTime)} • ${item.channel.platform}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusBadge(status = item.log.status, isMissed = false)
                            }
                            if (item.log.videoTitle.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Title: ${item.log.videoTitle}", style = MaterialTheme.typography.bodyMedium)
                            }
                            if (item.log.tags.isNotBlank()) {
                                Text(
                                    text = "Tags: ${item.log.tags}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (item.log.videoTitle.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(item.log.videoTitle))
                                            Toast.makeText(context, "Title copied!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy Title")
                                    }
                                }
                                if (item.log.tags.isNotBlank()) {
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(item.log.tags))
                                            Toast.makeText(context, "Tags copied!", Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Copy Tags")
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = { onEditDetails(item) }) {
                                    Text("Vault")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressSummaryCard(uploaded: Int, total: Int) {
    val progress = if (total > 0) uploaded.toFloat() / total.toFloat() else 0f
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Upload Progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$uploaded / $total Done",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun UploadTaskCard(
    item: UploadItemUi,
    isMissed: Boolean,
    onMarkUploaded: () -> Unit,
    onMarkSkipped: () -> Unit,
    onMarkPending: () -> Unit,
    onEditDetails: () -> Unit
) {
    val platformColor = if (item.channel.platform == PlatformType.YOUTUBE) YouTubeRed else FacebookBlue
    val isUploaded = item.log.status == UploadStatus.UPLOADED
    val isSkipped = item.log.status == UploadStatus.SKIPPED

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(platformColor)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = item.channel.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = buildString {
                                append(item.channel.platform)
                                append(" • ")
                                append(item.channel.contentType)
                                append(" • ")
                                append(formatTime12h(item.log.scheduledTime))
                                if (isMissed) append(" (${item.log.dateIso})")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                StatusBadge(status = item.log.status, isMissed = isMissed)
            }

            if (item.log.videoTitle.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Video: ${item.log.videoTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isUploaded) {
                    Button(
                        onClick = onMarkUploaded,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Uploaded")
                    }
                } else {
                    OutlinedButton(
                        onClick = onMarkPending,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Undo")
                    }
                }

                if (!isSkipped && !isUploaded) {
                    OutlinedButton(
                        onClick = onMarkSkipped,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Skip")
                    }
                }

                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEditDetails) {
                    Text(if (item.log.videoTitle.isBlank()) "+ Vault" else "Edit Vault")
                }
            }
        }
    }
}

@Composable
private fun StatusBadge(status: String, isMissed: Boolean) {
    val (label, color) = when {
        status == UploadStatus.UPLOADED -> "Done" to SuccessGreen
        status == UploadStatus.SKIPPED -> "Skipped" to Color.Gray
        isMissed -> "Missed" to PendingAmber
        else -> "Pending" to PendingAmber
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            color = color,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun ChannelsListContent(
    channels: List<ChannelEntity>,
    onToggleActive: (ChannelEntity, Boolean) -> Unit,
    onEditChannel: (ChannelEntity) -> Unit,
    onDeleteChannel: (ChannelEntity) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExportBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Backup JSON")
                }
                OutlinedButton(
                    onClick = onImportBackup,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Restore JSON")
                }
            }
        }

        if (channels.isEmpty()) {
            item {
                Text(
                    text = "Niche '+' button dabakar apne YouTube channels aur Facebook pages add karein.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(channels, key = { it.id }) { channel ->
                val platformColor = if (channel.platform == PlatformType.YOUTUBE) YouTubeRed else FacebookBlue
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(platformColor)
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(channel.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${channel.platform} • ${channel.contentType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = channel.isActive,
                                onCheckedChange = { onToggleActive(channel, it) }
                            )
                        }

                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${formatTime12h(channel.scheduleTime)} • ${formatDaysLabel(channel.daysOfWeek)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Reminders: ${channel.reminderMinutes} min before",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            IconButton(onClick = { onEditChannel(channel) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { onDeleteChannel(channel) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = YouTubeRed)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(72.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChannelEditorDialog(
    initial: ChannelEntity?,
    onDismiss: () -> Unit,
    onSave: (ChannelEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var platform by remember { mutableStateOf(initial?.platform ?: PlatformType.YOUTUBE) }
    var contentType by remember { mutableStateOf(initial?.contentType ?: "Video") }
    var scheduleTime by remember { mutableStateOf(initial?.scheduleTime ?: "18:00") }
    var selectedDays by remember {
        mutableStateOf(
            if (initial != null) UploadRepository.parseDays(initial.daysOfWeek) else setOf(1, 2, 3, 4, 5, 6, 7)
        )
    }
    var reminderMinutes by remember { mutableStateOf(initial?.reminderMinutes ?: "60,30,10") }
    var timeError by remember { mutableStateOf(false) }

    val dayLabels = listOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Channel Rule" else "Edit Channel Rule") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel / Page Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = platform == PlatformType.YOUTUBE,
                        onClick = { platform = PlatformType.YOUTUBE },
                        label = { Text("YouTube") }
                    )
                    FilterChip(
                        selected = platform == PlatformType.FACEBOOK,
                        onClick = { platform = PlatformType.FACEBOOK },
                        label = { Text("Facebook") }
                    )
                }

                OutlinedTextField(
                    value = contentType,
                    onValueChange = { contentType = it },
                    label = { Text("Type (Long / Shorts / Reel)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = scheduleTime,
                    onValueChange = {
                        scheduleTime = it
                        timeError = false
                    },
                    label = { Text("Upload Time (24h HH:mm, e.g. 18:00)") },
                    isError = timeError,
                    supportingText = {
                        if (timeError) Text("Valid HH:mm format dalein, jaise 18:00 ya 09:30")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Repeat Days", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dayLabels.forEach { (dayNum, label) ->
                        val isSelected = dayNum in selectedDays
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedDays = if (isSelected) selectedDays - dayNum else selectedDays + dayNum
                            },
                            label = { Text(label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = reminderMinutes,
                    onValueChange = { reminderMinutes = it },
                    label = { Text("Reminders (min before, e.g. 60,30,10)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val validTime = runCatching { LocalTime.parse(scheduleTime.trim()) }.isSuccess
                    if (!validTime) {
                        timeError = true
                        return@Button
                    }
                    if (name.isBlank()) return@Button
                    val daysCsv = (if (selectedDays.isEmpty()) setOf(1, 2, 3, 4, 5, 6, 7) else selectedDays)
                        .sorted()
                        .joinToString(",")
                    val cleanReminders = UploadRepository.parseReminderMinutes(reminderMinutes)
                        .ifEmpty { listOf(60, 30, 10) }
                        .joinToString(",")

                    onSave(
                        ChannelEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            platform = platform,
                            contentType = contentType.trim().ifBlank { "Video" },
                            scheduleTime = scheduleTime.trim(),
                            daysOfWeek = daysCsv,
                            reminderMinutes = cleanReminders,
                            isActive = initial?.isActive ?: true
                        )
                    )
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun LogDetailsDialog(
    item: UploadItemUi,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(item.log.videoTitle) }
    var description by remember { mutableStateOf(item.log.description) }
    var tags by remember { mutableStateOf(item.log.tags) }
    var videoUrl by remember { mutableStateOf(item.log.videoUrl) }

    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${item.channel.name} — Video Vault") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Video Title (Optional)") },
                    trailingIcon = {
                        if (title.isNotBlank()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(title))
                                Toast.makeText(context, "Title copied!", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Title")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    trailingIcon = {
                        if (description.isNotBlank()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(description))
                                Toast.makeText(context, "Description copied!", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Description")
                            }
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags / Hashtags (Optional)") },
                    trailingIcon = {
                        if (tags.isNotBlank()) {
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(tags))
                                Toast.makeText(context, "Tags copied!", Toast.LENGTH_SHORT).show()
                            }) {
                                Icon(Icons.Default.ContentCopy, contentDescription = "Copy Tags")
                            }
                        }
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = videoUrl,
                    onValueChange = { videoUrl = it },
                    label = { Text("Uploaded Video Link (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, description, tags, videoUrl) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatTime12h(time24: String): String {
    return runCatching {
        LocalTime.parse(time24).format(DateTimeFormatter.ofPattern("hh:mm a"))
    }.getOrDefault(time24)
}

private fun formatDaysLabel(daysCsv: String): String {
    val days = UploadRepository.parseDays(daysCsv)
    if (days.size == 7) return "Daily"
    val map = mapOf(1 to "Mon", 2 to "Tue", 3 to "Wed", 4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun")
    return days.sorted().mapNotNull { map[it] }.joinToString(", ")
}
