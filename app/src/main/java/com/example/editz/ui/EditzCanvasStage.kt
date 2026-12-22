package com.example.editz.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.editz.model.CropTransformState
import com.example.editz.model.EditzLayer
import com.example.editz.model.EditzProject
import com.example.editz.model.EditzToolTab
import kotlin.math.abs

@Composable
fun EditzCanvasStage(
    project: EditzProject,
    previewBitmap: Bitmap?,
    cropSourceBitmap: Bitmap?,
    activeTool: EditzToolTab,
    selectedLayer: EditzLayer?,
    isRenderingPreview: Boolean,
    onPickPhoto: () -> Unit,
    onCreateBlankCanvas: () -> Unit,
    onTransformSelectedLayer: (dxNorm: Float, dyNorm: Float, scaleFactor: Float, rotationDelta: Float, commit: Boolean) -> Unit,
    onUpdateCropRect: (left: Float, top: Float, right: Float, bottom: Float, commit: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    if (!project.hasMedia && previewBitmap == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = cs.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(cs.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "FAZA Editz",
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Text(
                        text = "FAZA Editz Studio",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = cs.onSurface
                    )
                    Text(
                        text = "Import a photo from your gallery or start a layered canvas with filters, text, stickers, shapes, and non-destructive adjustments.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = onPickPhoto,
                            modifier = Modifier.testTag("editz_empty_pick_photo")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pick Photo")
                        }
                        FilledTonalButton(
                            onClick = onCreateBlankCanvas,
                            modifier = Modifier.testTag("editz_empty_blank_canvas")
                        ) {
                            Text("Blank Canvas")
                        }
                    }
                }
            }
        }
        return
    }

    val isCropMode = activeTool == EditzToolTab.CROP
    val displayBitmap = if (isCropMode) (cropSourceBitmap ?: previewBitmap) else previewBitmap

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (displayBitmap == null) {
            CircularProgressIndicator(color = cs.primary)
            return@BoxWithConstraints
        }

        val bitmapRatio = (displayBitmap.width.toFloat() / displayBitmap.height.toFloat().coerceAtLeast(1f))
            .coerceIn(0.25f, 4f)
        val containerRatio = (maxWidth.value / maxHeight.value.coerceAtLeast(1f))
        val stageModifier = if (bitmapRatio > containerRatio) {
            Modifier
                .fillMaxWidth()
                .aspectRatio(bitmapRatio)
        } else {
            Modifier
                .fillMaxHeight()
                .aspectRatio(bitmapRatio, matchHeightConstraintsFirst = true)
        }

        Box(
            modifier = stageModifier
                .clip(RoundedCornerShape(14.dp))
                .background(cs.surfaceContainerLowest)
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
        ) {
            val imageBitmap = remember(displayBitmap) { displayBitmap.asImageBitmap() }

            Image(
                bitmap = imageBitmap,
                contentDescription = "Edited canvas preview",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )

            if (isCropMode) {
                CropInteractiveOverlay(
                    crop = project.cropTransform,
                    onUpdateCropRect = onUpdateCropRect
                )
            } else if (selectedLayer != null && selectedLayer.isVisible) {
                // Interactive layer manipulation surface
                var transformInProgress by remember(selectedLayer.id) { mutableStateOf(false) }
                val latestOnTransform by rememberUpdatedState(onTransformSelectedLayer)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedLayer.id, selectedLayer.isLocked) {
                            if (selectedLayer.isLocked) return@pointerInput
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                transformInProgress = true
                                latestOnTransform(
                                    pan.x / w,
                                    pan.y / h,
                                    zoom,
                                    rotation,
                                    false
                                )
                            }
                        }
                        .pointerInput(selectedLayer.id, selectedLayer.isLocked) {
                            if (selectedLayer.isLocked) return@pointerInput
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (transformInProgress && event.changes.all { !it.pressed }) {
                                        transformInProgress = false
                                        latestOnTransform(0f, 0f, 1f, 0f, true)
                                    }
                                }
                            }
                        }
                ) {
                    // Selection indicator dot/badge near layer anchor
                    val markerX = (selectedLayer.normalizedX.coerceIn(0.05f, 0.95f) * maxWidth.value).dp
                    val markerY = (selectedLayer.normalizedY.coerceIn(0.05f, 0.95f) * maxHeight.value).dp
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selectedLayer.isLocked) cs.errorContainer.copy(alpha = 0.88f) else cs.primaryContainer.copy(alpha = 0.88f),
                        modifier = Modifier
                            .padding(start = (markerX - 18.dp).coerceAtLeast(4.dp), top = (markerY - 14.dp).coerceAtLeast(4.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (selectedLayer.isLocked) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = cs.onErrorContainer,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = selectedLayer.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedLayer.isLocked) cs.onErrorContainer else cs.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (isRenderingPreview) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = cs.primary
                        )
                        Text(
                            text = "Rendering",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurface
                        )
                    }
                }
            }
        }
    }
}

private enum class CropDragHandle {
    NONE, MOVE, TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT
}

