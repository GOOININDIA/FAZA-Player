package com.example.ui.doc

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Filter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.example.ui.components.FazaSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.doc.DocExportFormat
import com.example.doc.DocQualityLevel
import com.example.doc.DocShareOptions
import com.example.doc.DocSortOption
import com.example.doc.DocViewMode
import com.example.doc.FazaDocImageEngine
import com.example.doc.FazaDocItem
import com.example.doc.formatDocSize
import com.example.doc.formatRelativeDocTime
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.ui.components.tabPopScale
import com.example.ui.theme.OutfitFontFamily
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val DocAccentBlue = Color(0xFF2563EB)
private val DocPdfRed = Color(0xFFEF4444)
private val DocShareOrange = Color(0xFFF59E0B)
private val DocCompressGreen = Color(0xFF22C55E)
private val DocSaveAmber = Color(0xFFEAB308)

@Composable
internal fun rememberDocFileImageRequest(filePath: String, cacheVersion: Long): ImageRequest {
    val context = LocalContext.current
    return remember(filePath, cacheVersion) {
        val cacheKey = "${filePath}_$cacheVersion"
        ImageRequest.Builder(context)
            .data(File(filePath))
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .build()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FazaDocActionSheet(
    document: FazaDocItem,
    folders: List<String>,
    currentSort: DocSortOption,
    currentViewMode: DocViewMode,
    onDismiss: () -> Unit,
    onRenameClick: () -> Unit,
    onPdfJpgClick: () -> Unit,
    onShareClick: () -> Unit,
    onSendEmailClick: () -> Unit,
    onCompressClick: () -> Unit,
    onSaveToGalleryClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onImportGallery: () -> Unit,
    onImportPdf: () -> Unit,
    onScanCamera: () -> Unit,
    onEditPage: () -> Unit,
    onEditAllPages: () -> Unit,
    onCropPage: () -> Unit,
    onRotatePage: () -> Unit,
    onRearrangePages: () -> Unit,
    onCopyDoc: () -> Unit,
    onMoveToFolder: (String) -> Unit,
    onCreateNewFolder: () -> Unit,
    onSaveToCloud: () -> Unit,
    onSelectSort: (DocSortOption) -> Unit,
    onSelectViewMode: (DocViewMode) -> Unit,
    onShowInfo: () -> Unit,
    onExportZip: () -> Unit,
    onExportLongImage: () -> Unit
) {
    val palette = rememberFazaDocPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var expandedSection by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.hairlineStrong)
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp)
        ) {
            // Header with circular thumb + title + rename pencil + stats
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.size(56.dp)
                ) {
                    val coverPath = document.coverPath
                    if (coverPath != null) {
                        AsyncImage(
                            model = rememberDocFileImageRequest(coverPath, document.updatedAtMillis),
                            contentDescription = document.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                tint = DocAccentBlue
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = document.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            onClick = {
                                onDismiss()
                                onRenameClick()
                            },
                            shape = CircleShape,
                            color = DocAccentBlue.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, DocAccentBlue),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .testTag("faza_doc_action_rename")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Rename document",
                                    tint = DocAccentBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val fileWord = if (document.pageCount == 1) "File" else "Files"
                    Text(
                        text = "${document.pageCount} $fileWord  |  ${formatDocSize(document.totalSizeBytes)}  |  ${formatRelativeDocTime(document.updatedAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // 2x3 Quick Actions Grid (PDF/JPG, Share, Send to Email, Compress, Save to Gallery, Delete)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionCircle(
                        label = "PDF / JPG",
                        icon = Icons.Rounded.PictureAsPdf,
                        tint = DocPdfRed,
                        testTag = "faza_doc_quick_pdf_jpg",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onPdfJpgClick()
                        }
                    )
                    QuickActionCircle(
                        label = "Share",
                        icon = Icons.Rounded.Share,
                        tint = DocShareOrange,
                        testTag = "faza_doc_quick_share",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onShareClick()
                        }
                    )
                    QuickActionCircle(
                        label = "Send to Email",
                        icon = Icons.Rounded.Email,
                        tint = DocAccentBlue,
                        testTag = "faza_doc_quick_email",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onSendEmailClick()
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionCircle(
                        label = "Compress",
                        icon = Icons.Rounded.Compress,
                        tint = DocCompressGreen,
                        testTag = "faza_doc_quick_compress",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onCompressClick()
                        }
                    )
                    QuickActionCircle(
                        label = "Save to Gallery",
                        icon = Icons.Rounded.Save,
                        tint = DocSaveAmber,
                        testTag = "faza_doc_quick_gallery",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onSaveToGalleryClick()
                        }
                    )
                    QuickActionCircle(
                        label = "Delete",
                        icon = Icons.Rounded.Delete,
                        tint = DocPdfRed,
                        testTag = "faza_doc_quick_delete",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            onDismiss()
                            onDeleteClick()
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // Expandable Row: Import
            ActionSheetExpandableRow(
                icon = Icons.Rounded.Input,
                title = "Import",
                expanded = expandedSection == "import",
                hasDropdown = true,
                testTag = "faza_doc_row_import",
                onClick = { expandedSection = if (expandedSection == "import") null else "import" }
            )
            AnimatedVisibility(
                visible = expandedSection == "import",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    SubActionItem(Icons.Rounded.PhotoLibrary, "Import from Gallery") {
                        onDismiss(); onImportGallery()
                    }
                    SubActionItem(Icons.Rounded.PictureAsPdf, "Import PDF File") {
                        onDismiss(); onImportPdf()
                    }
                    SubActionItem(Icons.Rounded.CameraAlt, "Scan New Page with Camera") {
                        onDismiss(); onScanCamera()
                    }
                }
            }

            // Expandable Row: Edit
            ActionSheetExpandableRow(
                icon = Icons.Rounded.EditNote,
                title = "Edit",
                expanded = expandedSection == "edit",
                hasDropdown = true,
                testTag = "faza_doc_row_edit",
                onClick = { expandedSection = if (expandedSection == "edit") null else "edit" }
            )
            AnimatedVisibility(
                visible = expandedSection == "edit",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    SubActionItem(Icons.Rounded.Filter, "Edit Page (Filters & Sliders)") {
                        onDismiss(); onEditPage()
                    }
                    SubActionItem(Icons.Rounded.EditNote, "Edit All Pages") {
                        onDismiss(); onEditAllPages()
                    }
                    SubActionItem(Icons.Rounded.Crop, "Crop & Adjust Borders") {
                        onDismiss(); onCropPage()
                    }
                    SubActionItem(Icons.Rounded.RotateRight, "Rotate Page 90°") {
                        onDismiss(); onRotatePage()
                    }
                    SubActionItem(Icons.Rounded.OpenWith, "Rearrange Pages") {
                        onDismiss(); onRearrangePages()
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // Direct Row: Copy
            ActionSheetExpandableRow(
                icon = Icons.Rounded.ContentCopy,
                title = "Copy",
                expanded = false,
                hasDropdown = false,
                testTag = "faza_doc_row_copy",
                onClick = {
                    onDismiss()
                    onCopyDoc()
                }
            )

            // Expandable Row: Move
            ActionSheetExpandableRow(
                icon = Icons.Rounded.DriveFileMove,
                title = "Move",
                subtitle = document.folderName,
                expanded = expandedSection == "move",
                hasDropdown = true,
                testTag = "faza_doc_row_move",
                onClick = { expandedSection = if (expandedSection == "move") null else "move" }
            )
            AnimatedVisibility(
                visible = expandedSection == "move",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    folders.forEach { folder ->
                        SubActionItem(
                            icon = Icons.Rounded.Folder,
                            label = folder,
                            selected = document.folderName == folder
                        ) {
                            onDismiss()
                            onMoveToFolder(folder)
                        }
                    }
                    SubActionItem(Icons.Rounded.CreateNewFolder, "Create New Folder...") {
                        onDismiss()
                        onCreateNewFolder()
                    }
                }
            }

            // Direct Row: Save to Cloud
            ActionSheetExpandableRow(
                icon = Icons.Rounded.CloudUpload,
                title = "Save to Cloud",
                subtitle = "Drive / Device PDF",
                expanded = false,
                hasDropdown = false,
                testTag = "faza_doc_row_cloud",
                onClick = {
                    onDismiss()
                    onSaveToCloud()
                }
            )

            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 20.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            // Expandable Row: Sort By
            ActionSheetExpandableRow(
                icon = Icons.Rounded.Sort,
                title = "Sort By",
                subtitle = currentSort.label,
                expanded = expandedSection == "sort",
                hasDropdown = true,
                testTag = "faza_doc_row_sort",
                onClick = { expandedSection = if (expandedSection == "sort") null else "sort" }
            )
            AnimatedVisibility(
                visible = expandedSection == "sort",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    DocSortOption.entries.forEach { opt ->
                        SubActionItem(
                            icon = Icons.Rounded.Sort,
                            label = opt.label,
                            selected = currentSort == opt
                        ) {
                            onSelectSort(opt)
                            expandedSection = null
                        }
                    }
                }
            }

            // Expandable Row: View Mode
            ActionSheetExpandableRow(
                icon = Icons.Rounded.Visibility,
                title = "View Mode",
                subtitle = currentViewMode.label,
                expanded = expandedSection == "view",
                hasDropdown = true,
                testTag = "faza_doc_row_view_mode",
                onClick = { expandedSection = if (expandedSection == "view") null else "view" }
            )
            AnimatedVisibility(
                visible = expandedSection == "view",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    DocViewMode.entries.forEach { mode ->
                        SubActionItem(
                            icon = Icons.Rounded.ViewAgenda,
                            label = mode.label,
                            selected = currentViewMode == mode
                        ) {
                            onSelectViewMode(mode)
                            expandedSection = null
                        }
                    }
                }
            }

            // Expandable Row: More
            ActionSheetExpandableRow(
                icon = Icons.Rounded.MoreVert,
                title = "More",
                expanded = expandedSection == "more",
                hasDropdown = true,
                testTag = "faza_doc_row_more",
                onClick = { expandedSection = if (expandedSection == "more") null else "more" }
            )
            AnimatedVisibility(
                visible = expandedSection == "more",
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                SubActionColumn {
                    SubActionItem(Icons.Rounded.Edit, "Rename Document") {
                        onDismiss(); onRenameClick()
                    }
                    SubActionItem(Icons.Rounded.Info, "Document Details") {
                        onDismiss(); onShowInfo()
                    }
                    SubActionItem(Icons.Rounded.FolderZip, "Export ZIP Archive") {
                        onDismiss(); onExportZip()
                    }
                    SubActionItem(Icons.Rounded.Image, "Export Long Image") {
                        onDismiss(); onExportLongImage()
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun QuickActionCircle(
    label: String,
    icon: ImageVector,
    tint: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
            modifier = Modifier.size(54.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionSheetExpandableRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    expanded: Boolean,
    hasDropdown: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(23.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (hasDropdown) {
            Icon(
                imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SubActionColumn(content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SubActionItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) DocAccentBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) DocAccentBlue else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Selected",
                tint = DocAccentBlue,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FazaDocShareSheet(
    document: FazaDocItem,
    initialOptions: DocShareOptions,
    onDismiss: () -> Unit,
    onRenameClick: () -> Unit,
    onOpenCompress: (DocShareOptions) -> Unit,
    onShare: (DocShareOptions) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var options by remember(document.id, initialOptions) { mutableStateOf(initialOptions) }
    var showPasswordText by remember { mutableStateOf(false) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    val estimatedSize = remember(document.pages, options.qualityLevel, options.highCompression) {
        FazaDocImageEngine.estimateCompressedSize(
            pages = document.pages,
            qualityLevel = options.qualityLevel,
            highCompression = options.highCompression
        )
    }

    val palette = rememberFazaDocPalette()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .size(width = 38.dp, height = 4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.hairlineStrong)
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding()
                .imePadding(),
            contentAlignment = Alignment.TopCenter
        ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 18.dp)
        ) {
            // Header: circular thumb + title + blue rename pencil
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.size(54.dp)
                ) {
                    val coverPath = document.coverPath
                    if (coverPath != null) {
                        AsyncImage(
                            model = rememberDocFileImageRequest(coverPath, document.updatedAtMillis),
                            contentDescription = document.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Surface(
                    onClick = onRenameClick,
                    shape = CircleShape,
                    color = DocAccentBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, DocAccentBlue),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Rename",
                            tint = DocAccentBlue,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            // [ PDF ]  [ IMAGE (JPG) ] segmented toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FormatToggleCard(
                    label = "PDF",
                    selected = options.format == DocExportFormat.PDF,
                    modifier = Modifier.weight(1f).testTag("faza_doc_share_fmt_pdf"),
                    onClick = {
                        options = options.copy(
                            format = DocExportFormat.PDF,
                            createLongImage = false
                        )
                    }
                )
                FormatToggleCard(
                    label = "IMAGE (JPG)",
                    selected = options.format == DocExportFormat.IMAGE_JPG,
                    modifier = Modifier.weight(1f).testTag("faza_doc_share_fmt_jpg"),
                    onClick = {
                        options = options.copy(
                            format = DocExportFormat.IMAGE_JPG,
                            passwordProtected = false
                        )
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option Toggles matching Screenshot 4
            ShareOptionToggleRow(
                title = "Enable Password Protection",
                subtitle = if (options.format == DocExportFormat.IMAGE_JPG) "Available for PDF format" else null,
                checked = options.passwordProtected && options.format == DocExportFormat.PDF,
                enabled = options.format == DocExportFormat.PDF,
                testTag = "faza_doc_share_password_switch",
                onCheckedChange = { enabled ->
                    passwordError = null
                    options = options.copy(passwordProtected = enabled)
                }
            )

            AnimatedVisibility(visible = options.passwordProtected && options.format == DocExportFormat.PDF) {
                OutlinedTextField(
                    value = options.password,
                    onValueChange = {
                        passwordError = null
                        options = options.copy(password = it)
                    },
                    label = { Text("PDF Password") },
                    singleLine = true,
                    isError = passwordError != null,
                    supportingText = passwordError?.let { err -> { Text(err) } },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPasswordText = !showPasswordText }) {
                            Icon(
                                imageVector = if (showPasswordText) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showPasswordText) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (showPasswordText) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .testTag("faza_doc_share_password_input")
                )
            }

            ShareOptionToggleRow(
                title = "Searchable PDF with OCR Text",
                subtitle = if (options.format == DocExportFormat.IMAGE_JPG) "Available for PDF format" else null,
                checked = options.searchableOcr && options.format == DocExportFormat.PDF,
                enabled = options.format == DocExportFormat.PDF,
                testTag = "faza_doc_share_ocr_switch",
                onCheckedChange = { options = options.copy(searchableOcr = it) }
            )

            ShareOptionToggleRow(
                title = "Create Long Image",
                subtitle = if (options.createLongImage) "Stitches all pages into one tall JPG" else null,
                checked = options.createLongImage,
                enabled = true,
                testTag = "faza_doc_share_long_image_switch",
                onCheckedChange = { enabled ->
                    options = options.copy(
                        createLongImage = enabled,
                        format = if (enabled) DocExportFormat.IMAGE_JPG else options.format
                    )
                }
            )

            ShareOptionToggleRow(
                title = "Create ZIP File",
                subtitle = when {
                    options.createZip -> "Packages exported file(s) into a .zip archive"
                    options.format == DocExportFormat.IMAGE_JPG && !options.createLongImage && document.pages.size > 1 ->
                        "Shares ${document.pages.size} separate .jpg images"
                    options.format == DocExportFormat.IMAGE_JPG ->
                        "Shares directly as .jpg"
                    else -> null
                },
                checked = options.createZip,
                enabled = true,
                testTag = "faza_doc_share_zip_switch",
                onCheckedChange = { options = options.copy(createZip = it) }
            )

            // Size + Compress Now link
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Size ${formatDocSize(estimatedSize)}  -  ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Compress Now",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = DocAccentBlue,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenCompress(options) }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("faza_doc_share_compress_now")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            // CANCEL | SHARE footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("faza_doc_share_cancel")
                ) {
                    Text(
                        "CANCEL",
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = {
                        if (options.passwordProtected && options.format == DocExportFormat.PDF && options.password.isBlank()) {
                            passwordError = "Enter a password to protect this PDF"
                            return@Button
                        }
                        onShare(options)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = DocAccentBlue, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("faza_doc_share_confirm")
                ) {
                    Text(
                        "SHARE",
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun FormatToggleCard(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) DocAccentBlue else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (selected) 0.dp else 1.dp,
            color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .tabPopScale(selected)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ShareOptionToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

/**
 * Full-screen Compress overlay matching Screenshot 9:
 * A4 document page preview backdrop above the live Compress control card.
 */
@Composable
fun FazaDocCompressDialog(
    document: FazaDocItem,
    initialQuality: DocQualityLevel,
    initialHighCompression: Boolean,
    onDismiss: () -> Unit,
    onApplyCompress: (DocQualityLevel, Boolean) -> Unit,
    onShareCompressed: (DocQualityLevel, Boolean) -> Unit
) {
    var highCompression by remember { mutableStateOf(initialHighCompression) }
    var sliderPosition by remember {
        mutableFloatStateOf(
            when (initialQuality) {
                DocQualityLevel.LOW -> 0f
                DocQualityLevel.MEDIUM -> 1f
                DocQualityLevel.HIGH -> 2f
            }
        )
    }

    val selectedQuality = when (sliderPosition.roundToInt()) {
        0 -> DocQualityLevel.LOW
        1 -> DocQualityLevel.MEDIUM
        else -> DocQualityLevel.HIGH
    }

    val estimatedSize = remember(document.pages, selectedQuality, highCompression) {
        FazaDocImageEngine.estimateCompressedSize(
            pages = document.pages,
            qualityLevel = selectedQuality,
            highCompression = highCompression
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xD910151C))
                .statusBarsPadding()
                .displayCutoutPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isCompactH = metrics.isCompactHeight
        val maxSheetHeight = if (isCompactH) maxHeight * 0.72f else Dp.Unspecified
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // A4 Preview Area above bottom sheet
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp, vertical = if (isCompactH) 8.dp else 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color.White,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .heightIn(max = if (isCompactH) 180.dp else 420.dp)
                        .aspectRatio(0.707f) // ISO A4 ratio
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        val coverPath = document.coverPath
                        if (coverPath != null) {
                            AsyncImage(
                                model = rememberDocFileImageRequest(coverPath, document.updatedAtMillis),
                                contentDescription = document.title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Black.copy(alpha = 0.65f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "A4 • ${selectedQuality.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Bottom Compress Card
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxSheetHeight)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = if (isCompactH) 12.dp else 18.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactH) 10.dp else 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Compress",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("faza_doc_compress_close")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close compress")
                        }
                    }

                    Text(
                        text = "Size : ${formatDocSize(estimatedSize)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = DocAccentBlue
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { highCompression = !highCompression },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text(
                                text = "High Compression",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "Reduces resolution & file size further for fast sharing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = highCompression,
                            onCheckedChange = { highCompression = it },
                            modifier = Modifier.testTag("faza_doc_high_compression_switch")
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "Document Quality",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        FazaSlider(
                            value = sliderPosition,
                            onValueChange = { sliderPosition = it },
                            valueRange = 0f..2f,
                            steps = 1,
                            activeTrackColor = DocAccentBlue,
                            thumbRingColor = DocAccentBlue,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("faza_doc_quality_slider")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            listOf("Low", "Medium", "High").forEachIndexed { idx, label ->
                                val isCurrent = sliderPosition.roundToInt() == idx
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) DocAccentBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onApplyCompress(selectedQuality, highCompression) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("faza_doc_compress_apply")
                        ) {
                            Text("Apply", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onShareCompressed(selectedQuality, highCompression) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DocAccentBlue, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("faza_doc_compress_share")
                        ) {
                            Text("Share", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FazaDocRearrangeSheet(
    document: FazaDocItem,
    onDismiss: () -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onRotatePage: (Int) -> Unit,
    onDeletePage: (Int) -> Unit
) {
    val palette = rememberFazaDocPalette()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = palette.surface
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .displayCutoutPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val isCompactList = metrics.isCompactHeight
        val narrowActions = metrics.isNarrowPhone || metrics.isLargeFont
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .navigationBarsPadding()
                .padding(horizontal = metrics.horizontalPadding)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "Rearrange Pages",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${document.pageCount} page(s) in ${document.title}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        softWrap = true,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = if (isCompactList) 220.dp else 420.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                itemsIndexed(document.pages, key = { _, p -> p.id }) { idx, page ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = rememberDocFileImageRequest(page.processedPath, page.updatedAtMillis),
                                    contentDescription = "Page ${idx + 1}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Page ${idx + 1}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${page.filter.label} • ${formatDocSize(page.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!narrowActions) {
                                    IconButton(
                                        onClick = { if (idx > 0) onMovePage(idx, idx - 1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move page up")
                                    }
                                    IconButton(
                                        onClick = { if (idx < document.pages.lastIndex) onMovePage(idx, idx + 1) },
                                        enabled = idx < document.pages.lastIndex,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move page down")
                                    }
                                    IconButton(
                                        onClick = { onRotatePage(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate page")
                                    }
                                    IconButton(
                                        onClick = { onDeletePage(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete page",
                                            tint = DocPdfRed
                                        )
                                    }
                                }
                            }
                            if (narrowActions) {
                                FlowRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { if (idx > 0) onMovePage(idx, idx - 1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move page up")
                                    }
                                    IconButton(
                                        onClick = { if (idx < document.pages.lastIndex) onMovePage(idx, idx + 1) },
                                        enabled = idx < document.pages.lastIndex,
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move page down")
                                    }
                                    IconButton(
                                        onClick = { onRotatePage(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.RotateRight, contentDescription = "Rotate page")
                                    }
                                    IconButton(
                                        onClick = { onDeletePage(idx) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = "Delete page",
                                            tint = DocPdfRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
fun FazaDocRenameDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = rememberFazaDocPalette()
    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Rename Document", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
        text = {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding()
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    singleLine = true,
                    label = { Text("Document Name") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faza_doc_rename_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = title.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun FazaDocNewFolderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val palette = rememberFazaDocPalette()
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("New Folder", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
        text = {
            Box(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding()
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    singleLine = true,
                    label = { Text("Folder Name") },
                    placeholder = { Text("e.g. Receipts, Office, Tax") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("faza_doc_new_folder_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) onConfirm(trimmed)
                },
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Create", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}

@Composable
fun FazaDocInfoDialog(
    document: FazaDocItem,
    onDismiss: () -> Unit
) {
    val palette = rememberFazaDocPalette()
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Document Details", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InfoRow("Name", document.title)
                InfoRow("Folder", document.folderName)
                InfoRow("Pages", "${document.pageCount}")
                InfoRow("Total Size", formatDocSize(document.totalSizeBytes))
                InfoRow("Scan Mode", document.scanMode.label)
                InfoRow("Created", dateFmt.format(Date(document.createdAtMillis)))
                InfoRow("Modified", dateFmt.format(Date(document.updatedAtMillis)))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Close") }
        }
    )
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
fun FazaDocDeleteConfirmDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val palette = rememberFazaDocPalette()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
        text = {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(message)
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Delete", color = DocPdfRed, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp)
            ) { Text("Cancel") }
        }
    )
}
