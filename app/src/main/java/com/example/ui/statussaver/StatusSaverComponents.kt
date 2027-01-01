package com.example.ui.statussaver

import android.os.Build
import android.text.format.DateUtils
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.statussaver.StatusMainTab
import com.example.statussaver.StatusMediaFilter
import com.example.statussaver.StatusMediaItem
import com.example.statussaver.StatusMediaType
import com.example.statussaver.StatusSourcePermissionState
import com.example.statussaver.WhatsAppSource
import com.example.statussaver.formatStatusDuration
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.SplineSansMonoFamily

@Composable
internal fun StatusOptionsFilterStrip(
    selectedFilter: StatusMediaFilter,
    allCount: Int,
    imageCount: Int,
    videoCount: Int,
    autoScanEnabled: Boolean,
    isAutoScanWatching: Boolean,
    isFoldersOpen: Boolean,
    onSelectFilter: (StatusMediaFilter) -> Unit,
    onToggleAutoScan: () -> Unit,
    onOpenFolders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "status_auto_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusMediaFilter.entries.forEach { filter ->
            val selected = selectedFilter == filter
            val count = when (filter) {
                StatusMediaFilter.ALL -> allCount
                StatusMediaFilter.IMAGES -> imageCount
                StatusMediaFilter.VIDEOS -> videoCount
            }
            Surface(
                onClick = { onSelectFilter(filter) },
                shape = RoundedCornerShape(999.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    1.dp,
                    if (selected) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    }
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("status_media_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (filter != StatusMediaFilter.ALL) {
                        Icon(
                            imageVector = if (filter == StatusMediaFilter.IMAGES) {
                                Icons.Rounded.Image
                            } else {
                                Icons.Rounded.Videocam
                            },
                            contentDescription = null,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = "${filter.label} ($count)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Surface(
            onClick = onToggleAutoScan,
            shape = RoundedCornerShape(999.dp),
            color = if (autoScanEnabled) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                1.dp,
                if (autoScanEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("status_auto_scanner_switch")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (autoScanEnabled && isAutoScanWatching) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AutoMode,
                        contentDescription = stringResource(R.string.status_saver_auto_scanner_toggle_desc),
                        tint = if (autoScanEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.status_saver_auto_scan_chip),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (autoScanEnabled) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (autoScanEnabled) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Surface(
            onClick = onOpenFolders,
            shape = RoundedCornerShape(999.dp),
            color = if (isFoldersOpen) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                1.dp,
                if (isFoldersOpen) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                }
            ),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("status_connect_folders_chip")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = stringResource(R.string.status_saver_folders_desc),
                    tint = if (isFoldersOpen) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.status_saver_folders_chip),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isFoldersOpen) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun RevokedAccessBanner(
    revokedSources: List<WhatsAppSource>,
    stackReconnect: Boolean,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = revokedSources.joinToString(" & ") { it.displayName }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_revoked_banner")
    ) {
        val reconnectButton: @Composable (Modifier) -> Unit = { btnMod ->
            Button(
                onClick = onReconnect,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                modifier = btnMod
                    .heightIn(min = 48.dp)
                    .testTag("status_reconnect_button")
            ) {
                Text(
                    text = stringResource(R.string.status_saver_reconnect),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (stackReconnect) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.status_saver_revoked_title),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.status_saver_revoked_desc, label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                reconnectButton(Modifier.fillMaxWidth())
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.status_saver_revoked_title),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.status_saver_revoked_desc, label),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                reconnectButton(Modifier)
            }
        }
    }
}

