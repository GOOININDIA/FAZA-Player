package com.example.ui.doc

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Filter
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.doc.DocCropQuad
import com.example.doc.DocFilterPreset
import com.example.doc.DocPointF
import com.example.doc.FazaDocImageEngine
import com.example.doc.FazaDocItem
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Interactive 4-Corner + Edge Border Cropper Screen (Screenshot 5).
 */
@Composable
fun FazaDocCropAdjustScreen(
    rawImagePath: String,
    initialQuad: DocCropQuad,
    initialFilter: DocFilterPreset,
    initialRotation: Int,
    initialDocName: String,
    showCropAfterCapture: Boolean,
    onToggleShowCropAfterCapture: (Boolean) -> Unit,
    onUpdatePending: (DocCropQuad, DocFilterPreset, Int, String) -> Unit,
    onRetake: () -> Unit,
    onContinue: () -> Unit
) {
    BackHandler { onRetake() }

    var quad by remember(rawImagePath) { mutableStateOf(initialQuad) }
    var filter by remember(rawImagePath) { mutableStateOf(initialFilter) }
    var rotation by remember(rawImagePath) { mutableIntStateOf(initialRotation) }
    var docName by remember(rawImagePath) { mutableStateOf(initialDocName) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    var previewBitmap by remember(rawImagePath, rotation) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(rawImagePath, rotation) {
        previewBitmap = withContext(Dispatchers.IO) {
            val bmp = FazaDocImageEngine.decodeSampledBitmap(rawImagePath, maxEdgePx = 1800)
            bmp?.let { FazaDocImageEngine.rotateBitmap(it, rotation) }
        }
    }

    LaunchedEffect(quad, filter, rotation, docName) {
        onUpdatePending(quad, filter, rotation, docName)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(FazaDocStudioColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isCompactH = metrics.isCompactHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            // Interactive Image + Draggable Cobalt Perspective Border Handles
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactH) 8.dp else 14.dp),
                contentAlignment = Alignment.Center
            ) {
            val bmp = previewBitmap
            if (bmp == null) {
                CircularProgressIndicator(color = FazaDocStudioColors.CobaltBright)
            } else {
                val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val imgAspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
                val boxAspect = maxW / maxH
                val dispW: Float
                val dispH: Float
                if (imgAspect > boxAspect) {
                    dispW = maxW
                    dispH = maxW / imgAspect
                } else {
                    dispH = maxH
                    dispW = maxH * imgAspect
                }
                val density = LocalDensity.current
                val dispWDp = with(density) { dispW.toDp() }
                val dispHDp = with(density) { dispH.toDp() }
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                val hitRadiusPx = with(density) { 42.dp.toPx().coerceAtLeast(96f) }

                // Drag handle index: 0=TL, 1=TR, 2=BR, 3=BL, 4=Top, 5=Right, 6=Bottom, 7=Left
                var activeHandle by remember { mutableIntStateOf(-1) }
                var activePointerPos by remember { mutableStateOf(Offset.Zero) }

                LaunchedEffect(bmp) {
                    activeHandle = -1
                }

                val imgLeft = (maxW - dispW) / 2f
                val imgTop = (maxH - dispH) / 2f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(dispW, dispH, imgLeft, imgTop, hitRadiusPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downInImg = Offset(down.position.x - imgLeft, down.position.y - imgTop)
                                val pts = listOf(
                                    Offset(quad.topLeft.x * dispW, quad.topLeft.y * dispH),
                                    Offset(quad.topRight.x * dispW, quad.topRight.y * dispH),
                                    Offset(quad.bottomRight.x * dispW, quad.bottomRight.y * dispH),
                                    Offset(quad.bottomLeft.x * dispW, quad.bottomLeft.y * dispH),
                                    Offset(((quad.topLeft.x + quad.topRight.x) / 2f) * dispW, ((quad.topLeft.y + quad.topRight.y) / 2f) * dispH),
                                    Offset(((quad.topRight.x + quad.bottomRight.x) / 2f) * dispW, ((quad.topRight.y + quad.bottomRight.y) / 2f) * dispH),
                                    Offset(((quad.bottomLeft.x + quad.bottomRight.x) / 2f) * dispW, ((quad.bottomLeft.y + quad.bottomRight.y) / 2f) * dispH),
                                    Offset(((quad.topLeft.x + quad.bottomLeft.x) / 2f) * dispW, ((quad.topLeft.y + quad.bottomLeft.y) / 2f) * dispH)
                                )
                                var bestIdx = -1
                                var bestDist = Float.MAX_VALUE
                                pts.forEachIndexed { idx, p ->
                                    val d = hypot(p.x - downInImg.x, p.y - downInImg.y)
                                    if (d < bestDist && d < hitRadiusPx) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                if (bestIdx < 0) return@awaitEachGesture

                                down.consume()
                                activeHandle = bestIdx
                                activePointerPos = downInImg
                                var prevPos = downInImg

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) {
                                            break
                                        }
                                        val curPos = Offset(change.position.x - imgLeft, change.position.y - imgTop)
                                        activePointerPos = curPos
                                        val dragAmount = curPos - prevPos
                                        prevPos = curPos
                                        if (dragAmount != Offset.Zero) {
                                            change.consume()
                                            val dx = dragAmount.x / dispW
                                            val dy = dragAmount.y / dispH
                                            quad = when (activeHandle) {
                                                0 -> quad.copy(
                                                    topLeft = DocPointF(
                                                        (quad.topLeft.x + dx).coerceIn(0f, quad.topRight.x - 0.12f),
                                                        (quad.topLeft.y + dy).coerceIn(0f, quad.bottomLeft.y - 0.12f)
                                                    )
                                                )
                                                1 -> quad.copy(
                                                    topRight = DocPointF(
                                                        (quad.topRight.x + dx).coerceIn(quad.topLeft.x + 0.12f, 1f),
                                                        (quad.topRight.y + dy).coerceIn(0f, quad.bottomRight.y - 0.12f)
                                                    )
                                                )
                                                2 -> quad.copy(
                                                    bottomRight = DocPointF(
                                                        (quad.bottomRight.x + dx).coerceIn(quad.bottomLeft.x + 0.12f, 1f),
                                                        (quad.bottomRight.y + dy).coerceIn(quad.topRight.y + 0.12f, 1f)
                                                    )
                                                )
                                                3 -> quad.copy(
                                                    bottomLeft = DocPointF(
                                                        (quad.bottomLeft.x + dx).coerceIn(0f, quad.bottomRight.x - 0.12f),
                                                        (quad.bottomLeft.y + dy).coerceIn(quad.topLeft.y + 0.12f, 1f)
                                                    )
                                                )
                                                4 -> quad.copy(
                                                    topLeft = quad.topLeft.copy(y = (quad.topLeft.y + dy).coerceIn(0f, quad.bottomLeft.y - 0.12f)),
                                                    topRight = quad.topRight.copy(y = (quad.topRight.y + dy).coerceIn(0f, quad.bottomRight.y - 0.12f))
                                                )
                                                5 -> quad.copy(
                                                    topRight = quad.topRight.copy(x = (quad.topRight.x + dx).coerceIn(quad.topLeft.x + 0.12f, 1f)),
                                                    bottomRight = quad.bottomRight.copy(x = (quad.bottomRight.x + dx).coerceIn(quad.bottomLeft.x + 0.12f, 1f))
                                                )
                                                6 -> quad.copy(
                                                    bottomLeft = quad.bottomLeft.copy(y = (quad.bottomLeft.y + dy).coerceIn(quad.topLeft.y + 0.12f, 1f)),
                                                    bottomRight = quad.bottomRight.copy(y = (quad.bottomRight.y + dy).coerceIn(quad.topRight.y + 0.12f, 1f))
                                                )
                                                7 -> quad.copy(
                                                    topLeft = quad.topLeft.copy(x = (quad.topLeft.x + dx).coerceIn(0f, quad.topRight.x - 0.12f)),
                                                    bottomLeft = quad.bottomLeft.copy(x = (quad.bottomLeft.x + dx).coerceIn(0f, quad.bottomRight.x - 0.12f))
                                                )
                                                else -> quad
                                            }
                                        }
                                    }
                                } finally {
                                    activeHandle = -1
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                Box(
                    modifier = Modifier.size(dispWDp, dispHDp)
                ) {
                    Image(
                        bitmap = imageBitmap,
                        contentDescription = "Document to crop",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Blue Perspective Quadrilateral + Corner Rings + Edge Midpoint Pills
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val tl = Offset(quad.topLeft.x * size.width, quad.topLeft.y * size.height)
                        val tr = Offset(quad.topRight.x * size.width, quad.topRight.y * size.height)
                        val br = Offset(quad.bottomRight.x * size.width, quad.bottomRight.y * size.height)
                        val bl = Offset(quad.bottomLeft.x * size.width, quad.bottomLeft.y * size.height)

                        val lineColor = FazaDocStudioColors.CobaltBright
                        val borderPath = Path().apply {
                            moveTo(tl.x, tl.y)
                            lineTo(tr.x, tr.y)
                            lineTo(br.x, br.y)
                            lineTo(bl.x, bl.y)
                            close()
                        }
                        drawPath(borderPath, color = lineColor, style = Stroke(width = 2.5.dp.toPx()))

                        // Corner circles
                        listOf(tl, tr, br, bl).forEach { corner ->
                            drawCircle(
                                color = lineColor.copy(alpha = 0.28f),
                                radius = 14.dp.toPx(),
                                center = corner
                            )
                            drawCircle(
                                color = lineColor,
                                radius = 14.dp.toPx(),
                                center = corner,
                                style = Stroke(width = 2.dp.toPx())
                            )
                        }

                        // Edge midpoint white pills
                        val midTop = Offset((tl.x + tr.x) / 2f, (tl.y + tr.y) / 2f)
                        val midBottom = Offset((bl.x + br.x) / 2f, (bl.y + br.y) / 2f)
                        val midLeft = Offset((tl.x + bl.x) / 2f, (tl.y + bl.y) / 2f)
                        val midRight = Offset((tr.x + br.x) / 2f, (tr.y + br.y) / 2f)

                        listOf(midTop, midBottom).forEach { m ->
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(m.x - 16.dp.toPx(), m.y - 4.dp.toPx()),
                                size = Size(32.dp.toPx(), 8.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(99f)
                            )
                            drawRoundRect(
                                color = lineColor,
                                topLeft = Offset(m.x - 16.dp.toPx(), m.y - 4.dp.toPx()),
                                size = Size(32.dp.toPx(), 8.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(99f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                        listOf(midLeft, midRight).forEach { m ->
                            drawRoundRect(
                                color = Color.White,
                                topLeft = Offset(m.x - 4.dp.toPx(), m.y - 16.dp.toPx()),
                                size = Size(8.dp.toPx(), 32.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(99f)
                            )
                            drawRoundRect(
                                color = lineColor,
                                topLeft = Offset(m.x - 4.dp.toPx(), m.y - 16.dp.toPx()),
                                size = Size(8.dp.toPx(), 32.dp.toPx()),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(99f),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }
                }
                }

                // Real-time circular magnifying lens positioned clear of the user's finger
                if (activeHandle >= 0) {
                    val tl = Offset(quad.topLeft.x * dispW, quad.topLeft.y * dispH)
                    val tr = Offset(quad.topRight.x * dispW, quad.topRight.y * dispH)
                    val br = Offset(quad.bottomRight.x * dispW, quad.bottomRight.y * dispH)
                    val bl = Offset(quad.bottomLeft.x * dispW, quad.bottomLeft.y * dispH)
                    val focusPoint = when (activeHandle) {
                        0 -> tl
                        1 -> tr
                        2 -> br
                        3 -> bl
                        4 -> {
                            val t = ((activePointerPos.x - tl.x) / (tr.x - tl.x).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Offset(tl.x + (tr.x - tl.x) * t, tl.y + (tr.y - tl.y) * t)
                        }
                        5 -> {
                            val t = ((activePointerPos.y - tr.y) / (br.y - tr.y).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Offset(tr.x + (br.x - tr.x) * t, tr.y + (br.y - tr.y) * t)
                        }
                        6 -> {
                            val t = ((activePointerPos.x - bl.x) / (br.x - bl.x).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Offset(bl.x + (br.x - bl.x) * t, bl.y + (br.y - bl.y) * t)
                        }
                        7 -> {
                            val t = ((activePointerPos.y - tl.y) / (bl.y - tl.y).coerceAtLeast(1f)).coerceIn(0f, 1f)
                            Offset(tl.x + (bl.x - tl.x) * t, tl.y + (bl.y - tl.y) * t)
                        }
                        else -> activePointerPos
                    }

                    val lensDiameter = if (isCompactH) 96.dp else 118.dp
                    val lensPx = with(density) { lensDiameter.toPx() }
                    val lensHalf = lensPx / 2f
                    val edgeMargin = with(density) { 8.dp.toPx() }
                    val fingerClearance = with(density) { 54.dp.toPx() } + lensHalf

                    val fingerAreaX = (imgLeft + activePointerPos.x).coerceIn(0f, maxW)
                    val fingerAreaY = (imgTop + activePointerPos.y).coerceIn(0f, maxH)

                    val minX = edgeMargin + lensHalf
                    val maxCenterX = (maxW - edgeMargin - lensHalf).coerceAtLeast(minX)
                    val minY = edgeMargin + lensHalf
                    val maxCenterY = (maxH - edgeMargin - lensHalf).coerceAtLeast(minY)

                    val aboveY = fingerAreaY - fingerClearance
                    val (lensCenterX, lensCenterY) = if (aboveY >= minY) {
                        fingerAreaX.coerceIn(minX, maxCenterX) to aboveY
                    } else {
                        val sideX = if (fingerAreaX < maxW * 0.5f) {
                            fingerAreaX + fingerClearance
                        } else {
                            fingerAreaX - fingerClearance
                        }
                        if (sideX in minX..maxCenterX) {
                            sideX to fingerAreaY.coerceIn(minY, maxCenterY)
                        } else {
                            fingerAreaX.coerceIn(minX, maxCenterX) to
                                (fingerAreaY + fingerClearance).coerceIn(minY, maxCenterY)
                        }
                    }

                    CropMagnifierLens(
                        imageBitmap = imageBitmap,
                        dispW = dispW,
                        dispH = dispH,
                        focusPoint = focusPoint,
                        quad = quad,
                        lensDiameter = lensDiameter,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .offset {
                                IntOffset(
                                    x = (lensCenterX - lensHalf).roundToInt(),
                                    y = (lensCenterY - lensHalf).roundToInt()
                                )
                            }
                    )
                }
            }
        }

        // Elevated Studio Bottom Controls Dock
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = FazaDocStudioColors.DockSurface,
            border = BorderStroke(1.dp, FazaDocStudioColors.Border),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isCompactH) 210.dp else Dp.Unspecified)
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactH) 10.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactH) 10.dp else 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = FazaDocStudioColors.CobaltGlow,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Drag corners or edge handles to align document borders.",
                    style = MaterialTheme.typography.bodySmall,
                    color = FazaDocStudioColors.TextSecondary
                )
            }

            // CURRENT FILTER : [ VIVID LIGHT ▾ ]
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "FILTER",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = FazaDocStudioColors.TextMuted
                )
                Box {
                    Surface(
                        onClick = { showFilterMenu = true },
                        shape = RoundedCornerShape(999.dp),
                        color = FazaDocStudioColors.PillSurface,
                        border = BorderStroke(1.dp, FazaDocStudioColors.BorderStrong),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("faza_doc_crop_filter_dropdown")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = filter.label,
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = "Select filter",
                                tint = FazaDocStudioColors.CobaltGlow,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showFilterMenu,
                        onDismissRequest = { showFilterMenu = false }
                    ) {
                        DocFilterPreset.entries.forEach { preset ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = preset.label,
                                        fontWeight = if (preset == filter) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    filter = preset
                                    showFilterMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Rotate | Crop free | Doc Name
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CropActionItem(
                    icon = Icons.Rounded.RotateRight,
                    label = "Rotate",
                    onClick = { rotation = (rotation + 90) % 360 },
                    testTag = "faza_doc_crop_rotate"
                )
                CropActionItem(
                    icon = Icons.Rounded.CropFree,
                    label = if (quad.isFullFrame()) "Auto Crop" else "Crop free",
                    onClick = {
                        quad = if (quad.isFullFrame()) DocCropQuad.DEFAULT_MARGIN else DocCropQuad.FULL
                    },
                    testTag = "faza_doc_crop_free"
                )
                CropActionItem(
                    icon = Icons.Rounded.DriveFileRenameOutline,
                    label = "Doc Name",
                    onClick = { showNameDialog = true },
                    testTag = "faza_doc_crop_rename"
                )
            }

            // Show crop screen after every capture toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleShowCropAfterCapture(!showCropAfterCapture) }
                    .padding(vertical = 6.dp, horizontal = 4.dp)
                    .testTag("faza_doc_toggle_show_crop")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = FazaDocStudioColors.CobaltGlow,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (showCropAfterCapture) {
                        "Show crop screen after every capture"
                    } else {
                        "Auto-skip crop screen after capture (tap to re-enable)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = FazaDocStudioColors.CobaltGlow,
                    textDecoration = TextDecoration.Underline
                )
            }

            // RETAKE | CONTINUE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onRetake,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, FazaDocStudioColors.BorderStrong),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("faza_doc_crop_retake")
                ) {
                    Text(
                        text = "Retake",
                        fontFamily = OutfitFontFamily,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FazaDocStudioColors.Cobalt,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .testTag("faza_doc_crop_continue")
                ) {
                    Text(
                        text = "Continue",
                        fontFamily = OutfitFontFamily,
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

    if (showNameDialog) {
        var tempName by remember(docName) { mutableStateOf(docName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Document Name") },
            text = {
                OutlinedTextField(
                    value = tempName,
                    onValueChange = { tempName = it },
                    singleLine = true,
                    label = { Text("Enter document title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (tempName.isNotBlank()) docName = tempName.trim()
                    showNameDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CropMagnifierLens(
    imageBitmap: ImageBitmap,
    dispW: Float,
    dispH: Float,
    focusPoint: Offset,
    quad: DocCropQuad,
    lensDiameter: Dp,
    modifier: Modifier = Modifier,
    zoomFactor: Float = 2.75f
) {
    Box(
        modifier = modifier
            .size(lensDiameter)
            .shadow(elevation = 12.dp, shape = CircleShape, clip = false)
            .clip(CircleShape)
            .background(FazaDocStudioColors.Background)
            .border(2.dp, Color.White.copy(alpha = 0.92f), CircleShape)
            .testTag("faza_doc_crop_magnifier")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val lensCenter = Offset(size.width / 2f, size.height / 2f)
            val clipCircle = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(Offset.Zero, size))
            }

            clipPath(clipCircle) {
                drawRect(color = FazaDocStudioColors.Background)

                withTransform({
                    translate(
                        left = lensCenter.x - focusPoint.x * zoomFactor,
                        top = lensCenter.y - focusPoint.y * zoomFactor
                    )
                    scale(
                        scaleX = zoomFactor,
                        scaleY = zoomFactor,
                        pivot = Offset.Zero
                    )
                }) {
                    drawImage(
                        image = imageBitmap,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(
                            dispW.roundToInt().coerceAtLeast(1),
                            dispH.roundToInt().coerceAtLeast(1)
                        ),
                        filterQuality = FilterQuality.High
                    )

                    val tl = Offset(quad.topLeft.x * dispW, quad.topLeft.y * dispH)
                    val tr = Offset(quad.topRight.x * dispW, quad.topRight.y * dispH)
                    val br = Offset(quad.bottomRight.x * dispW, quad.bottomRight.y * dispH)
                    val bl = Offset(quad.bottomLeft.x * dispW, quad.bottomLeft.y * dispH)
                    val borderPath = Path().apply {
                        moveTo(tl.x, tl.y)
                        lineTo(tr.x, tr.y)
                        lineTo(br.x, br.y)
                        lineTo(bl.x, bl.y)
                        close()
                    }
                    drawPath(
                        path = borderPath,
                        color = FazaDocStudioColors.CobaltBright,
                        style = Stroke(width = 1.6.dp.toPx() / zoomFactor)
                    )
                }

                // Subtle inner cobalt hairline rim
                drawCircle(
                    color = FazaDocStudioColors.CobaltGlow.copy(alpha = 0.55f),
                    radius = size.minDimension / 2f - 2.dp.toPx(),
                    center = lensCenter,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Precision alignment crosshair with open center gap
                val armLength = 10.dp.toPx()
                val gap = 4.dp.toPx()
                val haloStroke = 2.2.dp.toPx()
                val lineStroke = 1.1.dp.toPx()

                val segments = listOf(
                    Offset(lensCenter.x - gap - armLength, lensCenter.y) to Offset(lensCenter.x - gap, lensCenter.y),
                    Offset(lensCenter.x + gap, lensCenter.y) to Offset(lensCenter.x + gap + armLength, lensCenter.y),
                    Offset(lensCenter.x, lensCenter.y - gap - armLength) to Offset(lensCenter.x, lensCenter.y - gap),
                    Offset(lensCenter.x, lensCenter.y + gap) to Offset(lensCenter.x, lensCenter.y + gap + armLength)
                )
                segments.forEach { (start, end) ->
                    drawLine(
                        color = Color.Black.copy(alpha = 0.5f),
                        start = start,
                        end = end,
                        strokeWidth = haloStroke
                    )
                    drawLine(
                        color = Color.White,
                        start = start,
                        end = end,
                        strokeWidth = lineStroke
                    )
                }
                drawCircle(
                    color = FazaDocStudioColors.CobaltBright,
                    radius = gap,
                    center = lensCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun CropActionItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Filter Carousel + Enhancement/Darkness/Shadow Removal Editor Screen (Screenshots 7 & 10).
 */
@Composable
fun FazaDocPageEditorScreen(
    document: FazaDocItem,
    pageIndex: Int,
    onRenameDoc: (String) -> Unit,
    onApplySinglePage: (DocFilterPreset, Float, Float, Float, Int) -> Unit,
    onApplyAllPages: (DocFilterPreset, Float, Float, Float) -> Unit,
    onOpenCrop: (DocFilterPreset, Float, Float, Float, Int) -> Unit,
    onOpenRearrange: (DocFilterPreset, Float, Float, Float, Int) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val safeIndex = pageIndex.coerceIn(0, (document.pages.size - 1).coerceAtLeast(0))
    val page = document.pages.getOrNull(safeIndex) ?: return

    var selectedFilter by remember(page.id, page.updatedAtMillis) { mutableStateOf(page.filter) }
    var enhancement by remember(page.id, page.updatedAtMillis) { mutableFloatStateOf(page.enhancement) }
    var darkness by remember(page.id, page.updatedAtMillis) { mutableFloatStateOf(page.darkness) }
    var shadowRemoval by remember(page.id, page.updatedAtMillis) { mutableFloatStateOf(page.shadowRemoval) }
    var rotation by remember(page.id, page.updatedAtMillis) { mutableIntStateOf(page.rotationDegrees) }
    var showSlidersPanel by remember { mutableStateOf(false) }
    var showOriginalCompare by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    var baseCroppedBitmap by remember(page.id, rotation) { mutableStateOf<Bitmap?>(null) }
    var filteredPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var filterThumbs by remember(page.id) { mutableStateOf<Map<DocFilterPreset, Bitmap>>(emptyMap()) }

    // Decode cropped base once per rotation
    LaunchedEffect(page.id, page.originalPath, rotation, page.cropQuad) {
        val base = withContext(Dispatchers.IO) {
            val dec = FazaDocImageEngine.decodeSampledBitmap(page.originalPath, maxEdgePx = 1080) ?: return@withContext null
            val rot = FazaDocImageEngine.rotateBitmap(dec, rotation)
            if (rot != dec) dec.recycle()
            val crop = FazaDocImageEngine.applyPerspectiveCrop(rot, page.cropQuad)
            if (crop != rot) rot.recycle()
            crop
        }
        baseCroppedBitmap = base
        if (base != null) {
            filterThumbs = withContext(Dispatchers.IO) {
                val thumbScale = min(140f / base.width.coerceAtLeast(1), 140f / base.height.coerceAtLeast(1))
                val small = Bitmap.createScaledBitmap(
                    base,
                    (base.width * thumbScale).toInt().coerceAtLeast(24),
                    (base.height * thumbScale).toInt().coerceAtLeast(24),
                    true
                )
                DocFilterPreset.entries.associateWith { preset ->
                    FazaDocImageEngine.applyDocumentFilter(small, preset)
                }.also { small.recycle() }
            }
        }
    }

    // Re-render live preview whenever filter or sliders change
    LaunchedEffect(baseCroppedBitmap, selectedFilter, enhancement, darkness, shadowRemoval, showOriginalCompare) {
        val src = baseCroppedBitmap ?: return@LaunchedEffect
        filteredPreviewBitmap = if (showOriginalCompare) {
            src
        } else {
            withContext(Dispatchers.IO) {
                FazaDocImageEngine.applyDocumentFilter(
                    source = src,
                    filter = selectedFilter,
                    enhancement = enhancement,
                    darkness = darkness,
                    shadowRemoval = shadowRemoval
                )
            }
        }
    }

    val palette = rememberFazaDocPalette()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
    val isCompactH = metrics.isCompactHeight
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
    ) {
        // Modern Adaptive Top Bar
        Surface(
            color = palette.surface,
            border = BorderStroke(0.5.dp, palette.hairline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FazaDocHeaderIconPill(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    palette = palette,
                    onClick = onBack,
                    modifier = Modifier.testTag("faza_doc_editor_back")
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showRenameDialog = true }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = document.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            tint = palette.textMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = "Page ${safeIndex + 1} of ${document.pageCount} · ${selectedFilter.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        // Live Filtered Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(palette.canvas),
            contentAlignment = Alignment.Center
        ) {
            val preview = filteredPreviewBitmap
            if (preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = "Edited document preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                )
            } else {
                CircularProgressIndicator()
            }

            // Page Index Pill (1/1)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.65f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            ) {
                Text(
                    text = "${safeIndex + 1}/${document.pageCount}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                )
            }

            // Split Before/After Original Compare Button
            Surface(
                onClick = { showOriginalCompare = !showOriginalCompare },
                shape = CircleShape,
                color = if (showOriginalCompare) MaterialTheme.colorScheme.primary else Color.Black.copy(alpha = 0.45f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .size(48.dp)
                    .testTag("faza_doc_editor_compare")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Compare original",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Editor Controls Panel (either Sliders Panel from Screenshot 7 OR Filter Strip from Screenshot 10)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = if (isCompactH) 210.dp else Dp.Unspecified)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (showSlidersPanel) {
                    // Screenshot 7: AUTO | Reset | Close + Enhancement, Darkness, Shadow Removal Sliders
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    enhancement = 0.5f
                                    darkness = 0.5f
                                    shadowRemoval = 0f
                                    selectedFilter = DocFilterPreset.AUTO
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("faza_doc_sliders_auto")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "AUTO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                onClick = {
                                    enhancement = 0.5f
                                    darkness = 0.5f
                                    shadowRemoval = 0f
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Reset sliders")
                            }
                            IconButton(
                                onClick = { showSlidersPanel = false },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close sliders")
                            }
                        }

                        DocSliderRow(
                            label = "Enhancement",
                            valueText = if (kotlin.math.abs(enhancement - 0.5f) < 0.04f) "Auto" else "${((enhancement - 0.5f) * 200).toInt()}%",
                            value = enhancement,
                            onValueChange = { enhancement = it },
                            testTag = "faza_doc_slider_enhancement"
                        )
                        DocSliderRow(
                            label = "Darkness",
                            valueText = if (kotlin.math.abs(darkness - 0.5f) < 0.04f) "Auto" else "${((darkness - 0.5f) * 200).toInt()}%",
                            value = darkness,
                            onValueChange = { darkness = it },
                            testTag = "faza_doc_slider_darkness"
                        )
                        DocSliderRow(
                            label = "Shadow Removal",
                            valueText = if (shadowRemoval < 0.04f) "None" else "${(shadowRemoval * 100).toInt()}%",
                            value = shadowRemoval,
                            onValueChange = { shadowRemoval = it },
                            testTag = "faza_doc_slider_shadow"
                        )
                    }
                } else {
                    // Screenshot 10: AUTO chip + Quick Tune pills + Filter Thumbnails + Apply to all pages
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp, bottom = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    selectedFilter = DocFilterPreset.AUTO
                                    enhancement = 0.5f
                                    darkness = 0.5f
                                    shadowRemoval = 0.25f
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selectedFilter == DocFilterPreset.AUTO) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .tabPopScale(selected = selectedFilter == DocFilterPreset.AUTO)
                                    .testTag("faza_doc_filter_auto_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoFixHigh,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "AUTO",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                onClick = { showSlidersPanel = true },
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.testTag("faza_doc_open_sliders")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Fine tune sliders",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tune Sliders",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }

                        // Filter Thumbnail Carousel
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(DocFilterPreset.entries, key = { it.name }) { preset ->
                                val isSelected = selectedFilter == preset
                                val thumb = filterThumbs[preset]
                                Box(
                                    modifier = Modifier
                                        .tabPopScale(selected = isSelected)
                                        .size(width = 76.dp, height = 88.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) palette.accent else palette.hairlineStrong,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            if (isSelected) {
                                                showSlidersPanel = true
                                            } else {
                                                selectedFilter = preset
                                            }
                                        }
                                        .testTag("faza_doc_filter_${preset.name.lowercase()}")
                                ) {
                                    if (thumb != null) {
                                        Image(
                                            bitmap = thumb.asImageBitmap(),
                                            contentDescription = preset.label,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(palette.surfaceElevated)
                                        )
                                    }

                                    if (isSelected) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = palette.accent,
                                            modifier = Modifier.align(Alignment.Center)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Tune,
                                                contentDescription = "Adjust filter",
                                                tint = Color.White,
                                                modifier = Modifier
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                                    .size(16.dp)
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(
                                                if (isSelected) palette.accent else Color.Black.copy(alpha = 0.62f)
                                            )
                                            .padding(vertical = 3.dp, horizontal = 4.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = preset.label,
                                            fontFamily = OutfitFontFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        // Apply to all pages action
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onApplyAllPages(selectedFilter, enhancement, darkness, shadowRemoval)
                                }
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                                .testTag("faza_doc_apply_all_pages")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoneAll,
                                contentDescription = null,
                                tint = palette.accentSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Apply to all pages",
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentSoft
                            )
                        }
                    }
                }

                // Bottom Editor Bar (Crop | Color | Rotate | Rearrange | ✓ Green Save)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    EditorBottomNavItem(
                        icon = Icons.Rounded.Crop,
                        label = "Crop",
                        selected = false,
                        onClick = { onOpenCrop(selectedFilter, enhancement, darkness, shadowRemoval, rotation) },
                        testTag = "faza_doc_editor_crop"
                    )
                    EditorBottomNavItem(
                        icon = Icons.Rounded.Filter,
                        label = "Color",
                        selected = true,
                        onClick = { showSlidersPanel = !showSlidersPanel },
                        testTag = "faza_doc_editor_color"
                    )
                    EditorBottomNavItem(
                        icon = Icons.Rounded.RotateRight,
                        label = "Rotate",
                        selected = false,
                        onClick = { rotation = (rotation + 90) % 360 },
                        testTag = "faza_doc_editor_rotate"
                    )
                    EditorBottomNavItem(
                        icon = Icons.Rounded.OpenWith,
                        label = "Rearrange",
                        selected = false,
                        onClick = { onOpenRearrange(selectedFilter, enhancement, darkness, shadowRemoval, rotation) },
                        testTag = "faza_doc_editor_rearrange"
                    )

                    // Rounded Cobalt Confirm Pill Button
                    Surface(
                        onClick = {
                            onApplySinglePage(selectedFilter, enhancement, darkness, shadowRemoval, rotation)
                            onDone()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accent,
                        modifier = Modifier
                            .size(width = 62.dp, height = 48.dp)
                            .testTag("faza_doc_editor_save")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Save page edits",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
        }
    }

    if (showRenameDialog) {
        var nameInput by remember(document.title) { mutableStateOf(document.title) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (nameInput.isNotBlank()) onRenameDoc(nameInput.trim())
                    showRenameDialog = false
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DocSliderRow(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        if (metrics.isLargeFont || metrics.isNarrowPhone) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = valueText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FazaDocStudioColors.CobaltBright
                    )
                }
                FazaSlider(
                    value = value,
                    onValueChange = onValueChange,
                    valueRange = 0f..1f,
                    activeTrackColor = FazaDocStudioColors.Cobalt,
                    thumbRingColor = FazaDocStudioColors.Cobalt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTag)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(min = 96.dp, max = 120.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = FazaDocStudioColors.CobaltBright,
                    modifier = Modifier.widthIn(min = 40.dp)
                )
                FazaSlider(
                    value = value,
                    onValueChange = onValueChange,
                    valueRange = 0f..1f,
                    activeTrackColor = FazaDocStudioColors.Cobalt,
                    thumbRingColor = FazaDocStudioColors.Cobalt,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(testTag)
                )
            }
        }
    }
}

@Composable
private fun EditorBottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val tint = if (selected) FazaDocStudioColors.CobaltBright else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .tabPopScale(selected = selected)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Full-Page Document Viewer Screen (Screenshot 8):
 * Pinch-to-zoom, PDF A4 preview mode, Reading mode, and bottom bar (Back | Edit | Edit All | Open PDF | Share | Save).
 */
@Composable
fun FazaDocPageViewerScreen(
    document: FazaDocItem,
    initialPageIndex: Int,
    onBack: () -> Unit,
    onEditPage: (Int) -> Unit,
    onEditAllPages: () -> Unit,
    onOpenPdf: () -> Unit,
    onShare: () -> Unit,
    onSave: () -> Unit
) {
    BackHandler { onBack() }

    val palette = rememberFazaDocPalette()
    val safeStart = initialPageIndex.coerceIn(0, (document.pages.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeStart, pageCount = { document.pages.size.coerceAtLeast(1) })
    var a4PreviewFrame by remember { mutableStateOf(false) }
    var readingMode by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(if (readingMode) Color(0xFFF6F1E6) else palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
    val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 880.dp)
    ) {
        // Top Viewer Overlay Controls (PDF Preview toggle | Page indicator | Reading Mode toggle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FazaDocHeaderIconPill(
                icon = Icons.Rounded.Preview,
                contentDescription = "A4 PDF frame preview",
                palette = palette,
                active = a4PreviewFrame,
                onClick = { a4PreviewFrame = !a4PreviewFrame },
                modifier = Modifier.testTag("faza_doc_viewer_a4_toggle")
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = palette.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, palette.hairlineStrong),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "${document.title}  ·  ${pagerState.currentPage + 1}/${document.pageCount}",
                    fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }

            FazaDocHeaderIconPill(
                icon = Icons.Rounded.MenuBook,
                contentDescription = "Reading mode",
                palette = palette,
                active = readingMode,
                onClick = { readingMode = !readingMode },
                modifier = Modifier.testTag("faza_doc_viewer_reading_toggle")
            )
        }

        // Swipeable Zoomable Page Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIdx ->
            val page = document.pages.getOrNull(pageIdx)
            var scale by remember(pageIdx) { mutableFloatStateOf(1f) }
            var offset by remember(pageIdx) { mutableStateOf(Offset.Zero) }
            var containerSize by remember { mutableStateOf(IntSize.Zero) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { containerSize = it }
                    .pointerInput(pageIdx) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.05f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.2f
                                }
                            }
                        )
                    }
                    .pointerInput(pageIdx, containerSize) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do {
                                val event = awaitPointerEvent()
                                val canceled = event.changes.any { it.isConsumed }
                                if (!canceled) {
                                    val pressedCount = event.changes.count { it.pressed }
                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val isPinching = pressedCount > 1 || abs(zoomChange - 1f) > 0.005f
                                    if (isPinching || scale > 1.02f) {
                                        val newScale = (scale * zoomChange).coerceIn(1f, 4f)
                                        val maxX = ((containerSize.width * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                        val maxY = ((containerSize.height * (newScale - 1f)) / 2f).coerceAtLeast(0f)
                                        scale = newScale
                                        offset = if (newScale > 1.02f) {
                                            Offset(
                                                x = (offset.x + panChange.x).coerceIn(-maxX, maxX),
                                                y = (offset.y + panChange.y).coerceIn(-maxY, maxY)
                                            )
                                        } else {
                                            Offset.Zero
                                        }
                                        event.changes.forEach { change ->
                                            if (change.positionChanged()) change.consume()
                                        }
                                    }
                                }
                            } while (event.changes.any { it.pressed })
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (page != null) {
                    val frameMod = if (a4PreviewFrame) {
                        Modifier
                            .fillMaxWidth(0.9f)
                            .background(Color.White, RoundedCornerShape(6.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                            .padding(14.dp)
                    } else {
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    }

                    Box(modifier = frameMod, contentAlignment = Alignment.Center) {
                        AsyncImage(
                            model = rememberDocFileImageRequest(page.processedPath, page.updatedAtMillis),
                            contentDescription = "Document page ${pageIdx + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )
                        if (a4PreviewFrame) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFE3F2FD),
                                border = BorderStroke(1.dp, Color(0xFF90CAF9)),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = "A4",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1565C0),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Exact Bottom Bar from Screenshot 8: Back | Edit | Edit All | Open PDF | Share | Save
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerBottomAction(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    label = "Back",
                    onClick = onBack,
                    testTag = "faza_doc_viewer_back"
                )
                ViewerBottomAction(
                    icon = Icons.Rounded.Edit,
                    label = "Edit",
                    onClick = { onEditPage(pagerState.currentPage) },
                    testTag = "faza_doc_viewer_edit"
                )
                ViewerBottomAction(
                    icon = Icons.Rounded.EditNote,
                    label = "Edit All",
                    onClick = onEditAllPages,
                    testTag = "faza_doc_viewer_edit_all"
                )
                ViewerBottomAction(
                    icon = Icons.Rounded.PictureAsPdf,
                    label = "Open PDF",
                    onClick = onOpenPdf,
                    testTag = "faza_doc_viewer_open_pdf"
                )
                ViewerBottomAction(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    onClick = onShare,
                    testTag = "faza_doc_viewer_share"
                )
                ViewerBottomAction(
                    icon = Icons.Rounded.Save,
                    label = "Save",
                    onClick = onSave,
                    testTag = "faza_doc_viewer_save"
                )
            }
        }
    }
    }
}

@Composable
private fun ViewerBottomAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
