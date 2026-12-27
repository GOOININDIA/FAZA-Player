package com.example.extra.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.extra.engine.DocxCodec
import com.example.extra.engine.ExtraDocumentRepository
import com.example.extra.engine.OcrEngine
import com.example.extra.engine.PdfEngine
import com.example.extra.engine.XlsxCodec
import com.example.extra.model.CellAlign
import com.example.extra.model.CellClipboard
import com.example.extra.model.CellCoord
import com.example.extra.model.CellData
import com.example.extra.model.CellStyle
import com.example.extra.model.ConversionPreview
import com.example.extra.model.DocAlign
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExcelPdfOptions
import com.example.extra.model.ExtraActiveScreen
import com.example.extra.model.ExtraDocType
import com.example.extra.model.ExtraRecentDocument
import com.example.extra.model.ExtraSheet
import com.example.extra.model.ExtraSortOption
import com.example.extra.model.ExtraTool
import com.example.extra.model.ExtraUiState
import com.example.extra.model.ExtraWordDocument
import com.example.extra.model.ExtraWorkbook
import com.example.extra.model.PhotoExportTarget
import com.example.extra.model.UnsupportedOfficeFormatException
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class FazaExtraViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val repo = ExtraDocumentRepository(application.applicationContext)
    private var activeJob: Job? = null

    private val _uiState = MutableStateFlow(
        ExtraUiState(recentDocuments = repo.loadRecentDocuments())
    )
    val uiState: StateFlow<ExtraUiState> = _uiState.asStateFlow()

    val visibleRecentDocuments: List<ExtraRecentDocument>
        get() = repo.filterAndSort(
            items = _uiState.value.recentDocuments,
            query = _uiState.value.searchQuery,
            sort = _uiState.value.sortOption
        )

    fun filteredRecentDocuments(state: ExtraUiState): List<ExtraRecentDocument> =
        repo.filterAndSort(state.recentDocuments, state.searchQuery, state.sortOption)

    fun refreshRecents() {
        _uiState.update { it.copy(recentDocuments = repo.loadRecentDocuments()) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setSortOption(option: ExtraSortOption) {
        _uiState.update { it.copy(sortOption = option) }
    }

    fun cancelActiveTask() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            it.copy(isBusy = false, progress = 0f, progressLabel = "", statusMessage = "Cancelled")
        }
    }

    // -------------------- NAVIGATION --------------------

    fun openTool(tool: ExtraTool) {
        _uiState.update {
            it.copy(
                screen = if (tool == ExtraTool.OFFICE_EDITOR) ExtraActiveScreen.Dashboard else ExtraActiveScreen.Converter(tool),
                preview = null,
                importedSourceName = null,
                importedSourcePath = null,
                importedPhotoPaths = if (tool == ExtraTool.PHOTO_TO_OFFICE) it.importedPhotoPaths else emptyList(),
                pendingPdfWorkbook = null,
                pendingPdfWordDoc = null,
                errorMessage = null,
                statusMessage = null
            )
        }
    }

    fun openConverter(tool: ExtraTool) = openTool(tool)

    fun backToDashboard() {
        activeJob?.cancel()
        _uiState.update {
            it.copy(
                screen = ExtraActiveScreen.Dashboard,
                isBusy = false,
                progress = 0f,
                progressLabel = "",
                preview = null,
                pendingPdfWorkbook = null,
                pendingPdfWordDoc = null
            )
        }
        refreshRecents()
    }

    // -------------------- RECENT DOCS ACTIONS --------------------

    fun openRecentDocument(doc: ExtraRecentDocument) {
        val file = File(doc.filePath)
        if (!file.exists()) {
            _uiState.update { it.copy(errorMessage = "File no longer exists on device.") }
            refreshRecents()
            return
        }
        when (doc.type) {
            ExtraDocType.XLSX, ExtraDocType.XLS -> openExcelFile(file)
            ExtraDocType.DOCX, ExtraDocType.DOC -> openWordFile(file)
            ExtraDocType.PDF -> {
                _uiState.update {
                    it.copy(
                        screen = ExtraActiveScreen.Converter(ExtraTool.PDF_TO_WORD),
                        importedSourceName = file.name,
                        importedSourcePath = file.absolutePath,
                        preview = ConversionPreview(
                            title = file.nameWithoutExtension,
                            sourceName = file.name,
                            targetType = ExtraDocType.PDF,
                            outputFilePath = file.absolutePath,
                            infoNote = "Ready to view, share, download, or convert."
                        )
                    )
                }
            }
            ExtraDocType.IMAGE -> {
                _uiState.update {
                    it.copy(
                        screen = ExtraActiveScreen.Converter(ExtraTool.PHOTO_TO_OFFICE),
                        importedPhotoPaths = listOf(file.absolutePath),
                        preview = null
                    )
                }
            }
        }
    }

    fun renameRecentDocument(id: String, newName: String) {
        val updated = repo.renameDocument(id, newName)
        _uiState.update { it.copy(recentDocuments = updated, statusMessage = "Renamed successfully") }
    }

    fun deleteRecentDocument(id: String) {
        val updated = repo.deleteDocument(id)
        _uiState.update { it.copy(recentDocuments = updated, statusMessage = "Document removed") }
    }

    fun shareRecentDocument(doc: ExtraRecentDocument) {
        val ok = repo.shareFile(doc)
        if (!ok) {
            _uiState.update { it.copy(errorMessage = "Unable to open share sheet for this file.") }
        }
    }

    fun downloadRecentDocument(doc: ExtraRecentDocument) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                repo.downloadToPublicDownloads(File(doc.filePath), doc.name, doc.type.mimeType)
            }
            result.onSuccess { location ->
                _uiState.update { it.copy(statusMessage = "Saved to $location") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "Failed to save file.") }
            }
        }
    }

    fun downloadAndShareFile(filePath: String, type: ExtraDocType, shareAfter: Boolean) {
        val file = File(filePath)
        if (!file.exists()) {
            _uiState.update { it.copy(errorMessage = "Output file is missing.") }
            return
        }
        val recents = repo.upsertRecentDocument(file = file, type = type, displayName = file.name, sourceSummary = "FAZA Extra")
        _uiState.update { it.copy(recentDocuments = recents) }
        if (shareAfter) {
            val doc = recents.firstOrNull { it.filePath == file.absolutePath }
                ?: ExtraRecentDocument(name = file.name, filePath = file.absolutePath, type = type, sizeBytes = file.length(), lastModifiedMs = file.lastModified())
            shareRecentDocument(doc)
        } else {
            viewModelScope.launch {
                val res = withContext(Dispatchers.IO) {
                    repo.downloadToPublicDownloads(file, file.name, type.mimeType)
                }
                res.onSuccess { loc ->
                    _uiState.update { it.copy(statusMessage = "Downloaded to $loc") }
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Could not save to Downloads.") }
                }
            }
        }
    }

    // -------------------- PDF TO EXCEL --------------------

    fun convertPdfToExcel(uri: Uri) {
        startJob {
            updateProgress(0.05f, "Importing PDF safely…")
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read selected PDF file.")
            val extraction = withContext(Dispatchers.IO) {
                PdfEngine.extractFromPdf(
                    context = getApplication(),
                    pdfFile = imported,
                    extractImages = false,
                    onProgress = { p, lbl -> updateProgress(p * 0.85f, lbl) }
                )
            }
            updateProgress(0.92f, "Building Excel workbook…")
            val workbook = withContext(Dispatchers.IO) {
                PdfEngine.pdfExtractionToWorkbook(imported.nameWithoutExtension, extraction)
            }
            val outFile = repo.createExportFile(imported.nameWithoutExtension, "xlsx")
            withContext(Dispatchers.IO) { XlsxCodec.writeWorkbook(workbook, outFile) }
            val recents = repo.upsertRecentDocument(
                file = outFile,
                type = ExtraDocType.XLSX,
                displayName = outFile.name,
                sourceSummary = if (extraction.usedOcr) "From PDF (OCR)" else "From PDF"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 1f,
                    progressLabel = "",
                    recentDocuments = recents,
                    importedSourceName = imported.name,
                    importedSourcePath = imported.absolutePath,
                    preview = ConversionPreview(
                        title = outFile.nameWithoutExtension,
                        sourceName = imported.name,
                        targetType = ExtraDocType.XLSX,
                        workbook = workbook,
                        outputFilePath = outFile.absolutePath,
                        usedOcr = extraction.usedOcr,
                        pageCount = extraction.totalPages,
                        infoNote = if (extraction.usedOcr) {
                            "Extracted offline with ML Kit OCR across ${extraction.totalPages} page(s)."
                        } else {
                            "Extracted ${workbook.sheets.size} sheet(s) from ${extraction.totalPages} page(s)."
                        }
                    ),
                    statusMessage = "Excel file ready to preview & download"
                )
            }
        }
    }

    // -------------------- PDF TO WORD --------------------

    fun convertPdfToWord(uri: Uri) {
        startJob {
            updateProgress(0.05f, "Importing PDF safely…")
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read selected PDF file.")
            val extraction = withContext(Dispatchers.IO) {
                PdfEngine.extractFromPdf(
                    context = getApplication(),
                    pdfFile = imported,
                    extractImages = true,
                    onProgress = { p, lbl -> updateProgress(p * 0.85f, lbl) }
                )
            }
            updateProgress(0.92f, "Building Word document…")
            val wordDoc = withContext(Dispatchers.IO) {
                PdfEngine.pdfExtractionToWordDoc(imported.nameWithoutExtension, extraction)
            }
            val outFile = repo.createExportFile(imported.nameWithoutExtension, "docx")
            withContext(Dispatchers.IO) { DocxCodec.writeDocument(wordDoc, outFile) }
            val recents = repo.upsertRecentDocument(
                file = outFile,
                type = ExtraDocType.DOCX,
                displayName = outFile.name,
                sourceSummary = if (extraction.usedOcr) "From PDF (OCR)" else "From PDF"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 1f,
                    progressLabel = "",
                    recentDocuments = recents,
                    importedSourceName = imported.name,
                    importedSourcePath = imported.absolutePath,
                    preview = ConversionPreview(
                        title = outFile.nameWithoutExtension,
                        sourceName = imported.name,
                        targetType = ExtraDocType.DOCX,
                        wordDocument = wordDoc,
                        outputFilePath = outFile.absolutePath,
                        usedOcr = extraction.usedOcr,
                        pageCount = extraction.totalPages,
                        infoNote = if (extraction.usedOcr) {
                            "Scanned PDF converted offline via ML Kit OCR."
                        } else {
                            "Extracted ${wordDoc.blocks.size} block(s) across ${extraction.totalPages} page(s)."
                        }
                    ),
                    statusMessage = "Word document ready to preview & download"
                )
            }
        }
    }

    // -------------------- EXCEL TO PDF --------------------

    fun importExcelForPdf(uri: Uri) {
        startJob {
            updateProgress(0.2f, "Reading spreadsheet…")
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read selected Excel file.")
            val workbook = withContext(Dispatchers.IO) { XlsxCodec.readWorkbook(imported) }
            val allSheetIndices = workbook.sheets.indices.toSet()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    importedSourceName = imported.name,
                    importedSourcePath = imported.absolutePath,
                    pendingPdfWorkbook = workbook,
                    excelPdfOptions = it.excelPdfOptions.copy(selectedSheetIndices = allSheetIndices),
                    preview = null,
                    statusMessage = "Loaded ${workbook.sheets.size} worksheet(s). Customize options & convert."
                )
            }
        }
    }

    fun updateExcelPdfOptions(transform: (ExcelPdfOptions) -> ExcelPdfOptions) {
        _uiState.update { it.copy(excelPdfOptions = transform(it.excelPdfOptions)) }
    }

    fun generatePdfFromLoadedExcel() {
        val state = _uiState.value
        val wb = state.pendingPdfWorkbook ?: return
        val opts = state.excelPdfOptions
        if (opts.selectedSheetIndices.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Select at least one worksheet to export.") }
            return
        }
        startJob {
            val outFile = repo.createExportFile(wb.title, "pdf")
            val pages = withContext(Dispatchers.IO) {
                PdfEngine.renderExcelToPdf(wb, opts, outFile, getApplication()) { p, lbl -> updateProgress(p, lbl) }
            }
            val recents = repo.upsertRecentDocument(
                file = outFile,
                type = ExtraDocType.PDF,
                displayName = outFile.name,
                sourceSummary = "From Excel (${opts.selectedSheetIndices.size} sheet)"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 1f,
                    progressLabel = "",
                    recentDocuments = recents,
                    preview = ConversionPreview(
                        title = outFile.nameWithoutExtension,
                        sourceName = state.importedSourceName ?: wb.title,
                        targetType = ExtraDocType.PDF,
                        outputFilePath = outFile.absolutePath,
                        pageCount = pages,
                        infoNote = "$pages page(s) • ${opts.paperSize.label} ${opts.orientation.label}"
                    ),
                    statusMessage = "PDF created ($pages pages)"
                )
            }
        }
    }

    // -------------------- WORD TO PDF --------------------

    fun importAndConvertWordToPdf(uri: Uri) {
        startJob {
            updateProgress(0.15f, "Reading Word document…")
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read selected Word file.")
            val wordDoc = withContext(Dispatchers.IO) { DocxCodec.readDocument(imported) }
            val outFile = repo.createExportFile(wordDoc.title, "pdf")
            val pages = withContext(Dispatchers.IO) {
                PdfEngine.renderWordToPdf(wordDoc, outFile, getApplication()) { p, lbl -> updateProgress(0.25f + p * 0.7f, lbl) }
            }
            val recents = repo.upsertRecentDocument(
                file = outFile,
                type = ExtraDocType.PDF,
                displayName = outFile.name,
                sourceSummary = "From Word"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 1f,
                    progressLabel = "",
                    recentDocuments = recents,
                    importedSourceName = imported.name,
                    importedSourcePath = imported.absolutePath,
                    pendingPdfWordDoc = wordDoc,
                    preview = ConversionPreview(
                        title = outFile.nameWithoutExtension,
                        sourceName = imported.name,
                        targetType = ExtraDocType.PDF,
                        wordDocument = wordDoc,
                        outputFilePath = outFile.absolutePath,
                        pageCount = pages,
                        infoNote = "$pages page(s) rendered offline."
                    ),
                    statusMessage = "PDF created ($pages pages)"
                )
            }
        }
    }

    // -------------------- PHOTO TO EXCEL / WORD (OCR) --------------------

    fun createCameraOutput(): Pair<File, Uri> = repo.createCameraCaptureFile()

    fun addPhotoUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                uris.mapNotNull { repo.copyUriToImports(it)?.absolutePath }
            }
            if (copied.isNotEmpty()) {
                _uiState.update {
                    it.copy(
                        importedPhotoPaths = (it.importedPhotoPaths + copied).distinct(),
                        preview = null,
                        statusMessage = "${copied.size} image(s) added"
                    )
                }
            }
        }
    }

    fun addCapturedPhotoFile(file: File) {
        if (file.exists() && file.length() > 0L) {
            _uiState.update {
                it.copy(
                    importedPhotoPaths = (it.importedPhotoPaths + file.absolutePath).distinct(),
                    preview = null,
                    statusMessage = "Photo captured"
                )
            }
        }
    }

    fun removePhotoAt(path: String) {
        _uiState.update {
            it.copy(importedPhotoPaths = it.importedPhotoPaths.filterNot { p -> p == path })
        }
    }

    fun clearPhotos() {
        _uiState.update { it.copy(importedPhotoPaths = emptyList(), preview = null) }
    }

    fun setPhotoExportTarget(target: PhotoExportTarget) {
        _uiState.update { it.copy(photoExportTarget = target, preview = null) }
    }

    fun convertPhotosWithOcr() {
        val state = _uiState.value
        val paths = state.importedPhotoPaths
        if (paths.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Select or capture at least one photo first.") }
            return
        }
        val target = state.photoExportTarget
        startJob {
            val allPages = mutableListOf<List<com.example.extra.engine.PositionedLine>>()
            val embeddedImgs = mutableListOf<ByteArray>()

            paths.forEachIndexed { idx, path ->
                updateProgress(
                    0.08f + (idx.toFloat() / paths.size) * 0.72f,
                    "Running offline OCR (${idx + 1}/${paths.size})…"
                )
                val file = File(path)
                val lines = withContext(Dispatchers.IO) {
                    OcrEngine.recognizeFile(getApplication(), file)
                }
                allPages.add(lines)
                if (target == PhotoExportTarget.WORD) {
                    withContext(Dispatchers.IO) {
                        OcrEngine.decodeScaledBitmap(path, maxSide = 1200)?.let { bmp ->
                            embeddedImgs.add(OcrEngine.compressBitmapToJpeg(bmp, maxSide = 1000, quality = 78))
                            bmp.recycle()
                        }
                    }
                }
            }

            updateProgress(0.88f, "Generating ${target.extension.uppercase()}…")
            val stamp = "Scan_${System.currentTimeMillis().toString().takeLast(5)}"

            if (target == PhotoExportTarget.EXCEL) {
                val sheets = allPages.mapIndexed { idx, lines ->
                    val rows = OcrEngine.linesToTableRows(lines)
                    val cells = mutableMapOf<CellCoord, CellData>()
                    rows.forEachIndexed { r, row ->
                        row.forEachIndexed { c, value ->
                            val st = if (r == 0) CellStyle(bold = true, bgColorArgb = 0xFFE8F0FE) else CellStyle()
                            cells[CellCoord(r, c)] = CellData(rawValue = value, style = st)
                        }
                    }
                    ExtraSheet(name = "Scan ${idx + 1}", cells = cells)
                }
                val wb = ExtraWorkbook(title = stamp, sheets = sheets.ifEmpty { listOf(ExtraSheet("Scan 1")) })
                val outFile = repo.createExportFile(stamp, "xlsx")
                withContext(Dispatchers.IO) { XlsxCodec.writeWorkbook(wb, outFile) }
                val recents = repo.upsertRecentDocument(outFile, ExtraDocType.XLSX, outFile.name, "OCR from ${paths.size} photo(s)")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        progress = 1f,
                        progressLabel = "",
                        recentDocuments = recents,
                        preview = ConversionPreview(
                            title = stamp,
                            sourceName = "${paths.size} image(s)",
                            targetType = ExtraDocType.XLSX,
                            workbook = wb,
                            outputFilePath = outFile.absolutePath,
                            usedOcr = true,
                            pageCount = paths.size,
                            infoNote = "Extracted ${wb.sheets.size} sheet(s) offline via ML Kit OCR."
                        ),
                        statusMessage = "Photo OCR converted to Excel"
                    )
                }
            } else {
                val blocks = mutableListOf<DocBlock>()
                allPages.forEachIndexed { idx, lines ->
                    if (idx > 0) {
                        blocks.add(DocBlock(type = DocBlockType.HEADING_2, text = "Scan ${idx + 1}", bold = true, fontSizeSp = 16))
                    }
                    val extracted = OcrEngine.linesToWordBlocks(lines)
                    if (extracted.isNotEmpty()) {
                        blocks.addAll(extracted)
                    } else {
                        blocks.add(DocBlock(text = "(No readable text detected on image ${idx + 1})"))
                    }
                    embeddedImgs.getOrNull(idx)?.let { img ->
                        blocks.add(DocBlock(type = DocBlockType.IMAGE, imageBytes = img, imageCaption = "Source scan ${idx + 1}", align = DocAlign.CENTER))
                    }
                }
                val doc = ExtraWordDocument(title = stamp, footerText = "Created offline with FAZA Extra OCR", blocks = blocks)
                val outFile = repo.createExportFile(stamp, "docx")
                withContext(Dispatchers.IO) { DocxCodec.writeDocument(doc, outFile) }
                val recents = repo.upsertRecentDocument(outFile, ExtraDocType.DOCX, outFile.name, "OCR from ${paths.size} photo(s)")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        progress = 1f,
                        progressLabel = "",
                        recentDocuments = recents,
                        preview = ConversionPreview(
                            title = stamp,
                            sourceName = "${paths.size} image(s)",
                            targetType = ExtraDocType.DOCX,
                            wordDocument = doc,
                            outputFilePath = outFile.absolutePath,
                            usedOcr = true,
                            pageCount = paths.size,
                            infoNote = "Combined ${paths.size} photo(s) into an editable Word document."
                        ),
                        statusMessage = "Photo OCR converted to Word"
                    )
                }
            }
        }
    }

    // -------------------- EXCEL EDITOR --------------------

    fun createNewWorkbook() {
        val wb = ExtraWorkbook(
            title = "Sheet_${System.currentTimeMillis().toString().takeLast(4)}",
            sheets = listOf(ExtraSheet("Sheet1"))
        )
        _uiState.update {
            it.copy(
                screen = ExtraActiveScreen.ExcelEditor,
                editingWorkbook = wb,
                editingExcelPath = null,
                activeSheetIndex = 0,
                selectedCell = CellCoord(0, 0),
                isExcelDirty = false
            )
        }
    }

    fun openExcelUri(uri: Uri) {
        startJob {
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read spreadsheet.")
            val wb = withContext(Dispatchers.IO) { XlsxCodec.readWorkbook(imported) }
            val recents = repo.upsertRecentDocument(imported, ExtraDocType.fromFileName(imported.name), imported.name, "Opened in Editor")
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    recentDocuments = recents,
                    screen = ExtraActiveScreen.ExcelEditor,
                    editingWorkbook = wb,
                    editingExcelPath = imported.absolutePath,
                    activeSheetIndex = 0,
                    selectedCell = CellCoord(0, 0),
                    isExcelDirty = false
                )
            }
        }
    }

    private fun openExcelFile(file: File) {
        startJob {
            val wb = withContext(Dispatchers.IO) { XlsxCodec.readWorkbook(file) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    screen = ExtraActiveScreen.ExcelEditor,
                    editingWorkbook = wb,
                    editingExcelPath = file.absolutePath,
                    activeSheetIndex = 0,
                    selectedCell = CellCoord(0, 0),
                    isExcelDirty = false
                )
            }
        }
    }

    fun openPreviewWorkbookInEditor(wb: ExtraWorkbook, filePath: String?) {
        _uiState.update {
            it.copy(
                screen = ExtraActiveScreen.ExcelEditor,
                editingWorkbook = wb,
                editingExcelPath = filePath,
                activeSheetIndex = 0,
                selectedCell = CellCoord(0, 0),
                isExcelDirty = false
            )
        }
    }

    fun renameWorkbookTitle(newTitle: String) {
        _uiState.update {
            it.copy(editingWorkbook = it.editingWorkbook.copy(title = newTitle.ifBlank { "Workbook" }), isExcelDirty = true)
        }
    }

    fun selectSheet(index: Int) {
        _uiState.update {
            val safe = index.coerceIn(0, (it.editingWorkbook.sheets.size - 1).coerceAtLeast(0))
            it.copy(activeSheetIndex = safe, selectedCell = CellCoord(0, 0))
        }
    }

    fun addSheet() {
        _uiState.update { st ->
            val sheets = st.editingWorkbook.sheets.toMutableList()
            val name = "Sheet${sheets.size + 1}"
            sheets.add(ExtraSheet(name))
            st.copy(
                editingWorkbook = st.editingWorkbook.copy(sheets = sheets),
                activeSheetIndex = sheets.lastIndex,
                selectedCell = CellCoord(0, 0),
                isExcelDirty = true
            )
        }
    }

    fun renameActiveSheet(newName: String) {
        val cleaned = newName.trim().take(31)
        if (cleaned.isEmpty()) return
        updateActiveSheet { it.copy(name = cleaned) }
    }

    fun deleteActiveSheet() {
        _uiState.update { st ->
            if (st.editingWorkbook.sheets.size <= 1) return@update st.copy(errorMessage = "At least one worksheet is required.")
            val sheets = st.editingWorkbook.sheets.toMutableList()
            sheets.removeAt(st.activeSheetIndex.coerceIn(sheets.indices))
            st.copy(
                editingWorkbook = st.editingWorkbook.copy(sheets = sheets),
                activeSheetIndex = (st.activeSheetIndex - 1).coerceAtLeast(0),
                selectedCell = CellCoord(0, 0),
                isExcelDirty = true
            )
        }
    }

    fun selectCell(coord: CellCoord) {
        _uiState.update { it.copy(selectedCell = coord) }
    }

    fun updateSelectedCellValue(rawValue: String) {
        val coord = _uiState.value.selectedCell
        updateActiveSheet { sheet ->
            val existing = sheet.cellAt(coord.row, coord.col)
            sheet.withCell(coord.row, coord.col, existing.copy(rawValue = rawValue))
        }
    }

    fun updateSelectedCellStyle(transform: (CellStyle) -> CellStyle) {
        val coord = _uiState.value.selectedCell
        updateActiveSheet { sheet ->
            val existing = sheet.cellAt(coord.row, coord.col)
            sheet.withCell(coord.row, coord.col, existing.copy(style = transform(existing.style)))
        }
    }

    fun copySelectedCell(isCut: Boolean) {
        val st = _uiState.value
        val sheet = st.editingWorkbook.sheets.getOrNull(st.activeSheetIndex) ?: return
        val data = sheet.cellAt(st.selectedCell.row, st.selectedCell.col)
        _uiState.update {
            it.copy(
                clipboard = CellClipboard(data, isCut, st.selectedCell, st.activeSheetIndex),
                statusMessage = if (isCut) "Cell cut" else "Cell copied"
            )
        }
    }

    fun pasteToSelectedCell() {
        val st = _uiState.value
        val clip = st.clipboard ?: return
        val target = st.selectedCell
        val sheets = st.editingWorkbook.sheets.toMutableList()
        val targetSheet = sheets.getOrNull(st.activeSheetIndex) ?: return
        sheets[st.activeSheetIndex] = targetSheet.withCell(target.row, target.col, clip.data)
        if (clip.isCut && (clip.sourceSheetIndex != st.activeSheetIndex || clip.sourceCoord != target)) {
            val srcSheet = sheets.getOrNull(clip.sourceSheetIndex)
            if (srcSheet != null) {
                sheets[clip.sourceSheetIndex] = srcSheet.withCell(clip.sourceCoord.row, clip.sourceCoord.col, CellData())
            }
        }
        _uiState.update {
            it.copy(
                editingWorkbook = it.editingWorkbook.copy(sheets = sheets),
                clipboard = if (clip.isCut) null else clip,
                isExcelDirty = true,
                statusMessage = "Pasted"
            )
        }
    }

    fun adjustSelectedColumnWidth(deltaDp: Float) {
        val col = _uiState.value.selectedCell.col
        updateActiveSheet { sheet ->
            val next = (sheet.widthOf(col) + deltaDp).coerceIn(64f, 300f)
            sheet.copy(columnWidthsDp = sheet.columnWidthsDp + (col to next))
        }
    }

    fun adjustSelectedRowHeight(deltaDp: Float) {
        val row = _uiState.value.selectedCell.row
        updateActiveSheet { sheet ->
            val next = (sheet.heightOf(row) + deltaDp).coerceIn(30f, 140f)
            sheet.copy(rowHeightsDp = sheet.rowHeightsDp + (row to next))
        }
    }

    fun saveExcelWorkbook(exportToDownloads: Boolean = false) {
        val wb = _uiState.value.editingWorkbook
        val currentPath = _uiState.value.editingExcelPath
        startJob {
            val target = if (currentPath != null && currentPath.endsWith(".xlsx", ignoreCase = true) &&
                File(currentPath).canonicalPath.startsWith(repo.workspaceDir().canonicalPath)
            ) {
                File(currentPath)
            } else {
                repo.createExportFile(wb.title, "xlsx")
            }
            withContext(Dispatchers.IO) { XlsxCodec.writeWorkbook(wb, target) }
            val recents = repo.upsertRecentDocument(target, ExtraDocType.XLSX, target.name, "Edited spreadsheet")
            var msg = "Saved ${target.name}"
            if (exportToDownloads) {
                val res = withContext(Dispatchers.IO) {
                    repo.downloadToPublicDownloads(target, target.name, ExtraDocType.XLSX.mimeType)
                }
                res.onSuccess { loc -> msg = "Exported to $loc" }
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    editingExcelPath = target.absolutePath,
                    recentDocuments = recents,
                    isExcelDirty = false,
                    statusMessage = msg
                )
            }
        }
    }

    fun exportEditingExcelToPdf() {
        val wb = _uiState.value.editingWorkbook
        val opts = _uiState.value.excelPdfOptions.copy(selectedSheetIndices = wb.sheets.indices.toSet())
        startJob {
            val outFile = repo.createExportFile(wb.title, "pdf")
            val pages = withContext(Dispatchers.IO) {
                PdfEngine.renderExcelToPdf(wb, opts, outFile, getApplication()) { p, lbl -> updateProgress(p, lbl) }
            }
            val recents = repo.upsertRecentDocument(outFile, ExtraDocType.PDF, outFile.name, "Exported from Excel Editor")
            val dl = withContext(Dispatchers.IO) {
                repo.downloadToPublicDownloads(outFile, outFile.name, ExtraDocType.PDF.mimeType)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    recentDocuments = recents,
                    statusMessage = dl.fold(
                        onSuccess = { loc -> "PDF ($pages pages) saved to $loc" },
                        onFailure = { "PDF ($pages pages) saved to Recents" }
                    )
                )
            }
        }
    }

    private fun updateActiveSheet(transform: (ExtraSheet) -> ExtraSheet) {
        _uiState.update { st ->
            val sheets = st.editingWorkbook.sheets.toMutableList()
            val idx = st.activeSheetIndex.coerceIn(0, sheets.lastIndex.coerceAtLeast(0))
            if (sheets.isEmpty()) return@update st
            sheets[idx] = transform(sheets[idx])
            st.copy(
                editingWorkbook = st.editingWorkbook.copy(sheets = sheets),
                isExcelDirty = true
            )
        }
    }

    // -------------------- WORD EDITOR --------------------

    fun createNewWordDoc() {
        val first = DocBlock(type = DocBlockType.HEADING_1, text = "Untitled Document", bold = true, fontSizeSp = 22)
        val body = DocBlock(type = DocBlockType.PARAGRAPH, text = "")
        val doc = ExtraWordDocument(
            title = "Doc_${System.currentTimeMillis().toString().takeLast(4)}",
            blocks = listOf(first, body)
        )
        _uiState.update {
            it.copy(
                screen = ExtraActiveScreen.WordEditor,
                editingWordDoc = doc,
                editingWordPath = null,
                selectedBlockId = body.id,
                isWordDirty = false
            )
        }
    }

    fun openWordUri(uri: Uri) {
        startJob {
            val imported = withContext(Dispatchers.IO) { repo.copyUriToImports(uri) }
                ?: error("Could not read Word document.")
            val doc = withContext(Dispatchers.IO) { DocxCodec.readDocument(imported) }
            val recents = repo.upsertRecentDocument(imported, ExtraDocType.fromFileName(imported.name), imported.name, "Opened in Editor")
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    recentDocuments = recents,
                    screen = ExtraActiveScreen.WordEditor,
                    editingWordDoc = doc,
                    editingWordPath = imported.absolutePath,
                    selectedBlockId = doc.blocks.firstOrNull()?.id,
                    isWordDirty = false
                )
            }
        }
    }

    private fun openWordFile(file: File) {
        startJob {
            val doc = withContext(Dispatchers.IO) { DocxCodec.readDocument(file) }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    screen = ExtraActiveScreen.WordEditor,
                    editingWordDoc = doc,
                    editingWordPath = file.absolutePath,
                    selectedBlockId = doc.blocks.firstOrNull()?.id,
                    isWordDirty = false
                )
            }
        }
    }

    fun openPreviewWordInEditor(doc: ExtraWordDocument, filePath: String?) {
        _uiState.update {
            it.copy(
                screen = ExtraActiveScreen.WordEditor,
                editingWordDoc = doc,
                editingWordPath = filePath,
                selectedBlockId = doc.blocks.firstOrNull()?.id,
                isWordDirty = false
            )
        }
    }

    fun updateWordMetadata(title: String? = null, header: String? = null, footer: String? = null) {
        _uiState.update { st ->
            st.copy(
                editingWordDoc = st.editingWordDoc.copy(
                    title = title ?: st.editingWordDoc.title,
                    headerText = header ?: st.editingWordDoc.headerText,
                    footerText = footer ?: st.editingWordDoc.footerText
                ),
                isWordDirty = true
            )
        }
    }

    fun selectBlock(blockId: String) {
        _uiState.update { it.copy(selectedBlockId = blockId) }
    }

    fun updateBlock(blockId: String, transform: (DocBlock) -> DocBlock) {
        _uiState.update { st ->
            val nextBlocks = st.editingWordDoc.blocks.map { if (it.id == blockId) transform(it) else it }
            st.copy(
                editingWordDoc = st.editingWordDoc.copy(blocks = nextBlocks),
                isWordDirty = true
            )
        }
    }

    fun addBlock(type: DocBlockType) {
        val newBlock = when (type) {
            DocBlockType.HEADING_1 -> DocBlock(id = UUID.randomUUID().toString(), type = type, bold = true, fontSizeSp = 22)
            DocBlockType.HEADING_2 -> DocBlock(id = UUID.randomUUID().toString(), type = type, bold = true, fontSizeSp = 18)
            DocBlockType.HEADING_3 -> DocBlock(id = UUID.randomUUID().toString(), type = type, bold = true, fontSizeSp = 15)
            DocBlockType.TABLE -> DocBlock(
                id = UUID.randomUUID().toString(),
                type = DocBlockType.TABLE,
                tableRows = listOf(
                    listOf("Column 1", "Column 2", "Column 3"),
                    listOf("", "", ""),
                    listOf("", "", "")
                )
            )
            else -> DocBlock(id = UUID.randomUUID().toString(), type = type, fontSizeSp = 12)
        }
        _uiState.update { st ->
            val list = st.editingWordDoc.blocks.toMutableList()
            val insertIdx = list.indexOfFirst { it.id == st.selectedBlockId }.let { if (it >= 0) it + 1 else list.size }
            list.add(insertIdx, newBlock)
            st.copy(
                editingWordDoc = st.editingWordDoc.copy(blocks = list),
                selectedBlockId = newBlock.id,
                isWordDirty = true
            )
        }
    }

    fun insertImageBlockFromUri(uri: Uri) {
        viewModelScope.launch {
            val bytes = withContext(Dispatchers.IO) {
                val copied = repo.copyUriToImports(uri) ?: return@withContext null
                val bmp = OcrEngine.decodeScaledBitmap(copied.absolutePath, maxSide = 1200) ?: return@withContext null
                val out = OcrEngine.compressBitmapToJpeg(bmp, maxSide = 1000, quality = 82)
                bmp.recycle()
                out
            } ?: return@launch
            val imgBlock = DocBlock(
                type = DocBlockType.IMAGE,
                imageBytes = bytes,
                align = DocAlign.CENTER,
                spacingAfterDp = 10
            )
            _uiState.update { st ->
                val list = st.editingWordDoc.blocks.toMutableList()
                val idx = list.indexOfFirst { it.id == st.selectedBlockId }.let { if (it >= 0) it + 1 else list.size }
                list.add(idx, imgBlock)
                st.copy(
                    editingWordDoc = st.editingWordDoc.copy(blocks = list),
                    selectedBlockId = imgBlock.id,
                    isWordDirty = true,
                    statusMessage = "Image inserted"
                )
            }
        }
    }

    fun deleteBlock(blockId: String) {
        _uiState.update { st ->
            val next = st.editingWordDoc.blocks.filterNot { it.id == blockId }
                .ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) }
            st.copy(
                editingWordDoc = st.editingWordDoc.copy(blocks = next),
                selectedBlockId = next.lastOrNull()?.id,
                isWordDirty = true
            )
        }
    }

    fun moveBlock(blockId: String, direction: Int) {
        _uiState.update { st ->
            val list = st.editingWordDoc.blocks.toMutableList()
            val idx = list.indexOfFirst { it.id == blockId }
            val targetIdx = idx + direction
            if (idx < 0 || targetIdx !in list.indices) return@update st
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            st.copy(
                editingWordDoc = st.editingWordDoc.copy(blocks = list),
                isWordDirty = true
            )
        }
    }

    fun saveWordDocument(exportToDownloads: Boolean = false) {
        val doc = _uiState.value.editingWordDoc
        val currentPath = _uiState.value.editingWordPath
        startJob {
            val target = if (currentPath != null && currentPath.endsWith(".docx", ignoreCase = true) &&
                File(currentPath).canonicalPath.startsWith(repo.workspaceDir().canonicalPath)
            ) {
                File(currentPath)
            } else {
                repo.createExportFile(doc.title, "docx")
            }
            withContext(Dispatchers.IO) { DocxCodec.writeDocument(doc, target) }
            val recents = repo.upsertRecentDocument(target, ExtraDocType.DOCX, target.name, "Edited document")
            var msg = "Saved ${target.name}"
            if (exportToDownloads) {
                val res = withContext(Dispatchers.IO) {
                    repo.downloadToPublicDownloads(target, target.name, ExtraDocType.DOCX.mimeType)
                }
                res.onSuccess { loc -> msg = "Exported to $loc" }
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    editingWordPath = target.absolutePath,
                    recentDocuments = recents,
                    isWordDirty = false,
                    statusMessage = msg
                )
            }
        }
    }

    fun exportEditingWordToPdf() {
        val doc = _uiState.value.editingWordDoc
        startJob {
            val outFile = repo.createExportFile(doc.title, "pdf")
            val pages = withContext(Dispatchers.IO) {
                PdfEngine.renderWordToPdf(doc, outFile, getApplication()) { p, lbl -> updateProgress(p, lbl) }
            }
            val recents = repo.upsertRecentDocument(outFile, ExtraDocType.PDF, outFile.name, "Exported from Word Editor")
            val dl = withContext(Dispatchers.IO) {
                repo.downloadToPublicDownloads(outFile, outFile.name, ExtraDocType.PDF.mimeType)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    progress = 0f,
                    progressLabel = "",
                    recentDocuments = recents,
                    statusMessage = dl.fold(
                        onSuccess = { loc -> "PDF ($pages pages) saved to $loc" },
                        onFailure = { "PDF ($pages pages) saved to Recents" }
                    )
                )
            }
        }
    }

    // -------------------- INTERNAL HELPERS --------------------

    private fun startJob(block: suspend () -> Unit) {
        activeJob?.cancel()
        _uiState.update { it.copy(isBusy = true, progress = 0.05f, progressLabel = "Processing…", errorMessage = null) }
        activeJob = viewModelScope.launch {
            try {
                block()
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: UnsupportedOfficeFormatException) {
                _uiState.update {
                    it.copy(isBusy = false, progress = 0f, progressLabel = "", errorMessage = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        progress = 0f,
                        progressLabel = "",
                        errorMessage = e.message?.takeIf { m -> m.isNotBlank() } ?: "Operation failed. Please try again."
                    )
                }
            }
        }
    }

    private fun updateProgress(progress: Float, label: String) {
        _uiState.update { it.copy(progress = progress.coerceIn(0f, 1f), progressLabel = label) }
    }
}
