package com.example.extra.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.extra.model.CellAlign
import com.example.extra.model.CellCoord
import com.example.extra.model.CellData
import com.example.extra.model.CellStyle
import com.example.extra.model.DocAlign
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExcelPdfOptions
import com.example.extra.model.ExtraSheet
import com.example.extra.model.ExtraWordDocument
import com.example.extra.model.ExtraWorkbook
import com.example.extra.model.PdfOrientation
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.image.JPEGFactory
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.text.TextPosition
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

data class PdfExtractionResult(
    val pages: List<List<PositionedLine>>,
    val pageImages: Map<Int, List<ByteArray>>, // 0-based page -> embedded images
    val usedOcr: Boolean,
    val totalPages: Int
)

/**
 * Offline PDF engine supporting:
 * - Structured text, table, and image extraction via PDFBox-Android (with automatic OCR fallback for scanned PDFs)
 * - Vector Excel-to-PDF rendering via PDFBox-Android with full page setup & multi-sheet support
 * - Vector Word-to-PDF rendering via PDFBox-Android with formatting, lists, tables, images, headers & footers
 * - Crisp PDF preview bitmap rendering via Android PdfRenderer
 */
object PdfEngine {

    private val pdfBoxInitialized = AtomicBoolean(false)

    private fun ensurePdfBox(context: Context) {
        if (pdfBoxInitialized.compareAndSet(false, true)) {
            runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
        }
    }

    suspend fun extractFromPdf(
        context: Context,
        pdfFile: File,
        extractImages: Boolean = false,
        maxPages: Int = 40,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): PdfExtractionResult {
        ensurePdfBox(context)
        val extractedPages = mutableListOf<List<PositionedLine>>()
        val extractedImages = mutableMapOf<Int, List<ByteArray>>()
        var totalPages = 0
        var usedOcr = false

        runCatching {
            PDDocument.load(pdfFile).use { doc ->
                totalPages = doc.numberOfPages.coerceAtMost(maxPages)
                for (p in 0 until totalPages) {
                    onProgress(
                        0.1f + (p.toFloat() / totalPages.coerceAtLeast(1)) * 0.45f,
                        "Reading page ${p + 1} of $totalPages…"
                    )
                    val stripper = PositionedTextCollector().apply {
                        startPage = p + 1
                        endPage = p + 1
                        sortByPosition = true
                    }
                    stripper.getText(doc)
                    extractedPages.add(stripper.buildLines())

                    if (extractImages) {
                        val imgs = mutableListOf<ByteArray>()
                        val resources = doc.getPage(p).resources
                        if (resources != null) {
                            for (name in resources.xObjectNames) {
                                if (imgs.size >= 4) break
                                runCatching {
                                    val xObj = resources.getXObject(name)
                                    if (xObj is PDImageXObject && xObj.width >= 64 && xObj.height >= 64) {
                                        val bmp = xObj.image
                                        if (bmp != null) {
                                            imgs.add(OcrEngine.compressBitmapToJpeg(bmp, maxSide = 1200, quality = 82))
                                            bmp.recycle()
                                        }
                                    }
                                }
                            }
                        }
                        if (imgs.isNotEmpty()) extractedImages[p] = imgs
                    }
                }
            }
        }

        // If PDFBox yielded no meaningful text (e.g. scanned/image-only PDF), run on-device ML Kit OCR
        val totalTextChars = extractedPages.sumOf { page -> page.sumOf { it.text.length } }
        if (totalTextChars < 20) {
            onProgress(0.55f, "Scanned PDF detected — running offline OCR…")
            val ocrPages = mutableListOf<List<PositionedLine>>()
            val previewBitmaps = renderPdfPreviewPages(pdfFile, maxPages = minOf(maxPages, 20), maxWidthPx = 1600)
            totalPages = maxOf(totalPages, previewBitmaps.size)
            previewBitmaps.forEachIndexed { idx, bmp ->
                onProgress(
                    0.55f + (idx.toFloat() / previewBitmaps.size.coerceAtLeast(1)) * 0.4f,
                    "OCR page ${idx + 1} of ${previewBitmaps.size}…"
                )
                val ocrLines = runCatching { OcrEngine.recognizeBitmap(bmp) }.getOrDefault(emptyList())
                ocrPages.add(ocrLines)
                bmp.recycle()
            }
            if (ocrPages.any { it.isNotEmpty() }) {
                usedOcr = true
                return PdfExtractionResult(
                    pages = ocrPages,
                    pageImages = extractedImages,
                    usedOcr = true,
                    totalPages = ocrPages.size
                )
            }
        }

        onProgress(0.95f, "Building document…")
        return PdfExtractionResult(
            pages = extractedPages,
            pageImages = extractedImages,
            usedOcr = usedOcr,
            totalPages = maxOf(totalPages, extractedPages.size)
        )
    }

