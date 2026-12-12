package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.videoFrameMillis
import coil.size.Precision
import com.example.R
import com.example.data.model.MainTab
import com.example.data.model.RunningTimeTheme
import java.util.Locale

object FazaImageLoader {
    @Volatile
    private var instance: ImageLoader? = null

    fun get(context: Context): ImageLoader {
        return instance ?: synchronized(this) {
            val appCtx = context.applicationContext
            instance ?: ImageLoader.Builder(appCtx)
                .components {
                    add(VideoFrameDecoder.Factory())
                }
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(0.20)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(File(appCtx.cacheDir, "faza_thumb_cache"))
                        .maxSizeBytes(50L * 1024L * 1024L)
                        .build()
                }
                .allowRgb565(true)
                .respectCacheHeaders(false)
                .crossfade(150)
                .build()
                .also { instance = it }
        }
    }
}

@Composable
fun FazaLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    withCardBackdrop: Boolean = true
) {
    if (withCardBackdrop) {
        Surface(
            modifier = modifier.size(size),
            shape = RoundedCornerShape(10.dp),
            color = Color.White,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            ),
            shadowElevation = 0.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.faza_logo),
                contentDescription = "FAZA Player Official Icon",
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.12f),
                contentScale = ContentScale.Fit
            )
        }
    } else {
        Image(
            painter = painterResource(id = R.drawable.faza_logo),
            contentDescription = "FAZA Player Official Icon",
            modifier = modifier.size(size),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
fun VideoThumbnail(
    uriString: String?,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Movie,
            contentDescription = if (uriString.isNullOrBlank()) contentDescription else null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp)
        )

        if (!uriString.isNullOrBlank()) {
            val request = remember(context, uriString) {
                val cacheKey = "vthumb_${uriString.hashCode()}_${uriString.length}"
                ImageRequest.Builder(context)
                    .data(Uri.parse(uriString))
                    .videoFrameMillis(1500)
                    .size(320, 200)
                    .precision(Precision.INEXACT)
                    .bitmapConfig(Bitmap.Config.RGB_565)
                    .memoryCacheKey(cacheKey)
                    .diskCacheKey(cacheKey)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .diskCachePolicy(CachePolicy.ENABLED)
                    .crossfade(150)
                    .build()
            }

            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun FloatingBottomNavBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
    selectionProgress: Float = selectedTab.ordinal.toFloat()
) {
    val tabs = MainTab.entries
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val maxIndex = (tabs.size - 1).toFloat()
    val dragStepPx = with(density) { 56.dp.toPx() }.coerceAtLeast(1f)

    var isDraggingBar by remember { mutableStateOf(false) }
    var dragProgress by remember { mutableFloatStateOf(selectedTab.ordinal.toFloat()) }

    val activeIndex = if (isDraggingBar) {
        dragProgress.roundToInt().coerceIn(0, tabs.lastIndex)
    } else {
        selectedTab.ordinal
    }

    val shellBgColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f)
    val shellBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .wrapContentWidth()
                .height(54.dp)
                .testTag("floating_bottom_nav_bar"),
            shape = RoundedCornerShape(999.dp),
            color = shellBgColor,
            tonalElevation = 0.dp,
            shadowElevation = 6.dp,
            border = BorderStroke(width = 1.dp, color = shellBorderColor)
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 4.dp, vertical = 4.dp)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                    .pointerInput(selectedTab, dragStepPx) {
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDraggingBar = true
                                dragProgress = selectedTab.ordinal.toFloat()
                            },
                            onDragEnd = {
                                val targetIdx = dragProgress.roundToInt().coerceIn(0, tabs.lastIndex)
                                isDraggingBar = false
                                if (targetIdx != selectedTab.ordinal) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onSelectTab(tabs[targetIdx])
                            },
                            onDragCancel = {
                                isDraggingBar = false
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                dragProgress = (dragProgress + (dragAmount / dragStepPx))
                                    .coerceIn(0f, maxIndex)
                            }
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, tab ->
                    val isActive = index == activeIndex

                    val activeIcon = when (tab) {
                        MainTab.HOME -> Icons.Rounded.Home
                        MainTab.ME -> Icons.Rounded.Person
                        MainTab.SETTING -> Icons.Rounded.Settings
                    }
                    val inactiveIcon = when (tab) {
                        MainTab.HOME -> Icons.Outlined.Home
                        MainTab.ME -> Icons.Outlined.Person
                        MainTab.SETTING -> Icons.Outlined.Settings
                    }

                    val pillBg by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "compact_tab_bg_${tab.name}"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = tween(durationMillis = 180),
                        label = "compact_tab_content_${tab.name}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isActive) 1.06f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "compact_tab_icon_scale_${tab.name}"
                    )

                    Row(
                        modifier = Modifier
                            .height(46.dp)
                            .widthIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(pillBg)
                            .semantics { selected = isActive }
                            .clickable(
                                role = Role.Tab,
                                onClick = {
                                    if (selectedTab != tab) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onSelectTab(tab)
                                }
                            )
                            .padding(horizontal = if (isActive) 16.dp else 13.dp)
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (isActive) activeIcon else inactiveIcon,
                            contentDescription = tab.label,
                            tint = contentColor,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )

                        AnimatedVisibility(
                            visible = isActive,
                            enter = expandHorizontally(
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                expandFrom = Alignment.Start
                            ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                            exit = shrinkHorizontally(
                                animationSpec = tween(durationMillis = 150),
                                shrinkTowards = Alignment.Start
                            ) + fadeOut(animationSpec = tween(durationMillis = 110))
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = contentColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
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
fun SettingsToggleRow(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String = ""
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .let { if (testTag.isNotEmpty()) it.testTag(testTag) else it },
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

fun extractMediaTitleAndFormat(displayName: String, mimeType: String? = null): Pair<String, String?> {
    val trimmed = displayName.trim()
    val dotIndex = trimmed.lastIndexOf('.')
    val extFromName = if (dotIndex in 1 until trimmed.lastIndex) {
        trimmed.substring(dotIndex + 1).uppercase(Locale.US)
    } else {
        null
    }
    val validExts = setOf("MKV", "MP4", "WEBM", "MOV", "AVI", "M4V", "3GP", "TS", "FLV", "WMV", "MP3", "FLAC", "M4A", "WAV", "OGG", "AAC")
    val ext = when {
        extFromName != null && extFromName in validExts -> extFromName
        mimeType != null && mimeType.contains("matroska", ignoreCase = true) -> "MKV"
        mimeType != null && mimeType.contains("mp4", ignoreCase = true) -> "MP4"
        mimeType != null && mimeType.contains("webm", ignoreCase = true) -> "WEBM"
        mimeType != null && mimeType.contains("quicktime", ignoreCase = true) -> "MOV"
        else -> null
    }
    val cleanTitle = if (extFromName != null && extFromName in validExts) {
        trimmed.substring(0, dotIndex)
    } else {
        trimmed
    }
    return cleanTitle to ext
}

fun formatDuration(durationMs: Long, alwaysShowHours: Boolean = false): String {
    if (durationMs <= 0L) return if (alwaysShowHours) "00:00:00" else "00:00"
    val totalSeconds = durationMs / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L || alwaysShowHours) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatRunningTime(
    theme: RunningTimeTheme,
    currentPositionMs: Long,
    durationMs: Long
): String {
    val safePos = currentPositionMs.coerceAtLeast(0L)
    if (durationMs <= 0L) {
        return formatDuration(safePos)
    }
    val clampedPos = safePos.coerceAtMost(durationMs)
    val remainingMs = (durationMs - clampedPos).coerceAtLeast(0L)
    val showHours = durationMs >= 3_600_000L
    val elapsed = formatDuration(clampedPos, showHours)
    val remaining = formatDuration(remainingMs, showHours)
    val total = formatDuration(durationMs, showHours)

    return when (theme) {
        RunningTimeTheme.ELAPSED_TOTAL -> "$elapsed / $total"
        RunningTimeTheme.ELAPSED_ONLY -> elapsed
        RunningTimeTheme.REMAINING_ONLY -> "-$remaining"
        RunningTimeTheme.REMAINING_TOTAL -> "-$remaining/$total"
        RunningTimeTheme.ELAPSED_REMAINING -> "-$elapsed/-$remaining"
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
        mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
        else -> String.format(Locale.US, "%.0f KB", kb)
    }
}

fun openExternalUrl(context: Context, url: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

fun openEmailIntent(context: Context, email: String, subject: String) {
    runCatching {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email?subject=${Uri.encode(subject)}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
