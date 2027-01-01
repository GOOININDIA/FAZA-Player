package com.example.ui.doc

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Filter
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewList
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.rememberAdaptiveMetrics
import com.example.doc.DocExportFormat
import com.example.doc.DocScanMode
import com.example.doc.DocShareOptions
import com.example.doc.DocSortOption
import com.example.doc.DocViewMode
import com.example.doc.FazaDocItem
import com.example.doc.FazaDocPage
import com.example.doc.FazaDocPdfExporter
import com.example.doc.FazaDocRoute
import com.example.doc.FazaDocViewModel
import com.example.doc.formatDocSize
import com.example.doc.formatRelativeDocTime
import com.example.ui.components.FreshSelectionActionBar
import com.example.ui.components.FreshSelectionTopBar
import com.example.ui.components.MultiSelectMediaHelper
import com.example.ui.components.ScreenPopUpContent
import com.example.ui.components.SelectionBarAction
import com.example.ui.components.SelectionCheckBadge
import com.example.ui.components.tabPopScale
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OutfitFontFamily
import java.io.File

@Composable
fun FazaDocScreen(
    viewModel: FazaDocViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = rememberFazaDocPalette()

    // Active sheets & dialog states
    var actionSheetDocId by remember { mutableStateOf<String?>(null) }
    var shareSheetDocId by remember { mutableStateOf<String?>(null) }
    var shareOptionsState by remember { mutableStateOf(DocShareOptions()) }
    var compressDocId by remember { mutableStateOf<String?>(null) }
    var rearrangeDocId by remember { mutableStateOf<String?>(null) }
    var renameDocId by remember { mutableStateOf<String?>(null) }
    var infoDocId by remember { mutableStateOf<String?>(null) }
    var deleteDocId by remember { mutableStateOf<String?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var moveDocAfterFolderCreate by remember { mutableStateOf<String?>(null) }

    // Pending target docId for imports / SAF exports
    var pendingImportAppendDocId by remember { mutableStateOf<String?>(null) }
    var pendingCloudExportDocId by remember { mutableStateOf<String?>(null) }

    // Zero-permission Photo Picker for importing gallery images
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importImagesFromUris(uris, appendToDocId = pendingImportAppendDocId)
        }
        pendingImportAppendDocId = null
    }

    // SAF OpenDocument for importing PDFs
    val pdfImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importPdfFromUri(uri, appendToDocId = pendingImportAppendDocId)
        }
        pendingImportAppendDocId = null
    }

    // SAF CreateDocument for Save to Cloud / Storage
    val cloudExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val docId = pendingCloudExportDocId
        if (uri != null && docId != null) {
            viewModel.exportPdfToExternalUri(docId, uri)
        }
        pendingCloudExportDocId = null
    }

    fun launchGalleryImport(appendToDocId: String?) {
        pendingImportAppendDocId = appendToDocId
        runCatching {
            galleryPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }.onFailure {
            Toast.makeText(context, "Unable to open photo picker", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchPdfImport(appendToDocId: String?) {
        pendingImportAppendDocId = appendToDocId
        runCatching {
            pdfImportLauncher.launch(arrayOf("application/pdf"))
        }.onFailure {
            Toast.makeText(context, "Unable to open PDF picker", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchCloudSave(doc: FazaDocItem) {
        pendingCloudExportDocId = doc.id
        val fileName = "${FazaDocPdfExporter.sanitizeFileName(doc.title)}.pdf"
        runCatching {
            cloudExportLauncher.launch(fileName)
        }.onFailure {
            pendingCloudExportDocId = null
            Toast.makeText(context, "Unable to open file save dialog", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(uiState.statusToast) {
        uiState.statusToast?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToast()
        }
    }

    BackHandler(enabled = uiState.activeRoute == FazaDocRoute.LIBRARY) {
        onBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        ScreenPopUpContent(
            targetState = uiState.activeRoute,
            modifier = Modifier.fillMaxSize(),
            label = "faza_doc_route_pop"
        ) { route ->
            when (route) {
                FazaDocRoute.LIBRARY -> {
                    FazaDocLibraryHome(
                        documents = uiState.documents,
                        folders = uiState.folders,
                        selectedFolder = uiState.selectedFolder,
                        searchQuery = uiState.searchQuery,
                        sortOption = uiState.sortOption,
                        viewMode = uiState.viewMode,
                        palette = palette,
                        onBack = onBack,
                        onSearchQueryChange = viewModel::setSearchQuery,
                        onSelectFolder = viewModel::setSelectedFolder,
                        onSelectSort = viewModel::setSortOption,
                        onSelectViewMode = viewModel::setViewMode,
                        onCreateFolderClick = {
                            moveDocAfterFolderCreate = null
                            showNewFolderDialog = true
                        },
                        onOpenDoc = { viewModel.openDocument(it.id) },
                        onOpenDocPdf = { doc ->
                            viewModel.exportAndRun(doc.id, DocShareOptions(format = DocExportFormat.PDF)) { file, _ ->
                                FazaDocPdfExporter.launchOpenPdfViewer(context, file)
                            }
                        },
                        onOpenDocActions = { doc -> actionSheetDocId = doc.id },
                        onOpenCamera = { viewModel.openCameraScanner(appendToDocId = null) },
                        onOpenCameraWithMode = { mode ->
                            viewModel.setScanMode(mode)
                            viewModel.openCameraScanner(appendToDocId = null)
                        },
                        onImportGallery = { launchGalleryImport(appendToDocId = null) },
                        onImportPdf = { launchPdfImport(appendToDocId = null) },
                        onBatchMoveDocs = { ids, folder -> viewModel.moveDocumentsToFolder(ids, folder) },
                        onBatchShareDocs = { ids ->
                            viewModel.exportMultipleDocumentsToPdf(ids) { files ->
                                MultiSelectMediaHelper.shareFiles(
                                    context = context,
                                    files = files,
                                    mimeType = "application/pdf",
                                    chooserTitle = "Share Documents"
                                )
                            }
                        },
                        onBatchSaveGallery = { ids -> viewModel.saveDocumentsToGallery(ids) },
                        onBatchDeleteDocs = { ids -> viewModel.deleteDocuments(ids) }
                    )
                }

                FazaDocRoute.DOC_DETAIL -> {
                    val doc = uiState.activeDocument
                    if (doc == null) {
                        LaunchedEffect(Unit) { viewModel.openLibrary() }
                    } else {
                        FazaDocDetailScreen(
                            document = doc,
                            palette = palette,
                            onBack = viewModel::openLibrary,
                            onRenameClick = { renameDocId = doc.id },
                            onOpenPdf = {
                                viewModel.exportAndRun(doc.id, DocShareOptions(format = DocExportFormat.PDF)) { file, _ ->
                                    FazaDocPdfExporter.launchOpenPdfViewer(context, file)
                                }
                            },
                            onOpenDocActions = { actionSheetDocId = doc.id },
                            onOpenPageViewer = { pageIdx -> viewModel.openPageViewer(doc.id, pageIdx) },
                            onEditPage = { pageIdx -> viewModel.openPageEditor(doc.id, pageIdx) },
                            onCropPage = { pageIdx -> viewModel.openCropForExistingPage(doc.id, pageIdx) },
                            onRotatePage = { pageIdx -> viewModel.rotatePage(doc.id, pageIdx) },
                            onRearrangePages = { rearrangeDocId = doc.id },
                            onDeletePage = { pageIdx -> viewModel.deletePage(doc.id, pageIdx) },
                            onRotateSelectedPages = { pageIds -> viewModel.rotatePages(doc.id, pageIds) },
                            onDeleteSelectedPages = { pageIds -> viewModel.deletePages(doc.id, pageIds) },
                            onScanCamera = { viewModel.openCameraScanner(appendToDocId = doc.id) },
                            onImportGallery = { launchGalleryImport(appendToDocId = doc.id) }
                        )
                    }
                }

                FazaDocRoute.CAMERA_SCAN -> {
                    FazaDocCameraScreen(
                        scanMode = uiState.scanMode,
                        showCropAfterCapture = uiState.showCropAfterCapture,
                        defaultFilter = uiState.defaultFilter,
                        onSelectScanMode = viewModel::setScanMode,
                        onSetShowCropAfterCapture = viewModel::setShowCropAfterCapture,
                        onSetDefaultFilter = viewModel::setDefaultFilter,
                        onPhotoCaptured = viewModel::onPhotoCaptured,
                        onImportGallery = { launchGalleryImport(appendToDocId = uiState.activeDocId) },
                        onBack = {
                            val activeDocId = uiState.activeDocId
                            if (activeDocId != null) {
                                viewModel.openDocument(activeDocId)
                            } else {
                                viewModel.openLibrary()
                            }
                        }
                    )
                }

                FazaDocRoute.CROP_ADJUST -> {
                    val rawPath = uiState.pendingCapturePath
                    if (rawPath == null) {
                        LaunchedEffect(Unit) { viewModel.openLibrary() }
                    } else {
                        FazaDocCropAdjustScreen(
                            rawImagePath = rawPath,
                            initialQuad = uiState.pendingCropQuad,
                            initialFilter = uiState.pendingFilter,
                            initialRotation = uiState.pendingRotation,
                            initialDocName = uiState.pendingCaptureDocName,
                            showCropAfterCapture = uiState.showCropAfterCapture,
                            onToggleShowCropAfterCapture = viewModel::setShowCropAfterCapture,
                            onUpdatePending = { q, f, r, n ->
                                viewModel.updatePendingCrop(quad = q, filter = f, rotation = r, docName = n)
                            },
                            onRetake = { viewModel.openCameraScanner(appendToDocId = uiState.activeDocId) },
                            onContinue = viewModel::confirmCropAndContinue
                        )
                    }
                }

                FazaDocRoute.PAGE_EDITOR -> {
                    val doc = uiState.activeDocument
                    if (doc == null) {
                        LaunchedEffect(Unit) { viewModel.openLibrary() }
                    } else {
                        val pageIdx = uiState.activePageIndex.coerceIn(0, (doc.pages.size - 1).coerceAtLeast(0))
                        val page = doc.pages.getOrNull(pageIdx)
                        FazaDocPageEditorScreen(
                            document = doc,
                            pageIndex = pageIdx,
                            onRenameDoc = { newTitle -> viewModel.renameDocument(doc.id, newTitle) },
                            onApplySinglePage = { filter, enhancement, darkness, shadow, rot ->
                                if (page != null) {
                                    viewModel.reprocessExistingPage(
                                        docId = doc.id,
                                        pageIndex = pageIdx,
                                        cropQuad = page.cropQuad,
                                        filter = filter,
                                        rotationDegrees = rot,
                                        enhancement = enhancement,
                                        darkness = darkness,
                                        shadowRemoval = shadow
                                    )
                                }
                            },
                            onApplyAllPages = { filter, enhancement, darkness, shadow ->
                                viewModel.applyFilterToAllPages(
                                    docId = doc.id,
                                    filter = filter,
                                    enhancement = enhancement,
                                    darkness = darkness,
                                    shadowRemoval = shadow
                                )
                            },
                            onOpenCrop = { filter, enhancement, darkness, shadow, rot ->
                                viewModel.savePageAndOpenCrop(
                                    docId = doc.id,
                                    pageIndex = pageIdx,
                                    filter = filter,
                                    enhancement = enhancement,
                                    darkness = darkness,
                                    shadowRemoval = shadow,
                                    rotationDegrees = rot
                                )
                            },
                            onOpenRearrange = { filter, enhancement, darkness, shadow, rot ->
                                if (page != null) {
                                    viewModel.reprocessExistingPage(
                                        docId = doc.id,
                                        pageIndex = pageIdx,
                                        cropQuad = page.cropQuad,
                                        filter = filter,
                                        rotationDegrees = rot,
                                        enhancement = enhancement,
                                        darkness = darkness,
                                        shadowRemoval = shadow
                                    )
                                }
                                rearrangeDocId = doc.id
                            },
                            onDone = { viewModel.openDocument(doc.id) },
                            onBack = { viewModel.openDocument(doc.id) }
                        )
                    }
                }

                FazaDocRoute.PAGE_VIEWER -> {
                    val doc = uiState.activeDocument
                    if (doc == null) {
                        LaunchedEffect(Unit) { viewModel.openLibrary() }
                    } else {
                        FazaDocPageViewerScreen(
                            document = doc,
                            initialPageIndex = uiState.activePageIndex,
                            onBack = { viewModel.openDocument(doc.id) },
                            onEditPage = { pageIdx -> viewModel.openPageEditor(doc.id, pageIdx) },
                            onEditAllPages = { viewModel.openPageEditor(doc.id, 0) },
                            onOpenPdf = {
                                viewModel.exportAndRun(doc.id, DocShareOptions(format = DocExportFormat.PDF)) { file, _ ->
                                    FazaDocPdfExporter.launchOpenPdfViewer(context, file)
                                }
                            },
                            onShare = {
                                shareOptionsState = DocShareOptions()
                                shareSheetDocId = doc.id
                            },
                            onSave = { viewModel.saveToGallery(doc.id) }
                        )
                    }
                }
            }
        }

        // Action Bottom Sheet
        val actionDoc = remember(actionSheetDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == actionSheetDocId }
        }
        if (actionDoc != null) {
            FazaDocActionSheet(
                document = actionDoc,
                folders = uiState.folders,
                currentSort = uiState.sortOption,
                currentViewMode = uiState.viewMode,
                onDismiss = { actionSheetDocId = null },
                onRenameClick = { renameDocId = actionDoc.id },
                onPdfJpgClick = {
                    shareOptionsState = DocShareOptions(format = DocExportFormat.PDF)
                    shareSheetDocId = actionDoc.id
                },
                onShareClick = {
                    shareOptionsState = DocShareOptions()
                    shareSheetDocId = actionDoc.id
                },
                onSendEmailClick = {
                    viewModel.exportAndRun(actionDoc.id, DocShareOptions(format = DocExportFormat.PDF)) { file, mime ->
                        FazaDocPdfExporter.launchEmailIntent(context, file, mime, actionDoc.title)
                    }
                },
                onCompressClick = { compressDocId = actionDoc.id },
                onSaveToGalleryClick = { viewModel.saveToGallery(actionDoc.id) },
                onDeleteClick = { deleteDocId = actionDoc.id },
                onImportGallery = { launchGalleryImport(appendToDocId = actionDoc.id) },
                onImportPdf = { launchPdfImport(appendToDocId = actionDoc.id) },
                onScanCamera = { viewModel.openCameraScanner(appendToDocId = actionDoc.id) },
                onEditPage = { viewModel.openPageEditor(actionDoc.id, 0) },
                onEditAllPages = { viewModel.openPageEditor(actionDoc.id, 0) },
                onCropPage = { viewModel.openCropForExistingPage(actionDoc.id, 0) },
                onRotatePage = { viewModel.rotatePage(actionDoc.id, 0) },
                onRearrangePages = { rearrangeDocId = actionDoc.id },
                onCopyDoc = { viewModel.copyDocument(actionDoc.id) },
                onMoveToFolder = { folder -> viewModel.moveDocumentToFolder(actionDoc.id, folder) },
                onCreateNewFolder = {
                    moveDocAfterFolderCreate = actionDoc.id
                    showNewFolderDialog = true
                },
                onSaveToCloud = { launchCloudSave(actionDoc) },
                onSelectSort = viewModel::setSortOption,
                onSelectViewMode = viewModel::setViewMode,
                onShowInfo = { infoDocId = actionDoc.id },
                onExportZip = {
                    viewModel.exportAndRun(
                        actionDoc.id,
                        DocShareOptions(format = DocExportFormat.IMAGE_JPG, createZip = true)
                    ) { file, mime ->
                        FazaDocPdfExporter.launchShareIntent(context, file, mime, "${actionDoc.title}.zip")
                    }
                },
                onExportLongImage = {
                    viewModel.exportAndRun(
                        actionDoc.id,
                        DocShareOptions(format = DocExportFormat.IMAGE_JPG, createLongImage = true)
                    ) { file, mime ->
                        FazaDocPdfExporter.launchShareIntent(context, file, mime, "${actionDoc.title} Long Image")
                    }
                }
            )
        }

        // Share / Export Bottom Sheet
        val shareDoc = remember(shareSheetDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == shareSheetDocId }
        }
        if (shareDoc != null) {
            FazaDocShareSheet(
                document = shareDoc,
                initialOptions = shareOptionsState,
                onDismiss = { shareSheetDocId = null },
                onRenameClick = { renameDocId = shareDoc.id },
                onOpenCompress = { currentOpts ->
                    shareOptionsState = currentOpts
                    shareSheetDocId = null
                    compressDocId = shareDoc.id
                },
                onShare = { opts ->
                    shareOptionsState = opts
                    shareSheetDocId = null
                    viewModel.exportFilesAndRun(shareDoc.id, opts) { files, mime ->
                        FazaDocPdfExporter.launchShareIntent(context, files, mime, shareDoc.title)
                    }
                }
            )
        }

        // Compress Dialog with A4 preview
        val compressDoc = remember(compressDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == compressDocId }
        }
        if (compressDoc != null) {
            FazaDocCompressDialog(
                document = compressDoc,
                initialQuality = shareOptionsState.qualityLevel,
                initialHighCompression = shareOptionsState.highCompression,
                onDismiss = { compressDocId = null },
                onApplyCompress = { quality, highComp ->
                    shareOptionsState = shareOptionsState.copy(qualityLevel = quality, highCompression = highComp)
                    compressDocId = null
                    viewModel.compressDocumentInPlace(compressDoc.id, quality, highComp)
                },
                onShareCompressed = { quality, highComp ->
                    val updatedOpts = shareOptionsState.copy(qualityLevel = quality, highCompression = highComp)
                    shareOptionsState = updatedOpts
                    compressDocId = null
                    viewModel.exportFilesAndRun(compressDoc.id, updatedOpts) { files, mime ->
                        FazaDocPdfExporter.launchShareIntent(context, files, mime, compressDoc.title)
                    }
                }
            )
        }

        // Rearrange Pages Sheet
        val rearrangeDoc = remember(rearrangeDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == rearrangeDocId }
        }
        if (rearrangeDoc != null) {
            FazaDocRearrangeSheet(
                document = rearrangeDoc,
                onDismiss = { rearrangeDocId = null },
                onMovePage = { from, to -> viewModel.reorderPage(rearrangeDoc.id, from, to) },
                onRotatePage = { idx -> viewModel.rotatePage(rearrangeDoc.id, idx) },
                onDeletePage = { idx -> viewModel.deletePage(rearrangeDoc.id, idx) }
            )
        }

        // Rename Dialog
        val renameDoc = remember(renameDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == renameDocId }
        }
        if (renameDoc != null) {
            FazaDocRenameDialog(
                initialTitle = renameDoc.title,
                onDismiss = { renameDocId = null },
                onConfirm = { newTitle ->
                    viewModel.renameDocument(renameDoc.id, newTitle)
                    renameDocId = null
                }
            )
        }

        // New Folder Dialog
        if (showNewFolderDialog) {
            FazaDocNewFolderDialog(
                onDismiss = {
                    showNewFolderDialog = false
                    moveDocAfterFolderCreate = null
                },
                onConfirm = { folderName ->
                    val moveDocId = moveDocAfterFolderCreate
                    if (moveDocId != null) {
                        viewModel.moveDocumentToFolder(moveDocId, folderName)
                    } else {
                        viewModel.createFolder(folderName)
                    }
                    showNewFolderDialog = false
                    moveDocAfterFolderCreate = null
                }
            )
        }

        // Info Dialog
        val infoDoc = remember(infoDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == infoDocId }
        }
        if (infoDoc != null) {
            FazaDocInfoDialog(
                document = infoDoc,
                onDismiss = { infoDocId = null }
            )
        }

        // Delete Confirm Dialog
        val deleteDoc = remember(deleteDocId, uiState.documents) {
            uiState.documents.firstOrNull { it.id == deleteDocId }
        }
        if (deleteDoc != null) {
            FazaDocDeleteConfirmDialog(
                title = "Delete Document?",
                message = "Remove \"${deleteDoc.title}\" (${deleteDoc.pageCount} page(s)) permanently?",
                onDismiss = { deleteDocId = null },
                onConfirm = {
                    viewModel.deleteDocument(deleteDoc.id)
                    deleteDocId = null
                }
            )
        }

        // Smooth Busy Processing Overlay
        AnimatedVisibility(
            visible = uiState.isBusy,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.hairlineStrong),
                    shadowElevation = 10.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = palette.accent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = uiState.busyMessage ?: "Processing...",
                            fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FazaDocLibraryHome(
    documents: List<FazaDocItem>,
    folders: List<String>,
    selectedFolder: String,
    searchQuery: String,
    sortOption: DocSortOption,
    viewMode: DocViewMode,
    palette: FazaDocPalette,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectFolder: (String) -> Unit,
    onSelectSort: (DocSortOption) -> Unit,
    onSelectViewMode: (DocViewMode) -> Unit,
    onCreateFolderClick: () -> Unit,
    onOpenDoc: (FazaDocItem) -> Unit,
    onOpenDocPdf: (FazaDocItem) -> Unit,
    onOpenDocActions: (FazaDocItem) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenCameraWithMode: (DocScanMode) -> Unit,
    onImportGallery: () -> Unit,
    onImportPdf: () -> Unit,
    onBatchMoveDocs: (Set<String>, String) -> Unit,
    onBatchShareDocs: (Set<String>) -> Unit,
    onBatchSaveGallery: (Set<String>) -> Unit,
    onBatchDeleteDocs: (Set<String>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var searchExpanded by remember { mutableStateOf(false) }
    var showTopOverflow by remember { mutableStateOf(false) }
    var showFabImportMenu by remember { mutableStateOf(false) }

    // Multi-selection state
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedDocIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showBatchMoveDialog by remember { mutableStateOf(false) }
    var showBatchDeleteDialog by remember { mutableStateOf(false) }

    val exitSelectionMode: () -> Unit = {
        isSelectionMode = false
        selectedDocIds = emptySet()
    }

    val totalPages = remember(documents) { documents.sumOf { it.pageCount } }

    val filteredDocs = remember(documents, selectedFolder, searchQuery, sortOption) {
        val byFolder = if (selectedFolder == "All Documents") {
            documents
        } else {
            documents.filter { it.folderName.equals(selectedFolder, ignoreCase = true) }
        }
        val byQuery = if (searchQuery.isBlank()) {
            byFolder
        } else {
            byFolder.filter {
                it.title.contains(searchQuery, ignoreCase = true) ||
                    it.folderName.contains(searchQuery, ignoreCase = true)
            }
        }
        when (sortOption) {
            DocSortOption.DATE_NEWEST -> byQuery.sortedByDescending { it.updatedAtMillis }
            DocSortOption.DATE_OLDEST -> byQuery.sortedBy { it.updatedAtMillis }
            DocSortOption.NAME_ASC -> byQuery.sortedBy { it.title.lowercase() }
            DocSortOption.SIZE_DESC -> byQuery.sortedByDescending { it.totalSizeBytes }
        }
    }

    LaunchedEffect(filteredDocs) {
        val valid = filteredDocs.map { it.id }.toSet()
        if (selectedDocIds.any { it !in valid }) {
            selectedDocIds = selectedDocIds.intersect(valid)
        }
        if (filteredDocs.isEmpty() && isSelectionMode) {
            isSelectionMode = false
        }
    }

    BackHandler(enabled = isSelectionMode) {
        exitSelectionMode()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .displayCutoutPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val metrics = rememberAdaptiveMetrics(maxWidth = maxWidth, maxHeight = maxHeight)
        val gridCols = metrics.adaptiveGridColumns(
            minCellWidth = 154.dp,
            minCols = if (metrics.isNarrowPhone && metrics.isExtraLargeFont) 1 else 2,
            maxCols = 4
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
        ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            if (isSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = selectedDocIds.size,
                    totalCount = filteredDocs.size,
                    allSelected = filteredDocs.isNotEmpty() && selectedDocIds.size == filteredDocs.size,
                    onClearSelection = exitSelectionMode,
                    onToggleSelectAll = {
                        selectedDocIds = if (selectedDocIds.size == filteredDocs.size) {
                            emptySet()
                        } else {
                            filteredDocs.map { it.id }.toSet()
                        }
                    },
                    testTagPrefix = "faza_doc",
                    includeStatusBarsPadding = false
                )
            } else {
                // Premium Editorial Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FazaDocHeaderIconPill(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        palette = palette,
                        onClick = onBack,
                        modifier = Modifier.testTag("faza_doc_back_button")
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FAZA Doc",
                            fontFamily = com.example.ui.theme.BoldHeadingFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 28.sp,
                            letterSpacing = (-0.3).sp,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (documents.isEmpty()) {
                                "Smart Document Scanner"
                            } else {
                                "${documents.size} ${if (documents.size == 1) "document" else "documents"} · $totalPages ${if (totalPages == 1) "page" else "pages"}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (filteredDocs.isNotEmpty()) {
                            FazaDocHeaderIconPill(
                                icon = Icons.Rounded.Checklist,
                                contentDescription = stringResource(R.string.multi_select_enter_desc),
                                palette = palette,
                                onClick = {
                                    isSelectionMode = true
                                    selectedDocIds = emptySet()
                                },
                                modifier = Modifier.testTag("faza_doc_select_mode_button")
                            )
                        }

                        FazaDocHeaderIconPill(
                            icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                            contentDescription = "Search documents",
                            palette = palette,
                            active = searchExpanded,
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) onSearchQueryChange("")
                            },
                            modifier = Modifier.testTag("faza_doc_search_toggle")
                        )

                        Box {
                            FazaDocHeaderIconPill(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Library options",
                                palette = palette,
                                onClick = { showTopOverflow = true },
                                modifier = Modifier.testTag("faza_doc_library_overflow")
                            )
                            DropdownMenu(
                                expanded = showTopOverflow,
                                onDismissRequest = { showTopOverflow = false },
                                containerColor = palette.surface
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Import from Gallery", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null, tint = palette.accentSoft) },
                                    onClick = { showTopOverflow = false; onImportGallery() }
                                )
                                DropdownMenuItem(
                                    text = { Text("Import PDF", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null, tint = palette.danger) },
                                    onClick = { showTopOverflow = false; onImportPdf() }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Folder", color = palette.textPrimary) },
                                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = palette.textSecondary) },
                                    onClick = { showTopOverflow = false; onCreateFolderClick() }
                                )
                                HorizontalDivider(color = palette.hairline)
                                DocSortOption.entries.forEach { opt ->
                                    val selected = sortOption == opt
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (selected) "✓ ${opt.label}" else opt.label,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selected) palette.accentSoft else palette.textPrimary
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Sort,
                                                null,
                                                tint = if (selected) palette.accentSoft else palette.textMuted
                                            )
                                        },
                                        onClick = { showTopOverflow = false; onSelectSort(opt) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Smooth Expandable Search Input
            AnimatedVisibility(
                visible = searchExpanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(160))
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "Search documents or folders...",
                            color = palette.textMuted,
                            fontFamily = OutfitFontFamily
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = palette.surface,
                        unfocusedContainerColor = palette.surface,
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.hairlineStrong,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding)
                        .padding(bottom = 10.dp)
                        .testTag("faza_doc_search_input")
                )
            }

            // Quick Action Strip (shown cleanly whenever user has documents)
            AnimatedVisibility(
                visible = documents.isNotEmpty() && !isSelectionMode,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                FazaDocQuickActionStrip(
                    palette = palette,
                    onScanDocument = { onOpenCameraWithMode(DocScanMode.DOCUMENT) },
                    onScanIdCard = { onOpenCameraWithMode(DocScanMode.ID_CARD) },
                    onImportGallery = onImportGallery,
                    onImportPdf = onImportPdf,
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 4.dp)
                )
            }

            // Folder Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = metrics.horizontalPadding, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                folders.forEach { folder ->
                    val selected = selectedFolder == folder
                    val count = remember(documents, folder) {
                        if (folder == "All Documents") documents.size
                        else documents.count { it.folderName.equals(folder, ignoreCase = true) }
                    }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) palette.accent else palette.surface,
                        animationSpec = tween(200),
                        label = "folder_chip_bg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) palette.accent else palette.hairlineStrong,
                        animationSpec = tween(200),
                        label = "folder_chip_border"
                    )
                    Surface(
                        onClick = { onSelectFolder(folder) },
                        shape = RoundedCornerShape(999.dp),
                        color = bgColor,
                        shadowElevation = if (selected || palette.isDark) 0.dp else 1.dp,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .tabPopScale(selected)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = folder,
                                fontFamily = OutfitFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (count > 0) {
                                Text(
                                    text = "$count",
                                    fontFamily = JetBrainsMonoFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White.copy(alpha = 0.85f) else palette.textMuted
                                )
                            }
                        }
                    }
                }

                Surface(
                    onClick = onCreateFolderClick,
                    shape = RoundedCornerShape(999.dp),
                    color = palette.accentContainer.copy(alpha = if (palette.isDark) 0.55f else 0.7f),
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("faza_doc_add_folder_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "New folder",
                            tint = palette.accentSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Folder",
                            fontFamily = OutfitFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accentSoft
                        )
                    }
                }
            }

            // Section Header + View Mode Toggle Pill
            if (filteredDocs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = metrics.horizontalPadding, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${selectedFolder.uppercase()}  ·  ${filteredDocs.size}",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        letterSpacing = 0.8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 8.dp)
                    )

                    Surface(
                        onClick = {
                            val next = when (viewMode) {
                                DocViewMode.LIST -> DocViewMode.GRID
                                DocViewMode.GRID -> DocViewMode.COMPACT
                                DocViewMode.COMPACT -> DocViewMode.LIST
                            }
                            onSelectViewMode(next)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.hairline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("faza_doc_cycle_view_mode")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = when (viewMode) {
                                    DocViewMode.LIST -> Icons.Rounded.ViewList
                                    DocViewMode.GRID -> Icons.Rounded.GridView
                                    DocViewMode.COMPACT -> Icons.Rounded.ViewAgenda
                                },
                                contentDescription = "Switch view mode",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when (viewMode) {
                                    DocViewMode.LIST -> "List"
                                    DocViewMode.GRID -> "Grid"
                                    DocViewMode.COMPACT -> "Compact"
                                },
                                fontFamily = OutfitFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Main Library Content / Premium Empty State
            if (filteredDocs.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp)
                        .padding(bottom = 86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FazaDocEmptyLibraryState(
                        isSearchEmpty = searchQuery.isNotBlank(),
                        folderName = selectedFolder,
                        palette = palette,
                        onClearSearch = { onSearchQueryChange("") },
                        onScanClick = onOpenCamera,
                        onGalleryClick = onImportGallery,
                        onImportPdfClick = onImportPdf
                    )
                }
            } else {
                when (viewMode) {
                    DocViewMode.GRID -> {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(gridCols),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 8.dp, bottom = 112.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredDocs, key = { it.id }) { doc ->
                                val isSelected = doc.id in selectedDocIds
                                DocumentGridCard(
                                    document = doc,
                                    palette = palette,
                                    selectionMode = isSelectionMode,
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelectionMode) {
                                            selectedDocIds = if (isSelected) selectedDocIds - doc.id else selectedDocIds + doc.id
                                        } else {
                                            onOpenDoc(doc)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isSelectionMode = true
                                        selectedDocIds = if (isSelected) selectedDocIds - doc.id else selectedDocIds + doc.id
                                    },
                                    onMoreClick = { onOpenDocActions(doc) }
                                )
                            }
                        }
                    }

                    DocViewMode.LIST, DocViewMode.COMPACT -> {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = metrics.horizontalPadding, end = metrics.horizontalPadding, top = 8.dp, bottom = 112.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredDocs, key = { it.id }) { doc ->
                                val isSelected = doc.id in selectedDocIds
                                DocumentListCard(
                                    document = doc,
                                    compact = viewMode == DocViewMode.COMPACT,
                                    palette = palette,
                                    selectionMode = isSelectionMode,
                                    selected = isSelected,
                                    onClick = {
                                        if (isSelectionMode) {
                                            selectedDocIds = if (isSelected) selectedDocIds - doc.id else selectedDocIds + doc.id
                                        } else {
                                            onOpenDoc(doc)
                                        }
                                    },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        isSelectionMode = true
                                        selectedDocIds = if (isSelected) selectedDocIds - doc.id else selectedDocIds + doc.id
                                    },
                                    onPdfClick = { onOpenDocPdf(doc) },
                                    onMoreClick = { onOpenDocActions(doc) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Dual Action Pill (Camera | +) — hidden smoothly during multi-selection
        AnimatedVisibility(
            visible = !isSelectionMode,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.9f),
            exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.9f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 18.dp, bottom = 20.dp)
        ) {
            Box {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Row(
                        modifier = Modifier
                            .height(58.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF2563EB),
                                        Color(0xFF1D4ED8)
                                    )
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clickable(onClick = onOpenCamera)
                                .padding(start = 22.dp, end = 18.dp)
                                .testTag("faza_doc_fab_camera"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = "Scan with camera",
                                tint = Color.White,
                                modifier = Modifier.size(23.dp)
                            )
                            Text(
                                text = "Scan",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .clickable { showFabImportMenu = true }
                                .padding(horizontal = 18.dp)
                                .testTag("faza_doc_fab_plus"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Import or create",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }

                DropdownMenu(
                    expanded = showFabImportMenu,
                    onDismissRequest = { showFabImportMenu = false },
                    containerColor = palette.surface
                ) {
                    DropdownMenuItem(
                        text = { Text("Import from Gallery", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PhotoLibrary, null, tint = palette.accentSoft) },
                        onClick = { showFabImportMenu = false; onImportGallery() }
                    )
                    DropdownMenuItem(
                        text = { Text("Import PDF Document", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.PictureAsPdf, null, tint = palette.danger) },
                        onClick = { showFabImportMenu = false; onImportPdf() }
                    )
                    DropdownMenuItem(
                        text = { Text("Create Folder", color = palette.textPrimary) },
                        leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null, tint = palette.textSecondary) },
                        onClick = { showFabImportMenu = false; onCreateFolderClick() }
                    )
                }
            }
        }

        FreshSelectionActionBar(
            visible = isSelectionMode,
            actions = listOf(
                SelectionBarAction(
                    id = "move",
                    label = stringResource(R.string.multi_select_action_move),
                    icon = Icons.Rounded.DriveFileMove,
                    enabled = selectedDocIds.isNotEmpty(),
                    onClick = { showBatchMoveDialog = true }
                ),
                SelectionBarAction(
                    id = "share",
                    label = stringResource(R.string.multi_select_action_share),
                    icon = Icons.Rounded.Share,
                    enabled = selectedDocIds.isNotEmpty(),
                    onClick = {
                        val ids = selectedDocIds.toSet()
                        exitSelectionMode()
                        onBatchShareDocs(ids)
                    }
                ),
                SelectionBarAction(
                    id = "gallery",
                    label = stringResource(R.string.multi_select_action_gallery),
                    icon = Icons.Rounded.PhotoLibrary,
                    enabled = selectedDocIds.isNotEmpty(),
                    onClick = {
                        val ids = selectedDocIds.toSet()
                        exitSelectionMode()
                        onBatchSaveGallery(ids)
                    }
                ),
                SelectionBarAction(
                    id = "delete",
                    label = stringResource(R.string.multi_select_action_delete),
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    enabled = selectedDocIds.isNotEmpty(),
                    onClick = { showBatchDeleteDialog = true }
                )
            ),
            testTagPrefix = "faza_doc",
            includeNavigationBarsPadding = true,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
    }

    if (showBatchMoveDialog && selectedDocIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchMoveDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DriveFileMove,
                    contentDescription = null,
                    tint = palette.accentSoft
                )
            },
            title = {
                Text(
                    text = "Move ${selectedDocIds.size} document(s)",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    folders.forEach { folderName ->
                        Surface(
                            onClick = {
                                val ids = selectedDocIds.toSet()
                                showBatchMoveDialog = false
                                exitSelectionMode()
                                onBatchMoveDocs(ids, folderName)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = palette.surfaceElevated,
                            border = BorderStroke(1.dp, palette.hairline),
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
                                    tint = palette.accentSoft,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = folderName,
                                    fontFamily = OutfitFontFamily,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBatchMoveDialog = false }) {
                    Text("Cancel", color = palette.textSecondary)
                }
            }
        )
    }

    if (showBatchDeleteDialog && selectedDocIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = palette.danger
                )
            },
            title = {
                Text(
                    text = "Delete ${selectedDocIds.size} document(s)?",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Permanently remove ${selectedDocIds.size} selected document(s) and all their pages? This cannot be undone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showBatchDeleteDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedDocIds.toSet()
                        showBatchDeleteDialog = false
                        exitSelectionMode()
                        onBatchDeleteDocs(ids)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentListCard(
    document: FazaDocItem,
    compact: Boolean,
    palette: FazaDocPalette,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onPdfClick: () -> Unit,
    onMoreClick: () -> Unit
) {
    val cardBg by animateColorAsState(
        targetValue = if (selected) palette.accentContainer.copy(alpha = 0.65f) else palette.surface,
        animationSpec = tween(180),
        label = "doc_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.hairline,
        animationSpec = tween(180),
        label = "doc_card_border"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("faza_doc_card_${document.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = if (compact) 10.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Crisp A4-proportioned Document Cover Thumbnail
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineStrong),
                modifier = Modifier.size(
                    width = if (compact) 46.dp else 58.dp,
                    height = if (compact) 58.dp else 74.dp
                )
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
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = palette.accentSoft,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Text(
                        text = document.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (document.isNew) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = palette.accentContainer
                        ) {
                            Text(
                                text = "NEW",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentSoft,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "${formatRelativeDocTime(document.updatedAtMillis)}  ·  ${document.folderName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary,
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surfaceElevated,
                        border = BorderStroke(1.dp, palette.hairline)
                    ) {
                        Text(
                            text = "${document.pageCount} ${if (document.pageCount == 1) "pg" else "pgs"}",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textPrimary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = formatDocSize(document.totalSizeBytes),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                }
            }

            if (selectionMode) {
                SelectionCheckBadge(
                    selected = selected,
                    modifier = Modifier.padding(end = 4.dp)
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onPdfClick,
                        modifier = Modifier.testTag("faza_doc_card_pdf_${document.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = "Open PDF",
                            tint = palette.accentSoft,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoreClick,
                        modifier = Modifier.testTag("faza_doc_card_more_${document.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "More document options",
                            tint = palette.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocumentGridCard(
    document: FazaDocItem,
    palette: FazaDocPalette,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onMoreClick: () -> Unit
) {
    val cardBg by animateColorAsState(
        targetValue = if (selected) palette.accentContainer.copy(alpha = 0.65f) else palette.surface,
        animationSpec = tween(180),
        label = "grid_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.hairline,
        animationSpec = tween(180),
        label = "grid_card_border"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = cardBorder
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("faza_doc_grid_card_${document.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.84f)
                    .background(palette.surfaceElevated)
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
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = null,
                            tint = palette.accentSoft,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Bottom soft gradient scrim for legibility
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.58f))
                            )
                        )
                )

                if (selected) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(palette.accent.copy(alpha = 0.22f))
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xB80E131D),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${document.pageCount}p",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                if (selectionMode) {
                    SelectionCheckBadge(
                        selected = selected,
                        onMediaOverlay = true,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0xA60E131D))
                            .clickable(onClick = onMoreClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "Options",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = document.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatDocSize(document.totalSizeBytes)} · ${formatRelativeDocTime(document.updatedAtMillis)}",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FazaDocDetailScreen(
    document: FazaDocItem,
    palette: FazaDocPalette,
    onBack: () -> Unit,
    onRenameClick: () -> Unit,
    onOpenPdf: () -> Unit,
    onOpenDocActions: () -> Unit,
    onOpenPageViewer: (Int) -> Unit,
    onEditPage: (Int) -> Unit,
    onCropPage: (Int) -> Unit,
    onRotatePage: (Int) -> Unit,
    onRearrangePages: () -> Unit,
    onDeletePage: (Int) -> Unit,
    onRotateSelectedPages: (Set<String>) -> Unit,
    onDeleteSelectedPages: (Set<String>) -> Unit,
    onScanCamera: () -> Unit,
    onImportGallery: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var searchExpanded by remember { mutableStateOf(false) }
    var pageFilterQuery by remember { mutableStateOf("") }

    var isPageSelectionMode by remember(document.id) { mutableStateOf(false) }
    var selectedPageIds by remember(document.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showDeletePagesDialog by remember { mutableStateOf(false) }

    val exitPageSelection: () -> Unit = {
        isPageSelectionMode = false
        selectedPageIds = emptySet()
    }

    val indexedPages = remember(document.pages, pageFilterQuery) {
        document.pages.mapIndexed { idx, p -> idx to p }.filter { (idx, p) ->
            if (pageFilterQuery.isBlank()) true
            else "${idx + 1}".contains(pageFilterQuery) || p.filter.label.contains(pageFilterQuery, ignoreCase = true)
        }
    }

    LaunchedEffect(indexedPages) {
        val valid = indexedPages.map { it.second.id }.toSet()
        if (selectedPageIds.any { it !in valid }) {
            selectedPageIds = selectedPageIds.intersect(valid)
        }
        if (indexedPages.isEmpty() && isPageSelectionMode) {
            isPageSelectionMode = false
        }
    }

    BackHandler {
        if (isPageSelectionMode) {
            exitPageSelection()
        } else {
            onBack()
        }
    }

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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 880.dp)
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (isPageSelectionMode) {
                FreshSelectionTopBar(
                    selectedCount = selectedPageIds.size,
                    totalCount = indexedPages.size,
                    allSelected = indexedPages.isNotEmpty() && selectedPageIds.size == indexedPages.size,
                    onClearSelection = exitPageSelection,
                    onToggleSelectAll = {
                        selectedPageIds = if (selectedPageIds.size == indexedPages.size) {
                            emptySet()
                        } else {
                            indexedPages.map { it.second.id }.toSet()
                        }
                    },
                    testTagPrefix = "faza_doc_pages",
                    includeStatusBarsPadding = false
                )
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = metrics.horizontalPadding, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FazaDocHeaderIconPill(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to documents",
                            palette = palette,
                            onClick = onBack,
                            modifier = Modifier.testTag("faza_doc_detail_back")
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onRenameClick)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                .testTag("faza_doc_detail_title_rename")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = document.title,
                                    fontFamily = OutfitFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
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
                                text = "${document.pageCount} ${if (document.pageCount == 1) "page" else "pages"} · ${formatDocSize(document.totalSizeBytes)}",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = palette.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            modifier = Modifier
                                .then(
                                    if (metrics.availableWidth < 460.dp) {
                                        Modifier
                                            .widthIn(max = (metrics.availableWidth * 0.44f).coerceAtLeast(156.dp))
                                            .horizontalScroll(rememberScrollState())
                                    } else {
                                        Modifier
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (indexedPages.isNotEmpty()) {
                                FazaDocHeaderIconPill(
                                    icon = Icons.Rounded.Checklist,
                                    contentDescription = stringResource(R.string.multi_select_enter_desc),
                                    palette = palette,
                                    onClick = {
                                        isPageSelectionMode = true
                                        selectedPageIds = emptySet()
                                    },
                                    modifier = Modifier.testTag("faza_doc_detail_select_mode")
                                )
                            }

                            FazaDocHeaderIconPill(
                                icon = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search pages",
                                palette = palette,
                                active = searchExpanded,
                                onClick = {
                                    searchExpanded = !searchExpanded
                                    if (!searchExpanded) pageFilterQuery = ""
                                },
                                modifier = Modifier.testTag("faza_doc_detail_search")
                            )

                            FazaDocHeaderIconPill(
                                icon = Icons.Rounded.PictureAsPdf,
                                contentDescription = "Open PDF",
                                palette = palette,
                                tint = palette.accentSoft,
                                onClick = onOpenPdf,
                                modifier = Modifier.testTag("faza_doc_detail_pdf")
                            )

                            FazaDocHeaderIconPill(
                                icon = Icons.Rounded.MoreVert,
                                contentDescription = "Document actions",
                                palette = palette,
                                onClick = onOpenDocActions,
                                modifier = Modifier.testTag("faza_doc_detail_menu")
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = searchExpanded,
                        enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(160)) + fadeOut(tween(140))
                    ) {
                        OutlinedTextField(
                            value = pageFilterQuery,
                            onValueChange = { pageFilterQuery = it },
                            placeholder = {
                                Text(
                                    text = "Filter by page # or filter name...",
                                    color = palette.textMuted
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = palette.surface,
                                unfocusedContainerColor = palette.surface,
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.hairlineStrong,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = metrics.horizontalPadding)
                                .padding(bottom = 10.dp)
                        )
                    }
                }
            }

            // Pages List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = metrics.horizontalPadding,
                    end = metrics.horizontalPadding,
                    top = 6.dp,
                    bottom = if (isPageSelectionMode) 104.dp else 12.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(indexedPages, key = { (_, p) -> p.id }) { (realIndex, page) ->
                    val isSelected = page.id in selectedPageIds
                    DocPageRowCard(
                        pageIndex = realIndex,
                        page = page,
                        palette = palette,
                        selectionMode = isPageSelectionMode,
                        selected = isSelected,
                        onClick = {
                            if (isPageSelectionMode) {
                                selectedPageIds = if (isSelected) selectedPageIds - page.id else selectedPageIds + page.id
                            } else {
                                onOpenPageViewer(realIndex)
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isPageSelectionMode = true
                            selectedPageIds = if (isSelected) selectedPageIds - page.id else selectedPageIds + page.id
                        },
                        onEdit = { onEditPage(realIndex) },
                        onCrop = { onCropPage(realIndex) },
                        onRotate = { onRotatePage(realIndex) },
                        onRearrange = onRearrangePages,
                        onDelete = { onDeletePage(realIndex) }
                    )
                }
            }

            // Clean Bottom Quick-Add Page Bar
            if (!isPageSelectionMode) {
                FazaDocDetailAddBar(
                    palette = palette,
                    onCameraClick = onScanCamera,
                    onGalleryClick = onImportGallery,
                    modifier = Modifier.padding(horizontal = metrics.horizontalPadding, vertical = 12.dp)
                )
            }
        }

        FreshSelectionActionBar(
            visible = isPageSelectionMode,
            actions = listOf(
                SelectionBarAction(
                    id = "rotate",
                    label = stringResource(R.string.multi_select_action_rotate),
                    icon = Icons.Rounded.RotateRight,
                    enabled = selectedPageIds.isNotEmpty(),
                    onClick = {
                        val ids = selectedPageIds.toSet()
                        exitPageSelection()
                        onRotateSelectedPages(ids)
                    }
                ),
                SelectionBarAction(
                    id = "delete",
                    label = stringResource(R.string.multi_select_action_delete),
                    icon = Icons.Rounded.DeleteOutline,
                    isDestructive = true,
                    enabled = selectedPageIds.isNotEmpty(),
                    onClick = { showDeletePagesDialog = true }
                )
            ),
            testTagPrefix = "faza_doc_pages",
            includeNavigationBarsPadding = false,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
        }
    }

    if (showDeletePagesDialog && selectedPageIds.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showDeletePagesDialog = false },
            containerColor = palette.surface,
            titleContentColor = palette.textPrimary,
            shape = RoundedCornerShape(24.dp),
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = palette.danger
                )
            },
            title = {
                Text(
                    text = "Delete ${selectedPageIds.size} page(s)?",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold
                )
            },
            text = {
                Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Remove ${selectedPageIds.size} selected page(s) from \"${document.title}\"?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeletePagesDialog = false },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel", color = palette.textSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val ids = selectedPageIds.toSet()
                        showDeletePagesDialog = false
                        exitPageSelection()
                        onDeleteSelectedPages(ids)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.danger,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Delete", fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DocPageRowCard(
    pageIndex: Int,
    page: FazaDocPage,
    palette: FazaDocPalette,
    selectionMode: Boolean = false,
    selected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    onEdit: () -> Unit,
    onCrop: () -> Unit,
    onRotate: () -> Unit,
    onRearrange: () -> Unit,
    onDelete: () -> Unit
) {
    var showPageMenu by remember { mutableStateOf(false) }

    val cardBg by animateColorAsState(
        targetValue = if (selected) palette.accentContainer.copy(alpha = 0.65f) else palette.surface,
        animationSpec = tween(180),
        label = "page_card_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (selected) palette.accent else palette.hairline,
        animationSpec = tween(180),
        label = "page_card_border"
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        shadowElevation = if (palette.isDark) 0.dp else 1.5.dp,
        border = BorderStroke(
            width = if (selected) 1.75.dp else 1.dp,
            color = cardBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("faza_doc_page_card_${pageIndex + 1}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.surfaceElevated,
                border = BorderStroke(1.dp, palette.hairlineStrong),
                modifier = Modifier.size(width = 66.dp, height = 86.dp)
            ) {
                AsyncImage(
                    model = rememberDocFileImageRequest(page.processedPath, page.updatedAtMillis),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = "Page ${pageIndex + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary
                )
                Text(
                    text = formatRelativeDocTime(page.updatedAtMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accentContainer
                    ) {
                        Text(
                            text = page.filter.label,
                            fontFamily = OutfitFontFamily,
                            fontSize = 11.sp,
                            color = palette.accentSoft,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = formatDocSize(page.sizeBytes),
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = palette.textMuted
                    )
                }
            }

            if (selectionMode) {
                SelectionCheckBadge(
                    selected = selected,
                    modifier = Modifier.padding(end = 4.dp)
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Edit page filters",
                            tint = palette.accentSoft,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { showPageMenu = true },
                            modifier = Modifier.testTag("faza_doc_page_more_${pageIndex + 1}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreHoriz,
                                contentDescription = "Page options",
                                tint = palette.textSecondary
                            )
                        }
                        DropdownMenu(
                            expanded = showPageMenu,
                            onDismissRequest = { showPageMenu = false },
                            containerColor = palette.surface
                        ) {
                            DropdownMenuItem(
                                text = { Text("View Page", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Visibility, null, tint = palette.textSecondary) },
                                onClick = { showPageMenu = false; onClick() }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit & Filter", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Filter, null, tint = palette.accentSoft) },
                                onClick = { showPageMenu = false; onEdit() }
                            )
                            DropdownMenuItem(
                                text = { Text("Crop Borders", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.Crop, null, tint = palette.textSecondary) },
                                onClick = { showPageMenu = false; onCrop() }
                            )
                            DropdownMenuItem(
                                text = { Text("Rotate 90°", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.RotateRight, null, tint = palette.textSecondary) },
                                onClick = { showPageMenu = false; onRotate() }
                            )
                            DropdownMenuItem(
                                text = { Text("Rearrange Pages", color = palette.textPrimary) },
                                leadingIcon = { Icon(Icons.Rounded.OpenWith, null, tint = palette.textSecondary) },
                                onClick = { showPageMenu = false; onRearrange() }
                            )
                            HorizontalDivider(color = palette.hairline)
                            DropdownMenuItem(
                                text = { Text("Delete Page", color = palette.danger) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = palette.danger) },
                                onClick = { showPageMenu = false; onDelete() }
                            )
                        }
                    }
                }
            }
        }
    }
}
