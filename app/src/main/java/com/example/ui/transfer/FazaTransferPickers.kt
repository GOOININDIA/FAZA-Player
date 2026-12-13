package com.example.ui.transfer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.VideoItem
import com.example.photos.PhotoItem
import com.example.transfer.InstalledAppItem
import com.example.transfer.TransferCategory
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily

internal fun transferCategoryIcon(category: TransferCategory): ImageVector = when (category) {
    TransferCategory.VIDEO -> Icons.Rounded.VideoFile
    TransferCategory.PHOTO -> Icons.Rounded.Photo
    TransferCategory.APP -> Icons.Rounded.Android
    TransferCategory.AUDIO -> Icons.Rounded.AudioFile
    TransferCategory.FILE -> Icons.Rounded.InsertDriveFile
}

@Composable
internal fun transferCategoryColor(category: TransferCategory): Color = when (category) {
    TransferCategory.VIDEO -> MaterialTheme.colorScheme.primary
    TransferCategory.PHOTO -> Color(0xFF38BDF8)
    TransferCategory.APP -> Color(0xFF34D399)
    TransferCategory.AUDIO -> Color(0xFFF59E0B)
    TransferCategory.FILE -> MaterialTheme.colorScheme.tertiary
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransferVideoPickerSheet(
    videos: List<VideoItem>,
    onConfirm: (List<VideoItem>) -> Unit,
    onBrowseSystem: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }
    val filtered = remember(videos, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) videos else videos.filter {
            it.title.lowercase().contains(q) || it.folderName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Select Videos",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${selectedIds.size} selected • ${videos.size} scanned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onBrowseSystem()
                    },
                    modifier = Modifier.testTag("transfer_browse_system_videos")
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Browse")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search videos or folders...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { video ->
                    val selected = video.id in selectedIds
                    PickerSelectRow(
                        title = video.title,
                        subtitle = "${video.folderName} • ${formatFileSize(video.sizeBytes)}",
                        thumbnailUri = video.uriString,
                        fallbackIcon = Icons.Rounded.VideoFile,
                        accent = MaterialTheme.colorScheme.primary,
                        selected = selected,
                        onToggle = {
                            if (selected) selectedIds.remove(video.id) else selectedIds.add(video.id)
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val chosen = videos.filter { it.id in selectedIds }
                    onConfirm(chosen)
                    onDismiss()
                },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_confirm_videos_button")
            ) {
                Text("Add ${selectedIds.size} Video(s) to Queue")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransferPhotoPickerSheet(
    photos: List<PhotoItem>,
    onConfirm: (List<PhotoItem>) -> Unit,
    onBrowseSystemPhotos: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }
    val filtered = remember(photos, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) photos else photos.filter {
            it.displayName.lowercase().contains(q) || it.albumName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Select Photos",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${selectedIds.size} selected • ${photos.size} scanned",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onBrowseSystemPhotos()
                    },
                    modifier = Modifier.testTag("transfer_browse_system_photos")
                ) {
                    Icon(Icons.Rounded.Photo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Gallery")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search photos or albums...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { photo ->
                    val selected = photo.id in selectedIds
                    PickerSelectRow(
                        title = photo.displayName,
                        subtitle = "${photo.albumName} • ${formatFileSize(photo.sizeBytes)}",
                        thumbnailUri = photo.uriString,
                        fallbackIcon = Icons.Rounded.Photo,
                        accent = Color(0xFF38BDF8),
                        selected = selected,
                        onToggle = {
                            if (selected) selectedIds.remove(photo.id) else selectedIds.add(photo.id)
                        }
                    )
                }
            }

            Button(
                onClick = {
                    val chosen = photos.filter { it.id in selectedIds }
                    onConfirm(chosen)
                    onDismiss()
                },
                enabled = selectedIds.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_confirm_photos_button")
            ) {
                Text("Add ${selectedIds.size} Photo(s) to Queue")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransferAppsPickerSheet(
    apps: List<InstalledAppItem>,
    isLoading: Boolean,
    onConfirm: (List<InstalledAppItem>) -> Unit,
    onBrowseApkFile: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    val selectedPkgs = remember { mutableStateListOf<String>() }
    val filtered = remember(apps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) apps else apps.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Select Applications (APK)",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "${selectedPkgs.size} selected • ${apps.size} apps available",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onBrowseApkFile()
                    },
                    modifier = Modifier.testTag("transfer_browse_apk_files")
                ) {
                    Text("APK File")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search installed apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val selected = app.packageName in selectedPkgs
                        PickerSelectRow(
                            title = app.label,
                            subtitle = "v${app.versionName} • ${formatFileSize(app.apkSizeBytes)}",
                            thumbnailUri = null,
                            fallbackIcon = Icons.Rounded.Android,
                            accent = Color(0xFF34D399),
                            selected = selected,
                            onToggle = {
                                if (selected) selectedPkgs.remove(app.packageName) else selectedPkgs.add(app.packageName)
                            }
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val chosen = apps.filter { it.packageName in selectedPkgs }
                    onConfirm(chosen)
                    onDismiss()
                },
                enabled = selectedPkgs.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("transfer_confirm_apps_button")
            ) {
                Text("Add ${selectedPkgs.size} App(s) to Queue")
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun PickerSelectRow(
    title: String,
    subtitle: String,
    thumbnailUri: String?,
    fallbackIcon: ImageVector,
    accent: Color,
    selected: Boolean,
    onToggle: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) accent.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                if (!thumbnailUri.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbnailUri,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                } else {
                    Icon(
                        imageVector = fallbackIcon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = JetBrainsMonoFamily,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (selected) "Selected" else "Not selected",
                tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