    fun pdfExtractionToWorkbook(title: String, extraction: PdfExtractionResult): ExtraWorkbook {
        val sheets = extraction.pages.mapIndexedNotNull { idx, pageLines ->
            val rows = OcrEngine.linesToTableRows(pageLines)
            if (rows.isEmpty()) return@mapIndexedNotNull null
            val cells = mutableMapOf<CellCoord, CellData>()
            rows.forEachIndexed { r, row ->
                row.forEachIndexed { c, value ->
                    val style = if (r == 0) {
                        CellStyle(bold = true, bgColorArgb = 0xFFE8F0FE, fontSizeSp = 11)
                    } else {
                        CellStyle(fontSizeSp = 11)
                    }
                    cells[CellCoord(r, c)] = CellData(rawValue = value, style = style)
                }
            }
            ExtraSheet(name = "Page ${idx + 1}", cells = cells)
        }
        return ExtraWorkbook(
            title = title,
            sheets = sheets.ifEmpty { listOf(ExtraSheet("Sheet1")) }
        )
    }

    fun pdfExtractionToWordDoc(title: String, extraction: PdfExtractionResult): ExtraWordDocument {
        val allBlocks = mutableListOf<DocBlock>()
        extraction.pages.forEachIndexed { idx, pageLines ->
            if (idx > 0 && (pageLines.isNotEmpty() || extraction.pageImages[idx]?.isNotEmpty() == true)) {
                allBlocks.add(
                    DocBlock(
                        type = DocBlockType.HEADING_3,
                        text = "Page ${idx + 1}",
                        bold = true,
                        fontSizeSp = 13,
                        textColorArgb = 0xFF5F6368,
                        spacingAfterDp = 6
                    )
                )
            }
            allBlocks.addAll(OcrEngine.linesToWordBlocks(pageLines))
            extraction.pageImages[idx]?.forEach { imgBytes ->
                allBlocks.add(
                    DocBlock(
                        type = DocBlockType.IMAGE,
                        imageBytes = imgBytes,
                        align = DocAlign.CENTER,
                        spacingAfterDp = 10
                    )
                )
            }
        }
        return ExtraWordDocument(
            title = title,
            footerText = "Converted offline by FAZA Extra",
            blocks = allBlocks.ifEmpty { listOf(DocBlock(text = "No readable text found in PDF.")) }
        )
    }

