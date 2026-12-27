package com.example.extra.model

import java.util.UUID

enum class ExtraTool(
    val title: String,
    val badge: String,
    val description: String
) {
    PDF_TO_EXCEL(
        title = "PDF to Excel",
        badge = "XLSX",
        description = "Extract tables & structured data from PDF or scanned pages into editable .xlsx"
    ),
    PDF_TO_WORD(
        title = "PDF to Word",
        badge = "DOCX",
        description = "Convert PDFs & scans into editable .docx with headings, tables & images"
    ),
    EXCEL_TO_PDF(
        title = "Excel to PDF",
        badge = "PDF",
        description = "Export multi-sheet spreadsheets with orientation, paper size, margins & scaling"
    ),
    WORD_TO_PDF(
        title = "Word to PDF",
        badge = "PDF",
        description = "Turn Word documents into clean print-ready PDFs with preview & sharing"
    ),
    PHOTO_TO_OFFICE(
        title = "Photo to Excel / Word",
        badge = "OCR",
        description = "Scan gallery or camera photos offline into editable Excel tables or Word docs"
    ),
    OFFICE_EDITOR(
        title = "Excel & Word Editor",
        badge = "EDIT",
        description = "View, edit, format spreadsheets with formulas and rich Word documents offline"
    )
}

enum class ExtraDocType(val extension: String, val label: String, val mimeType: String) {
    PDF("pdf", "PDF", "application/pdf"),
    XLSX("xlsx", "Excel", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    XLS("xls", "Excel", "application/vnd.ms-excel"),
    DOCX("docx", "Word", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
    DOC("doc", "Word", "application/msword"),
    IMAGE("jpg", "Image", "image/jpeg");

    companion object {
        fun fromFileName(name: String): ExtraDocType {
            val ext = name.substringAfterLast('.', "").lowercase()
            return entries.firstOrNull { it.extension == ext } ?: when (ext) {
                "jpeg", "png", "webp" -> IMAGE
                else -> PDF
            }
        }
    }
}

enum class ExtraSortOption(val label: String) {
    DATE_DESC("Date"),
    NAME_ASC("Name"),
    TYPE_ASC("Type")
}

data class ExtraRecentDocument(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val filePath: String,
    val type: ExtraDocType,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val sourceSummary: String = ""
)

class UnsupportedOfficeFormatException(message: String) : Exception(message)

// -------------------- SPREADSHEET MODEL --------------------

enum class CellAlign(val ooxmlValue: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right")
}

data class CellStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val fontSizeSp: Int = 11,
    val textColorArgb: Long = 0xFF1A1C1E,
    val bgColorArgb: Long = 0x00000000, // 0 = transparent / default
    val align: CellAlign = CellAlign.LEFT
)

data class CellData(
    val rawValue: String = "",
    val style: CellStyle = CellStyle()
) {
    val isFormula: Boolean get() = rawValue.trimStart().startsWith("=")
}

data class CellCoord(val row: Int, val col: Int)

data class ExtraSheet(
    val name: String,
    val cells: Map<CellCoord, CellData> = emptyMap(),
    val columnWidthsDp: Map<Int, Float> = emptyMap(),
    val rowHeightsDp: Map<Int, Float> = emptyMap()
) {
    val maxRow: Int
        get() = (cells.keys.maxOfOrNull { it.row } ?: -1)

    val maxCol: Int
        get() = (cells.keys.maxOfOrNull { it.col } ?: -1)

    fun cellAt(row: Int, col: Int): CellData = cells[CellCoord(row, col)] ?: CellData()

    fun widthOf(col: Int): Float = columnWidthsDp[col] ?: 108f

    fun heightOf(row: Int): Float = rowHeightsDp[row] ?: 40f

    fun withCell(row: Int, col: Int, data: CellData): ExtraSheet {
        val next = cells.toMutableMap()
        if (data.rawValue.isEmpty() && data.style == CellStyle()) {
            next.remove(CellCoord(row, col))
        } else {
            next[CellCoord(row, col)] = data
        }
        return copy(cells = next)
    }

    fun toRows(minRows: Int = 1, minCols: Int = 1): List<List<String>> {
        val rCount = maxOf(maxRow + 1, minRows)
        val cCount = maxOf(maxCol + 1, minCols)
        return (0 until rCount).map { r ->
            (0 until cCount).map { c -> cellAt(r, c).rawValue }
        }
    }
}

data class ExtraWorkbook(
    val title: String = "Workbook",
    val sheets: List<ExtraSheet> = listOf(ExtraSheet(name = "Sheet1"))
)

// -------------------- WORD DOCUMENT MODEL --------------------

enum class DocAlign(val ooxmlValue: String, val label: String) {
    LEFT("left", "Left"),
    CENTER("center", "Center"),
    RIGHT("right", "Right"),
    JUSTIFY("both", "Justify")
}

enum class DocBlockType(val label: String) {
    HEADING_1("H1"),
    HEADING_2("H2"),
    HEADING_3("H3"),
    PARAGRAPH("Body"),
    BULLET("Bullet"),
    NUMBERED("List"),
    TABLE("Table"),
    IMAGE("Image")
}

data class DocBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: DocBlockType = DocBlockType.PARAGRAPH,
    val text: String = "",
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val fontSizeSp: Int = 12,
    val fontFamily: String = "Sans",
    val textColorArgb: Long = 0xFF1A1C1E,
    val align: DocAlign = DocAlign.LEFT,
    val spacingAfterDp: Int = 8,
    val tableRows: List<List<String>> = emptyList(),
    val imageBytes: ByteArray? = null,
    val imageCaption: String = ""
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DocBlock) return false
        return id == other.id &&
            type == other.type &&
            text == other.text &&
            bold == other.bold &&
            italic == other.italic &&
            underline == other.underline &&
            fontSizeSp == other.fontSizeSp &&
            fontFamily == other.fontFamily &&
            textColorArgb == other.textColorArgb &&
            align == other.align &&
            spacingAfterDp == other.spacingAfterDp &&
            tableRows == other.tableRows &&
            ((imageBytes == null && other.imageBytes == null) ||
                (imageBytes != null && other.imageBytes != null && imageBytes.contentEquals(other.imageBytes))) &&
            imageCaption == other.imageCaption
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + bold.hashCode()
        result = 31 * result + italic.hashCode()
        result = 31 * result + underline.hashCode()
        result = 31 * result + fontSizeSp
        result = 31 * result + fontFamily.hashCode()
        result = 31 * result + textColorArgb.hashCode()
        result = 31 * result + align.hashCode()
        result = 31 * result + spacingAfterDp
        result = 31 * result + tableRows.hashCode()
        result = 31 * result + (imageBytes?.contentHashCode() ?: 0)
        result = 31 * result + imageCaption.hashCode()
        return result
    }
}

