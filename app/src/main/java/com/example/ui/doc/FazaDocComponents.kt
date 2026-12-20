package com.example.ui.doc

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AdaptiveSplitOrStack
import com.example.ui.components.AutoFitText
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily

@Composable
internal fun FazaDocHeaderIconPill(
    icon: ImageVector,
    contentDescription: String,
    palette: FazaDocPalette,
    tint: Color = palette.textPrimary,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (active) palette.accentContainer else palette.surface,
        border = BorderStroke(
            1.dp,
            if (active) palette.accent.copy(alpha = 0.55f) else palette.hairlineStrong
        ),
        shadowElevation = if (palette.isDark) 0.dp else 1.dp
    ) {
        IconButton(
            onClick = onClick,
            modifier = modifier.size(48.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (active) palette.accentSoft else tint,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
internal fun FazaDocQuickActionStrip(
    palette: FazaDocPalette,
    onScanDocument: () -> Unit,
    onScanIdCard: () -> Unit,
    onImportGallery: () -> Unit,
    onImportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        QuickActionTile(
            label = "Scan Doc",
            icon = Icons.Rounded.DocumentScanner,
            iconBg = palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f),
            iconTint = palette.accentSoft,
            palette = palette,
            onClick = onScanDocument
        )
        QuickActionTile(
            label = "ID Card",
            icon = Icons.Rounded.Badge,
            iconBg = palette.emerald.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
            iconTint = palette.emerald,
            palette = palette,
            onClick = onScanIdCard
        )
        QuickActionTile(
            label = "Gallery",
            icon = Icons.Rounded.PhotoLibrary,
            iconBg = palette.amber.copy(alpha = if (palette.isDark) 0.20f else 0.14f),
            iconTint = palette.amber,
            palette = palette,
            onClick = onImportGallery
        )
        QuickActionTile(
            label = "Import PDF",
            icon = Icons.Rounded.PictureAsPdf,
            iconBg = palette.danger.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
            iconTint = palette.danger,
            palette = palette,
            onClick = onImportPdf
        )
    }
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    palette: FazaDocPalette,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairline),
        shadowElevation = if (palette.isDark) 0.dp else 1.dp,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            AutoFitText(
                text = label,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = palette.textPrimary,
                minVisualSizeDp = 8.dp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FazaDocEmptyLibraryState(
    isSearchEmpty: Boolean,
    folderName: String,
    palette: FazaDocPalette,
    onClearSearch: () -> Unit,
    onScanClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onImportPdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairlineStrong),
        shadowElevation = if (palette.isDark) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val illustrationSize = if (metrics.isNarrowPhone) 108.dp else 132.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (metrics.isNarrowPhone) 16.dp else 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isSearchEmpty) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(palette.accentContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = palette.accentSoft,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                } else {
                    FazaDocScannerIllustration(
                        palette = palette,
                        modifier = Modifier.size(illustrationSize)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = when {
                        isSearchEmpty -> "No matching documents"
                        folderName != "All Documents" -> "Nothing in $folderName yet"
                        else -> "Your smart scanner is ready"
                    },
                    fontFamily = OutfitFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = when {
                        isSearchEmpty -> "Try a different keyword or scan a fresh document right now."
                        folderName != "All Documents" -> "Scan a new page or move existing documents into this folder."
                        else -> "Capture crisp 300 DPI PDFs, receipts, ID cards & notes with auto edge detection and studio filters."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (isSearchEmpty) {
                    Button(
                        onClick = onClearSearch,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                    ) {
                        AutoFitText(
                            text = "Clear Search",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            minVisualSizeDp = 8.5.dp
                        )
                    }
                } else {
                    // Primary Cobalt Scan CTA
                    Button(
                        onClick = onScanClick,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("faza_doc_banner_camera")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        AutoFitText(
                            text = "Scan Document",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            textAlign = TextAlign.Center,
                            minVisualSizeDp = 8.5.dp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Secondary Gallery & PDF Import Row (stacks cleanly when narrow + scaled font)
                    AdaptiveSplitOrStack(
                        shouldStack = metrics.shouldStackDenseControls || metrics.isExtraLargeFont,
                        spacing = 10.dp,
                        first = { mod ->
                            OutlinedButton(
                                onClick = onGalleryClick,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, palette.hairlineStrong),
                                modifier = mod
                                    .heightIn(min = 48.dp)
                                    .testTag("faza_doc_banner_gallery")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    tint = palette.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                AutoFitText(
                                    text = "Gallery",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    minVisualSizeDp = 8.dp
                                )
                            }
                        },
                        second = { mod ->
                            OutlinedButton(
                                onClick = onImportPdfClick,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, palette.hairlineStrong),
                                modifier = mod.heightIn(min = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PictureAsPdf,
                                    contentDescription = null,
                                    tint = palette.danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                AutoFitText(
                                    text = "Import PDF",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary,
                                    minVisualSizeDp = 8.dp
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Feature capability pills
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FeatureBadgePill(Icons.Rounded.CropFree, "Auto Crop", palette)
                        FeatureBadgePill(Icons.Rounded.PictureAsPdf, "300 DPI PDF", palette)
                        FeatureBadgePill(Icons.Rounded.AutoAwesome, "HD Filters", palette)
                    }
                }
            }
        }
    }
}

@Composable
private fun FeatureBadgePill(
    icon: ImageVector,
    label: String,
    palette: FazaDocPalette
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = palette.surfaceElevated,
        border = BorderStroke(1.dp, palette.hairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accentSoft,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = palette.textSecondary
            )
        }
    }
}

@Composable
private fun FazaDocScannerIllustration(
    palette: FazaDocPalette,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "empty_scan_beam")
    val beamProgress by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beam_y"
    )

    val pageFill = if (palette.isDark) Color(0xFF1D2536) else Color(0xFFFFFFFF)
    val pageBorder = if (palette.isDark) Color(0x38FFFFFF) else Color(0x260F172A)
    val lineTone = if (palette.isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val accent = palette.accent
    val accentSoft = palette.accentSoft

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        // Soft ambient cobalt halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    accent.copy(alpha = if (palette.isDark) 0.26f else 0.16f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = w * 0.52f
            ),
            radius = w * 0.52f,
            center = Offset(cx, cy)
        )

        // Back shadow document sheet
        val docW = w * 0.54f
        val docH = h * 0.68f
        val docLeft = (w - docW) / 2f
        val docTop = (h - docH) / 2f

        drawRoundRect(
            color = accent.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
            topLeft = Offset(docLeft + 7.dp.toPx(), docTop + 5.dp.toPx()),
            size = Size(docW, docH),
            cornerRadius = CornerRadius(12.dp.toPx())
        )

        // Primary foreground document card
        drawRoundRect(
            color = pageFill,
            topLeft = Offset(docLeft, docTop),
            size = Size(docW, docH),
            cornerRadius = CornerRadius(12.dp.toPx())
        )
        drawRoundRect(
            color = pageBorder,
            topLeft = Offset(docLeft, docTop),
            size = Size(docW, docH),
            cornerRadius = CornerRadius(12.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Document text skeleton lines
        val lineLeft = docLeft + 11.dp.toPx()
        val lineRight = docLeft + docW - 11.dp.toPx()
        val lineWidths = listOf(0.55f, 0.92f, 0.85f, 0.68f, 0.78f)
        lineWidths.forEachIndexed { idx, frac ->
            val y = docTop + 16.dp.toPx() + idx * 11.dp.toPx()
            val stroke = if (idx == 0) 4.dp.toPx() else 2.8.dp.toPx()
            val c = if (idx == 0) accentSoft.copy(alpha = 0.7f) else lineTone
            drawLine(
                color = c,
                start = Offset(lineLeft, y),
                end = Offset(lineLeft + (lineRight - lineLeft) * frac, y),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }

        // Animated laser scan glow + line
        val scanY = docTop + docH * beamProgress
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.25f), Color.Transparent),
                startY = scanY - 14.dp.toPx(),
                endY = scanY + 14.dp.toPx()
            ),
            topLeft = Offset(docLeft - 6.dp.toPx(), scanY - 14.dp.toPx()),
            size = Size(docW + 12.dp.toPx(), 28.dp.toPx())
        )
        drawLine(
            color = accentSoft,
            start = Offset(docLeft - 8.dp.toPx(), scanY),
            end = Offset(docLeft + docW + 8.dp.toPx(), scanY),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 4 Outer Cobalt Viewfinder Corner Brackets
        val bLeft = docLeft - 11.dp.toPx()
        val bTop = docTop - 10.dp.toPx()
        val bRight = docLeft + docW + 11.dp.toPx()
        val bBottom = docTop + docH + 10.dp.toPx()
        val arm = 14.dp.toPx()
        val rad = 6.dp.toPx()
        val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        val brackets = listOf(
            Path().apply {
                moveTo(bLeft, bTop + arm)
                lineTo(bLeft, bTop + rad)
                quadraticTo(bLeft, bTop, bLeft + rad, bTop)
                lineTo(bLeft + arm, bTop)
            },
            Path().apply {
                moveTo(bRight - arm, bTop)
                lineTo(bRight - rad, bTop)
                quadraticTo(bRight, bTop, bRight, bTop + rad)
                lineTo(bRight, bTop + arm)
            },
            Path().apply {
                moveTo(bLeft, bBottom - arm)
                lineTo(bLeft, bBottom - rad)
                quadraticTo(bLeft, bBottom, bLeft + rad, bBottom)
                lineTo(bLeft + arm, bBottom)
            },
            Path().apply {
                moveTo(bRight - arm, bBottom)
                lineTo(bRight - rad, bBottom)
                quadraticTo(bRight, bBottom, bRight, bBottom - rad)
                lineTo(bRight, bBottom - arm)
            }
        )
        brackets.forEach { path ->
            drawPath(path, accent, style = stroke)
        }
    }
}

@Composable
internal fun FazaDocDetailAddBar(
    palette: FazaDocPalette,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.hairlineStrong),
        shadowElevation = if (palette.isDark) 0.dp else 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
            val shouldStack = metrics.isNarrowPhone && metrics.isExtraLargeFont
            AdaptiveSplitOrStack(
                shouldStack = shouldStack,
                spacing = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                first = { mod ->
                    Button(
                        onClick = onCameraClick,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = Color.White
                        ),
                        modifier = mod
                            .heightIn(min = 48.dp)
                            .testTag("faza_doc_banner_camera")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Scan page with camera",
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        AutoFitText(
                            text = "Scan Page",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center,
                            minVisualSizeDp = 8.dp
                        )
                    }
                },
                second = { mod ->
                    OutlinedButton(
                        onClick = onGalleryClick,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, palette.hairlineStrong),
                        modifier = mod
                            .heightIn(min = 48.dp)
                            .testTag("faza_doc_banner_gallery")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Import page from gallery",
                            tint = palette.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(7.dp))
                        AutoFitText(
                            text = "Gallery",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = palette.textPrimary,
                            textAlign = TextAlign.Center,
                            minVisualSizeDp = 8.dp
                        )
                    }
                }
            )
        }
    }
}
