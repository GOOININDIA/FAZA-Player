package com.example.extra.engine

import com.example.extra.model.CellAlign
import com.example.extra.model.CellCoord
import com.example.extra.model.CellData
import com.example.extra.model.CellStyle
import com.example.extra.model.ExtraSheet
import com.example.extra.model.ExtraWorkbook
import com.example.extra.model.UnsupportedOfficeFormatException
import org.w3c.dom.Document
import org.w3c.dom.Element
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Pure-Kotlin offline OOXML (.xlsx) reader & writer.
 * Also supports SpreadsheetML XML (.xls) import and cleanly detects legacy binary OLE2 .xls files.
 */
object XlsxCodec {

    private val OLE2_MAGIC = byteArrayOf(
        0xD0.toByte(), 0xCF.toByte(), 0x11.toByte(), 0xE0.toByte(),
        0xA1.toByte(), 0xB1.toByte(), 0x1A.toByte(), 0xE1.toByte()
    )

    fun isOle2Binary(file: File): Boolean {
        if (!file.exists() || file.length() < 8) return false
        val header = ByteArray(8)
        file.inputStream().use { if (it.read(header) < 8) return false }
        return header.contentEquals(OLE2_MAGIC)
    }

    fun isZipArchive(file: File): Boolean {
        if (!file.exists() || file.length() < 4) return false
        val header = ByteArray(4)
        file.inputStream().use { if (it.read(header) < 4) return false }
        return header[0] == 'P'.code.toByte() && header[1] == 'K'.code.toByte()
    }

