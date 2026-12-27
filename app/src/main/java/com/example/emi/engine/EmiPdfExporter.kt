package com.example.emi.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.emi.model.AmortizationRow
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EmiPdfReport(
    val title: String,
    val subtitle: String,
    val filePrefix: String,
    val summaryPairs: List<Pair<String, String>>,
    val note: String? = null,
    val schedule: List<AmortizationRow>
)

data class PdfExportOutcome(
    val fileName: String,
    val shareUri: Uri,
    val savedToDownloads: Boolean,
    val userMessage: String
)

object EmiPdfExporter {

    private const val PAGE_WIDTH = 595 // A4 pt
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 32f
    private const val MARGIN_TOP = 36f
    private const val MARGIN_BOTTOM = 36f

    fun export(context: Context, report: EmiPdfReport, saveToDownloads: Boolean): PdfExportOutcome {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "${report.filePrefix}_$timestamp.pdf"

        val exportDir = File(context.cacheDir, "faza_emi_exports").apply { mkdirs() }
        // Clean up old cached reports
        runCatching {
            exportDir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
        }
        val cacheFile = File(exportDir, fileName)

        val pdf = PdfDocument()
        try {
            renderPdf(pdf, report)
            FileOutputStream(cacheFile).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }

        var savedDownloads = false
        if (saveToDownloads && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            savedDownloads = runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/FAZA EMI")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val destUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching false
                resolver.openOutputStream(destUri)?.use { out ->
                    cacheFile.inputStream().use { input -> input.copyTo(out) }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(destUri, values, null, null)
                true
            }.getOrDefault(false)
        }

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            cacheFile
        )

        val message = when {
            saveToDownloads && savedDownloads -> "Saved to Downloads/FAZA EMI/$fileName"
            saveToDownloads -> "PDF generated: $fileName (ready to share)"
            else -> "PDF ready to share"
        }