data class ExtraWordDocument(
    val title: String = "Document",
    val headerText: String = "",
    val footerText: String = "",
    val blocks: List<DocBlock> = listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = ""))
)

// -------------------- PDF EXPORT OPTIONS --------------------

enum class PdfOrientation(val label: String) {
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape")
}

enum class PdfPaperSize(val label: String, val widthPt: Int, val heightPt: Int) {
    A4("A4", 595, 842),
    LETTER("Letter", 612, 792),
    LEGAL("Legal", 612, 1008),
    A3("A3", 842, 1191)
}

enum class PdfMargins(val label: String, val marginPt: Float) {
    NARROW("Narrow", 20f),
    NORMAL("Normal", 36f),
    WIDE("Wide", 56f)
}

enum class PdfScaling(val label: String, val factor: Float?) {
    FIT_TO_WIDTH("Fit Width", null),
    FIT_TO_PAGE("Fit Page", null),
    ACTUAL_100("100%", 1.0f),
    SCALE_75("75%", 0.75f),
    SCALE_50("50%", 0.50f)
}

data class ExcelPdfOptions(
    val selectedSheetIndices: Set<Int> = setOf(0),
    val orientation: PdfOrientation = PdfOrientation.LANDSCAPE,
    val paperSize: PdfPaperSize = PdfPaperSize.A4,
    val margins: PdfMargins = PdfMargins.NORMAL,
    val scaling: PdfScaling = PdfScaling.FIT_TO_WIDTH,
    val includeGridLines: Boolean = true,
    val includeHeaderFooter: Boolean = true
)

enum class PhotoExportTarget(val label: String, val extension: String) {
    EXCEL("Excel (.xlsx)", "xlsx"),
    WORD("Word (.docx)", "docx")
}

// -------------------- UI STATE --------------------

sealed class ExtraActiveScreen {
    data object Dashboard : ExtraActiveScreen()
    data class Converter(val tool: ExtraTool) : ExtraActiveScreen()
    data object ExcelEditor : ExtraActiveScreen()
    data object WordEditor : ExtraActiveScreen()
}

data class ConversionPreview(
    val title: String,
    val sourceName: String,
    val targetType: ExtraDocType,
    val workbook: ExtraWorkbook? = null,
    val wordDocument: ExtraWordDocument? = null,
    val outputFilePath: String? = null,
    val usedOcr: Boolean = false,
    val pageCount: Int = 1,
    val infoNote: String = ""
)

data class CellClipboard(
    val data: CellData,
    val isCut: Boolean,
    val sourceCoord: CellCoord,
    val sourceSheetIndex: Int
)

data class ExtraUiState(
    val screen: ExtraActiveScreen = ExtraActiveScreen.Dashboard,
    val recentDocuments: List<ExtraRecentDocument> = emptyList(),
    val searchQuery: String = "",
    val sortOption: ExtraSortOption = ExtraSortOption.DATE_DESC,
    val isBusy: Boolean = false,
    val progress: Float = 0f,
    val progressLabel: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val preview: ConversionPreview? = null,
    val importedSourceName: String? = null,
    val importedSourcePath: String? = null,
    val importedPhotoPaths: List<String> = emptyList(),
    val photoExportTarget: PhotoExportTarget = PhotoExportTarget.EXCEL,
    val excelPdfOptions: ExcelPdfOptions = ExcelPdfOptions(),
    val pendingPdfWorkbook: ExtraWorkbook? = null,
    val pendingPdfWordDoc: ExtraWordDocument? = null,
    // Excel editor state
    val editingWorkbook: ExtraWorkbook = ExtraWorkbook(),
    val editingExcelPath: String? = null,
    val activeSheetIndex: Int = 0,
    val selectedCell: CellCoord = CellCoord(0, 0),
    val clipboard: CellClipboard? = null,
    val isExcelDirty: Boolean = false,
    // Word editor state
    val editingWordDoc: ExtraWordDocument = ExtraWordDocument(),
    val editingWordPath: String? = null,
    val selectedBlockId: String? = null,
    val isWordDirty: Boolean = false
)
