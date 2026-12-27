package com.example.extra

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.extra.engine.DocxCodec
import com.example.extra.engine.ExtraDocumentRepository
import com.example.extra.engine.FormulaEvaluator
import com.example.extra.engine.OcrEngine
import com.example.extra.engine.PdfEngine
import com.example.extra.engine.PositionedLine
import com.example.extra.engine.XlsxCodec
import com.example.extra.model.CellAlign
import com.example.extra.model.CellCoord
import com.example.extra.model.CellData
import com.example.extra.model.CellStyle
import com.example.extra.model.DocAlign
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExcelPdfOptions
import com.example.extra.model.ExtraDocType
import com.example.extra.model.ExtraSheet
import com.example.extra.model.ExtraSortOption
import com.example.extra.model.ExtraWordDocument
import com.example.extra.model.ExtraWorkbook
import com.example.extra.model.UnsupportedOfficeFormatException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FazaExtraEngineTest {

    @Test
    fun formulaEvaluator_handlesAggregatesAndArithmetic() {
        val sheet = ExtraSheet(
            name = "Sales",
            cells = mapOf(
                CellCoord(0, 0) to CellData("10"),
                CellCoord(1, 0) to CellData("20"),
                CellCoord(2, 0) to CellData("30"),
                CellCoord(3, 0) to CellData("40"),
                CellCoord(0, 1) to CellData("=SUM(A1:A4)"),
                CellCoord(1, 1) to CellData("=AVERAGE(A1:A4)"),
                CellCoord(2, 1) to CellData("=MIN(A1:A4)"),
                CellCoord(3, 1) to CellData("=MAX(A1:A4)"),
                CellCoord(4, 1) to CellData("=COUNT(A1:A4)"),
                CellCoord(5, 1) to CellData("=(A1+A2)*2"),
                CellCoord(6, 1) to CellData("=10/0")
            )
        )

        assertEquals("100", FormulaEvaluator.displayValue(sheet, 0, 1))
        assertEquals("25", FormulaEvaluator.displayValue(sheet, 1, 1))
        assertEquals("10", FormulaEvaluator.displayValue(sheet, 2, 1))
        assertEquals("40", FormulaEvaluator.displayValue(sheet, 3, 1))
        assertEquals("4", FormulaEvaluator.displayValue(sheet, 4, 1))
        assertEquals("60", FormulaEvaluator.displayValue(sheet, 5, 1))
        assertEquals("#DIV/0!", FormulaEvaluator.displayValue(sheet, 6, 1))
        assertEquals("AA", FormulaEvaluator.columnIndexToLabel(26))
        assertEquals(26, FormulaEvaluator.labelToColumnIndex("AA"))
    }

    @Test
    fun xlsxCodec_roundTripsMultiSheetStylesFormulasAndSizes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "roundtrip_${System.nanoTime()}.xlsx")

        val headerStyle = CellStyle(
            bold = true,
            italic = true,
            fontSizeSp = 13,
            textColorArgb = 0xFF1D4ED8,
            bgColorArgb = 0xFFDBEAFE,
            align = CellAlign.CENTER
        )
        val sheet1 = ExtraSheet(
            name = "Q1 Budget",
            cells = mapOf(
                CellCoord(0, 0) to CellData("Item", headerStyle),
                CellCoord(0, 1) to CellData("Cost", headerStyle),
                CellCoord(1, 0) to CellData("Hosting"),
                CellCoord(1, 1) to CellData("120"),
                CellCoord(2, 0) to CellData("Domain"),
                CellCoord(2, 1) to CellData("30"),
                CellCoord(3, 0) to CellData("Total", CellStyle(bold = true)),
                CellCoord(3, 1) to CellData("=SUM(B2:B3)", CellStyle(bold = true, align = CellAlign.RIGHT))
            ),
            columnWidthsDp = mapOf(0 to 150f, 1 to 120f),
            rowHeightsDp = mapOf(0 to 52f)
        )
        val sheet2 = ExtraSheet(
            name = "Notes",
            cells = mapOf(CellCoord(0, 0) to CellData("Reviewed offline"))
        )

        XlsxCodec.writeWorkbook(ExtraWorkbook("Budget", listOf(sheet1, sheet2)), file)
        assertTrue(file.exists() && file.length() > 200)

        val read = XlsxCodec.readWorkbook(file)
        assertEquals(2, read.sheets.size)
        assertEquals("Q1 Budget", read.sheets[0].name)
        assertEquals("Notes", read.sheets[1].name)

        val headerCell = read.sheets[0].cellAt(0, 0)
        assertEquals("Item", headerCell.rawValue)
        assertTrue(headerCell.style.bold)
        assertTrue(headerCell.style.italic)
        assertEquals(CellAlign.CENTER, headerCell.style.align)
        assertEquals("=SUM(B2:B3)", read.sheets[0].cellAt(3, 1).rawValue)
        assertEquals("150", FormulaEvaluator.displayValue(read.sheets[0], 3, 1))
        assertEquals("Reviewed offline", read.sheets[1].cellAt(0, 0).rawValue)
    }

    @Test(expected = UnsupportedOfficeFormatException::class)
    fun xlsxCodec_rejectsLegacyBinaryOle2WithClearError() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val fakeOle = File(context.cacheDir, "legacy_${System.nanoTime()}.xls")
        fakeOle.writeBytes(
            byteArrayOf(0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(), 0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte(), 0x00)
        )
        XlsxCodec.readWorkbook(fakeOle)
    }

    @Test
    fun docxCodec_roundTripsHeadingsFormattingListsTablesAndHeaderFooter() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "roundtrip_${System.nanoTime()}.docx")

        val doc = ExtraWordDocument(
            title = "Proposal",
            headerText = "FAZA Extra Header",
            footerText = "Confidential",
            blocks = listOf(
                DocBlock(type = DocBlockType.HEADING_1, text = "Project Overview", bold = true, fontSizeSp = 22, align = DocAlign.CENTER),
                DocBlock(type = DocBlockType.PARAGRAPH, text = "This is a formatted body paragraph.", italic = true, underline = true, fontFamily = "Serif", textColorArgb = 0xFF1D4ED8, fontSizeSp = 13, spacingAfterDp = 12),
                DocBlock(type = DocBlockType.BULLET, text = "Offline first"),
                DocBlock(type = DocBlockType.NUMBERED, text = "Step one"),
                DocBlock(
                    type = DocBlockType.TABLE,
                    tableRows = listOf(
                        listOf("Feature", "Status"),
                        listOf("OCR", "Ready")
                    )
                )
            )
        )

        DocxCodec.writeDocument(doc, file)
        assertTrue(file.exists() && file.length() > 300)

        val read = DocxCodec.readDocument(file)
        assertEquals("FAZA Extra Header", read.headerText)
        assertEquals("Confidential", read.footerText)
        assertEquals(5, read.blocks.size)
        assertEquals(DocBlockType.HEADING_1, read.blocks[0].type)
        assertEquals("Project Overview", read.blocks[0].text)
        assertEquals(DocAlign.CENTER, read.blocks[0].align)

        val body = read.blocks[1]
        assertEquals("This is a formatted body paragraph.", body.text)
        assertTrue(body.italic)
        assertTrue(body.underline)
        assertEquals("Serif", body.fontFamily)

        assertEquals(DocBlockType.BULLET, read.blocks[2].type)
        assertEquals(DocBlockType.NUMBERED, read.blocks[3].type)
        assertEquals(DocBlockType.TABLE, read.blocks[4].type)
        assertEquals("OCR", read.blocks[4].tableRows[1][0])
        assertEquals("Ready", read.blocks[4].tableRows[1][1])
    }

    @Test
    fun ocrLayout_reconstructsTablesAndWordBlocks() {
        val lines = listOf(
            PositionedLine("INVOICE", 10f, 10f, 140f, 44f),
            PositionedLine("Item", 10f, 60f, 60f, 76f),
            PositionedLine("Amount", 180f, 60f, 250f, 76f),
            PositionedLine("Book", 10f, 90f, 60f, 106f),
            PositionedLine("15", 180f, 90f, 210f, 106f),
            PositionedLine("• Paid in full", 10f, 140f, 150f, 156f)
        )

        val table = OcrEngine.linesToTableRows(lines)
        assertTrue(table.size >= 3)
        assertEquals("Amount", table[1][1])
        assertEquals("15", table[2][1])

        val wordBlocks = OcrEngine.linesToWordBlocks(lines)
        assertTrue(wordBlocks.any { it.type == DocBlockType.HEADING_1 && it.text == "INVOICE" })
        assertTrue(wordBlocks.any { it.type == DocBlockType.TABLE })
        assertTrue(wordBlocks.any { it.type == DocBlockType.BULLET && it.text == "Paid in full" })
    }

    @Test
    fun pdfEngine_andRepository_exportManageSearchSortRenameAndDelete() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ExtraDocumentRepository(context)

        val wb = ExtraWorkbook(
            title = "Report",
            sheets = listOf(
                ExtraSheet(
                    name = "Sheet1",
                    cells = mapOf(
                        CellCoord(0, 0) to CellData("Quarter", CellStyle(bold = true)),
                        CellCoord(0, 1) to CellData("Revenue", CellStyle(bold = true)),
                        CellCoord(1, 0) to CellData("Q1"),
                        CellCoord(1, 1) to CellData("5000")
                    )
                )
            )
        )
        val excelPdf = repo.createExportFile("ReportExcel", "pdf")
        val excelPages = PdfEngine.renderExcelToPdf(wb, ExcelPdfOptions(), excelPdf, context)
        assertEquals(1, excelPages)
        assertTrue(excelPdf.exists() && excelPdf.length() > 0)

        val wordDoc = ExtraWordDocument(
            title = "Summary",
            headerText = "Header",
            footerText = "Footer",
            blocks = listOf(
                DocBlock(type = DocBlockType.HEADING_1, text = "Executive Summary", bold = true, fontSizeSp = 22),
                DocBlock(type = DocBlockType.PARAGRAPH, text = "All documents processed locally.")
            )
        )
        val wordPdf = repo.createExportFile("AlphaSummary", "pdf")
        val wordPages = PdfEngine.renderWordToPdf(wordDoc, wordPdf, context)
        assertEquals(1, wordPages)
        assertTrue(wordPdf.exists() && wordPdf.length() > 0)

        val r1 = repo.upsertRecentDocument(excelPdf, ExtraDocType.PDF, excelPdf.name, "From Excel")
        assertTrue(r1.isNotEmpty())
        val r2 = repo.upsertRecentDocument(wordPdf, ExtraDocType.PDF, wordPdf.name, "From Word")

        val byName = repo.filterAndSort(r2, "", ExtraSortOption.NAME_ASC)
        assertEquals("AlphaSummary.pdf", byName.first().name)

        val searched = repo.filterAndSort(r2, "excel", ExtraSortOption.DATE_DESC)
        assertTrue(searched.all { it.name.contains("Excel", ignoreCase = true) || it.sourceSummary.contains("Excel", ignoreCase = true) })

        val targetId = r2.first { it.name == "AlphaSummary.pdf" }.id
        val renamed = repo.renameDocument(targetId, "BetaSummary")
        assertTrue(renamed.any { it.name == "BetaSummary.pdf" })

        val deleted = repo.deleteDocument(targetId)
        assertFalse(deleted.any { it.id == targetId })
    }
}
