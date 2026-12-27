package com.example.extra.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.extra.engine.FormulaEvaluator
import com.example.extra.engine.PdfEngine
import com.example.extra.model.ConversionPreview
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExtraDocType
import com.example.extra.model.ExtraTool
import com.example.extra.model.ExtraUiState
import com.example.extra.model.PdfMargins
import com.example.extra.model.PdfOrientation
import com.example.extra.model.PdfPaperSize
import com.example.extra.model.PdfScaling
import com.example.extra.model.PhotoExportTarget
import com.example.extra.viewmodel.FazaExtraViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FazaExtraConvertersScreen(
    tool: ExtraTool,
    state: ExtraUiState,
    viewModel: FazaExtraViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraFile by remember { mutableStateOf<File?>(null) }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            when (tool) {
                ExtraTool.PDF_TO_EXCEL -> viewModel.convertPdfToExcel(uri)
                ExtraTool.PDF_TO_WORD -> viewModel.convertPdfToWord(uri)
                else -> Unit
            }
        }
    }

    val excelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importExcelForPdf(uri)
    }

    val wordPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.importAndConvertWordToPdf(uri)
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 15)
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addPhotoUris(uris)
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val file = pendingCameraFile
        if (ok && file != null) viewModel.addCapturedPhotoFile(file)
        pendingCameraFile = null
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val (file, uri) = viewModel.createCameraOutput()
            pendingCameraFile = file
            cameraLauncher.launch(uri)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("extra_converter_back")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to FAZA Extra")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tool.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "100% offline • Files stay on your device",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider()

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 840.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Tool-specific input section
                item(key = "converter_input") {
                    when (tool) {
                        ExtraTool.PDF_TO_EXCEL, ExtraTool.PDF_TO_WORD -> {
                            FileDropCard(
                                title = if (tool == ExtraTool.PDF_TO_EXCEL) {
                                    "Import PDF to Convert to Excel (.xlsx)"
                                } else {
                                    "Import PDF to Convert to Word (.docx)"
                                },
                                subtitle = if (tool == ExtraTool.PDF_TO_EXCEL) {
                                    "Extracts tables & structured rows. Scanned PDFs automatically use offline ML Kit OCR."
                                } else {
                                    "Preserves paragraphs, headings, tables & images. Scanned PDFs use offline OCR."
                                },
                                buttonLabel = if (state.importedSourceName != null) "Choose Another PDF" else "Select PDF File",
                                selectedFileName = state.importedSourceName,
                                onPick = { pdfPicker.launch(arrayOf("application/pdf")) }
                            )
                        }

                        ExtraTool.EXCEL_TO_PDF -> {
                            FileDropCard(
                                title = "Import Excel Spreadsheet (.xlsx / .xls)",
                                subtitle = "Select worksheets and customize orientation, paper size, margins & scaling.",
                                buttonLabel = if (state.pendingPdfWorkbook != null) "Change Excel File" else "Select Excel File",
                                selectedFileName = state.importedSourceName,
                                onPick = {
                                    excelPicker.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                            "application/vnd.ms-excel",
                                            "text/csv"
                                        )
                                    )
                                }
                            )
                        }

                        ExtraTool.WORD_TO_PDF -> {
                            FileDropCard(
                                title = "Import Word Document (.docx / .doc)",
                                subtitle = "Converts formatted text, headings, lists, tables, images, headers & footers into PDF.",
                                buttonLabel = if (state.importedSourceName != null) "Convert Another Word File" else "Select Word File",
                                selectedFileName = state.importedSourceName,
                                onPick = {
                                    wordPicker.launch(
                                        arrayOf(
                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                            "application/msword",
                                            "text/plain"
                                        )
                                    )
                                }
                            )
                        }

                        ExtraTool.PHOTO_TO_OFFICE -> {
                            PhotoOcrInputSection(
                                state = state,
                                onPickGallery = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onCaptureCamera = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val (file, uri) = viewModel.createCameraOutput()
                                        pendingCameraFile = file
                                        cameraLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                onRemovePhoto = viewModel::removePhotoAt,
                                onTargetChange = viewModel::setPhotoExportTarget,
                                onConvert = viewModel::convertPhotosWithOcr,
                                onClear = viewModel::clearPhotos
                            )
                        }

                        ExtraTool.OFFICE_EDITOR -> Unit
                    }
                }

                // Excel to PDF customization options
                if (tool == ExtraTool.EXCEL_TO_PDF && state.pendingPdfWorkbook != null) {
                    item(key = "excel_pdf_options") {
                        ExcelPdfOptionsCard(
                            state = state,
                            viewModel = viewModel
                        )
                    }
                }

                // Conversion preview card
                val preview = state.preview
                if (preview != null) {
                    item(key = "converter_preview") {
                        ConversionPreviewCard(
                            preview = preview,
                            onDownload = {
                                preview.outputFilePath?.let { path ->
                                    viewModel.downloadAndShareFile(path, preview.targetType, shareAfter = false)
                                }
                            },
                            onShare = {
                                preview.outputFilePath?.let { path ->
                                    viewModel.downloadAndShareFile(path, preview.targetType, shareAfter = true)
                                }
                            },
                            onOpenEditor = {
                                when {
                                    preview.workbook != null -> viewModel.openPreviewWorkbookInEditor(preview.workbook, preview.outputFilePath)
                                    preview.wordDocument != null && preview.targetType == ExtraDocType.DOCX ->
                                        viewModel.openPreviewWordInEditor(preview.wordDocument, preview.outputFilePath)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FileDropCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    selectedFileName: String?,
    onPick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            if (!selectedFileName.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = selectedFileName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Button(
                onClick = onPick,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_pick_source_button")
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(buttonLabel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExcelPdfOptionsCard(
    state: ExtraUiState,
    viewModel: FazaExtraViewModel
) {
    val wb = state.pendingPdfWorkbook ?: return
    val opts = state.excelPdfOptions

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("PDF Page Setup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            Text("Select Worksheets", style = MaterialTheme.typography.labelLarge)
            Column {
                wb.sheets.forEachIndexed { idx, sheet ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Checkbox(
                            checked = idx in opts.selectedSheetIndices,
                            onCheckedChange = { checked ->
                                viewModel.updateExcelPdfOptions { cur ->
                                    val next = cur.selectedSheetIndices.toMutableSet()
                                    if (checked) next.add(idx) else next.remove(idx)
                                    cur.copy(selectedSheetIndices = next)
                                }
                            }
                        )
                        Text(sheet.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Text("Orientation", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfOrientation.entries.forEach { o ->
                    FilterChip(
                        selected = opts.orientation == o,
                        onClick = { viewModel.updateExcelPdfOptions { it.copy(orientation = o) } },
                        label = { Text(o.label) }
                    )
                }
            }

            Text("Paper Size", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfPaperSize.entries.forEach { ps ->
                    FilterChip(
                        selected = opts.paperSize == ps,
                        onClick = { viewModel.updateExcelPdfOptions { it.copy(paperSize = ps) } },
                        label = { Text(ps.label) }
                    )
                }
            }

            Text("Margins", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfMargins.entries.forEach { m ->
                    FilterChip(
                        selected = opts.margins == m,
                        onClick = { viewModel.updateExcelPdfOptions { it.copy(margins = m) } },
                        label = { Text(m.label) }
                    )
                }
            }

            Text("Scaling", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfScaling.entries.forEach { s ->
                    FilterChip(
                        selected = opts.scaling == s,
                        onClick = { viewModel.updateExcelPdfOptions { it.copy(scaling = s) } },
                        label = { Text(s.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Show cell gridlines", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = opts.includeGridLines,
                    onCheckedChange = { v -> viewModel.updateExcelPdfOptions { it.copy(includeGridLines = v) } }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Header & page numbers", style = MaterialTheme.typography.bodyMedium)
                Switch(
                    checked = opts.includeHeaderFooter,
                    onCheckedChange = { v -> viewModel.updateExcelPdfOptions { it.copy(includeHeaderFooter = v) } }
                )
            }

            Button(
                onClick = viewModel::generatePdfFromLoadedExcel,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("extra_generate_excel_pdf_button")
            ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Convert to PDF")
            }
        }
    }
}

@Composable
private fun PhotoOcrInputSection(
    state: ExtraUiState,
    onPickGallery: () -> Unit,
    onCaptureCamera: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onTargetChange: (PhotoExportTarget) -> Unit,
    onConvert: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Photo / Scan to Excel or Word",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Upload one or more photos (JPG/PNG) or capture with your camera. ML Kit extracts tables & text completely offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                PhotoExportTarget.entries.forEachIndexed { idx, target ->
                    SegmentedButton(
                        selected = state.photoExportTarget == target,
                        onClick = { onTargetChange(target) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = PhotoExportTarget.entries.size),
                        modifier = Modifier.testTag("extra_photo_target_${target.name.lowercase()}")
                    ) {
                        Text(target.label)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onPickGallery,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_photo_gallery_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
                OutlinedButton(
                    onClick = onCaptureCamera,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_photo_camera_button")
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Camera")
                }
            }

            if (state.importedPhotoPaths.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${state.importedPhotoPaths.size} photo(s) selected",
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedButton(onClick = onClear) {
                        Text("Clear")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.importedPhotoPaths) { path ->
                        Box(modifier = Modifier.size(96.dp)) {
                            AsyncImage(
                                model = File(path),
                                contentDescription = "Selected scan image",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            )
                            IconButton(
                                onClick = { onRemovePhoto(path) },
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Remove photo",
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onConvert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("extra_run_ocr_button")
                ) {
                    Text("Extract & Convert to ${state.photoExportTarget.label}")
                }
            }
        }
    }
}

@Composable
private fun ConversionPreviewCard(
    preview: ConversionPreview,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onOpenEditor: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${preview.title}.${preview.targetType.extension}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (preview.infoNote.isNotBlank()) {
                        Text(
                            text = preview.infoNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Preview body
            when {
                preview.workbook != null -> {
                    val sheet = preview.workbook.sheets.firstOrNull()
                    if (sheet != null) {
                        val rowCount = (sheet.maxRow + 1).coerceIn(1, 12)
                        val colCount = (sheet.maxCol + 1).coerceIn(1, 8)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .horizontalScroll(rememberScrollState())
                        ) {
                            for (r in 0 until rowCount) {
                                Row {
                                    for (c in 0 until colCount) {
                                        val txt = FormulaEvaluator.displayValue(sheet, r, c)
                                        Box(
                                            modifier = Modifier
                                                .width(104.dp)
                                                .background(
                                                    if (r == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                    else MaterialTheme.colorScheme.surface
                                                )
                                                .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = txt,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                preview.wordDocument != null && preview.targetType == ExtraDocType.DOCX -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        preview.wordDocument.blocks.take(10).forEach { block ->
                            when (block.type) {
                                DocBlockType.TABLE -> {
                                    Text(
                                        text = "[Table: ${block.tableRows.size} rows]",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                DocBlockType.IMAGE -> {
                                    Text(
                                        text = "[Embedded Image${if (block.imageCaption.isNotBlank()) ": ${block.imageCaption}" else ""}]",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                DocBlockType.HEADING_1, DocBlockType.HEADING_2, DocBlockType.HEADING_3 -> {
                                    Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                else -> {
                                    Text(
                                        text = if (block.type == DocBlockType.BULLET) "• ${block.text}" else block.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                preview.targetType == ExtraDocType.PDF && !preview.outputFilePath.isNullOrBlank() -> {
                    PdfPagesPreviewRow(pdfPath = preview.outputFilePath)
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onDownload,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_preview_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Download")
                }
                FilledTonalButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("extra_preview_share_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            }

            if (preview.workbook != null || (preview.wordDocument != null && preview.targetType == ExtraDocType.DOCX)) {
                OutlinedButton(
                    onClick = onOpenEditor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("extra_preview_edit_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Open in Editor")
                }
            }
        }
    }
}

@Composable
private fun PdfPagesPreviewRow(pdfPath: String) {
    var bitmaps by remember(pdfPath) { mutableStateOf<List<Bitmap>>(emptyList()) }
    LaunchedEffect(pdfPath) {
        val loaded = withContext(Dispatchers.IO) {
            PdfEngine.renderPdfPreviewPages(File(pdfPath), maxPages = 6, maxWidthPx = 640)
        }
        bitmaps = loaded
    }

    if (bitmaps.isNotEmpty()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(bitmaps) { bmp ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    tonalElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "PDF page preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .height(220.dp)
                            .padding(2.dp)
                    )
                }
            }
        }
    }
}
