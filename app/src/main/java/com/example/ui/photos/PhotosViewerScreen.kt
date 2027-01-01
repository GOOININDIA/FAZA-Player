package com.example.ui.photos

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.photos.PhotoItem
import com.example.ui.components.AutoFitText
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.formatFileSize
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PhotosViewerControlBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotosViewerScreen(
    photos: List<PhotoItem>,
    initialIndex: Int,
    autoShowInfoCard: Boolean = false,
    onRefresh: () -> Unit,
    onEditPhoto: (PhotoItem) -> Unit,
    onDeletePhoto: (PhotoItem) -> Unit,
    onHidePhoto: (PhotoItem) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    val safeInitial = initialIndex.coerceIn(0, (photos.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { photos.size })
    var showChrome by remember { mutableStateOf(true) }
    var showInfoCard by remember { mutableStateOf(autoShowInfoCard) }
    var activeZoomScale by remember { mutableFloatStateOf(1f) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val currentPhoto = photos.getOrNull(pagerState.currentPage) ?: run {
        onClose()
        return
    }
    val canShare = currentPhoto.uriString.startsWith("content://")

    LaunchedEffect(pagerState.currentPage) {
        activeZoomScale = 1f
    }

    val counterText = remember(pagerState.currentPage, photos.size) {
        val current = pagerState.currentPage + 1
        val padded = if (photos.size < 100) {
            current.toString().padStart(2, '0')
        } else {
            current.toString().padStart(2, '0')
        }
        "$padded of ${photos.size}"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101318))
            .testTag("photos_fullscreen_viewer")
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = activeZoomScale <= 1.02f,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val photo = photos[page]
            var scale by remember(photo.id) { mutableFloatStateOf(1f) }
            var offset by remember(photo.id) { mutableStateOf(Offset.Zero) }

            LaunchedEffect(pagerState.currentPage) {
                if (pagerState.currentPage != page) {
                    scale = 1f
                    offset = Offset.Zero
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photo.id) {
                        detectTapGestures(
                            onTap = { showChrome = !showChrome },
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.5f
                                }
                                activeZoomScale = scale
                            }
                        )
                    }
                    .pointerInput(photo.id) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val isMultiTouch = event.changes.count { it.pressed } >= 2
                                if (isMultiTouch || scale > 1.02f) {
                                    val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                    val maxOffset = if (newScale > 1f) (newScale - 1f) * 520f else 0f
                                    val newOffset = if (newScale > 1f) {
                                        Offset(
                                            x = (offset.x + panChange.x).coerceIn(-maxOffset, maxOffset),
                                            y = (offset.y + panChange.y).coerceIn(-maxOffset, maxOffset)
                                        )
                                    } else {
                                        Offset.Zero
                                    }
                                    scale = newScale
                                    offset = newOffset
                                    activeZoomScale = newScale
                                    if (isMultiTouch || newScale > 1.02f) {
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = remember(photo.uriString, reloadKey) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(photo.uriString))
                            .setParameter("reload", reloadKey)
                            .crossfade(true)
                            .build()
                    },
                    imageLoader = imageLoader,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(
                            scaleX = scale,
                            scaleY = scale,
                            translationX = offset.x,
                            translationY = offset.y
                        )
                )
            }
        }

        // Reference-matched translucent Top Navigation Bar (Back • 01 of 200 • Refresh)
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCCEEF2F6),
                                Color(0x88EEF2F6),
                                Color.Transparent
                            )
                        )
                    )
                    .statusBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("photo_viewer_close_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color(0xFF14151A),
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(2.dp))

                Text(
                    text = counterText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        lineHeight = 22.sp
                    ),
                    color = Color(0xFF14151A),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        reloadKey += 1
                        onRefresh()
                        Toast.makeText(context, "Refreshed", Toast.LENGTH_SHORT).show()
                    },
                    shape = CircleShape,
                    color = PhotosViewerControlBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("photo_viewer_refresh_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh photo",
                            tint = Color(0xFF14151A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Photo Details Card positioned cleanly above bottom floating toolbar
        AnimatedVisibility(
            visible = showChrome && showInfoCard,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
        ) {
            val formattedDate = remember(currentPhoto.effectiveDateSeconds) {
                if (currentPhoto.effectiveDateSeconds > 0L) {
                    SimpleDateFormat("dd MMM yyyy • hh:mm a", Locale.getDefault())
                        .format(Date(currentPhoto.effectiveDateSeconds * 1000L))
                } else "—"
            }
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xE8161922),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .heightIn(max = 220.dp)
            ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AutoFitText(
                        text = currentPhoto.displayName,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = OutfitFontFamily),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        minVisualSizeDp = 8.5.dp,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val folderLabel = currentPhoto.relativePath.takeIf { it.isNotBlank() } ?: currentPhoto.albumName
                    Text(
                        text = "Folder: $folderLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.80f)
                    )
                    val metaParts = buildList {
                        if (currentPhoto.width > 0 && currentPhoto.height > 0) {
                            add("${currentPhoto.width}×${currentPhoto.height}")
                        }
                        if (currentPhoto.sizeBytes > 0L) add(formatFileSize(currentPhoto.sizeBytes))
                        if (currentPhoto.mimeType.isNotBlank()) add(currentPhoto.mimeType)
                        add(formattedDate)
                    }
                    Text(
                        text = metaParts.joinToString(" • "),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = JetBrainsMonoFamily,
                        color = Color.White.copy(alpha = 0.72f)
                    )
                }
            }
        }

        // Reference-matched Floating Translucent Bottom Toolbar (Edit • Share • Delete • Hide • Info)
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .shadow(
                        elevation = 14.dp,
                        shape = RoundedCornerShape(999.dp),
                        ambientColor = Color.Black.copy(alpha = 0.25f),
                        spotColor = Color.Black.copy(alpha = 0.30f),
                        clip = false
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerFloatingButton(
                    icon = Icons.Rounded.EditNote,
                    contentDescription = "Edit photo",
                    active = false,
                    testTag = "photo_viewer_edit_button",
                    onClick = { onEditPhoto(currentPhoto) }
                )
                ViewerFloatingButton(
                    icon = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.photos_share_desc),
                    active = false,
                    enabled = canShare,
                    testTag = "photo_viewer_share_button",
                    onClick = {
                        runCatching {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = currentPhoto.mimeType.ifBlank { "image/*" }
                                putExtra(Intent.EXTRA_STREAM, Uri.parse(currentPhoto.uriString))
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, currentPhoto.displayName))
                        }
                    }
                )
                ViewerFloatingButton(
                    icon = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.photos_remove_photo_desc),
                    active = false,
                    testTag = "photo_viewer_remove_button",
                    onClick = { onDeletePhoto(currentPhoto) }
                )
                ViewerFloatingButton(
                    icon = Icons.Rounded.VisibilityOff,
                    contentDescription = "Hide photo in Private Vault",
                    active = false,
                    testTag = "photo_viewer_hide_button",
                    onClick = { onHidePhoto(currentPhoto) }
                )
                ViewerFloatingButton(
                    icon = Icons.Rounded.Info,
                    contentDescription = stringResource(R.string.photos_info_desc),
                    active = showInfoCard,
                    testTag = "photo_viewer_info_button",
                    onClick = { showInfoCard = !showInfoCard }
                )
            }
        }
    }
}

@Composable
private fun ViewerFloatingButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = if (active) Color(0xFF14151A) else PhotosViewerControlBg.copy(alpha = if (enabled) 0.72f else 0.35f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = if (active) 0.35f else 0.85f)),
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) Color.White else Color(0xFF14151A).copy(alpha = if (enabled) 1f else 0.45f),
                modifier = Modifier.size(21.dp)
            )
        }
    }
}