    fun writeWorkbook(workbook: ExtraWorkbook, outputFile: File) {
        val sheets = workbook.sheets.ifEmpty { listOf(ExtraSheet("Sheet1")) }

        // Build deduplicated shared strings and style table
        val sharedStrings = mutableListOf<String>()
        val sharedStringIndex = mutableMapOf<String, Int>()
        fun internString(text: String): Int =
            sharedStringIndex.getOrPut(text) {
                sharedStrings.add(text)
                sharedStrings.lastIndex
            }

        val defaultStyle = CellStyle()
        val styles = mutableListOf(defaultStyle)
        val styleIndexMap = mutableMapOf(defaultStyle to 0)
        fun internStyle(style: CellStyle): Int =
            styleIndexMap.getOrPut(style) {
                styles.add(style)
                styles.lastIndex
            }

        // Pre-pass to gather shared strings and styles
        sheets.forEach { sheet ->
            sheet.cells.values.forEach { cell ->
                internStyle(cell.style)
                if (!cell.isFormula && cell.rawValue.isNotEmpty() && cell.rawValue.toDoubleOrNull() == null) {
                    internString(cell.rawValue)
                }
            }
        }

        outputFile.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(outputFile)).use { zos ->
            fun putXml(path: String, xml: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(xml.toByteArray(StandardCharsets.UTF_8))
                zos.closeEntry()
            }

            putXml("[Content_Types].xml", buildContentTypes(sheets.size))
            putXml("_rels/.rels", buildRootRels())
            putXml("xl/workbook.xml", buildWorkbookXml(sheets))
            putXml("xl/_rels/workbook.xml.rels", buildWorkbookRels(sheets.size))
            putXml("xl/sharedStrings.xml", buildSharedStringsXml(sharedStrings))
            putXml("xl/styles.xml", buildStylesXml(styles))

            sheets.forEachIndexed { idx, sheet ->
                putXml(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    buildSheetXml(sheet, sharedStringIndex, styleIndexMap)
                )
            }
        }
    }

    fun readWorkbook(file: File): ExtraWorkbook {
        if (!file.exists()) throw IllegalArgumentException("File not found: ${file.name}")

        if (isZipArchive(file)) {
            return readOoxmlXlsx(file)
        }

        if (isOle2Binary(file)) {
            throw UnsupportedOfficeFormatException(
                "Legacy binary .xls (Excel 97–2003) files aren't supported offline in FAZA Extra. " +
                    "Please save the file as .xlsx and import it again."
            )
        }

        // Try SpreadsheetML XML (.xls XML export)
        val raw = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull().orEmpty()
        if (raw.contains("<Workbook", ignoreCase = true) || raw.contains("<Worksheet", ignoreCase = true)) {
            return readSpreadsheetMlXml(file.nameWithoutExtension, raw)
        }

        // Try CSV fallback if user opened a plain text spreadsheet
        if (raw.isNotBlank() && (raw.contains(',') || raw.contains('\t'))) {
            val sep = if (raw.lineSequence().firstOrNull()?.contains('\t') == true) '\t' else ','
            val cells = mutableMapOf<CellCoord, CellData>()
            raw.lineSequence().forEachIndexed { r, line ->
                if (line.isNotBlank()) {
                    splitCsvLine(line, sep).forEachIndexed { c, value ->
                        if (value.isNotEmpty()) {
                            cells[CellCoord(r, c)] = CellData(rawValue = value)
                        }
                    }
                }
            }
            return ExtraWorkbook(
                title = file.nameWithoutExtension.ifBlank { "Workbook" },
                sheets = listOf(ExtraSheet(name = "Sheet1", cells = cells))
            )
        }

        throw UnsupportedOfficeFormatException(
            "Unable to read \"${file.name}\". Please select a valid .xlsx Excel workbook."
        )
    }

    private fun readOoxmlXlsx(file: File): ExtraWorkbook {
        ZipFile(file).use { zip ->
            val sharedStrings = readSharedStrings(zip)
            val styles = readStyles(zip)
            val workbookEntry = zip.getEntry("xl/workbook.xml")
                ?: throw UnsupportedOfficeFormatException("Invalid .xlsx file: missing workbook.xml")
            val wbDoc = parseXml(zip.getInputStream(workbookEntry).readBytes())
            val relsMap = readWorkbookRels(zip)

            val sheetNodes = wbDoc.getElementsByTagNameNS("*", "sheet")
            val sheets = mutableListOf<ExtraSheet>()
            for (i in 0 until sheetNodes.length) {
                val el = sheetNodes.item(i) as Element
                val sheetName = el.getAttribute("name").ifBlank { "Sheet${i + 1}" }
                val rId = el.getAttribute("r:id").ifBlank {
                    el.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id")
                }
                val rawTarget = relsMap[rId] ?: "worksheets/sheet${i + 1}.xml"
                val normalizedPath = when {
                    rawTarget.startsWith("/") -> rawTarget.removePrefix("/")
                    rawTarget.startsWith("xl/") -> rawTarget
                    else -> "xl/$rawTarget"
                }
                val sheetEntry = zip.getEntry(normalizedPath)
                    ?: zip.getEntry("xl/worksheets/sheet${i + 1}.xml")
                if (sheetEntry != null) {
                    val sheetDoc = parseXml(zip.getInputStream(sheetEntry).readBytes())
                    sheets.add(parseSheetXml(sheetName, sheetDoc, sharedStrings, styles))
                }
            }

            return ExtraWorkbook(
                title = file.nameWithoutExtension.ifBlank { "Workbook" },
                sheets = sheets.ifEmpty { listOf(ExtraSheet("Sheet1")) }
            )
        }
    }

    private fun readSharedStrings(zip: ZipFile): List<String> {
        val entry = zip.getEntry("xl/sharedStrings.xml") ?: return emptyList()
        val doc = parseXml(zip.getInputStream(entry).readBytes())
        val siNodes = doc.getElementsByTagNameNS("*", "si")
        val list = mutableListOf<String>()
        for (i in 0 until siNodes.length) {
            val si = siNodes.item(i) as Element
            val tNodes = si.getElementsByTagNameNS("*", "t")
            val sb = StringBuilder()
            for (j in 0 until tNodes.length) {
                sb.append(tNodes.item(j).textContent)
            }
            list.add(sb.toString())
        }
        return list
    }

    private fun readWorkbookRels(zip: ZipFile): Map<String, String> {
        val entry = zip.getEntry("xl/_rels/workbook.xml.rels") ?: return emptyMap()
        val doc = parseXml(zip.getInputStream(entry).readBytes())
        val relNodes = doc.getElementsByTagNameNS("*", "Relationship")
        val map = mutableMapOf<String, String>()
        for (i in 0 until relNodes.length) {
            val el = relNodes.item(i) as Element
            val id = el.getAttribute("Id")
            val target = el.getAttribute("Target")
            if (id.isNotBlank() && target.isNotBlank()) {
                map[id] = target
            }
        }
        return map
    }

    private fun readStyles(zip: ZipFile): List<CellStyle> {
        val entry = zip.getEntry("xl/styles.xml") ?: return listOf(CellStyle())
        return runCatching {
            val doc = parseXml(zip.getInputStream(entry).readBytes())

            // Parse fonts
            val fonts = mutableListOf<Triple<Boolean, Boolean, Pair<Int, Long>>>()
            val fontNodes = doc.getElementsByTagNameNS("*", "font")
            for (i in 0 until fontNodes.length) {
                val f = fontNodes.item(i) as Element
                val bold = f.getElementsByTagNameNS("*", "b").length > 0
                val italic = f.getElementsByTagNameNS("*", "i").length > 0
                val szNode = f.getElementsByTagNameNS("*", "sz").item(0) as? Element
                val sizeSp = szNode?.getAttribute("val")?.toDoubleOrNull()?.toInt()?.coerceIn(8, 36) ?: 11
                val colorNode = f.getElementsByTagNameNS("*", "color").item(0) as? Element
                val textColor = parseArgb(colorNode?.getAttribute("rgb"), 0xFF1A1C1E)
                fonts.add(Triple(bold, italic, sizeSp to textColor))
            }

            // Parse fills
            val fills = mutableListOf<Long>()
            val fillNodes = doc.getElementsByTagNameNS("*", "fill")
            for (i in 0 until fillNodes.length) {
                val fill = fillNodes.item(i) as Element
                val pat = fill.getElementsByTagNameNS("*", "patternFill").item(0) as? Element
                val patType = pat?.getAttribute("patternType").orEmpty()
                val fg = pat?.getElementsByTagNameNS("*", "fgColor")?.item(0) as? Element
                val bg = if (patType == "solid") parseArgb(fg?.getAttribute("rgb"), 0x00000000) else 0x00000000
                fills.add(bg)
            }

            // Parse cellXfs
            val cellXfs = doc.getElementsByTagNameNS("*", "cellXfs").item(0) as? Element
                ?: return@runCatching listOf(CellStyle())
            val xfNodes = cellXfs.getElementsByTagNameNS("*", "xf")
            val result = mutableListOf<CellStyle>()
            for (i in 0 until xfNodes.length) {
                val xf = xfNodes.item(i) as Element
                val fontId = xf.getAttribute("fontId").toIntOrNull() ?: 0
                val fillId = xf.getAttribute("fillId").toIntOrNull() ?: 0
                val fontInfo = fonts.getOrNull(fontId) ?: Triple(false, false, 11 to 0xFF1A1C1E)
                val bgColor = fills.getOrNull(fillId) ?: 0x00000000
                val alignNode = xf.getElementsByTagNameNS("*", "alignment").item(0) as? Element
                val align = when (alignNode?.getAttribute("horizontal")?.lowercase(Locale.US)) {
                    "center" -> CellAlign.CENTER
                    "right" -> CellAlign.RIGHT
                    else -> CellAlign.LEFT
                }
                result.add(
                    CellStyle(
                        bold = fontInfo.first,
                        italic = fontInfo.second,
                        fontSizeSp = fontInfo.third.first,
                        textColorArgb = fontInfo.third.second,
                        bgColorArgb = bgColor,
                        align = align
                    )
                )
            }
            result.ifEmpty { listOf(CellStyle()) }
        }.getOrDefault(listOf(CellStyle()))
    }

    private fun parseSheetXml(
        name: String,
        doc: Document,
        sharedStrings: List<String>,
        styles: List<CellStyle>
    ): ExtraSheet {
        val cells = mutableMapOf<CellCoord, CellData>()
        val colWidths = mutableMapOf<Int, Float>()
        val rowHeights = mutableMapOf<Int, Float>()

        val colNodes = doc.getElementsByTagNameNS("*", "col")
        for (i in 0 until colNodes.length) {
            val col = colNodes.item(i) as Element
            val min = (col.getAttribute("min").toIntOrNull() ?: continue) - 1
            val max = (col.getAttribute("max").toIntOrNull() ?: (min + 1)) - 1
            val widthChars = col.getAttribute("width").toFloatOrNull() ?: continue
            val dp = (widthChars * 7.5f).coerceIn(56f, 360f)
            for (c in min..max) {
                colWidths[c] = dp
            }
        }

        val rowNodes = doc.getElementsByTagNameNS("*", "row")
        for (i in 0 until rowNodes.length) {
            val rowEl = rowNodes.item(i) as Element
            val rowIdx = (rowEl.getAttribute("r").toIntOrNull() ?: (i + 1)) - 1
            rowEl.getAttribute("ht").toFloatOrNull()?.let { htPt ->
                rowHeights[rowIdx] = (htPt * 2.0f).coerceIn(28f, 160f)
            }

            val cellNodes = rowEl.getElementsByTagNameNS("*", "c")
            for (j in 0 until cellNodes.length) {
                val cEl = cellNodes.item(j) as Element
                val ref = cEl.getAttribute("r")
                val coord = FormulaEvaluator.parseCellRef(ref) ?: CellCoord(rowIdx, j)
                val type = cEl.getAttribute("t")
                val styleIdx = cEl.getAttribute("s").toIntOrNull() ?: 0
                val style = styles.getOrNull(styleIdx) ?: CellStyle()

                val fNode = cEl.getElementsByTagNameNS("*", "f").item(0)
                val vNode = cEl.getElementsByTagNameNS("*", "v").item(0)
                val isNode = cEl.getElementsByTagNameNS("*", "is").item(0) as? Element

                val value = when {
                    fNode != null && fNode.textContent.isNotBlank() -> {
                        val expr = fNode.textContent.trim()
                        if (expr.startsWith("=")) expr else "=$expr"
                    }
                    type == "s" -> {
                        val sIdx = vNode?.textContent?.trim()?.toIntOrNull()
                        if (sIdx != null) sharedStrings.getOrNull(sIdx).orEmpty() else ""
                    }
                    type == "inlineStr" -> {
                        val tNodes = isNode?.getElementsByTagNameNS("*", "t")
                        val sb = StringBuilder()
                        if (tNodes != null) {
                            for (k in 0 until tNodes.length) sb.append(tNodes.item(k).textContent)
                        }
                        sb.toString()
                    }
                    type == "b" -> if (vNode?.textContent == "1") "TRUE" else "FALSE"
                    else -> vNode?.textContent.orEmpty()
                }

                if (value.isNotEmpty() || style != CellStyle()) {
                    cells[coord] = CellData(rawValue = value, style = style)
                }
            }
        }

        return ExtraSheet(
            name = name,
            cells = cells,
            columnWidthsDp = colWidths,
            rowHeightsDp = rowHeights
        )
    }

    private fun readSpreadsheetMlXml(title: String, rawXml: String): ExtraWorkbook {
        val doc = parseXml(rawXml.toByteArray(StandardCharsets.UTF_8))
        val wsNodes = doc.getElementsByTagNameNS("*", "Worksheet")
        val sheets = mutableListOf<ExtraSheet>()
        for (i in 0 until wsNodes.length) {
            val ws = wsNodes.item(i) as Element
            val name = ws.getAttribute("ss:Name").ifBlank { "Sheet${i + 1}" }
            val cells = mutableMapOf<CellCoord, CellData>()
            val rows = ws.getElementsByTagNameNS("*", "Row")
            for (r in 0 until rows.length) {
                val row = rows.item(r) as Element
                val cNodes = row.getElementsByTagNameNS("*", "Cell")
                var colCursor = 0
                for (c in 0 until cNodes.length) {
                    val cell = cNodes.item(c) as Element
                    cell.getAttribute("ss:Index").toIntOrNull()?.let { colCursor = it - 1 }
                    val data = cell.getElementsByTagNameNS("*", "Data").item(0)?.textContent.orEmpty()
                    if (data.isNotEmpty()) {
                        cells[CellCoord(r, colCursor)] = CellData(rawValue = data)
                    }
                    colCursor++
                }
            }
            sheets.add(ExtraSheet(name = name, cells = cells))
        }
        return ExtraWorkbook(title = title, sheets = sheets.ifEmpty { listOf(ExtraSheet("Sheet1")) })
    }

    private fun buildContentTypes(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        append("""<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>""")
        append("""<Override PartName="/xl/sharedStrings.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sharedStrings+xml"/>""")
        append("""<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>""")
        for (i in 1..sheetCount) {
            append("""<Override PartName="/xl/worksheets/sheet$i.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>""" +
            """</Relationships>"""

    private fun buildWorkbookXml(sheets: List<ExtraSheet>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">""")
        append("<sheets>")
        sheets.forEachIndexed { idx, sheet ->
            append("""<sheet name="${escapeXml(sheet.name.take(31))}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>""")
        }
        append("</sheets></workbook>")
    }

    private fun buildWorkbookRels(sheetCount: Int): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        for (i in 1..sheetCount) {
            append("""<Relationship Id="rId$i" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet$i.xml"/>""")
        }
        append("""<Relationship Id="rId${sheetCount + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/sharedStrings" Target="sharedStrings.xml"/>""")
        append("""<Relationship Id="rId${sheetCount + 2}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("</Relationships>")
    }

    private fun buildSharedStringsXml(strings: List<String>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<sst xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" count="${strings.size}" uniqueCount="${strings.size}">""")
        strings.forEach { s ->
            append("""<si><t xml:space="preserve">${escapeXml(s)}</t></si>""")
        }
        append("</sst>")
    }

    private fun buildStylesXml(styles: List<CellStyle>): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        // Fonts: one per style
        append("""<fonts count="${styles.size}">""")
        styles.forEach { st ->
            append("<font>")
            if (st.bold) append("<b/>")
            if (st.italic) append("<i/>")
            append("""<sz val="${st.fontSizeSp}"/>""")
            append("""<color rgb="${toArgbHex(st.textColorArgb)}"/>""")
            append("""<name val="Calibri"/>""")
            append("</font>")
        }
        append("</fonts>")

        // Fills: index 0 = none, 1 = gray125 (required by Excel), then 2..N for custom fills
        val uniqueFills = styles.map { it.bgColorArgb }.distinct().filter { it != 0x00000000L }
        val fillIndexMap = mutableMapOf<Long, Int>(0x00000000L to 0)
        append("""<fills count="${2 + uniqueFills.size}">""")
        append("""<fill><patternFill patternType="none"/></fill>""")
        append("""<fill><patternFill patternType="gray125"/></fill>""")
        uniqueFills.forEachIndexed { idx, argb ->
            fillIndexMap[argb] = idx + 2
            append("""<fill><patternFill patternType="solid"><fgColor rgb="${toArgbHex(argb)}"/><bgColor indexed="64"/></patternFill></fill>""")
        }
        append("</fills>")

        // Borders: default empty + subtle thin grid border
        append("""<borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>""")
        append("""<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>""")

        append("""<cellXfs count="${styles.size}">""")
        styles.forEachIndexed { idx, st ->
            val fId = fillIndexMap[st.bgColorArgb] ?: 0
            append(
                """<xf numFmtId="0" fontId="$idx" fillId="$fId" borderId="0" xfId="0" applyFont="1" applyFill="1" applyAlignment="1">""" +
                    """<alignment horizontal="${st.align.ooxmlValue}" vertical="center" wrapText="1"/>""" +
                    """</xf>"""
            )
        }
        append("</cellXfs></styleSheet>")
    }

    private fun buildSheetXml(
        sheet: ExtraSheet,
        sharedStringIndex: Map<String, Int>,
        styleIndexMap: Map<CellStyle, Int>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")

        if (sheet.columnWidthsDp.isNotEmpty()) {
            append("<cols>")
            sheet.columnWidthsDp.toSortedMap().forEach { (colIdx, dp) ->
                val excelWidth = String.format(Locale.US, "%.2f", (dp / 7.5f).coerceIn(6f, 60f))
                append("""<col min="${colIdx + 1}" max="${colIdx + 1}" width="$excelWidth" customWidth="1"/>""")
            }
            append("</cols>")
        }

        append("<sheetData>")
        val rowsMap = sheet.cells.entries.groupBy { it.key.row }.toSortedMap()
        val allRowIndices = (rowsMap.keys + sheet.rowHeightsDp.keys).toSortedSet()

        allRowIndices.forEach { rowIdx ->
            val heightDp = sheet.rowHeightsDp[rowIdx]
            val htAttr = if (heightDp != null) {
                """ ht="${String.format(Locale.US, "%.1f", (heightDp / 2.0f).coerceIn(12f, 120f))}" customHeight="1""""
            } else {
                ""
            }
            append("""<row r="${rowIdx + 1}"$htAttr>""")
            rowsMap[rowIdx]?.sortedBy { it.key.col }?.forEach { (coord, cell) ->
                val ref = FormulaEvaluator.cellRefLabel(coord.row, coord.col)
                val sIdx = styleIndexMap[cell.style] ?: 0
                when {
                    cell.isFormula -> {
                        val expr = cell.rawValue.trimStart().removePrefix("=")
                        val evaluated = FormulaEvaluator.evaluateFormula(sheet, cell.rawValue)
                        val cachedNum = evaluated.toDoubleOrNull()
                        if (cachedNum != null) {
                            append("""<c r="$ref" s="$sIdx"><f>${escapeXml(expr)}</f><v>$evaluated</v></c>""")
                        } else {
                            append("""<c r="$ref" s="$sIdx" t="str"><f>${escapeXml(expr)}</f><v>${escapeXml(evaluated)}</v></c>""")
                        }
                    }
                    cell.rawValue.isEmpty() -> {
                        append("""<c r="$ref" s="$sIdx"/>""")
                    }
                    cell.rawValue.toDoubleOrNull() != null -> {
                        append("""<c r="$ref" s="$sIdx"><v>${cell.rawValue.trim()}</v></c>""")
                    }
                    else -> {
                        val strIdx = sharedStringIndex[cell.rawValue] ?: 0
                        append("""<c r="$ref" s="$sIdx" t="s"><v>$strIdx</v></c>""")
                    }
                }
            }
            append("</row>")
        }
        append("</sheetData></worksheet>")
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }

    private fun parseArgb(raw: String?, fallback: Long): Long {
        if (raw.isNullOrBlank()) return fallback
        val hex = raw.trim().removePrefix("#")
        val normalized = when (hex.length) {
            6 -> "FF$hex"
            8 -> hex
            else -> return fallback
        }
        return normalized.toLongOrNull(16) ?: fallback
    }

    private fun toArgbHex(argb: Long): String = String.format(Locale.US, "%08X", argb and 0xFFFFFFFFL)

    private fun splitCsvLine(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == sep && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.clear()
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    internal fun escapeXml(input: String): String = buildString(input.length) {
        input.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\n' || ch == '\r' || ch == '\t') append(ch)
            }
        }
    }
}