@Composable
internal fun PermissionStatusChip(state: StatusSourcePermissionState) {
    val (labelRes, tint) = when (state) {
        StatusSourcePermissionState.GRANTED ->
            R.string.status_saver_perm_connected to MaterialTheme.colorScheme.primary
        StatusSourcePermissionState.REVOKED ->
            R.string.status_saver_perm_revoked to MaterialTheme.colorScheme.error
        StatusSourcePermissionState.FOLDER_MISSING ->
            R.string.status_saver_perm_missing to MaterialTheme.colorScheme.tertiary
        StatusSourcePermissionState.APP_NOT_INSTALLED ->
            R.string.status_saver_perm_not_installed to MaterialTheme.colorScheme.onSurfaceVariant
        StatusSourcePermissionState.NOT_GRANTED ->
            R.string.status_saver_perm_needed to MaterialTheme.colorScheme.secondary
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
            Text(
                text = stringResource(labelRes),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
internal fun StatusMediaGridCard(
    item: StatusMediaItem,
    isNewlyDetected: Boolean,
    isSaving: Boolean,
    onPreview: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val thumbRequest = remember(item.uriString, item.lastModifiedMs, item.sizeBytes) {
        ImageRequest.Builder(context)
            .data(item.uri)
            .size(420)
            .precision(Precision.INEXACT)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCacheKey("status_thumb_${item.id}_${item.lastModifiedMs}")
            .diskCacheKey("status_thumb_${item.id}_${item.lastModifiedMs}")
            .build()
    }
    val relativeTime = remember(item.lastModifiedMs) {
        if (item.lastModifiedMs > 0L) {
            DateUtils.getRelativeTimeSpanString(
                item.lastModifiedMs,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE
            ).toString()
        } else {
            ""
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            when {
                isNewlyDetected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                item.isSaved -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            }
        ),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("status_card_${item.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .clickable(onClick = onPreview)
                    .testTag("status_preview_trigger_${item.id}")
            ) {
                AsyncImage(
                    model = thumbRequest,
                    imageLoader = imageLoader,
                    contentDescription = "${item.source.displayName} ${item.mediaType.label}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.source != WhatsAppSource.CUSTOM) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            )
                        ) {
                            Text(
                                text = item.source.shortBadge,
                                color = Color.White,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (isNewlyDetected) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_new_badge),
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (item.mediaType == StatusMediaType.VIDEO) {
                                Icons.Rounded.Videocam
                            } else {
                                Icons.Rounded.Image
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (item.mediaType == StatusMediaType.VIDEO && item.durationMs > 0L) {
                                formatStatusDuration(item.durationMs)
                            } else {
                                item.extensionLabel
                            },
                            color = Color.White,
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (item.mediaType == StatusMediaType.VIDEO) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.54f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Preview video",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = relativeTime.ifBlank { item.mediaType.label },
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = formatFileSize(item.sizeBytes),
                        color = Color.White.copy(alpha = 0.80f),
                        fontFamily = SplineSansMonoFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onSave,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.isSaved) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    border = if (item.isSaved) {
                        BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("status_save_button_${item.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            val tint = if (item.isSaved) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            }
                            Icon(
                                imageVector = if (item.isSaved) Icons.Rounded.Check else Icons.Rounded.Download,
                                contentDescription = if (item.isSaved) "Saved" else "Save status",
                                tint = tint,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (item.isSaved) {
                                    stringResource(R.string.status_saver_saved_label)
                                } else {
                                    stringResource(R.string.status_saver_save_label)
                                },
                                color = tint,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    onClick = onShare,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("status_share_button_${item.id}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = stringResource(R.string.status_saver_share_desc),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun StatusAccessOnboardingCard(
    selectedSource: WhatsAppSource,
    permissionState: StatusSourcePermissionState,
    stackSecondaryActions: Boolean,
    onConnectSelectedSource: () -> Unit,
    onPickManualFolder: () -> Unit,
    onGrantMediaAccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMissingFolder = permissionState == StatusSourcePermissionState.FOLDER_MISSING
    val isNotInstalled = permissionState == StatusSourcePermissionState.APP_NOT_INSTALLED
    val titleText = when (permissionState) {
        StatusSourcePermissionState.FOLDER_MISSING ->
            stringResource(R.string.status_saver_source_folder_missing_title, selectedSource.displayName)
        StatusSourcePermissionState.APP_NOT_INSTALLED ->
            stringResource(R.string.status_saver_source_not_installed_title, selectedSource.displayName)
        else ->
            stringResource(R.string.status_saver_source_connect_title, selectedSource.displayName)
    }
    val descText = when (permissionState) {
        StatusSourcePermissionState.FOLDER_MISSING ->
            stringResource(R.string.status_saver_source_folder_missing_desc, selectedSource.displayName)
        StatusSourcePermissionState.APP_NOT_INSTALLED ->
            stringResource(R.string.status_saver_source_not_installed_desc, selectedSource.displayName)
        else ->
            stringResource(R.string.status_saver_source_connect_desc, selectedSource.displayName)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_access_onboarding_card")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isMissingFolder || isNotInstalled) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.size(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isMissingFolder || isNotInstalled) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            WhatsAppStatusRingIcon(
                                size = 30.dp,
                                ringColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = titleText,
                        fontFamily = OutfitFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    PermissionStatusChip(state = permissionState)
                    Text(
                        text = descText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_folder_path_label),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = selectedSource.displayFolderPath,
                        fontFamily = SplineSansMonoFamily,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(R.string.status_saver_steps_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onConnectSelectedSource,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("status_connect_selected_source_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.status_saver_grant_source_action, selectedSource.displayName),
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                AdaptiveSplitOrStack(
                    shouldStack = stackSecondaryActions,
                    spacing = 8.dp,
                    first = { btnMod ->
                        OutlinedButton(
                            onClick = onPickManualFolder,
                            shape = RoundedCornerShape(14.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("status_pick_manual_folder_button")
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_select_folder_manually),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    second = { btnMod ->
                        OutlinedButton(
                            onClick = onGrantMediaAccess,
                            shape = RoundedCornerShape(14.dp),
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("status_grant_legacy_storage_button")
                        ) {
                            Text(
                                text = stringResource(R.string.status_saver_grant_storage),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                )
            } else {
                OutlinedButton(
                    onClick = onPickManualFolder,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("status_pick_manual_folder_button")
                ) {
                    Text(
                        text = stringResource(R.string.status_saver_select_folder_manually),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${stringResource(R.string.status_saver_privacy_note)} ${stringResource(R.string.status_saver_saved_preserved_note)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FolderAccessPanel(
    connectedSources: Set<WhatsAppSource>,
    connectedFolderPaths: Map<WhatsAppSource, String>,
    directAccessAvailable: Boolean,
    permissionStateFor: (WhatsAppSource) -> StatusSourcePermissionState,
    stackRowControls: Boolean,
    onConnectSource: (WhatsAppSource) -> Unit,
    onDisconnectSource: (WhatsAppSource) -> Unit,
    onRequestMediaPermission: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("status_folder_access_panel")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.status_saver_manage_folders_title),
                    fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close folder panel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            listOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS).forEach { source ->
                val isConnected = source in connectedSources
                val permState = permissionStateFor(source)
                val pathLabel = connectedFolderPaths[source] ?: source.displayFolderPath
                val actionsRow: @Composable () -> Unit = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isConnected) {
                            OutlinedButton(
                                onClick = { onDisconnectSource(source) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Remove", fontSize = 12.sp)
                            }
                        }
                        Button(
                            onClick = { onConnectSource(source) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isConnected) {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                contentColor = if (isConnected) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onPrimary
                                }
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = if (isConnected) "Change" else "Connect",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val infoBlock: @Composable (Modifier) -> Unit = { mod ->
                    Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = source.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            PermissionStatusChip(state = permState)
                        }
                        Text(
                            text = pathLabel,
                            fontFamily = SplineSansMonoFamily,
                            fontSize = 10.sp,
                            lineHeight = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (stackRowControls) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = if (isConnected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            infoBlock(Modifier.weight(1f))
                        }
                        actionsRow()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.FolderOpen,
                            contentDescription = null,
                            tint = if (isConnected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        infoBlock(Modifier.weight(1f))
                        actionsRow()
                    }
                }
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !directAccessAvailable) {
                OutlinedButton(
                    onClick = onRequestMediaPermission,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.status_saver_grant_storage), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
internal fun StatusEmptyTabState(
    mainTab: StatusMainTab,
    mediaFilter: StatusMediaFilter,
    stackButtons: Boolean,
    onRefresh: () -> Unit,
    onSecondaryAction: () -> Unit
) {
    val message = when (mainTab) {
        StatusMainTab.SAVED -> stringResource(R.string.status_saver_empty_saved_hint)
        StatusMainTab.RECENT -> when (mediaFilter) {
            StatusMediaFilter.VIDEOS -> stringResource(R.string.status_saver_empty_recent_videos_hint)
            StatusMediaFilter.IMAGES -> stringResource(R.string.status_saver_empty_recent_images_hint)
            StatusMediaFilter.ALL -> stringResource(R.string.status_saver_empty_recent_all_hint)
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .widthIn(max = 360.dp)
            .padding(vertical = 24.dp)
            .testTag("status_empty_state")
    ) {
        StatusEmptyBoxQuestionIllustration(modifier = Modifier.size(112.dp))

        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 22.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        AdaptiveSplitOrStack(
            shouldStack = stackButtons,
            spacing = 10.dp,
            first = { btnMod ->
                Button(
                    onClick = onRefresh,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = btnMod
                        .heightIn(min = 48.dp)
                        .testTag("status_empty_refresh_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.status_saver_scan_now),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            second = { btnMod ->
                OutlinedButton(
                    onClick = onSecondaryAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = btnMod.heightIn(min = 48.dp)
                ) {
                    if (mainTab == StatusMainTab.RECENT) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (mainTab == StatusMainTab.SAVED) {
                            stringResource(R.string.status_saver_browse_recent)
                        } else {
                            stringResource(R.string.status_saver_folders_chip)
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        )
    }
}

@Composable
private fun StatusEmptyBoxQuestionIllustration(modifier: Modifier = Modifier) {
    val circleTop = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.9f)
    val circleBottom = MaterialTheme.colorScheme.surfaceContainerLow
    val boxTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val boxFront = MaterialTheme.colorScheme.surfaceContainerHigh
    val boxShadow = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val questionTint = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius = size.minDimension / 2f

        // Circular backdrop matching the screenshot's soft vignette circle
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(circleTop, circleBottom)
            ),
            radius = radius,
            center = Offset(w / 2f, h / 2f)
        )

        // Open 3D box at the lower half of the circle
        val boxLeft = w * 0.16f
        val boxRight = w * 0.84f
        val boxMidY = h * 0.65f
        val boxBottomY = h * 0.93f

        val topFacet = Path().apply {
            moveTo(w * 0.25f, h * 0.53f)
            lineTo(w * 0.75f, h * 0.53f)
            lineTo(boxRight, boxMidY)
            lineTo(boxLeft, boxMidY)
            close()
        }
        drawPath(path = topFacet, color = boxTop)

        drawRoundRect(
            color = boxFront,
            topLeft = Offset(boxLeft, boxMidY),
            size = Size(boxRight - boxLeft, boxBottomY - boxMidY),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
        )

        // Subtle drawer handle pill on the box front
        drawRoundRect(
            color = boxShadow,
            topLeft = Offset(w * 0.42f, h * 0.80f),
            size = Size(w * 0.16f, h * 0.055f),
            cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
        )

        // Clean "?" mark hovering above the box
        val strokeW = w * 0.088f
        val qStroke = Stroke(width = strokeW, cap = StrokeCap.Round)
        val qPath = Path().apply {
            moveTo(w * 0.39f, h * 0.27f)
            cubicTo(
                w * 0.39f, h * 0.15f,
                w * 0.62f, h * 0.15f,
                w * 0.61f, h * 0.29f
            )
            cubicTo(
                w * 0.60f, h * 0.36f,
                w * 0.50f, h * 0.36f,
                w * 0.50f, h * 0.43f
            )
        }
        drawPath(path = qPath, color = questionTint, style = qStroke)
        drawCircle(
            color = questionTint,
            radius = strokeW * 0.58f,
            center = Offset(w * 0.50f, h * 0.515f)
        )
    }
}