@Composable
private fun CropInteractiveOverlay(
    crop: CropTransformState,
    onUpdateCropRect: (left: Float, top: Float, right: Float, bottom: Float, commit: Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val primaryColor = cs.primary
    val latestCrop by rememberUpdatedState(crop)
    val latestOnUpdateCropRect by rememberUpdatedState(onUpdateCropRect)
    var activeHandle by remember { mutableStateOf(CropDragHandle.NONE) }
    var workingL by remember { mutableFloatStateOf(crop.left) }
    var workingT by remember { mutableFloatStateOf(crop.top) }
    var workingR by remember { mutableFloatStateOf(crop.right) }
    var workingB by remember { mutableFloatStateOf(crop.bottom) }

    LaunchedEffect(crop) {
        if (activeHandle == CropDragHandle.NONE) {
            workingL = crop.left
            workingT = crop.top
            workingR = crop.right
            workingB = crop.bottom
        }
    }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(crop.aspectRatio) {
                detectDragGestures(
                    onDragStart = { start ->
                        workingL = latestCrop.left
                        workingT = latestCrop.top
                        workingR = latestCrop.right
                        workingB = latestCrop.bottom
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val nx = start.x / w
                        val ny = start.y / h
                        val threshold = 0.08f
                        activeHandle = when {
                            abs(nx - workingL) < threshold && abs(ny - workingT) < threshold -> CropDragHandle.TOP_LEFT
                            abs(nx - workingR) < threshold && abs(ny - workingT) < threshold -> CropDragHandle.TOP_RIGHT
                            abs(nx - workingL) < threshold && abs(ny - workingB) < threshold -> CropDragHandle.BOTTOM_LEFT
                            abs(nx - workingR) < threshold && abs(ny - workingB) < threshold -> CropDragHandle.BOTTOM_RIGHT
                            nx in workingL..workingR && ny in workingT..workingB -> CropDragHandle.MOVE
                            else -> CropDragHandle.MOVE
                        }
                    },
                    onDragEnd = {
                        latestOnUpdateCropRect(workingL, workingT, workingR, workingB, true)
                        activeHandle = CropDragHandle.NONE
                    },
                    onDragCancel = {
                        workingL = latestCrop.left
                        workingT = latestCrop.top
                        workingR = latestCrop.right
                        workingB = latestCrop.bottom
                        activeHandle = CropDragHandle.NONE
                    },
                    onDrag = { change, drag ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val dx = drag.x / w
                        val dy = drag.y / h
                        val minSpan = 0.12f

                        when (activeHandle) {
                            CropDragHandle.MOVE -> {
                                val spanW = workingR - workingL
                                val spanH = workingB - workingT
                                val nl = (workingL + dx).coerceIn(0f, 1f - spanW)
                                val nt = (workingT + dy).coerceIn(0f, 1f - spanH)
                                workingL = nl
                                workingT = nt
                                workingR = nl + spanW
                                workingB = nt + spanH
                            }
                            CropDragHandle.TOP_LEFT -> {
                                workingL = (workingL + dx).coerceIn(0f, workingR - minSpan)
                                workingT = (workingT + dy).coerceIn(0f, workingB - minSpan)
                            }
                            CropDragHandle.TOP_RIGHT -> {
                                workingR = (workingR + dx).coerceIn(workingL + minSpan, 1f)
                                workingT = (workingT + dy).coerceIn(0f, workingB - minSpan)
                            }
                            CropDragHandle.BOTTOM_LEFT -> {
                                workingL = (workingL + dx).coerceIn(0f, workingR - minSpan)
                                workingB = (workingB + dy).coerceIn(workingT + minSpan, 1f)
                            }
                            CropDragHandle.BOTTOM_RIGHT -> {
                                workingR = (workingR + dx).coerceIn(workingL + minSpan, 1f)
                                workingB = (workingB + dy).coerceIn(workingT + minSpan, 1f)
                            }
                            CropDragHandle.NONE -> Unit
                        }
                        latestOnUpdateCropRect(workingL, workingT, workingR, workingB, false)
                    }
                )
            }
    ) {
        val cw = size.width
        val ch = size.height
        val l = crop.left * cw
        val t = crop.top * ch
        val r = crop.right * cw
        val b = crop.bottom * ch
        val scrim = Color.Black.copy(alpha = 0.56f)

        // Dim outside crop region
        drawRect(scrim, topLeft = Offset.Zero, size = Size(cw, t))
        drawRect(scrim, topLeft = Offset(0f, b), size = Size(cw, ch - b))
        drawRect(scrim, topLeft = Offset(0f, t), size = Size(l, b - t))
        drawRect(scrim, topLeft = Offset(r, t), size = Size(cw - r, b - t))

        // Crop border & rule-of-thirds grid
        drawRect(
            color = Color.White,
            topLeft = Offset(l, t),
            size = Size(r - l, b - t),
            style = Stroke(width = 2.dp.toPx())
        )
        val thirdW = (r - l) / 3f
        val thirdH = (b - t) / 3f
        val gridColor = Color.White.copy(alpha = 0.4f)
        for (i in 1..2) {
            drawLine(gridColor, Offset(l + thirdW * i, t), Offset(l + thirdW * i, b), strokeWidth = 1.dp.toPx())
            drawLine(gridColor, Offset(l, t + thirdH * i), Offset(r, t + thirdH * i), strokeWidth = 1.dp.toPx())
        }

        // Corner handles
        val handleRadius = 7.dp.toPx()
        listOf(
            Offset(l, t),
            Offset(r, t),
            Offset(l, b),
            Offset(r, b)
        ).forEach { corner ->
            drawCircle(color = primaryColor, radius = handleRadius, center = corner)
            drawCircle(color = Color.White, radius = handleRadius, center = corner, style = Stroke(2.dp.toPx()))
        }
    }
}
