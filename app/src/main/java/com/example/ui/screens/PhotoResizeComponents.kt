package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.R
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.PhotoSourceInfo
import com.example.photos.ResizedPreviewResult
import com.example.photos.SavedResizedPhotoResult
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LiveStatusGreen
import kotlin.math.roundToInt

enum class ResizePreviewTab {
    RESIZED,
    ORIGINAL,
    COMPARE
}

enum class ShareImageChoice {
    RESIZED,
    ORIGINAL
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhotoPreviewComparisonCard(
    source: PhotoSourceInfo,
    preview: ResizedPreviewResult?,
    targetWidth: Int,
    targetHeight: Int,
    outputFormat: PhotoOutputFormat,
    isRenderingPreview: Boolean,
    activeTab: ResizePreviewTab,
    onSelectTab: (ResizePreviewTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cs.surfaceContainerLowest,
        border = BorderStroke(1.dp, cs.outlineVariant.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val stackStats = metrics.isNarrowPhone || metrics.isLargeFont
        val previewHeight = when {
            metrics.isTabletOrFoldable -> 290.dp
            metrics.isNarrowPhone -> 200.dp
            else -> 236.dp
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Segmented Preview Mode Selector
            val tabs = listOf(
                ResizePreviewTab.RESIZED to stringResource(R.string.photo_resize_tab_resized),
                ResizePreviewTab.ORIGINAL to stringResource(R.string.photo_resize_tab_original),
                ResizePreviewTab.COMPARE to stringResource(R.string.photo_resize_tab_compare)
            )
            if (stackStats) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("photo_resize_preview_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tabs.forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) cs.primary else cs.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) cs.primary else cs.outlineVariant.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("photo_resize_preview_tab_${tab.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) cs.onPrimary else cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Image Preview Viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0E0B0C)),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        fadeIn(tween(180)).togetherWith(fadeOut(tween(140)))
                    },
                    label = "photo_resize_preview_mode",
                    modifier = Modifier.fillMaxSize()
                ) { mode ->
                    when (mode) {
                        ResizePreviewTab.ORIGINAL -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(source.uri)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = stringResource(R.string.photo_resize_original_label),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                PreviewCornerBadge(
                                    text = "${stringResource(R.string.photo_resize_original_label)} • ${source.originalWidth}×${source.originalHeight}",
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                )
                            }
                        }

                        ResizePreviewTab.RESIZED -> {
                            Box(modifier = Modifier.fillMaxSize()) {
                                val dataModel: Any = preview?.previewFile ?: source.uri
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(dataModel)
                                        .memoryCachePolicy(CachePolicy.DISABLED)
                                        .diskCachePolicy(CachePolicy.DISABLED)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = stringResource(R.string.photo_resize_resized_label),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                                val displayW = preview?.width ?: targetWidth
                                val displayH = preview?.height ?: targetHeight
                                PreviewCornerBadge(
                                    text = "${stringResource(R.string.photo_resize_resized_label)} • ${displayW}×${displayH} ${outputFormat.label}",
                                    highlight = true,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                )
                            }
                        }

                        ResizePreviewTab.COMPARE -> {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(Color(0xFF141112))
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(source.uri)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = stringResource(R.string.photo_resize_original_label),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    PreviewCornerBadge(
                                        text = stringResource(R.string.photo_resize_original_label),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(Color(0xFF141112))
                                ) {
                                    val dataModel: Any = preview?.previewFile ?: source.uri
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(dataModel)
                                            .memoryCachePolicy(CachePolicy.DISABLED)
                                            .diskCachePolicy(CachePolicy.DISABLED)
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = stringResource(R.string.photo_resize_resized_label),
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    PreviewCornerBadge(
                                        text = stringResource(R.string.photo_resize_resized_label),
                                        highlight = true,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (isRenderingPreview) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Updating…",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Original vs Estimated Resized Stats Strip
            val estimatedBytes = preview?.estimatedSizeBytes ?: 0L
            val deltaBadge = remember(source.originalSizeBytes, estimatedBytes) {
                if (source.originalSizeBytes > 0L && estimatedBytes > 0L) {
                    val diffPct = (((estimatedBytes - source.originalSizeBytes).toDouble() / source.originalSizeBytes.toDouble()) * 100.0).roundToInt()
                    when {
                        diffPct < 0 -> "${diffPct}%"
                        diffPct > 0 -> "+${diffPct}%"
                        else -> "0%"
                    }
                } else null
            }
            val isSmaller = source.originalSizeBytes > 0L && estimatedBytes in 1L..source.originalSizeBytes
            val effectiveWidth = preview?.width ?: targetWidth
            val effectiveHeight = preview?.height ?: targetHeight

            AdaptiveSplitOrStack(
                shouldStack = stackStats,
                spacing = 10.dp,
                first = { tileMod ->
                    DimensionStatTile(
                        label = stringResource(R.string.photo_resize_original_label),
                        dimensions = "${source.originalWidth} × ${source.originalHeight}",
                        sizeText = "${PhotoResizeEngine.formatReadableBytes(source.originalSizeBytes)} • ${source.detectedFormat.label}",
                        deltaBadge = null,
                        highlighted = false,
                        modifier = tileMod
                    )
                },
                second = { tileMod ->
                    DimensionStatTile(
                        label = stringResource(R.string.photo_resize_estimated_size_label),
                        dimensions = "$effectiveWidth × $effectiveHeight",
                        sizeText = "${if (estimatedBytes > 0L) PhotoResizeEngine.formatReadableBytes(estimatedBytes) else "…"} • ${outputFormat.label}",
                        deltaBadge = deltaBadge,
                        isSmaller = isSmaller,
                        highlighted = true,
                        modifier = tileMod
                    )
                }
            )
        }
        }
    }
}

@Composable
private fun PreviewCornerBadge(
    text: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.88f)
        } else {
            Color.Black.copy(alpha = 0.72f)
        },
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.SemiBold,
            color = if (highlight) MaterialTheme.colorScheme.onPrimary else Color.White,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun DimensionStatTile(
    label: String,
    dimensions: String,
    sizeText: String,
    deltaBadge: String?,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
    isSmaller: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) cs.primaryContainer.copy(alpha = 0.42f) else cs.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (highlighted) cs.primary.copy(alpha = 0.35f) else cs.outlineVariant.copy(alpha = 0.42f)
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (highlighted) cs.primary else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (deltaBadge != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSmaller) LiveStatusGreen.copy(alpha = 0.2f) else cs.tertiaryContainer
                    ) {
                        Text(
                            text = deltaBadge,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSmaller) LiveStatusGreen else cs.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                        )
                    }
                }
            }
            Text(
                text = "$dimensions px",
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sizeText,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoShareOptionsSheet(
    source: PhotoSourceInfo,
    resizedWidth: Int,
    resizedHeight: Int,
    resizedFormat: PhotoOutputFormat,
    resizedSizeBytes: Long,
    isPreparingShare: Boolean,
    onDismiss: () -> Unit,
    onConfirmShare: (choice: ShareImageChoice, caption: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedChoice by remember { mutableStateOf(ShareImageChoice.RESIZED) }
    var caption by remember { mutableStateOf("") }
    val cs = MaterialTheme.colorScheme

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
                        text = stringResource(R.string.photo_resize_share_dialog_title),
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

            ShareChoiceCard(
                title = stringResource(R.string.photo_resize_share_resized_option),
                subtitle = "${resizedWidth}×${resizedHeight} px • ${resizedFormat.label} • ${PhotoResizeEngine.formatReadableBytes(resizedSizeBytes)}",
                icon = Icons.Rounded.PhotoSizeSelectLarge,
                selected = selectedChoice == ShareImageChoice.RESIZED,
                onClick = { selectedChoice = ShareImageChoice.RESIZED },
                testTag = "share_choice_resized"
            )

            ShareChoiceCard(
                title = stringResource(R.string.photo_resize_share_original_option),
                subtitle = "${source.originalWidth}×${source.originalHeight} px • ${source.detectedFormat.label} • ${PhotoResizeEngine.formatReadableBytes(source.originalSizeBytes)}",
                icon = Icons.Rounded.Image,
                selected = selectedChoice == ShareImageChoice.ORIGINAL,
                onClick = { selectedChoice = ShareImageChoice.ORIGINAL },
                testTag = "share_choice_original"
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
                    .testTag("photo_resize_share_caption_input")
            )

            Button(
                onClick = { onConfirmShare(selectedChoice, caption) },
                enabled = !isPreparingShare,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("photo_resize_confirm_share_button")
            ) {
                if (isPreparingShare) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = cs.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.photo_resize_preparing_share),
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
                        text = stringResource(R.string.photo_resize_share_cta),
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
private fun ShareChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSavedSuccessSheet(
    savedResult: SavedResizedPhotoResult,
    onShareNow: () -> Unit,
    onDone: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cs = MaterialTheme.colorScheme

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
                        text = stringResource(R.string.photo_resize_saved_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "${savedResult.width} × ${savedResult.height} px • ${PhotoResizeEngine.formatReadableBytes(savedResult.fileSizeBytes)}",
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = savedResult.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = savedResult.folderDisplayPath,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                            .testTag("photo_resize_saved_done_button")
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
                        onClick = onShareNow,
                        shape = RoundedCornerShape(999.dp),
                        modifier = btnMod
                            .heightIn(min = 48.dp)
                            .testTag("photo_resize_saved_share_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.photo_resize_saved_share_now),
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
