package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.PhotoSourceInfo
import com.example.photos.SavedResizedPhotoResult
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen

/**
 * Horizontal thumbnail queue card shown when multiple photos are selected for batch resize.
 * Tapping any thumbnail switches the live preview; settings apply across all selected photos.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoBatchQueueCard(
    sources: List<PhotoSourceInfo>,
    activeIndex: Int,
    savedUris: Set<String>,
    totalOriginalBytes: Long,
    onSelectIndex: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onAddMore: () -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("photo_resize_batch_queue_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Collections,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.photo_resize_batch_selected_count, sources.size),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(
                                R.string.photo_resize_batch_total_original,
                                (activeIndex + 1).coerceIn(1, sources.size),
                                sources.size,
                                PhotoResizeEngine.formatReadableBytes(totalOriginalBytes)
                            ),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.align(Alignment.CenterVertically)
                ) {
                    Surface(
                        onClick = onAddMore,
                        shape = RoundedCornerShape(999.dp),
                        color = cs.primaryContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("photo_resize_batch_add_more_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.photo_resize_batch_add_more),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.primary,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = onClearAll,
                        shape = CircleShape,
                        color = cs.surfaceContainerLow,
                        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("photo_resize_batch_clear_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.photo_resize_batch_clear_desc),
                                tint = cs.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                itemsIndexed(
                    items = sources,
                    key = { index, item -> "${item.uri}_$index" }
                ) { index, item ->
                    val isSelected = index == activeIndex
                    val isSaved = item.uri.toString() in savedUris
                    BatchQueueThumbnailTile(
                        context = context,
                        source = item,
                        index = index,
                        selected = isSelected,
                        saved = isSaved,
                        onSelect = { onSelectIndex(index) },
                        onRemove = { onRemoveAt(index) }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = cs.primaryContainer.copy(alpha = 0.34f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.photo_resize_batch_apply_all_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun BatchQueueThumbnailTile(
    context: android.content.Context,
    source: PhotoSourceInfo,
    index: Int,
    selected: Boolean,
    saved: Boolean,
    onSelect: () -> Unit,
    onRemove: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.width(96.dp)
    ) {
        Box(
            modifier = Modifier.size(96.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLow,
                border = BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .size(84.dp)
                    .clickable(onClick = onSelect)
                    .testTag("photo_resize_batch_thumb_$index")
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(source.uri)
                        .size(220)
                        .crossfade(true)
                        .build(),
                    contentDescription = source.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Index or saved badge (top-start of thumbnail)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = when {
                    saved -> LiveStatusGreen
                    selected -> cs.primary
                    else -> Color.Black.copy(alpha = 0.68f)
                },
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 17.dp, start = 5.dp)
            ) {
                if (saved) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(14.dp)
                    )
                } else {
                    Text(
                        text = "${index + 1}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) cs.onPrimary else Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }

            // Remove button (top-end corner) with >=48dp interactive target
            Box(
                contentAlignment = Alignment.TopEnd,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(onClick = onRemove)
                    .testTag("photo_resize_batch_remove_$index")
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .padding(top = 2.dp, end = 2.dp)
                        .size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(
                                R.string.photo_resize_batch_remove_desc,
                                source.displayName
                            ),
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Text(
            text = "${source.originalWidth}×${source.originalHeight}",
            fontFamily = JetBrainsMonoFamily,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) cs.primary else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoBatchSavedSuccessSheet(
    savedResults: List<SavedResizedPhotoResult>,
    failedCount: Int,
    onShareAll: () -> Unit,
    onDone: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme
    val totalSavedBytes = remember(savedResults) { savedResults.sumOf { it.fileSizeBytes } }

    ModalBottomSheet(
        onDismissRequest = onDone,
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val stackButtons = metrics.isNarrowPhone || metrics.isLargeFont
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = metrics.horizontalPadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = LiveStatusGreen.copy(alpha = 0.18f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = LiveStatusGreen,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_resize_batch_saved_title, savedResults.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = if (failedCount > 0) {
                                stringResource(
                                    R.string.photo_resize_batch_saved_subtitle_with_failed,
                                    PhotoResizeEngine.formatReadableBytes(totalSavedBytes),
                                    failedCount
                                )
                            } else {
                                stringResource(
                                    R.string.photo_resize_batch_saved_subtitle,
                                    PhotoResizeEngine.formatReadableBytes(totalSavedBytes)
                                )
                            },
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerLowest,
                    border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Folder,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = PhotoResizeEngine.RESIZED_RELATIVE_PATH,
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.35f))
                        savedResults.take(8).forEach { result ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = result.shareFile,
                                    contentDescription = result.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(cs.surfaceContainerLow)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = result.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = cs.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${result.width}×${result.height} px • ${PhotoResizeEngine.formatReadableBytes(result.fileSizeBytes)}",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (savedResults.size > 8) {
                            Text(
                                text = stringResource(
                                    R.string.photo_resize_batch_more_items,
                                    savedResults.size - 8
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }

                AdaptiveSplitOrStack(
                    shouldStack = stackButtons,
                    spacing = 10.dp,
                    first = { btnMod ->
                        OutlinedButton(
                            onClick = onDone,
                            shape = RoundedCornerShape(999.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("photo_resize_batch_saved_done_button")
                        ) {
                            Text(
                                text = stringResource(R.string.photo_resize_saved_done),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { btnMod ->
                        Button(
                            onClick = onShareAll,
                            shape = RoundedCornerShape(999.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("photo_resize_batch_saved_share_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.photo_resize_batch_share_all, savedResults.size),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoBatchShareOptionsSheet(
    sources: List<PhotoSourceInfo>,
    resizedFormat: PhotoOutputFormat,
    resizedCountReady: Int,
    resizedTotalBytes: Long,
    isPreparingShare: Boolean,
    shareProgressText: String?,
    onDismiss: () -> Unit,
    onConfirmShare: (choice: ShareImageChoice, caption: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedChoice by remember { mutableStateOf(ShareImageChoice.RESIZED) }
    var caption by remember { mutableStateOf("") }
    val cs = MaterialTheme.colorScheme
    val totalOriginalBytes = remember(sources) { sources.sumOf { it.originalSizeBytes } }

    ModalBottomSheet(
        onDismissRequest = { if (!isPreparingShare) onDismiss() },
        sheetState = sheetState,
        containerColor = cs.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = metrics.horizontalPadding)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = cs.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                tint = cs.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.photo_resize_batch_share_title, sources.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = cs.onSurface
                        )
                        Text(
                            text = "WhatsApp, Telegram, Gmail, Bluetooth & more",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = cs.outlineVariant.copy(alpha = 0.45f))

                BatchShareChoiceCard(
                    title = stringResource(R.string.photo_resize_batch_share_resized_option, sources.size),
                    subtitle = if (resizedCountReady == sources.size && resizedTotalBytes > 0L) {
                        "${resizedFormat.label} • ${PhotoResizeEngine.formatReadableBytes(resizedTotalBytes)} total"
                    } else {
                        "${resizedFormat.label} • Applies your resize settings to all ${sources.size} photos"
                    },
                    icon = Icons.Rounded.PhotoSizeSelectLarge,
                    selected = selectedChoice == ShareImageChoice.RESIZED,
                    onClick = { selectedChoice = ShareImageChoice.RESIZED },
                    testTag = "batch_share_choice_resized"
                )

                BatchShareChoiceCard(
                    title = stringResource(R.string.photo_resize_batch_share_original_option, sources.size),
                    subtitle = "${PhotoResizeEngine.formatReadableBytes(totalOriginalBytes)} total original size",
                    icon = Icons.Rounded.Image,
                    selected = selectedChoice == ShareImageChoice.ORIGINAL,
                    onClick = { selectedChoice = ShareImageChoice.ORIGINAL },
                    testTag = "batch_share_choice_original"
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { if (it.length <= 240) caption = it },
                    label = { Text(stringResource(R.string.photo_resize_share_caption_label)) },
                    placeholder = { Text(stringResource(R.string.photo_resize_share_caption_hint)) },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("photo_resize_batch_share_caption_input")
                )

                Button(
                    onClick = { onConfirmShare(selectedChoice, caption) },
                    enabled = !isPreparingShare,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("photo_resize_batch_confirm_share_button")
                ) {
                    if (isPreparingShare) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = cs.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = shareProgressText ?: stringResource(R.string.photo_resize_preparing_share),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.photo_resize_batch_share_cta, sources.size),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BatchShareChoiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) cs.primaryContainer.copy(alpha = 0.52f) else cs.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) cs.primary else cs.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.onSurface
                )
                Text(
                    text = subtitle,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}
