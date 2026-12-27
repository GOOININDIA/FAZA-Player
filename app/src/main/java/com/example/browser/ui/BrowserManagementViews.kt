package com.example.browser.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.engine.BrowserUrlHelper
import com.example.browser.model.BrowserBookmarkItem
import com.example.browser.model.BrowserDownloadItem
import com.example.browser.model.BrowserHistoryItem
import com.example.browser.model.BrowserTabState
import com.example.browser.model.DownloadStatus
import java.text.DateFormat
import java.util.Date

@Composable
internal fun BrowserOverlayTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("browser_overlay_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.browser_back_cd)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            )
            trailingAction()
        }
    }
}

@Composable
fun BrowserDownloadsOverlay(
    downloads: List<BrowserDownloadItem>,
    downloadFolderLabel: String,
    showDownloadSpeed: Boolean = true,
    showRemainingTime: Boolean = true,
    onBack: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onCancel: (String) -> Unit,
    onOpen: (BrowserDownloadItem) -> Unit,
    onShare: (BrowserDownloadItem) -> Unit,
    onDelete: (String) -> Unit,
    onClearFinished: () -> Unit
) {
    val activeItems = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
    }
    val pausedItems = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.PAUSED }
    }
    val failedItems = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.FAILED || it.status == DownloadStatus.CANCELLED }
    }
    val completedItems = remember(downloads) {
        downloads.filter { it.status == DownloadStatus.COMPLETED }
    }
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("browser_downloads_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_menu_downloads),
                onBack = onBack,
                trailingAction = {
                    if (downloads.any { it.status.isTerminal || it.status == DownloadStatus.FAILED }) {
                        IconButton(
                            onClick = onClearFinished,
                            modifier = Modifier.testTag("browser_downloads_clear_finished")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.browser_downloads_clear_finished)
                            )
                        }
                    }
                }
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "download_folder_info") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(
                                    R.string.browser_downloads_saved_in,
                                    downloadFolderLabel
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                if (downloads.isEmpty()) {
                    item(key = "downloads_empty") {
                        EmptyOverlayCard(
                            icon = Icons.Rounded.Download,
                            title = stringResource(R.string.browser_downloads_empty_title),
                            subtitle = stringResource(R.string.browser_downloads_empty_subtitle)
                        )
                    }
                } else {
                    if (activeItems.isNotEmpty()) {
                        item(key = "section_downloading") {
                            DownloadSectionHeader(
                                title = stringResource(R.string.browser_download_section_downloading),
                                count = activeItems.size
                            )
                        }
                        items(activeItems, key = { it.id }) { item ->
                            DownloadItemCard(
                                item = item,
                                showDownloadSpeed = showDownloadSpeed,
                                showRemainingTime = showRemainingTime,
                                onPause = { onPause(item.id) },
                                onResume = { onResume(item.id) },
                                onRetry = { onRetry(item.id) },
                                onCancel = { onCancel(item.id) },
                                onOpen = { onOpen(item) },
                                onShare = { onShare(item) },
                                onDelete = { onDelete(item.id) }
                            )
                        }
                    }
                    if (pausedItems.isNotEmpty()) {
                        item(key = "section_paused") {
                            DownloadSectionHeader(
                                title = stringResource(R.string.browser_download_section_paused),
                                count = pausedItems.size
                            )
                        }
                        items(pausedItems, key = { it.id }) { item ->
                            DownloadItemCard(
                                item = item,
                                showDownloadSpeed = showDownloadSpeed,
                                showRemainingTime = showRemainingTime,
                                onPause = { onPause(item.id) },
                                onResume = { onResume(item.id) },
                                onRetry = { onRetry(item.id) },
                                onCancel = { onCancel(item.id) },
                                onOpen = { onOpen(item) },
                                onShare = { onShare(item) },
                                onDelete = { onDelete(item.id) }
                            )
                        }
                    }
                    if (failedItems.isNotEmpty()) {
                        item(key = "section_failed") {
                            DownloadSectionHeader(
                                title = stringResource(R.string.browser_download_section_failed),
                                count = failedItems.size
                            )
                        }
                        items(failedItems, key = { it.id }) { item ->
                            DownloadItemCard(
                                item = item,
                                showDownloadSpeed = showDownloadSpeed,
                                showRemainingTime = showRemainingTime,
                                onPause = { onPause(item.id) },
                                onResume = { onResume(item.id) },
                                onRetry = { onRetry(item.id) },
                                onCancel = { onCancel(item.id) },
                                onOpen = { onOpen(item) },
                                onShare = { onShare(item) },
                                onDelete = { onDelete(item.id) }
                            )
                        }
                    }
                    if (completedItems.isNotEmpty()) {
                        item(key = "section_completed") {
                            DownloadSectionHeader(
                                title = stringResource(R.string.browser_download_section_completed),
                                count = completedItems.size
                            )
                        }
                        items(completedItems, key = { it.id }) { item ->
                            DownloadItemCard(
                                item = item,
                                showDownloadSpeed = showDownloadSpeed,
                                showRemainingTime = showRemainingTime,
                                onPause = { onPause(item.id) },
                                onResume = { onResume(item.id) },
                                onRetry = { onRetry(item.id) },
                                onCancel = { onCancel(item.id) },
                                onOpen = { onOpen(item) },
                                onShare = { onShare(item) },
                                onDelete = { onDelete(item.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadSectionHeader(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

private fun fileTypeIcon(fileName: String, mimeType: String): ImageVector {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    val mime = mimeType.lowercase()
    return when {
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "svg") -> Icons.Rounded.Image
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "avi", "mov", "3gp") -> Icons.Rounded.VideoFile
        mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "flac", "wav", "ogg", "aac") -> Icons.Rounded.AudioFile
        ext in setOf("apk", "apks", "xapk") || mime == "application/vnd.android.package-archive" -> Icons.Rounded.Android
        ext in setOf("zip", "rar", "7z", "tar", "gz") -> Icons.Rounded.FolderZip
        mime.startsWith("application/pdf") || ext in setOf("pdf", "doc", "docx", "txt", "ppt", "pptx", "xls", "xlsx", "epub") -> Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

@Composable
private fun DownloadItemCard(
    item: BrowserDownloadItem,
    showDownloadSpeed: Boolean,
    showRemainingTime: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onCancel: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val speedLabel = if (item.hasSpeedSample && item.currentSpeedBytesPerSec > 0L) {
        BrowserUrlHelper.formatSpeed(item.currentSpeedBytesPerSec)
    } else null
    val avgSpeedLabel = if (item.averageSpeedBytesPerSec > 0L) {
        BrowserUrlHelper.formatSpeed(item.averageSpeedBytesPerSec)
    } else null

    val statusHeadline = when (item.status) {
        DownloadStatus.QUEUED -> if (item.waitingForWifi) {
            stringResource(R.string.browser_download_waiting_wifi)
        } else {
            stringResource(R.string.browser_download_status_queued)
        }
        DownloadStatus.DOWNLOADING -> if (showDownloadSpeed && speedLabel != null) {
            "Downloading... $speedLabel"
        } else {
            "Downloading..."
        }
        DownloadStatus.PAUSED -> stringResource(R.string.browser_download_status_paused)
        DownloadStatus.COMPLETED -> if (item.completedDurationMs > 0L) {
            "Completed in ${BrowserUrlHelper.formatDurationWords(item.completedDurationMs)}"
        } else {
            stringResource(R.string.browser_download_status_completed)
        }
        DownloadStatus.FAILED -> stringResource(R.string.browser_download_status_failed)
        DownloadStatus.CANCELLED -> stringResource(R.string.browser_download_status_cancelled)
    }

    val sizeSummary = if (item.totalBytes > 0L) {
        "${item.progressPercent}% • ${BrowserUrlHelper.formatBytes(item.downloadedBytes)} / ${BrowserUrlHelper.formatBytes(item.totalBytes)}"
    } else {
        BrowserUrlHelper.formatBytes(item.downloadedBytes)
    }

    val etaLine = if (showRemainingTime && item.status == DownloadStatus.DOWNLOADING) {
        val etaText = BrowserUrlHelper.formatEta(
            etaSeconds = item.etaSeconds,
            totalBytes = item.totalBytes,
            hasSpeedSample = item.hasSpeedSample
        )
        "Remaining time: $etaText"
    } else null

    val smoothProgress by animateFloatAsState(
        targetValue = (item.progressPercent / 100f).coerceIn(0f, 1f),
        label = "download_progress_${item.id}"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("browser_download_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = fileTypeIcon(item.fileName, item.mimeType),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = when (item.status) {
                            DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
                            DownloadStatus.DOWNLOADING -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("browser_download_delete_${item.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = stringResource(R.string.browser_action_delete)
                    )
                }
            }

            if (item.status == DownloadStatus.DOWNLOADING ||
                item.status == DownloadStatus.QUEUED ||
                item.status == DownloadStatus.PAUSED
            ) {
                if (item.totalBytes > 0L) {
                    LinearProgressIndicator(
                        progress = { smoothProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                } else if (item.status != DownloadStatus.PAUSED) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$sizeSummary • ${item.displayFolder}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (item.isParallel && item.status == DownloadStatus.DOWNLOADING) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${item.segmentsActive}× Parallel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (etaLine != null || (showDownloadSpeed && avgSpeedLabel != null && item.status == DownloadStatus.DOWNLOADING)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (etaLine != null) {
                        Text(
                            text = etaLine,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (showDownloadSpeed && avgSpeedLabel != null && item.status == DownloadStatus.DOWNLOADING) {
                        Text(
                            text = "Avg: $avgSpeedLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (item.status == DownloadStatus.FAILED && !item.errorMessage.isNullOrBlank()) {
                Text(
                    text = item.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (item.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier.testTag("browser_download_pause_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.browser_action_pause))
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("browser_download_cancel_${item.id}")
                        ) {
                            Text(stringResource(R.string.browser_action_cancel))
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        Button(
                            onClick = onResume,
                            modifier = Modifier.testTag("browser_download_resume_${item.id}")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.browser_action_resume))
                        }
                        TextButton(
                            onClick = onCancel,
                            modifier = Modifier.testTag("browser_download_cancel_${item.id}")
                        ) {
                            Text(stringResource(R.string.browser_action_cancel))
                        }
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        FilledTonalButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("browser_download_retry_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.browser_action_retry))
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        Button(
                            onClick = onOpen,
                            modifier = Modifier.testTag("browser_download_open_${item.id}")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.browser_action_open))
                        }
                        OutlinedButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("browser_download_share_${item.id}")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(stringResource(R.string.browser_action_share))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BrowserBookmarksOverlay(
    bookmarks: List<BrowserBookmarkItem>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("browser_bookmarks_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_menu_bookmarks),
                onBack = onBack
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (bookmarks.isEmpty()) {
                    item(key = "bookmarks_empty") {
                        EmptyOverlayCard(
                            icon = Icons.Rounded.Bookmark,
                            title = stringResource(R.string.browser_bookmarks_empty_title),
                            subtitle = stringResource(R.string.browser_bookmarks_empty_subtitle)
                        )
                    }
                } else {
                    items(bookmarks, key = { it.url }) { bookmark ->
                        Surface(
                            onClick = { onOpenUrl(bookmark.url) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = bookmark.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bookmark.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteBookmark(bookmark.url) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.browser_action_delete)
                                    )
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
fun BrowserHistoryOverlay(
    history: List<BrowserHistoryItem>,
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("browser_history_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_menu_history),
                onBack = onBack,
                trailingAction = {
                    if (history.isNotEmpty()) {
                        IconButton(
                            onClick = onClearAll,
                            modifier = Modifier.testTag("browser_history_clear_all")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.browser_settings_clear_history)
                            )
                        }
                    }
                }
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (history.isEmpty()) {
                    item(key = "history_empty") {
                        EmptyOverlayCard(
                            icon = Icons.Rounded.History,
                            title = stringResource(R.string.browser_history_empty_title),
                            subtitle = stringResource(R.string.browser_history_empty_subtitle)
                        )
                    }
                } else {
                    items(history, key = { it.id }) { entry ->
                        Surface(
                            onClick = { onOpenUrl(entry.url) },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${entry.url} • ${dateFormat.format(Date(entry.visitedAtMs))}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(onClick = { onDeleteItem(entry.id) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.browser_action_delete)
                                    )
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
fun BrowserTabsOverlay(
    tabs: List<BrowserTabState>,
    activeTabId: String,
    onBack: () -> Unit,
    onNewTab: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .testTag("browser_tabs_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            BrowserOverlayTopBar(
                title = stringResource(R.string.browser_tabs_title, tabs.size),
                onBack = onBack,
                trailingAction = {
                    IconButton(
                        onClick = onNewTab,
                        modifier = Modifier.testTag("browser_tabs_add")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.browser_menu_new_tab)
                        )
                    }
                }
            )
            HorizontalDivider()

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isSelected = tab.id == activeTabId
                    Surface(
                        onClick = { onSelectTab(tab.id) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 0.5.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tab,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (tab.isHome) stringResource(R.string.browser_new_tab_label) else tab.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tab.isHome) stringResource(R.string.browser_home_label) else tab.url,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onCloseTab(tab.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.browser_close_tab_cd)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyOverlayCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