    fun renderPdfPreviewPages(pdfFile: File, maxPages: Int = 8, maxWidthPx: Int = 1080): List<Bitmap> {
        if (!pdfFile.exists() || pdfFile.length() == 0L) return emptyList()
        val bitmaps = mutableListOf<Bitmap>()
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    val count = renderer.pageCount.coerceAtMost(maxPages)
                    for (i in 0 until count) {
                        renderer.openPage(i).use { page ->
                            val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.6f, 2.5f)
                            val w = (page.width * scale).toInt().coerceAtLeast(1)
                            val h = (page.height * scale).toInt().coerceAtLeast(1)
                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bmp)
                            canvas.drawColor(Color.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmaps.add(bmp)
                        }
                    }
                }
            }
        }
        return bitmaps
    }

    // -------------------- EXCEL TO PDF (VECTOR PDFBOX) --------------------

    fun renderExcelToPdf(
        workbook: ExtraWorkbook,
        options: ExcelPdfOptions,
        outputFile: File,
        context: Context? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Int {
        if (context != null) ensurePdfBox(context)
        val pageW = if (options.orientation == PdfOrientation.LANDSCAPE) {
            maxOf(options.paperSize.widthPt, options.paperSize.heightPt).toFloat()
        } else {
            minOf(options.paperSize.widthPt, options.paperSize.heightPt).toFloat()
        }
        val pageH = if (options.orientation == PdfOrientation.LANDSCAPE) {
            minOf(options.paperSize.widthPt, options.paperSize.heightPt).toFloat()
        } else {
            maxOf(options.paperSize.widthPt, options.paperSize.heightPt).toFloat()
        }
        val margin = options.margins.marginPt
        val contentW = (pageW - margin * 2).coerceAtLeast(120f)
        val headerSpace = if (options.includeHeaderFooter) 24f else 0f
        val footerSpace = if (options.includeHeaderFooter) 20f else 0f
        val contentTopFromBottom = pageH - margin - headerSpace
        val contentBottomFromBottom = margin + footerSpace
        val contentH = (contentTopFromBottom - contentBottomFromBottom).coerceAtLeast(120f)

        val selectedSheets = workbook.sheets.withIndex()
            .filter { options.selectedSheetIndices.isEmpty() || it.index in options.selectedSheetIndices }
            .map { it.value }
            .ifEmpty { workbook.sheets.take(1) }

        val pdf = PDDocument()
        var pageNumber = 1

        try {
            selectedSheets.forEachIndexed { sheetIdx, sheet ->
                onProgress(
                    0.1f + (sheetIdx.toFloat() / selectedSheets.size.coerceAtLeast(1)) * 0.8f,
                    "Rendering sheet \"${sheet.name}\"…"
                )
                val maxRow = (sheet.maxRow + 1).coerceAtLeast(1)
                val maxCol = (sheet.maxCol + 1).coerceAtLeast(1)
                val colWidths = FloatArray(maxCol) { c -> sheet.widthOf(c) * 0.78f }
                val totalRawW = colWidths.sum().coerceAtLeast(1f)
                val rowHeights = FloatArray(maxRow) { r -> (sheet.heightOf(r) * 0.58f).coerceAtLeast(18f) }
                val totalRawH = rowHeights.sum().coerceAtLeast(1f)

                val scale = when {
                    options.scaling.factor != null -> options.scaling.factor
                    options.scaling.label == "Fit Page" -> minOf(contentW / totalRawW, contentH / totalRawH).coerceIn(0.25f, 1.5f)
                    else -> (contentW / totalRawW).coerceIn(0.25f, 1.3f)
                }

                val scaledColW = FloatArray(maxCol) { c -> colWidths[c] * scale }
                val scaledRowH = FloatArray(maxRow) { r -> rowHeights[r] * scale }

                var startRow = 0
                while (startRow < maxRow) {
                    val page = PDPage(PDRectangle(pageW, pageH))
                    pdf.addPage(page)

                    var r = startRow
                    PDPageContentStream(pdf, page).use { cs ->
                        if (options.includeHeaderFooter) {
                            cs.setNonStrokingColor(0.28f, 0.33f, 0.41f)
                            drawSafeText(
                                cs = cs,
                                font = PDType1Font.HELVETICA_BOLD,
                                size = 9.5f,
                                x = margin,
                                y = pageH - margin - 10f,
                                text = "${workbook.title} - ${sheet.name}"
                            )
                            cs.setStrokingColor(0.8f, 0.84f, 0.88f)
                            cs.setLineWidth(0.7f)
                            cs.moveTo(margin, pageH - margin - 16f)
                            cs.lineTo(pageW - margin, pageH - margin - 16f)
                            cs.stroke()
                        }

                        var yTop = contentTopFromBottom
                        while (r < maxRow) {
                            val rh = scaledRowH[r]
                            if (r > startRow && yTop - rh < contentBottomFromBottom) break
                            val yBot = yTop - rh
                            var x = margin
                            for (c in 0 until maxCol) {
                                val cw = scaledColW[c]
                                if (x > pageW - margin) break
                                val clippedW = minOf(cw, pageW - margin - x)
                                val cell = sheet.cellAt(r, c)

                                if (cell.style.bgColorArgb != 0x00000000L) {
                                    setNonStrokingArgb(cs, cell.style.bgColorArgb)
                                    cs.addRect(x, yBot, clippedW, rh)
                                    cs.fill()
                                } else if (r == 0) {
                                    cs.setNonStrokingColor(0.945f, 0.961f, 0.976f)
                                    cs.addRect(x, yBot, clippedW, rh)
                                    cs.fill()
                                }

                                if (options.includeGridLines) {
                                    cs.setStrokingColor(0.8f, 0.835f, 0.882f)
                                    cs.setLineWidth(0.5f)
                                    cs.addRect(x, yBot, clippedW, rh)
                                    cs.stroke()
                                }

                                val display = FormulaEvaluator.displayValue(sheet, r, c)
                                if (display.isNotEmpty() && clippedW > 8f) {
                                    val font = selectType1Font("Sans", cell.style.bold, cell.style.italic)
                                    val fontSize = (cell.style.fontSizeSp * scale * 0.82f).coerceIn(5.5f, 15f)
                                    val safe = sanitizePdfText(display)
                                    val maxChars = ((clippedW - 6f) / (fontSize * 0.52f)).toInt().coerceAtLeast(1)
                                    val clipped = if (safe.length > maxChars) safe.take(maxChars) else safe
                                    val textW = measureTextWidth(font, fontSize, clipped)
                                    val tx = when (cell.style.align) {
                                        CellAlign.CENTER -> x + (clippedW - textW) / 2f
                                        CellAlign.RIGHT -> x + clippedW - textW - 3f
                                        CellAlign.LEFT -> x + 3f
                                    }.coerceAtLeast(x + 2f)
                                    val ty = yBot + (rh - fontSize * 0.72f) / 2f
                                    setNonStrokingArgb(cs, cell.style.textColorArgb)
                                    drawSafeText(cs, font, fontSize, tx, ty, clipped)
                                }
                                x += cw
                            }
                            yTop = yBot
                            r++
                        }

                        if (options.includeHeaderFooter) {
                            cs.setNonStrokingColor(0.39f, 0.45f, 0.55f)
                            val label = "Page $pageNumber"
                            val lw = measureTextWidth(PDType1Font.HELVETICA, 8.5f, label)
                            drawSafeText(cs, PDType1Font.HELVETICA, 8.5f, pageW - margin - lw, margin - 8f, label)
                        }
                    }
                    pageNumber++
                    startRow = if (r == startRow) r + 1 else r
                }
            }

            outputFile.parentFile?.mkdirs()
            pdf.save(outputFile)
            onProgress(1f, "PDF ready!")
            return pageNumber - 1
        } finally {
            pdf.close()
        }
    }

    // -------------------- WORD TO PDF (VECTOR PDFBOX) --------------------

    fun renderWordToPdf(
        doc: ExtraWordDocument,
        outputFile: File,
        context: Context? = null,
        onProgress: (Float, String) -> Unit = { _, _ -> }
    ): Int {
        if (context != null) ensurePdfBox(context)
        val pageW = PDRectangle.A4.width
        val pageH = PDRectangle.A4.height
        val margin = 44f
        val contentW = pageW - margin * 2
        val topY = pageH - margin - if (doc.headerText.isNotBlank()) 22f else 0f
        val bottomY = margin + if (doc.footerText.isNotBlank()) 24f else 14f

        val pdf = PDDocument()
        var pageNum = 1
        var currentPage = PDPage(PDRectangle.A4)
        pdf.addPage(currentPage)
        var cs = PDPageContentStream(pdf, currentPage)
        var y = topY
        var numberedIndex = 1

        fun drawHeaderFooter() {
            cs.setNonStrokingColor(0.39f, 0.45f, 0.55f)
            if (doc.headerText.isNotBlank()) {
                val safeHdr = sanitizePdfText(doc.headerText)
                val hw = measureTextWidth(PDType1Font.HELVETICA, 8.5f, safeHdr)
                drawSafeText(cs, PDType1Font.HELVETICA, 8.5f, (pageW - hw) / 2f, pageH - margin - 6f, safeHdr)
                cs.setStrokingColor(0.88f, 0.91f, 0.94f)
                cs.setLineWidth(0.6f)
                cs.moveTo(margin, pageH - margin - 12f)
                cs.lineTo(pageW - margin, pageH - margin - 12f)
                cs.stroke()
            }
            val footerStr = sanitizePdfText(
                if (doc.footerText.isNotBlank()) "${doc.footerText}  •  Page $pageNum" else "Page $pageNum"
            )
            val fw = measureTextWidth(PDType1Font.HELVETICA, 8.5f, footerStr)
            drawSafeText(cs, PDType1Font.HELVETICA, 8.5f, (pageW - fw) / 2f, margin - 6f, footerStr)
        }

        fun newPage() {
            drawHeaderFooter()
            cs.close()
            pageNum++
            currentPage = PDPage(PDRectangle.A4)
            pdf.addPage(currentPage)
            cs = PDPageContentStream(pdf, currentPage)
            y = topY
        }

        try {
            val total = doc.blocks.size.coerceAtLeast(1)
            doc.blocks.forEachIndexed { idx, block ->
                onProgress(0.1f + (idx.toFloat() / total) * 0.85f, "Formatting block ${idx + 1} of $total…")
                if (block.type != DocBlockType.NUMBERED) numberedIndex = 1

                when (block.type) {
                    DocBlockType.TABLE -> {
                        val rows = block.tableRows
                        if (rows.isEmpty()) return@forEachIndexed
                        val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
                        val colW = contentW / colCount
                        val rowH = 22f
                        rows.forEachIndexed { rIdx, row ->
                            if (y - rowH < bottomY) newPage()
                            val yBot = y - rowH
                            for (cIdx in 0 until colCount) {
                                val x = margin + cIdx * colW
                                if (rIdx == 0) {
                                    cs.setNonStrokingColor(0.91f, 0.93f, 0.96f)
                                    cs.addRect(x, yBot, colW, rowH)
                                    cs.fill()
                                }
                                cs.setStrokingColor(0.8f, 0.84f, 0.88f)
                                cs.setLineWidth(0.6f)
                                cs.addRect(x, yBot, colW, rowH)
                                cs.stroke()
                                val font = if (rIdx == 0) PDType1Font.HELVETICA_BOLD else PDType1Font.HELVETICA
                                val txt = sanitizePdfText(row.getOrNull(cIdx).orEmpty())
                                val maxChars = ((colW - 8f) / 5.2f).toInt().coerceAtLeast(1)
                                cs.setNonStrokingColor(0.12f, 0.16f, 0.23f)
                                drawSafeText(cs, font, 9.5f, x + 4f, yBot + 7f, txt.take(maxChars))
                            }
                            y = yBot
                        }
                        y -= block.spacingAfterDp.toFloat()
                    }

                    DocBlockType.IMAGE -> {
                        val bytes = block.imageBytes ?: return@forEachIndexed
                        val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                            ?: return@forEachIndexed
                        runCatching {
                            val pdImg = JPEGFactory.createFromImage(pdf, bmp, 0.82f)
                            val maxImgW = contentW * 0.9f
                            val maxImgH = (topY - bottomY) * 0.55f
                            val scale = minOf(maxImgW / bmp.width.coerceAtLeast(1), maxImgH / bmp.height.coerceAtLeast(1))
                            val drawW = bmp.width * scale
                            val drawH = bmp.height * scale
                            if (y - drawH < bottomY) newPage()
                            val x = when (block.align) {
                                DocAlign.CENTER -> (pageW - drawW) / 2f
                                DocAlign.RIGHT -> pageW - margin - drawW
                                else -> margin
                            }
                            cs.drawImage(pdImg, x, y - drawH, drawW, drawH)
                            y -= (drawH + 6f)
                            if (block.imageCaption.isNotBlank()) {
                                val cap = sanitizePdfText(block.imageCaption)
                                val cw = measureTextWidth(PDType1Font.HELVETICA_OBLIQUE, 9f, cap)
                                cs.setNonStrokingColor(0.39f, 0.45f, 0.55f)
                                drawSafeText(cs, PDType1Font.HELVETICA_OBLIQUE, 9f, (pageW - cw) / 2f, y - 9f, cap)
                                y -= 14f
                            }
                            y -= block.spacingAfterDp.toFloat()
                        }
                        bmp.recycle()
                    }

                    else -> {
                        val prefix = when (block.type) {
                            DocBlockType.BULLET -> "-  "
                            DocBlockType.NUMBERED -> "${numberedIndex++}.  "
                            else -> ""
                        }
                        val isBold = block.bold || block.type in setOf(
                            DocBlockType.HEADING_1,
                            DocBlockType.HEADING_2,
                            DocBlockType.HEADING_3
                        )
                        val font = selectType1Font(block.fontFamily, isBold, block.italic)
                        val size = block.fontSizeSp.toFloat().coerceIn(8f, 34f)
                        val indent = if (block.type == DocBlockType.BULLET || block.type == DocBlockType.NUMBERED) 14f else 0f
                        val maxW = (contentW - indent).coerceAtLeast(80f)
                        val lineH = size * 1.32f
                        val wrapped = wrapText(sanitizePdfText(prefix + block.text), font, size, maxW)

                        setNonStrokingArgb(cs, block.textColorArgb)
                        wrapped.forEach { line ->
                            if (y - lineH < bottomY) newPage()
                            val lw = measureTextWidth(font, size, line)
                            val x = when (block.align) {
                                DocAlign.CENTER -> margin + indent + (maxW - lw) / 2f
                                DocAlign.RIGHT -> margin + indent + (maxW - lw)
                                else -> margin + indent
                            }
                            y -= lineH
                            drawSafeText(cs, font, size, x, y, line)
                            if (block.underline && line.isNotBlank()) {
                                setStrokingArgb(cs, block.textColorArgb)
                                cs.setLineWidth(0.6f)
                                cs.moveTo(x, y - 1.5f)
                                cs.lineTo(x + lw, y - 1.5f)
                                cs.stroke()
                            }
                        }
                        y -= block.spacingAfterDp.toFloat()
                    }
                }
            }

            drawHeaderFooter()
            cs.close()
            outputFile.parentFile?.mkdirs()
            pdf.save(outputFile)
            onProgress(1f, "PDF ready!")
            return pageNum
        } finally {
            runCatching { cs.close() }
            pdf.close()
        }
    }

    private fun selectType1Font(family: String, bold: Boolean, italic: Boolean): PDType1Font = when (family) {
        "Serif" -> when {
            bold && italic -> PDType1Font.TIMES_BOLD_ITALIC
            bold -> PDType1Font.TIMES_BOLD
            italic -> PDType1Font.TIMES_ITALIC
            else -> PDType1Font.TIMES_ROMAN
        }
        "Mono" -> when {
            bold && italic -> PDType1Font.COURIER_BOLD_OBLIQUE
            bold -> PDType1Font.COURIER_BOLD
            italic -> PDType1Font.COURIER_OBLIQUE
            else -> PDType1Font.COURIER
        }
        else -> when {
            bold && italic -> PDType1Font.HELVETICA_BOLD_OBLIQUE
            bold -> PDType1Font.HELVETICA_BOLD
            italic -> PDType1Font.HELVETICA_OBLIQUE
            else -> PDType1Font.HELVETICA
        }
    }

    private fun setNonStrokingArgb(cs: PDPageContentStream, argb: Long) {
        val r = ((argb shr 16) and 0xFF).toInt() / 255f
        val g = ((argb shr 8) and 0xFF).toInt() / 255f
        val b = (argb and 0xFF).toInt() / 255f
        cs.setNonStrokingColor(r, g, b)
    }

    private fun setStrokingArgb(cs: PDPageContentStream, argb: Long) {
        val r = ((argb shr 16) and 0xFF).toInt() / 255f
        val g = ((argb shr 8) and 0xFF).toInt() / 255f
        val b = (argb and 0xFF).toInt() / 255f
        cs.setStrokingColor(r, g, b)
    }

    private fun sanitizePdfText(raw: String): String {
        val normalized = raw
            .replace("\r", "")
            .replace("\t", "  ")
            .replace("•", "-")
            .replace("—", "-")
            .replace("–", "-")
            .replace("“", "\"")
            .replace("”", "\"")
            .replace("‘", "'")
            .replace("’", "'")
            .replace("₹", "INR ")
            .replace("€", "EUR ")
        return buildString(normalized.length) {
            for (ch in normalized) {
                append(if (ch.code in 0x20..0x7E || ch == '\n') ch else ' ')
            }
        }
    }

    private fun measureTextWidth(font: PDType1Font, size: Float, text: String): Float =
        runCatching { font.getStringWidth(text) / 1000f * size }.getOrDefault(text.length * size * 0.5f)

    private fun drawSafeText(
        cs: PDPageContentStream,
        font: PDType1Font,
        size: Float,
        x: Float,
        y: Float,
        text: String
    ) {
        if (text.isEmpty()) return
        runCatching {
            cs.beginText()
            cs.setFont(font, size)
            cs.newLineAtOffset(x, y)
            cs.showText(text)
            cs.endText()
        }
    }

    private fun wrapText(text: String, font: PDType1Font, size: Float, maxWidth: Float): List<String> {
        val lines = mutableListOf<String>()
        text.split('\n').forEach { para ->
            if (para.isBlank()) {
                lines.add("")
                return@forEach
            }
            val words = para.split(' ')
            val cur = StringBuilder()
            words.forEach { w ->
                val candidate = if (cur.isEmpty()) w else "$cur $w"
                if (measureTextWidth(font, size, candidate) <= maxWidth) {
                    cur.clear()
                    cur.append(candidate)
                } else {
                    if (cur.isNotEmpty()) lines.add(cur.toString())
                    cur.clear()
                    cur.append(w)
                }
            }
            if (cur.isNotEmpty()) lines.add(cur.toString())
        }
        return lines.ifEmpty { listOf("") }
    }

    /**
     * Custom PDFTextStripper that captures each line with page coordinates and height.
     */
    private class PositionedTextCollector : PDFTextStripper() {
        private val tokens = mutableListOf<PositionedLine>()

        override fun writeString(text: String?, textPositions: MutableList<TextPosition>?) {
            if (text.isNullOrBlank() || textPositions.isNullOrEmpty()) return
            // Split wide horizontal gaps into separate cell tokens (preserves table columns)
            val sb = StringBuilder()
            var segLeft = textPositions.first().xDirAdj
            var segTop = textPositions.first().yDirAdj - textPositions.first().heightDir
            var segRight = textPositions.first().xDirAdj + textPositions.first().widthDirAdj
            var segBottom = textPositions.first().yDirAdj

            for (i in textPositions.indices) {
                val tp = textPositions[i]
                val x = tp.xDirAdj
                val w = tp.widthDirAdj.coerceAtLeast(2f)
                val h = tp.heightDir.coerceAtLeast(6f)
                val top = tp.yDirAdj - h
                val bottom = tp.yDirAdj
                val avgCharW = (w).coerceAtLeast(4f)
                val gap = x - segRight

                if (i > 0 && gap > avgCharW * 2.0f && sb.isNotBlank()) {
                    tokens.add(PositionedLine(sb.toString().trim(), segLeft, segTop, segRight, segBottom))
                    sb.clear()
                    segLeft = x
                    segTop = top
                    segRight = x + w
                    segBottom = bottom
                } else {
                    sb.append(tp.unicode)
                    segTop = minOf(segTop, top)
                    segRight = maxOf(segRight, x + w)
                    segBottom = maxOf(segBottom, bottom)
                }
            }
            if (sb.isNotBlank()) {
                tokens.add(PositionedLine(sb.toString().trim(), segLeft, segTop, segRight, segBottom))
            }
        }

        fun buildLines(): List<PositionedLine> {
            return tokens.filter { it.text.isNotBlank() }.sortedWith(
                compareBy({ it.midY }, { it.left })
            )
        }
    }
}