        return PdfExportOutcome(
            fileName = fileName,
            shareUri = shareUri,
            savedToDownloads = savedDownloads,
            userMessage = message
        )
    }

    private fun renderPdf(pdf: PdfDocument, report: EmiPdfReport) {
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF151520.toInt()
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF525670.toInt()
            textSize = 10f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB31242.toInt()
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF525670.toInt()
            textSize = 9.5f
        }
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF151520.toInt()
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF4F4FA.toInt()
        }
        val accentBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFB31242.toInt()
        }
        val rowAltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFF9F9FC.toInt()
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFDDE0EC.toInt()
            strokeWidth = 0.8f
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1C1D28.toInt()
            textSize = 8.5f
        }
        val cellBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF151520.toInt()
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF777B91.toInt()
            textSize = 8f
        }

        val contentWidth = PAGE_WIDTH - 2f * MARGIN_H
        val generatedDate = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())

        val cols = floatArrayOf(
            MARGIN_H,                     // Month
            MARGIN_H + 46f,               // Opening
            MARGIN_H + 146f,              // EMI
            MARGIN_H + 240f,              // Principal
            MARGIN_H + 340f,              // Interest
            MARGIN_H + 436f               // Closing
        )
        val colEnd = PAGE_WIDTH - MARGIN_H
        val headers = listOf("Mo", "Opening Bal", "EMI", "Principal", "Interest", "Closing Bal")

        var pageNumber = 1
        var page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN_TOP

        fun drawFooter(c: Canvas, pNum: Int) {
            c.drawLine(MARGIN_H, PAGE_HEIGHT - MARGIN_BOTTOM + 2f, colEnd, PAGE_HEIGHT - MARGIN_BOTTOM + 2f, linePaint)
            c.drawText("FAZA Player • EMI Calculator Report • $generatedDate", MARGIN_H, PAGE_HEIGHT - 18f, footerPaint)
            footerPaint.textAlign = Paint.Align.RIGHT
            c.drawText("Page $pNum", colEnd, PAGE_HEIGHT - 18f, footerPaint)
            footerPaint.textAlign = Paint.Align.LEFT
        }

        fun drawTableHeader(c: Canvas, startY: Float): Float {
            c.drawRoundRect(RectF(MARGIN_H, startY, colEnd, startY + 20f), 4f, 4f, accentBarPaint)
            val thPaint = Paint(cellBoldPaint).apply { color = 0xFFFFFFFF.toInt() }
            for (i in headers.indices) {
                if (i == 0) {
                    thPaint.textAlign = Paint.Align.LEFT
                    c.drawText(headers[i], cols[i] + 6f, startY + 13.5f, thPaint)
                } else {
                    thPaint.textAlign = Paint.Align.RIGHT
                    val rightX = if (i == headers.lastIndex) colEnd - 6f else cols[i + 1] - 6f
                    c.drawText(headers[i], rightX, startY + 13.5f, thPaint)
                }
            }
            return startY + 22f
        }

        // Page 1 header band
        canvas.drawRoundRect(RectF(MARGIN_H, y, colEnd, y + 60f), 8f, 8f, headerBgPaint)
        canvas.drawRoundRect(RectF(MARGIN_H, y, MARGIN_H + 5f, y + 60f), 3f, 3f, accentBarPaint)
        canvas.drawText(report.title, MARGIN_H + 16f, y + 25f, titlePaint)
        canvas.drawText("${report.subtitle}  •  Generated $generatedDate", MARGIN_H + 16f, y + 43f, subtitlePaint)
        y += 76f

        // Summary block (2-column grid)
        canvas.drawText("CALCULATION SUMMARY", MARGIN_H, y, sectionPaint)
        y += 10f
        val pairRows = report.summaryPairs.chunked(2)
        val halfW = (contentWidth - 14f) / 2f
        for (pairRow in pairRows) {
            pairRow.forEachIndexed { colIdx, (label, value) ->
                val left = MARGIN_H + colIdx * (halfW + 14f)
                val right = left + halfW
                canvas.drawRoundRect(RectF(left, y, right, y + 24f), 5f, 5f, rowAltPaint)
                canvas.drawText(label, left + 8f, y + 15.5f, labelPaint)
                canvas.drawText(value, right - 8f, y + 15.5f, valuePaint)
            }
            y += 28f
        }

        if (!report.note.isNullOrBlank()) {
            y += 4f
            canvas.drawText(report.note.take(110), MARGIN_H, y + 10f, subtitlePaint)
            y += 18f
        }

        y += 10f
        canvas.drawText("MONTHLY REPAYMENT SCHEDULE (${report.schedule.size} Months)", MARGIN_H, y, sectionPaint)
        y += 10f
        y = drawTableHeader(canvas, y)

        val rowHeight = 16.5f
        report.schedule.forEachIndexed { idx, row ->
            if (y + rowHeight > PAGE_HEIGHT - MARGIN_BOTTOM - 10f) {
                drawFooter(canvas, pageNumber)
                pdf.finishPage(page)
                pageNumber++
                page = pdf.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN_TOP
                canvas.drawText("${report.title} — Schedule (cont.)", MARGIN_H, y + 10f, sectionPaint)
                y += 18f
                y = drawTableHeader(canvas, y)
            }

            if (idx % 2 == 1) {
                canvas.drawRect(MARGIN_H, y, colEnd, y + rowHeight, rowAltPaint)
            }

            val textY = y + 11.5f
            cellPaint.textAlign = Paint.Align.LEFT
            canvas.drawText(row.month.toString(), cols[0] + 6f, textY, cellPaint)

            cellPaint.textAlign = Paint.Align.RIGHT
            canvas.drawText(EmiMathEngine.formatInr(row.openingBalance), cols[2] - 6f, textY, cellPaint)
            canvas.drawText(EmiMathEngine.formatInr(row.emi), cols[3] - 6f, textY, cellPaint)
            canvas.drawText(EmiMathEngine.formatInr(row.principalPaid), cols[4] - 6f, textY, cellPaint)
            canvas.drawText(EmiMathEngine.formatInr(row.interestPaid), cols[5] - 6f, textY, cellPaint)
            canvas.drawText(EmiMathEngine.formatInr(row.closingBalance), colEnd - 6f, textY, cellPaint)

            y += rowHeight
            canvas.drawLine(MARGIN_H, y, colEnd, y, linePaint)
        }

        drawFooter(canvas, pageNumber)
        pdf.finishPage(page)
    }
}
