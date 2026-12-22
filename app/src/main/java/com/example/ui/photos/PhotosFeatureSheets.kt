package com.example.ui.photos

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.photos.PhotoItem
import com.example.ui.components.FazaImageLoader
import com.example.ui.components.FazaSlider
import com.example.ui.components.formatFileSize
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PhotosCollagePink
import com.example.ui.theme.PhotosDuplicateGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private enum class CollageLayout(val label: String, val requiredCount: Int) {
    TWO_SIDE("2 Split", 2),
    TWO_STACK("2 Stack", 2),
    THREE_FEATURE("3 Grid", 3),
    FOUR_GRID("4 Grid", 4)
}

@Composable
fun PhotoCollageDialog(
    photos: List<PhotoItem>,
    palette: PhotosPalette,
    onCollageSaved: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val imageLoader = remember(context) { FazaImageLoader.get(context) }

    var selectedLayout by remember { mutableStateOf(CollageLayout.TWO_SIDE) }
    var selectedPhotos by remember { mutableStateOf(photos.take(2)) }
    var showPicker by remember { mutableStateOf(photos.size >= 2 && selectedPhotos.size < 2) }
    var spacingDp by remember { mutableFloatStateOf(16f) }
    var cornerDp by remember { mutableFloatStateOf(24f) }
    var bgIndex by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val bgOptions = remember {
        listOf(
            Color(0xFFFFFFFF),
            Color(0xFFE7EAFC),
            Color(0xFFFCD8EA),
            Color(0xFF14151C)
        )
    }

    LaunchedEffect(selectedLayout, selectedPhotos, spacingDp, cornerDp, bgIndex) {
        val active = selectedPhotos.take(selectedLayout.requiredCount)
        if (active.isEmpty()) {
            previewBitmap = null
            return@LaunchedEffect
        }
        val rendered = withContext(Dispatchers.IO) {
            renderCollageBitmap(
                context = context,
                photos = active,
                layout = selectedLayout,
                outputSize = 720,
                gapPx = spacingDp * 1.2f,
                cornerPx = cornerDp * 1.2f,
                backgroundColor = bgOptions[bgIndex].toArgb()
            )
        }
        previewBitmap = rendered
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.bgMid,
            modifier = Modifier
                .fillMaxSize()
                .testTag("photos_collage_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.inkPrimary)
                    }
                    Text(
                        text = "Make Collage Photo",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = palette.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showPicker = !showPicker },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (showPicker) "Preview" else "Photos")
                    }
                }

                if (photos.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "No photos available yet. Add or allow access to device photos first.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkSecondary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                } else if (showPicker) {
                    Text(
                        text = "Select up to ${selectedLayout.requiredCount} photos (${selectedPhotos.size} selected)",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(photos.take(180), key = { it.id }) { item ->
                            val isSelected = selectedPhotos.any { it.id == item.id }
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (isSelected) 3.dp else 0.5.dp,
                                        color = if (isSelected) PhotosCollagePink else palette.border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedPhotos = if (isSelected) {
                                            selectedPhotos.filterNot { it.id == item.id }
                                        } else {
                                            val maxAllowed = selectedLayout.requiredCount
                                            if (selectedPhotos.size >= maxAllowed) {
                                                selectedPhotos.drop(1) + item
                                            } else {
                                                selectedPhotos + item
                                            }
                                        }
                                    }
                            ) {
                                AsyncImage(
                                    model = remember(item.uriString) {
                                        ImageRequest.Builder(context)
                                            .data(Uri.parse(item.uriString))
                                            .size(280, 280)
                                            .precision(Precision.INEXACT)
                                            .build()
                                    },
                                    imageLoader = imageLoader,
                                    contentDescription = item.displayName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(PhotosCollagePink),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                    Button(
                        onClick = { showPicker = false },
                        enabled = selectedPhotos.isNotEmpty(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.navActivePill, contentColor = palette.navActiveContent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Apply Selection")
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = palette.card,
                            border = BorderStroke(1.dp, palette.border),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .aspectRatio(1f)
                        ) {
                            val bmp = previewBitmap
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = "Collage preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = PhotosCollagePink)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CollageLayout.entries.forEach { layout ->
                                val active = selectedLayout == layout
                                Surface(
                                    onClick = {
                                        selectedLayout = layout
                                        if (selectedPhotos.size < layout.requiredCount) {
                                            val extra = photos.filter { p -> selectedPhotos.none { it.id == p.id } }
                                                .take(layout.requiredCount - selectedPhotos.size)
                                            selectedPhotos = selectedPhotos + extra
                                        }
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (active) palette.navActivePill else palette.card,
                                    border = BorderStroke(1.dp, if (active) palette.navActivePill else palette.border),
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 16.dp)) {
                                        Text(
                                            text = layout.label,
                                            color = if (active) palette.navActiveContent else palette.inkPrimary,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OutfitFontFamily)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Background", style = MaterialTheme.typography.labelLarge, color = palette.inkPrimary)
                            bgOptions.forEachIndexed { idx, color ->
                                Surface(
                                    onClick = { bgIndex = idx },
                                    shape = CircleShape,
                                    color = color,
                                    border = BorderStroke(
                                        width = if (bgIndex == idx) 3.dp else 1.dp,
                                        color = if (bgIndex == idx) PhotosCollagePink else palette.border
                                    ),
                                    modifier = Modifier.size(48.dp)
                                ) {}
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text("Spacing: ${spacingDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                            FazaSlider(value = spacingDp, onValueChange = { spacingDp = it }, valueRange = 0f..48f)
                            Text("Corner Radius: ${cornerDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = palette.inkSecondary)
                            FazaSlider(value = cornerDp, onValueChange = { cornerDp = it }, valueRange = 0f..56f)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            enabled = !isSaving && selectedPhotos.isNotEmpty(),
                            onClick = {
                                isSaving = true
                                scope.launch {
                                    val savedUri = saveCollageToGallery(
                                        context = context,
                                        photos = selectedPhotos.take(selectedLayout.requiredCount),
                                        layout = selectedLayout,
                                        gapPx = spacingDp * 2.2f,
                                        cornerPx = cornerDp * 2.2f,
                                        backgroundColor = bgOptions[bgIndex].toArgb()
                                    )
                                    isSaving = false
                                    if (savedUri != null) {
                                        onCollageSaved()
                                        runCatching {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/jpeg"
                                                putExtra(Intent.EXTRA_STREAM, savedUri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(share, "Share Collage"))
                                        }
                                    } else {
                                        Toast.makeText(context, "Could not export collage", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                        Button(
                            enabled = !isSaving && selectedPhotos.isNotEmpty(),
                            onClick = {
                                isSaving = true
                                scope.launch {
                                    val savedUri = saveCollageToGallery(
                                        context = context,
                                        photos = selectedPhotos.take(selectedLayout.requiredCount),
                                        layout = selectedLayout,
                                        gapPx = spacingDp * 2.2f,
                                        cornerPx = cornerDp * 2.2f,
                                        backgroundColor = bgOptions[bgIndex].toArgb()
                                    )
                                    isSaving = false
                                    if (savedUri != null) {
                                        Toast.makeText(context, "Collage saved to Pictures/FAZA Collages", Toast.LENGTH_SHORT).show()
                                        onCollageSaved()
                                        onDismiss()
                                    } else {
                                        Toast.makeText(context, "Could not save collage", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.navActivePill, contentColor = palette.navActiveContent),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = palette.navActiveContent, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save")
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun renderCollageBitmap(
    context: Context,
    photos: List<PhotoItem>,
    layout: CollageLayout,
    outputSize: Int,
    gapPx: Float,
    cornerPx: Float,
    backgroundColor: Int
): Bitmap {
    val result = Bitmap.createBitmap(outputSize, outputSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(backgroundColor)

    val s = outputSize.toFloat()
    val g = gapPx.coerceIn(0f, s * 0.08f)
    val rects = when (layout) {
        CollageLayout.TWO_SIDE -> listOf(
            RectF(g, g, (s - g) / 2f, s - g),
            RectF((s + g) / 2f, g, s - g, s - g)
        )
        CollageLayout.TWO_STACK -> listOf(
            RectF(g, g, s - g, (s - g) / 2f),
            RectF(g, (s + g) / 2f, s - g, s - g)
        )
        CollageLayout.THREE_FEATURE -> listOf(
            RectF(g, g, (s - g) / 2f, s - g),
            RectF((s + g) / 2f, g, s - g, (s - g) / 2f),
            RectF((s + g) / 2f, (s + g) / 2f, s - g, s - g)
        )
        CollageLayout.FOUR_GRID -> listOf(
            RectF(g, g, (s - g) / 2f, (s - g) / 2f),
            RectF((s + g) / 2f, g, s - g, (s - g) / 2f),
            RectF(g, (s + g) / 2f, (s - g) / 2f, s - g),
            RectF((s + g) / 2f, (s + g) / 2f, s - g, s - g)
        )
    }

    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val placeholderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x22000000 }

    rects.forEachIndexed { idx, dst ->
        val path = Path().apply { addRoundRect(dst, cornerPx, cornerPx, Path.Direction.CW) }
        val photo = photos.getOrNull(idx)
        canvas.save()
        canvas.clipPath(path)
        if (photo != null) {
            val bmp = decodeSampledPhoto(context, Uri.parse(photo.uriString), dst.width().toInt().coerceAtLeast(120))
            if (bmp != null) {
                val srcRect = centerCropRect(bmp.width, bmp.height, dst.width() / dst.height().coerceAtLeast(1f))
                canvas.drawBitmap(bmp, srcRect, dst, paint)
                bmp.recycle()
            } else {
                canvas.drawRect(dst, placeholderPaint)
            }
        } else {
            canvas.drawRect(dst, placeholderPaint)
        }
        canvas.restore()
    }
    return result
}

private fun decodeSampledPhoto(context: Context, uri: Uri, targetPx: Int): Bitmap? {
    return runCatching {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null
        var sample = 1
        while ((boundsOpts.outWidth / sample) > targetPx * 2 && (boundsOpts.outHeight / sample) > targetPx * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        }
    }.getOrNull()
}

private fun centerCropRect(srcW: Int, srcH: Int, targetRatio: Float): Rect {
    val srcRatio = srcW.toFloat() / srcH.toFloat().coerceAtLeast(1f)
    return if (srcRatio > targetRatio) {
        val newW = (srcH * targetRatio).toInt().coerceIn(1, srcW)
        val left = (srcW - newW) / 2
        Rect(left, 0, left + newW, srcH)
    } else {
        val newH = (srcW / targetRatio).toInt().coerceIn(1, srcH)
        val top = (srcH - newH) / 2
        Rect(0, top, srcW, top + newH)
    }
}

private suspend fun saveCollageToGallery(
    context: Context,
    photos: List<PhotoItem>,
    layout: CollageLayout,
    gapPx: Float,
    cornerPx: Float,
    backgroundColor: Int
): Uri? = withContext(Dispatchers.IO) {
    val bitmap = renderCollageBitmap(context, photos, layout, 1440, gapPx, cornerPx, backgroundColor)
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val filename = "FAZA_Collage_$stamp.jpg"
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, filename)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/FAZA Collages")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val resolver = context.contentResolver
    val uri = runCatching { resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) }.getOrNull()
    if (uri != null) {
        val ok = runCatching {
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            } == true
        }.getOrDefault(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            runCatching { resolver.update(uri, values, null, null) }
        }
        bitmap.recycle()
        if (ok) uri else {
            runCatching { resolver.delete(uri, null, null) }
            null
        }
    } else {
        bitmap.recycle()
        null
    }
}

private data class DuplicateGroup(
    val id: String,
    val reason: String,
    val photos: List<PhotoItem>
)

@Composable
fun DuplicatePhotosDialog(
    photos: List<PhotoItem>,
    palette: PhotosPalette,
    onDeletePhotos: (List<PhotoItem>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val imageLoader = remember(context) { FazaImageLoader.get(context) }
    var isScanning by remember { mutableStateOf(true) }
    var groups by remember { mutableStateOf<List<DuplicateGroup>>(emptyList()) }
    var selectedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(photos) {
        isScanning = true
        val found = withContext(Dispatchers.Default) { findDuplicateAndSimilarGroups(context, photos) }
        groups = found
        // Pre-select extra copies (keep newest/first in each group)
        selectedIds = found.flatMap { group -> group.photos.drop(1).map { it.id } }.toSet()
        isScanning = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.bgMid,
            modifier = Modifier
                .fillMaxSize()
                .testTag("photos_duplicate_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.inkPrimary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Duplicate & Similar Photos",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = palette.inkPrimary
                        )
                        Text(
                            text = if (isScanning) "Scanning ${photos.size} images…" else "${groups.size} groups found",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSecondary
                        )
                    }
                }

                when {
                    isScanning -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CircularProgressIndicator(color = PhotosDuplicateGreen)
                                Text("Comparing sizes, resolutions & visual hashes…", style = MaterialTheme.typography.bodySmall, color = palette.inkSecondary)
                            }
                        }
                    }
                    groups.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text(
                                    text = "No Duplicates Found",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.inkPrimary
                                )
                                Text(
                                    text = "Your gallery looks clean across ${photos.size} scanned images.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkSecondary
                                )
                            }
                        }
                    }
                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(groups, key = { it.id }) { group ->
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = palette.dateCard,
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "${group.reason} • ${group.photos.size} photos",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                fontFamily = OutfitFontFamily,
                                                fontWeight = FontWeight.SemiBold
                                            ),
                                            color = palette.inkPrimary
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            group.photos.forEach { photo ->
                                                val checked = photo.id in selectedIds
                                                Column(
                                                    modifier = Modifier
                                                        .width(112.dp)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(palette.card)
                                                        .border(
                                                            width = if (checked) 2.dp else 1.dp,
                                                            color = if (checked) PhotosDuplicateGreen else palette.border,
                                                            shape = RoundedCornerShape(14.dp)
                                                        )
                                                        .clickable {
                                                            selectedIds = if (checked) selectedIds - photo.id else selectedIds + photo.id
                                                        }
                                                        .padding(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                    ) {
                                                        AsyncImage(
                                                            model = remember(photo.uriString) {
                                                                ImageRequest.Builder(context)
                                                                    .data(Uri.parse(photo.uriString))
                                                                    .size(240, 240)
                                                                    .precision(Precision.INEXACT)
                                                                    .build()
                                                            },
                                                            imageLoader = imageLoader,
                                                            contentDescription = photo.displayName,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .align(Alignment.TopEnd)
                                                                .padding(4.dp)
                                                                .size(22.dp)
                                                                .clip(CircleShape)
                                                                .background(if (checked) PhotosDuplicateGreen else Color.Black.copy(alpha = 0.45f)),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (checked) {
                                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                            }
                                                        }
                                                    }
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = photo.albumName,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.inkPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = formatFileSize(photo.sizeBytes),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.inkSecondary,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        val toDelete = photos.filter { it.id in selectedIds }
                        Button(
                            enabled = toDelete.isNotEmpty(),
                            onClick = {
                                onDeletePhotos(toDelete)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete ${toDelete.size} Selected")
                        }
                    }
                }
            }
        }
    }
}

private fun findDuplicateAndSimilarGroups(
    context: Context,
    photos: List<PhotoItem>
): List<DuplicateGroup> {
    if (photos.size < 2) return emptyList()
    val result = mutableListOf<DuplicateGroup>()
    val groupedIds = mutableSetOf<String>()

    // 1. Exact duplicate detection (same non-zero file size + same dimensions)
    val exactBuckets = photos
        .filter { it.sizeBytes > 0L }
        .groupBy { "${it.sizeBytes}_${it.width}x${it.height}" }
        .filterValues { it.size > 1 }

    exactBuckets.entries.forEachIndexed { idx, (_, list) ->
        val sorted = list.sortedByDescending { it.effectiveDateSeconds }
        groupedIds.addAll(sorted.map { it.id })
        result.add(DuplicateGroup(id = "exact_$idx", reason = "Exact Duplicate", photos = sorted))
    }

    // 2. Lightweight perceptual average-hash (8x8) similarity check (capped at 120 ungrouped recent photos)
    val candidates = photos.filter { it.id !in groupedIds }.take(120)
    val hashes = candidates.mapNotNull { photo ->
        val h = computeAverageHash(context, Uri.parse(photo.uriString)) ?: return@mapNotNull null
        photo to h
    }

    val visited = mutableSetOf<String>()
    var simIdx = 0
    for (i in hashes.indices) {
        val (pA, hA) = hashes[i]
        if (pA.id in visited) continue
        val cluster = mutableListOf(pA)
        for (j in i + 1 until hashes.size) {
            val (pB, hB) = hashes[j]
            if (pB.id in visited) continue
            if (hammingDistance(hA, hB) <= 5) {
                cluster.add(pB)
            }
        }
        if (cluster.size > 1) {
            visited.addAll(cluster.map { it.id })
            result.add(
                DuplicateGroup(
                    id = "sim_${simIdx++}",
                    reason = "Similar Photo",
                    photos = cluster.sortedByDescending { it.sizeBytes }
                )
            )
        }
    }
    return result
}

private fun computeAverageHash(context: Context, uri: Uri): Long? {
    return runCatching {
        val bmp = decodeSampledPhoto(context, uri, 32) ?: return null
        val small = Bitmap.createScaledBitmap(bmp, 8, 8, true)
        if (small != bmp) bmp.recycle()
        val lum = IntArray(64)
        var sum = 0L
        var idx = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val c = small.getPixel(x, y)
                val gray = (((c shr 16) and 0xFF) * 30 + ((c shr 8) and 0xFF) * 59 + (c and 0xFF) * 11) / 100
                lum[idx++] = gray
                sum += gray
            }
        }
        small.recycle()
        val avg = sum / 64L
        var hash = 0L
        for (i in 0 until 64) {
            if (lum[i] >= avg) hash = hash or (1L shl i)
        }
        hash
    }.getOrNull()
}

private fun hammingDistance(a: Long, b: Long): Int = java.lang.Long.bitCount(a xor b)
