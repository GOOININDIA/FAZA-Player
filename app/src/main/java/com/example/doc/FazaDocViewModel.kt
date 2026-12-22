package com.example.doc

import android.app.Application
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class FazaDocViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val storageDir = File(appContext.filesDir, "faza_doc")
    private val indexFile = File(storageDir, "faza_doc_index.json")

    private val _uiState = MutableStateFlow(FazaDocUiState())
    val uiState: StateFlow<FazaDocUiState> = _uiState.asStateFlow()

    init {
        loadIndex()
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSelectedFolder(folder: String) {
        _uiState.update { it.copy(selectedFolder = folder) }
    }

    fun setSortOption(option: DocSortOption) {
        _uiState.update { it.copy(sortOption = option) }
        saveIndexAsync()
    }

    fun setViewMode(mode: DocViewMode) {
        _uiState.update { it.copy(viewMode = mode) }
        saveIndexAsync()
    }

    fun setShowCropAfterCapture(show: Boolean) {
        _uiState.update { it.copy(showCropAfterCapture = show) }
        saveIndexAsync()
    }

    fun setDefaultFilter(filter: DocFilterPreset) {
        _uiState.update { it.copy(defaultFilter = filter) }
        saveIndexAsync()
    }

    fun setScanMode(mode: DocScanMode) {
        val suggestedFilter = when (mode) {
            DocScanMode.PHOTO -> DocFilterPreset.ORIGINAL
            DocScanMode.SIGNATURE -> DocFilterPreset.CONTRAST_BW
            else -> _uiState.value.defaultFilter
        }
        _uiState.update { it.copy(scanMode = mode, pendingFilter = suggestedFilter) }
    }

    fun openLibrary() {
        _uiState.update { it.copy(activeRoute = FazaDocRoute.LIBRARY, activeDocId = null) }
    }

    fun openDocument(docId: String) {
        _uiState.update { state ->
            val updatedDocs = state.documents.map { d ->
                if (d.id == docId && d.isNew) d.copy(isNew = false) else d
            }
            state.copy(
                documents = updatedDocs,
                activeDocId = docId,
                activePageIndex = 0,
                activeRoute = FazaDocRoute.DOC_DETAIL
            )
        }
        saveIndexAsync()
    }

    fun openCameraScanner(appendToDocId: String? = null) {
        _uiState.update {
            it.copy(
                activeDocId = appendToDocId,
                activeRoute = FazaDocRoute.CAMERA_SCAN,
                pendingCapturePath = null,
                pendingCaptureDocName = defaultDocTitle(),
                pendingCropQuad = DocCropQuad.DEFAULT_MARGIN,
                pendingRotation = 0,
                pendingFilter = it.defaultFilter
            )
        }
    }

    fun openPageViewer(docId: String, pageIndex: Int = 0) {
        _uiState.update {
            it.copy(
                activeDocId = docId,
                activePageIndex = pageIndex.coerceAtLeast(0),
                activeRoute = FazaDocRoute.PAGE_VIEWER
            )
        }
    }

    fun openPageEditor(docId: String, pageIndex: Int = 0) {
        _uiState.update {
            it.copy(
                activeDocId = docId,
                activePageIndex = pageIndex.coerceAtLeast(0),
                activeRoute = FazaDocRoute.PAGE_EDITOR
            )
        }
    }

    fun openCropForExistingPage(docId: String, pageIndex: Int) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        val page = doc.pages.getOrNull(pageIndex) ?: return
        _uiState.update {
            it.copy(
                activeDocId = docId,
                activePageIndex = pageIndex,
                pendingCapturePath = page.originalPath,
                pendingCaptureDocName = doc.title,
                pendingCropQuad = if (page.cropQuad.isFullFrame()) DocCropQuad.DEFAULT_MARGIN else page.cropQuad,
                pendingFilter = page.filter,
                pendingRotation = page.rotationDegrees,
                activeRoute = FazaDocRoute.CROP_ADJUST
            )
        }
    }

    fun savePageAndOpenCrop(
        docId: String,
        pageIndex: Int,
        filter: DocFilterPreset,
        enhancement: Float,
        darkness: Float,
        shadowRemoval: Float,
        rotationDegrees: Int
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        val page = doc.pages.getOrNull(pageIndex) ?: return
        val normalizedRot = ((rotationDegrees % 360) + 360) % 360
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Preparing crop...") }
            val updatedPage = withContext(Dispatchers.IO) {
                val procFile = File(page.processedPath)
                val sizeBytes = FazaDocImageEngine.processPageToFile(
                    originalPath = page.originalPath,
                    outputFile = procFile,
                    rotationDegrees = normalizedRot,
                    cropQuad = page.cropQuad,
                    filter = filter,
                    enhancement = enhancement,
                    darkness = darkness,
                    shadowRemoval = shadowRemoval
                )
                page.copy(
                    filter = filter,
                    enhancement = enhancement,
                    darkness = darkness,
                    shadowRemoval = shadowRemoval,
                    rotationDegrees = normalizedRot,
                    sizeBytes = sizeBytes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
            _uiState.update { state ->
                val docs = state.documents.map { d ->
                    if (d.id != docId) d else {
                        val pages = d.pages.toMutableList()
                        if (pageIndex in pages.indices) pages[pageIndex] = updatedPage
                        d.copy(pages = pages, updatedAtMillis = System.currentTimeMillis())
                    }
                }
                state.copy(
                    documents = docs,
                    activeDocId = docId,
                    activePageIndex = pageIndex,
                    pendingCapturePath = updatedPage.originalPath,
                    pendingCaptureDocName = doc.title,
                    pendingCropQuad = if (updatedPage.cropQuad.isFullFrame()) DocCropQuad.DEFAULT_MARGIN else updatedPage.cropQuad,
                    pendingFilter = updatedPage.filter,
                    pendingRotation = updatedPage.rotationDegrees,
                    isBusy = false,
                    busyMessage = null,
                    activeRoute = FazaDocRoute.CROP_ADJUST
                )
            }
            saveIndexAsync()
        }
    }

    fun onPhotoCaptured(rawFilePath: String) {
        val state = _uiState.value
        val activeFilter = when (state.scanMode) {
            DocScanMode.PHOTO -> DocFilterPreset.ORIGINAL
            DocScanMode.SIGNATURE -> DocFilterPreset.CONTRAST_BW
            else -> state.defaultFilter
        }
        if (state.showCropAfterCapture) {
            _uiState.update {
                it.copy(
                    pendingCapturePath = rawFilePath,
                    pendingCaptureDocName = it.activeDocument?.title ?: defaultDocTitle(),
                    pendingCropQuad = DocCropQuad.DEFAULT_MARGIN,
                    pendingFilter = activeFilter,
                    pendingRotation = 0,
                    activeRoute = FazaDocRoute.CROP_ADJUST
                )
            }
        } else {
            commitPendingCapture(
                rawPath = rawFilePath,
                docName = state.activeDocument?.title ?: defaultDocTitle(),
                cropQuad = DocCropQuad.FULL,
                filter = activeFilter,
                rotation = 0,
                openEditorAfter = true
            )
        }
    }

    fun updatePendingCrop(
        quad: DocCropQuad = _uiState.value.pendingCropQuad,
        filter: DocFilterPreset = _uiState.value.pendingFilter,
        rotation: Int = _uiState.value.pendingRotation,
        docName: String = _uiState.value.pendingCaptureDocName
    ) {
        _uiState.update {
            it.copy(
                pendingCropQuad = quad,
                pendingFilter = filter,
                pendingRotation = ((rotation % 360) + 360) % 360,
                pendingCaptureDocName = docName
            )
        }
    }

    fun confirmCropAndContinue() {
        val state = _uiState.value
        val rawPath = state.pendingCapturePath ?: return
        val existingDoc = state.activeDocument
        val existingPage = existingDoc?.pages?.getOrNull(state.activePageIndex)
        if (existingDoc != null && existingPage != null && existingPage.originalPath == rawPath) {
            // Updating crop on an existing page
            reprocessExistingPage(
                docId = existingDoc.id,
                pageIndex = state.activePageIndex,
                cropQuad = state.pendingCropQuad,
                filter = state.pendingFilter,
                rotationDegrees = state.pendingRotation,
                enhancement = existingPage.enhancement,
                darkness = existingPage.darkness,
                shadowRemoval = existingPage.shadowRemoval,
                newDocTitle = state.pendingCaptureDocName,
                routeAfter = FazaDocRoute.PAGE_EDITOR
            )
        } else {
            commitPendingCapture(
                rawPath = rawPath,
                docName = state.pendingCaptureDocName.ifBlank { defaultDocTitle() },
                cropQuad = state.pendingCropQuad,
                filter = state.pendingFilter,
                rotation = state.pendingRotation,
                openEditorAfter = true
            )
        }
    }

    private fun commitPendingCapture(
        rawPath: String,
        docName: String,
        cropQuad: DocCropQuad,
        filter: DocFilterPreset,
        rotation: Int,
        openEditorAfter: Boolean
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Processing document page...") }
            val result = withContext(Dispatchers.IO) {
                val pageId = UUID.randomUUID().toString()
                val pageDir = File(storageDir, "pages").apply { mkdirs() }
                val origDest = File(pageDir, "${pageId}_orig.jpg")
                val srcFile = File(rawPath)
                if (srcFile.exists() && srcFile.absolutePath != origDest.absolutePath) {
                    srcFile.copyTo(origDest, overwrite = true)
                }
                val procDest = File(pageDir, "${pageId}_proc.jpg")
                val sizeBytes = FazaDocImageEngine.processPageToFile(
                    originalPath = origDest.absolutePath,
                    outputFile = procDest,
                    rotationDegrees = rotation,
                    cropQuad = cropQuad,
                    filter = filter,
                    enhancement = 0.5f,
                    darkness = 0.5f,
                    shadowRemoval = 0f
                )
                FazaDocPage(
                    id = pageId,
                    originalPath = origDest.absolutePath,
                    processedPath = procDest.absolutePath,
                    filter = filter,
                    rotationDegrees = rotation,
                    cropQuad = cropQuad,
                    sizeBytes = sizeBytes
                )
            }

            _uiState.update { state ->
                val targetDoc = state.activeDocument
                if (targetDoc != null) {
                    val updatedPages = targetDoc.pages + result
                    val updatedDoc = targetDoc.copy(
                        title = docName.ifBlank { targetDoc.title },
                        pages = updatedPages,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    state.copy(
                        documents = state.documents.map { if (it.id == targetDoc.id) updatedDoc else it },
                        activeDocId = updatedDoc.id,
                        activePageIndex = updatedPages.lastIndex,
                        pendingCapturePath = null,
                        isBusy = false,
                        busyMessage = null,
                        activeRoute = if (openEditorAfter) FazaDocRoute.PAGE_EDITOR else FazaDocRoute.DOC_DETAIL
                    )
                } else {
                    val newDoc = FazaDocItem(
                        id = UUID.randomUUID().toString(),
                        title = docName.ifBlank { defaultDocTitle() },
                        folderName = if (state.selectedFolder == "All Documents") "All Documents" else state.selectedFolder,
                        pages = listOf(result),
                        scanMode = state.scanMode
                    )
                    state.copy(
                        documents = listOf(newDoc) + state.documents,
                        activeDocId = newDoc.id,
                        activePageIndex = 0,
                        pendingCapturePath = null,
                        isBusy = false,
                        busyMessage = null,
                        activeRoute = if (openEditorAfter) FazaDocRoute.PAGE_EDITOR else FazaDocRoute.DOC_DETAIL
                    )
                }
            }
            saveIndexAsync()
        }
    }

    fun importImagesFromUris(uris: List<Uri>, appendToDocId: String? = null) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Importing ${uris.size} image(s)...") }
            val importedFiles = withContext(Dispatchers.IO) {
                val importDir = File(storageDir, "imports").apply { mkdirs() }
                uris.mapNotNull { uri ->
                    runCatching {
                        val out = File(importDir, "imp_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
                        appContext.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(out).use { fos -> input.copyTo(fos) }
                        }
                        if (out.exists() && out.length() > 0L) out.absolutePath else null
                    }.getOrNull()
                }
            }

            if (importedFiles.isEmpty()) {
                _uiState.update { it.copy(isBusy = false, busyMessage = null, statusToast = "Could not import selected image(s)") }
                return@launch
            }

            val state = _uiState.value
            if (importedFiles.size == 1 && state.showCropAfterCapture) {
                _uiState.update {
                    it.copy(
                        activeDocId = appendToDocId,
                        pendingCapturePath = importedFiles.first(),
                        pendingCaptureDocName = it.documents.firstOrNull { d -> d.id == appendToDocId }?.title ?: defaultDocTitle(),
                        pendingCropQuad = DocCropQuad.DEFAULT_MARGIN,
                        pendingFilter = it.defaultFilter,
                        pendingRotation = 0,
                        isBusy = false,
                        busyMessage = null,
                        activeRoute = FazaDocRoute.CROP_ADJUST
                    )
                }
                return@launch
            }

            // Batch import all selected images cleanly
            val filter = state.defaultFilter
            val newPages = withContext(Dispatchers.IO) {
                val pageDir = File(storageDir, "pages").apply { mkdirs() }
                importedFiles.map { raw ->
                    val pageId = UUID.randomUUID().toString()
                    val origDest = File(pageDir, "${pageId}_orig.jpg")
                    File(raw).copyTo(origDest, overwrite = true)
                    val procDest = File(pageDir, "${pageId}_proc.jpg")
                    val bytes = FazaDocImageEngine.processPageToFile(
                        originalPath = origDest.absolutePath,
                        outputFile = procDest,
                        rotationDegrees = 0,
                        cropQuad = DocCropQuad.FULL,
                        filter = filter,
                        enhancement = 0.5f,
                        darkness = 0.5f,
                        shadowRemoval = 0f
                    )
                    FazaDocPage(
                        id = pageId,
                        originalPath = origDest.absolutePath,
                        processedPath = procDest.absolutePath,
                        filter = filter,
                        sizeBytes = bytes
                    )
                }
            }

            _uiState.update { cur ->
                val target = cur.documents.firstOrNull { it.id == appendToDocId }
                if (target != null) {
                    val updated = target.copy(
                        pages = target.pages + newPages,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                    cur.copy(
                        documents = cur.documents.map { if (it.id == target.id) updated else it },
                        activeDocId = updated.id,
                        activePageIndex = updated.pages.lastIndex,
                        activeRoute = FazaDocRoute.DOC_DETAIL,
                        isBusy = false,
                        busyMessage = null,
                        statusToast = "Added ${newPages.size} page(s) to ${updated.title}"
                    )
                } else {
                    val newDoc = FazaDocItem(
                        id = UUID.randomUUID().toString(),
                        title = defaultDocTitle(),
                        folderName = cur.selectedFolder,
                        pages = newPages
                    )
                    cur.copy(
                        documents = listOf(newDoc) + cur.documents,
                        activeDocId = newDoc.id,
                        activePageIndex = 0,
                        activeRoute = FazaDocRoute.DOC_DETAIL,
                        isBusy = false,
                        busyMessage = null,
                        statusToast = "Imported ${newPages.size} page(s)"
                    )
                }
            }
            saveIndexAsync()
        }
    }

    fun importPdfFromUri(pdfUri: Uri, appendToDocId: String? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Importing PDF pages...") }
            val (pdfTitle, renderedFiles) = withContext(Dispatchers.IO) {
                val name = resolveDisplayName(pdfUri)?.substringBeforeLast(".") ?: defaultDocTitle()
                val dir = File(storageDir, "pdf_imports").apply { mkdirs() }
                val files = FazaDocPdfExporter.renderPdfUriToImages(appContext, pdfUri, dir)
                name to files
            }
            if (renderedFiles.isEmpty()) {
                _uiState.update { it.copy(isBusy = false, busyMessage = null, statusToast = "Could not render pages from this PDF") }
                return@launch
            }
            val pages = withContext(Dispatchers.IO) {
                val pageDir = File(storageDir, "pages").apply { mkdirs() }
                renderedFiles.map { file ->
                    val pageId = UUID.randomUUID().toString()
                    val orig = File(pageDir, "${pageId}_orig.jpg")
                    val proc = File(pageDir, "${pageId}_proc.jpg")
                    file.copyTo(orig, overwrite = true)
                    file.copyTo(proc, overwrite = true)
                    FazaDocPage(
                        id = pageId,
                        originalPath = orig.absolutePath,
                        processedPath = proc.absolutePath,
                        filter = DocFilterPreset.ORIGINAL,
                        sizeBytes = proc.length()
                    )
                }
            }

            _uiState.update { cur ->
                val target = cur.documents.firstOrNull { it.id == appendToDocId }
                if (target != null) {
                    val updated = target.copy(pages = target.pages + pages, updatedAtMillis = System.currentTimeMillis())
                    cur.copy(
                        documents = cur.documents.map { if (it.id == target.id) updated else it },
                        activeDocId = updated.id,
                        activeRoute = FazaDocRoute.DOC_DETAIL,
                        isBusy = false,
                        busyMessage = null,
                        statusToast = "Imported ${pages.size} PDF page(s)"
                    )
                } else {
                    val doc = FazaDocItem(
                        id = UUID.randomUUID().toString(),
                        title = pdfTitle,
                        folderName = cur.selectedFolder,
                        pages = pages
                    )
                    cur.copy(
                        documents = listOf(doc) + cur.documents,
                        activeDocId = doc.id,
                        activePageIndex = 0,
                        activeRoute = FazaDocRoute.DOC_DETAIL,
                        isBusy = false,
                        busyMessage = null,
                        statusToast = "Imported \"$pdfTitle\" (${pages.size} pages)"
                    )
                }
            }
            saveIndexAsync()
        }
    }

    fun reprocessExistingPage(
        docId: String,
        pageIndex: Int,
        cropQuad: DocCropQuad,
        filter: DocFilterPreset,
        rotationDegrees: Int,
        enhancement: Float,
        darkness: Float,
        shadowRemoval: Float,
        newDocTitle: String? = null,
        routeAfter: FazaDocRoute? = null
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        val page = doc.pages.getOrNull(pageIndex) ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Applying enhancements...") }
            val updatedPage = withContext(Dispatchers.IO) {
                val procFile = File(page.processedPath)
                val sizeBytes = FazaDocImageEngine.processPageToFile(
                    originalPath = page.originalPath,
                    outputFile = procFile,
                    rotationDegrees = rotationDegrees,
                    cropQuad = cropQuad,
                    filter = filter,
                    enhancement = enhancement,
                    darkness = darkness,
                    shadowRemoval = shadowRemoval
                )
                page.copy(
                    filter = filter,
                    enhancement = enhancement,
                    darkness = darkness,
                    shadowRemoval = shadowRemoval,
                    rotationDegrees = ((rotationDegrees % 360) + 360) % 360,
                    cropQuad = cropQuad,
                    sizeBytes = sizeBytes,
                    updatedAtMillis = System.currentTimeMillis()
                )
            }

            _uiState.update { state ->
                val docs = state.documents.map { d ->
                    if (d.id != docId) d else {
                        val pages = d.pages.toMutableList()
                        if (pageIndex in pages.indices) pages[pageIndex] = updatedPage
                        d.copy(
                            title = newDocTitle?.takeIf { it.isNotBlank() } ?: d.title,
                            pages = pages,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    }
                }
                state.copy(
                    documents = docs,
                    isBusy = false,
                    busyMessage = null,
                    activeRoute = routeAfter ?: state.activeRoute
                )
            }
            saveIndexAsync()
        }
    }

    fun applyFilterToAllPages(
        docId: String,
        filter: DocFilterPreset,
        enhancement: Float,
        darkness: Float,
        shadowRemoval: Float
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Applying ${filter.label} to all ${doc.pageCount} pages...") }
            val updatedPages = withContext(Dispatchers.IO) {
                doc.pages.map { page ->
                    val size = FazaDocImageEngine.processPageToFile(
                        originalPath = page.originalPath,
                        outputFile = File(page.processedPath),
                        rotationDegrees = page.rotationDegrees,
                        cropQuad = page.cropQuad,
                        filter = filter,
                        enhancement = enhancement,
                        darkness = darkness,
                        shadowRemoval = shadowRemoval
                    )
                    page.copy(
                        filter = filter,
                        enhancement = enhancement,
                        darkness = darkness,
                        shadowRemoval = shadowRemoval,
                        sizeBytes = size,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
            }
            _uiState.update { state ->
                state.copy(
                    documents = state.documents.map {
                        if (it.id == docId) it.copy(pages = updatedPages, updatedAtMillis = System.currentTimeMillis()) else it
                    },
                    isBusy = false,
                    busyMessage = null,
                    statusToast = "Applied ${filter.label} to all pages"
                )
            }
            saveIndexAsync()
        }
    }

    fun rotatePage(docId: String, pageIndex: Int) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        val page = doc.pages.getOrNull(pageIndex) ?: return
        reprocessExistingPage(
            docId = docId,
            pageIndex = pageIndex,
            cropQuad = page.cropQuad,
            filter = page.filter,
            rotationDegrees = (page.rotationDegrees + 90) % 360,
            enhancement = page.enhancement,
            darkness = page.darkness,
            shadowRemoval = page.shadowRemoval
        )
    }

    fun reorderPage(docId: String, fromIndex: Int, toIndex: Int) {
        _uiState.update { state ->
            val docs = state.documents.map { d ->
                if (d.id != docId) d else {
                    val list = d.pages.toMutableList()
                    if (fromIndex in list.indices && toIndex in list.indices) {
                        val moved = list.removeAt(fromIndex)
                        list.add(toIndex, moved)
                    }
                    d.copy(pages = list, updatedAtMillis = System.currentTimeMillis())
                }
            }
            state.copy(
                documents = docs,
                activePageIndex = toIndex.coerceAtLeast(0)
            )
        }
        saveIndexAsync()
    }

    fun deletePage(docId: String, pageIndex: Int) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        if (doc.pages.size <= 1) {
            deleteDocument(docId)
            return
        }
        val removed = doc.pages.getOrNull(pageIndex)
        viewModelScope.launch(Dispatchers.IO) {
            removed?.let {
                runCatching { File(it.originalPath).delete() }
                runCatching { File(it.processedPath).delete() }
            }
        }
        _uiState.update { state ->
            val docs = state.documents.map { d ->
                if (d.id != docId) d else {
                    val remaining = d.pages.filterIndexed { idx, _ -> idx != pageIndex }
                    d.copy(pages = remaining, updatedAtMillis = System.currentTimeMillis())
                }
            }
            state.copy(
                documents = docs,
                activePageIndex = (pageIndex - 1).coerceAtLeast(0),
                statusToast = "Page deleted"
            )
        }
        saveIndexAsync()
    }

    fun renameDocument(docId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                documents = state.documents.map {
                    if (it.id == docId) it.copy(title = clean, updatedAtMillis = System.currentTimeMillis()) else it
                },
                statusToast = "Renamed to \"$clean\""
            )
        }
        saveIndexAsync()
    }

    fun copyDocument(docId: String) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Duplicating document...") }
            val copiedDoc = withContext(Dispatchers.IO) {
                val pageDir = File(storageDir, "pages").apply { mkdirs() }
                val newPages = doc.pages.map { p ->
                    val newId = UUID.randomUUID().toString()
                    val newOrig = File(pageDir, "${newId}_orig.jpg")
                    val newProc = File(pageDir, "${newId}_proc.jpg")
                    runCatching { File(p.originalPath).copyTo(newOrig, overwrite = true) }
                    runCatching { File(p.processedPath).copyTo(newProc, overwrite = true) }
                    p.copy(
                        id = newId,
                        originalPath = newOrig.absolutePath,
                        processedPath = newProc.absolutePath,
                        updatedAtMillis = System.currentTimeMillis()
                    )
                }
                doc.copy(
                    id = UUID.randomUUID().toString(),
                    title = "${doc.title} (Copy)",
                    pages = newPages,
                    createdAtMillis = System.currentTimeMillis(),
                    updatedAtMillis = System.currentTimeMillis(),
                    isNew = true
                )
            }
            _uiState.update {
                it.copy(
                    documents = listOf(copiedDoc) + it.documents,
                    isBusy = false,
                    busyMessage = null,
                    statusToast = "Copied \"${copiedDoc.title}\""
                )
            }
            saveIndexAsync()
        }
    }

    fun createFolder(folderName: String) {
        val clean = folderName.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            val updatedFolders = (state.folders + clean).distinct()
            state.copy(folders = updatedFolders, statusToast = "Folder \"$clean\" ready")
        }
        saveIndexAsync()
    }

    fun moveDocumentToFolder(docId: String, folderName: String) {
        val clean = folderName.trim().ifEmpty { "All Documents" }
        _uiState.update { state ->
            val updatedFolders = (state.folders + clean).distinct()
            state.copy(
                folders = updatedFolders,
                documents = state.documents.map {
                    if (it.id == docId) it.copy(folderName = clean, updatedAtMillis = System.currentTimeMillis()) else it
                },
                statusToast = "Moved to $clean"
            )
        }
        saveIndexAsync()
    }

    fun deleteDocument(docId: String) {
        val target = _uiState.value.documents.firstOrNull { it.id == docId }
        viewModelScope.launch(Dispatchers.IO) {
            target?.pages?.forEach { p ->
                runCatching { File(p.originalPath).delete() }
                runCatching { File(p.processedPath).delete() }
            }
        }
        _uiState.update { state ->
            val remaining = state.documents.filterNot { it.id == docId }
            val resetRoute = if (state.activeDocId == docId) FazaDocRoute.LIBRARY else state.activeRoute
            state.copy(
                documents = remaining,
                activeDocId = if (state.activeDocId == docId) null else state.activeDocId,
                activeRoute = resetRoute,
                statusToast = "Document deleted"
            )
        }
        saveIndexAsync()
    }

    fun compressDocumentInPlace(
        docId: String,
        qualityLevel: DocQualityLevel,
        highCompression: Boolean
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Compressing document...") }
            val compressedPages = withContext(Dispatchers.IO) {
                doc.pages.map { page ->
                    val bytes = FazaDocImageEngine.recompressImageBytes(
                        imagePath = page.processedPath,
                        qualityLevel = qualityLevel,
                        highCompression = highCompression
                    )
                    if (bytes != null) {
                        File(page.processedPath).writeBytes(bytes)
                        page.copy(sizeBytes = bytes.size.toLong(), updatedAtMillis = System.currentTimeMillis())
                    } else {
                        page
                    }
                }
            }
            val newSize = compressedPages.sumOf { it.sizeBytes }
            _uiState.update { state ->
                state.copy(
                    documents = state.documents.map {
                        if (it.id == docId) it.copy(pages = compressedPages, updatedAtMillis = System.currentTimeMillis()) else it
                    },
                    isBusy = false,
                    busyMessage = null,
                    statusToast = "Compressed to ${formatDocSize(newSize)}"
                )
            }
            saveIndexAsync()
        }
    }

    fun saveToGallery(docId: String) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Saving to Gallery...") }
            val count = withContext(Dispatchers.IO) {
                FazaDocPdfExporter.saveDocumentToGallery(appContext, doc)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = null,
                    statusToast = if (count > 0) "Saved $count page(s) to Gallery (Pictures/FAZA Doc)" else "Failed to save to Gallery"
                )
            }
        }
    }

    fun exportAndRun(
        docId: String,
        options: DocShareOptions,
        onReady: (File, String) -> Unit
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Preparing ${options.format.label}...") }
            val exported = withContext(Dispatchers.IO) {
                FazaDocPdfExporter.exportDocument(appContext, doc, options)
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = null) }
            if (exported != null) {
                onReady(exported.first, exported.second)
            } else {
                _uiState.update { it.copy(statusToast = "Export failed — please try again") }
            }
        }
    }

    fun exportFilesAndRun(
        docId: String,
        options: DocShareOptions,
        onReady: (List<File>, String) -> Unit
    ) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Preparing ${options.format.label}...") }
            val exported = withContext(Dispatchers.IO) {
                FazaDocPdfExporter.exportDocumentFiles(appContext, doc, options)
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = null) }
            if (exported != null && exported.first.isNotEmpty()) {
                onReady(exported.first, exported.second)
            } else {
                _uiState.update { it.copy(statusToast = "Export failed — please try again") }
            }
        }
    }

    fun exportPdfToExternalUri(docId: String, targetUri: Uri) {
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Saving PDF to Cloud / Storage...") }
            val ok = withContext(Dispatchers.IO) {
                val temp = File(FazaDocPdfExporter.exportDirectory(appContext), "cloud_${System.currentTimeMillis()}.pdf")
                val built = FazaDocPdfExporter.buildA4Pdf(doc, temp)
                if (!built) return@withContext false
                runCatching {
                    appContext.contentResolver.openOutputStream(targetUri)?.use { os ->
                        temp.inputStream().use { fis -> fis.copyTo(os) }
                    }
                    true
                }.getOrDefault(false)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = null,
                    statusToast = if (ok) "Saved PDF successfully" else "Could not save PDF to selected destination"
                )
            }
        }
    }

    fun deleteDocuments(docIds: Set<String>) {
        if (docIds.isEmpty()) return
        val targets = _uiState.value.documents.filter { it.id in docIds }
        if (targets.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { doc ->
                doc.pages.forEach { p ->
                    runCatching { File(p.originalPath).delete() }
                    runCatching { File(p.processedPath).delete() }
                }
            }
        }
        _uiState.update { state ->
            val remaining = state.documents.filterNot { it.id in docIds }
            val activeDeleted = state.activeDocId != null && state.activeDocId in docIds
            state.copy(
                documents = remaining,
                activeDocId = if (activeDeleted) null else state.activeDocId,
                activeRoute = if (activeDeleted) FazaDocRoute.LIBRARY else state.activeRoute,
                statusToast = "Deleted ${targets.size} document(s)"
            )
        }
        saveIndexAsync()
    }

    fun moveDocumentsToFolder(docIds: Set<String>, folderName: String) {
        if (docIds.isEmpty()) return
        val clean = folderName.trim().ifEmpty { "All Documents" }
        val now = System.currentTimeMillis()
        _uiState.update { state ->
            val updatedFolders = (state.folders + clean).distinct()
            val movedCount = state.documents.count { it.id in docIds }
            state.copy(
                folders = updatedFolders,
                documents = state.documents.map { doc ->
                    if (doc.id in docIds) doc.copy(folderName = clean, updatedAtMillis = now) else doc
                },
                statusToast = "Moved $movedCount document(s) to $clean"
            )
        }
        saveIndexAsync()
    }

    fun saveDocumentsToGallery(docIds: Set<String>) {
        val docs = _uiState.value.documents.filter { it.id in docIds }
        if (docs.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Saving ${docs.size} document(s) to Gallery...") }
            val totalPages = withContext(Dispatchers.IO) {
                docs.sumOf { doc -> FazaDocPdfExporter.saveDocumentToGallery(appContext, doc) }
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    busyMessage = null,
                    statusToast = if (totalPages > 0) {
                        "Saved $totalPages page(s) to Gallery (Pictures/FAZA Doc)"
                    } else {
                        "Failed to save to Gallery"
                    }
                )
            }
        }
    }

    fun exportMultipleDocumentsToPdf(
        docIds: Set<String>,
        onReady: (List<File>) -> Unit
    ) {
        val docs = _uiState.value.documents.filter { it.id in docIds }
        if (docs.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Preparing ${docs.size} PDF(s)...") }
            val files = withContext(Dispatchers.IO) {
                docs.mapNotNull { doc ->
                    FazaDocPdfExporter.exportDocument(appContext, doc, DocShareOptions())?.first
                }
            }
            _uiState.update { it.copy(isBusy = false, busyMessage = null) }
            if (files.isNotEmpty()) {
                onReady(files)
            } else {
                _uiState.update { it.copy(statusToast = "Export failed — please try again") }
            }
        }
    }

    fun rotatePages(docId: String, pageIds: Set<String>) {
        if (pageIds.isEmpty()) return
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, busyMessage = "Rotating ${pageIds.size} page(s)...") }
            val updatedPages = withContext(Dispatchers.IO) {
                doc.pages.map { page ->
                    if (page.id !in pageIds) {
                        page
                    } else {
                        val nextRot = (page.rotationDegrees + 90) % 360
                        val size = FazaDocImageEngine.processPageToFile(
                            originalPath = page.originalPath,
                            outputFile = File(page.processedPath),
                            rotationDegrees = nextRot,
                            cropQuad = page.cropQuad,
                            filter = page.filter,
                            enhancement = page.enhancement,
                            darkness = page.darkness,
                            shadowRemoval = page.shadowRemoval
                        )
                        page.copy(
                            rotationDegrees = nextRot,
                            sizeBytes = size,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    }
                }
            }
            _uiState.update { state ->
                state.copy(
                    documents = state.documents.map {
                        if (it.id == docId) it.copy(pages = updatedPages, updatedAtMillis = System.currentTimeMillis()) else it
                    },
                    isBusy = false,
                    busyMessage = null,
                    statusToast = "Rotated ${pageIds.size} page(s)"
                )
            }
            saveIndexAsync()
        }
    }

    fun deletePages(docId: String, pageIds: Set<String>) {
        if (pageIds.isEmpty()) return
        val doc = _uiState.value.documents.firstOrNull { it.id == docId } ?: return
        val remaining = doc.pages.filterNot { it.id in pageIds }
        if (remaining.isEmpty()) {
            deleteDocument(docId)
            return
        }
        val removed = doc.pages.filter { it.id in pageIds }
        viewModelScope.launch(Dispatchers.IO) {
            removed.forEach { p ->
                runCatching { File(p.originalPath).delete() }
                runCatching { File(p.processedPath).delete() }
            }
        }
        _uiState.update { state ->
            state.copy(
                documents = state.documents.map { d ->
                    if (d.id != docId) d else d.copy(pages = remaining, updatedAtMillis = System.currentTimeMillis())
                },
                activePageIndex = state.activePageIndex.coerceIn(0, remaining.lastIndex),
                statusToast = "Deleted ${removed.size} page(s)"
            )
        }
        saveIndexAsync()
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            }
        }.getOrNull()
    }

    fun defaultDocTitle(): String {
        val fmt = SimpleDateFormat("dd MMM yyyy h-mm a", Locale.US)
        return "FAZA Doc ${fmt.format(Date())}"
    }

    private fun loadIndex() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { if (!storageDir.exists()) storageDir.mkdirs() }
            if (!indexFile.exists()) return@launch
            runCatching {
                val root = JSONObject(indexFile.readText())
                val sort = DocSortOption.entries.firstOrNull { it.name == root.optString("sort") } ?: DocSortOption.DATE_NEWEST
                val viewMode = DocViewMode.entries.firstOrNull { it.name == root.optString("viewMode") } ?: DocViewMode.LIST
                val showCrop = root.optBoolean("showCropAfterCapture", true)
                val defaultFilter = DocFilterPreset.entries.firstOrNull { it.name == root.optString("defaultFilter") }
                    ?: DocFilterPreset.VIVID_LIGHT

                val foldersArr = root.optJSONArray("folders")
                val folders = mutableListOf("All Documents")
                if (foldersArr != null) {
                    for (i in 0 until foldersArr.length()) {
                        val f = foldersArr.optString(i)
                        if (f.isNotBlank() && f !in folders) folders.add(f)
                    }
                } else {
                    folders.addAll(listOf("Invoices", "ID Cards", "Personal"))
                }

                val docsArr = root.optJSONArray("documents") ?: JSONArray()
                val docs = mutableListOf<FazaDocItem>()
                for (i in 0 until docsArr.length()) {
                    val dObj = docsArr.getJSONObject(i)
                    val pagesArr = dObj.optJSONArray("pages") ?: JSONArray()
                    val pages = mutableListOf<FazaDocPage>()
                    for (pIdx in 0 until pagesArr.length()) {
                        val pObj = pagesArr.getJSONObject(pIdx)
                        val procPath = pObj.optString("processedPath")
                        val origPath = pObj.optString("originalPath")
                        if (!File(procPath).exists() && !File(origPath).exists()) continue
                        val qObj = pObj.optJSONObject("cropQuad")
                        val quad = if (qObj != null) {
                            DocCropQuad(
                                topLeft = DocPointF(qObj.optDouble("tlx", 0.0).toFloat(), qObj.optDouble("tly", 0.0).toFloat()),
                                topRight = DocPointF(qObj.optDouble("trx", 1.0).toFloat(), qObj.optDouble("try", 0.0).toFloat()),
                                bottomRight = DocPointF(qObj.optDouble("brx", 1.0).toFloat(), qObj.optDouble("bry", 1.0).toFloat()),
                                bottomLeft = DocPointF(qObj.optDouble("blx", 0.0).toFloat(), qObj.optDouble("bly", 1.0).toFloat())
                            )
                        } else DocCropQuad.FULL
                        pages.add(
                            FazaDocPage(
                                id = pObj.optString("id", UUID.randomUUID().toString()),
                                originalPath = origPath,
                                processedPath = procPath,
                                filter = DocFilterPreset.entries.firstOrNull { it.name == pObj.optString("filter") }
                                    ?: DocFilterPreset.VIVID_LIGHT,
                                enhancement = pObj.optDouble("enhancement", 0.5).toFloat(),
                                darkness = pObj.optDouble("darkness", 0.5).toFloat(),
                                shadowRemoval = pObj.optDouble("shadowRemoval", 0.0).toFloat(),
                                rotationDegrees = pObj.optInt("rotation", 0),
                                cropQuad = quad,
                                sizeBytes = File(procPath).takeIf { it.exists() }?.length() ?: pObj.optLong("sizeBytes", 0L),
                                updatedAtMillis = pObj.optLong("updatedAt", System.currentTimeMillis())
                            )
                        )
                    }
                    if (pages.isNotEmpty()) {
                        docs.add(
                            FazaDocItem(
                                id = dObj.optString("id", UUID.randomUUID().toString()),
                                title = dObj.optString("title", "FAZA Doc"),
                                folderName = dObj.optString("folderName", "All Documents"),
                                pages = pages,
                                createdAtMillis = dObj.optLong("createdAt", System.currentTimeMillis()),
                                updatedAtMillis = dObj.optLong("updatedAt", System.currentTimeMillis()),
                                isNew = dObj.optBoolean("isNew", false),
                                scanMode = DocScanMode.entries.firstOrNull { it.name == dObj.optString("scanMode") }
                                    ?: DocScanMode.DOCUMENT
                            )
                        )
                    }
                }

                _uiState.update {
                    it.copy(
                        documents = docs,
                        folders = folders,
                        sortOption = sort,
                        viewMode = viewMode,
                        showCropAfterCapture = showCrop,
                        defaultFilter = defaultFilter
                    )
                }
            }
        }
    }

    private fun saveIndexAsync() {
        val snapshot = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val root = JSONObject().apply {
                    put("sort", snapshot.sortOption.name)
                    put("viewMode", snapshot.viewMode.name)
                    put("showCropAfterCapture", snapshot.showCropAfterCapture)
                    put("defaultFilter", snapshot.defaultFilter.name)
                    put("folders", JSONArray(snapshot.folders))
                    val docsArr = JSONArray()
                    snapshot.documents.forEach { d ->
                        val dObj = JSONObject().apply {
                            put("id", d.id)
                            put("title", d.title)
                            put("folderName", d.folderName)
                            put("createdAt", d.createdAtMillis)
                            put("updatedAt", d.updatedAtMillis)
                            put("isNew", d.isNew)
                            put("scanMode", d.scanMode.name)
                            val pagesArr = JSONArray()
                            d.pages.forEach { p ->
                                val qObj = JSONObject().apply {
                                    put("tlx", p.cropQuad.topLeft.x.toDouble())
                                    put("tly", p.cropQuad.topLeft.y.toDouble())
                                    put("trx", p.cropQuad.topRight.x.toDouble())
                                    put("try", p.cropQuad.topRight.y.toDouble())
                                    put("brx", p.cropQuad.bottomRight.x.toDouble())
                                    put("bry", p.cropQuad.bottomRight.y.toDouble())
                                    put("blx", p.cropQuad.bottomLeft.x.toDouble())
                                    put("bly", p.cropQuad.bottomLeft.y.toDouble())
                                }
                                pagesArr.put(
                                    JSONObject().apply {
                                        put("id", p.id)
                                        put("originalPath", p.originalPath)
                                        put("processedPath", p.processedPath)
                                        put("filter", p.filter.name)
                                        put("enhancement", p.enhancement.toDouble())
                                        put("darkness", p.darkness.toDouble())
                                        put("shadowRemoval", p.shadowRemoval.toDouble())
                                        put("rotation", p.rotationDegrees)
                                        put("cropQuad", qObj)
                                        put("sizeBytes", p.sizeBytes)
                                        put("updatedAt", p.updatedAtMillis)
                                    }
                                )
                            }
                            put("pages", pagesArr)
                        }
                        docsArr.put(dObj)
                    }
                    put("documents", docsArr)
                }
                val tmp = File(storageDir, "faza_doc_index.json.tmp")
                tmp.writeText(root.toString())
                tmp.renameTo(indexFile)
            }
        }
    }
}
