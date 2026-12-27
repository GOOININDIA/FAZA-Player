package com.example.extra.engine

import android.graphics.BitmapFactory
import com.example.extra.model.DocAlign
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.example.extra.model.ExtraWordDocument
import com.example.extra.model.UnsupportedOfficeFormatException
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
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
 * Pure-Kotlin offline OOXML (.docx) reader & writer.
 * Supports headings, paragraphs, bold/italic/underline/font/size/color, bullets & numbered lists,
 * alignment, paragraph spacing, tables, embedded images, headers, and footers.
 * Also handles HTML/plain-text .doc exports and cleanly detects binary OLE2 .doc files.
 */
object DocxCodec {

    fun writeDocument(doc: ExtraWordDocument, outputFile: File) {
        val blocks = doc.blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) }
        val images = mutableListOf<Triple<String, String, ByteArray>>() // (rId, filename, bytes)
        val blockImageRelMap = mutableMapOf<String, String>()
        var imgCounter = 1
        blocks.forEach { block ->
            if (block.type == DocBlockType.IMAGE && block.imageBytes != null && block.imageBytes.isNotEmpty()) {
                val rId = "rIdImg$imgCounter"
                val isPng = block.imageBytes.size >= 4 &&
                    block.imageBytes[0] == 0x89.toByte() && block.imageBytes[1] == 'P'.code.toByte()
                val ext = if (isPng) "png" else "jpg"
                val fileName = "image$imgCounter.$ext"
                images.add(Triple(rId, fileName, block.imageBytes))
                blockImageRelMap[block.id] = rId
                imgCounter++
            }
        }

        val hasHeader = doc.headerText.isNotBlank()
        val hasFooter = doc.footerText.isNotBlank()

        outputFile.parentFile?.mkdirs()
        ZipOutputStream(FileOutputStream(outputFile)).use { zos ->
            fun putBytes(path: String, bytes: ByteArray) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(bytes)
                zos.closeEntry()
            }

            fun putXml(path: String, xml: String) = putBytes(path, xml.toByteArray(StandardCharsets.UTF_8))

            putXml("[Content_Types].xml", buildContentTypes(hasHeader, hasFooter, images))
            putXml("_rels/.rels", buildRootRels())
            putXml("word/styles.xml", buildStylesXml())
            putXml("word/numbering.xml", buildNumberingXml())
            putXml("word/_rels/document.xml.rels", buildDocumentRels(hasHeader, hasFooter, images))
            if (hasHeader) {
                putXml("word/header1.xml", buildHeaderFooterXml("hdr", doc.headerText))
            }
            if (hasFooter) {
                putXml("word/footer1.xml", buildHeaderFooterXml("ftr", doc.footerText))
            }
            images.forEach { (_, fileName, bytes) ->
                putBytes("word/media/$fileName", bytes)
            }
            putXml("word/document.xml", buildDocumentXml(blocks, hasHeader, hasFooter, blockImageRelMap))
        }
    }

    fun readDocument(file: File): ExtraWordDocument {
        if (!file.exists()) throw IllegalArgumentException("File not found: ${file.name}")

        if (XlsxCodec.isZipArchive(file)) {
            return readOoxmlDocx(file)
        }

        if (XlsxCodec.isOle2Binary(file)) {
            throw UnsupportedOfficeFormatException(
                "Legacy binary .doc (Word 97–2003) files aren't supported offline in FAZA Extra. " +
                    "Please save the file as .docx and import it again."
            )
        }

        val raw = runCatching { file.readText(StandardCharsets.UTF_8) }.getOrNull().orEmpty()
        if (raw.contains("<html", ignoreCase = true) || raw.contains("<p", ignoreCase = true)) {
            return readHtmlLikeDoc(file.nameWithoutExtension, raw)
        }
        if (raw.isNotBlank()) {
            val blocks = raw.split(Regex("\\r?\\n\\s*\\r?\\n")).mapNotNull { chunk ->
                val cleaned = chunk.trim()
                if (cleaned.isEmpty()) null
                else DocBlock(type = DocBlockType.PARAGRAPH, text = cleaned)
            }
            return ExtraWordDocument(
                title = file.nameWithoutExtension.ifBlank { "Document" },
                blocks = blocks.ifEmpty { listOf(DocBlock(text = raw.trim())) }
            )
        }

        throw UnsupportedOfficeFormatException(
            "Unable to read \"${file.name}\". Please select a valid .docx Word document."
        )
    }

    private fun readOoxmlDocx(file: File): ExtraWordDocument {
        ZipFile(file).use { zip ->
            val docEntry = zip.getEntry("word/document.xml")
                ?: throw UnsupportedOfficeFormatException("Invalid .docx file: missing word/document.xml")
            val relsMap = readRelsMap(zip, "word/_rels/document.xml.rels")
            val xmlDoc = parseXml(zip.getInputStream(docEntry).readBytes())

            val headerText = zip.getEntry("word/header1.xml")?.let { extractSimpleText(zip, it) }.orEmpty()
            val footerText = zip.getEntry("word/footer1.xml")?.let { extractSimpleText(zip, it) }.orEmpty()

            val body = xmlDoc.getElementsByTagNameNS("*", "body").item(0) as? Element
                ?: return ExtraWordDocument(title = file.nameWithoutExtension)

            val blocks = mutableListOf<DocBlock>()
            val children = body.childNodes
            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val el = node as Element
                when (el.localName) {
                    "p" -> blocks.addAll(parseParagraph(el, zip, relsMap))
                    "tbl" -> {
                        val rows = parseTable(el)
                        if (rows.isNotEmpty()) {
                            blocks.add(
                                DocBlock(
                                    type = DocBlockType.TABLE,
                                    tableRows = rows
                                )
                            )
                        }
                    }
                }
            }

            return ExtraWordDocument(
                title = file.nameWithoutExtension.ifBlank { "Document" },
                headerText = headerText,
                footerText = footerText,
                blocks = blocks.ifEmpty { listOf(DocBlock(type = DocBlockType.PARAGRAPH, text = "")) }
            )
        }
    }

    private fun parseParagraph(
        p: Element,
        zip: ZipFile,
        relsMap: Map<String, String>
    ): List<DocBlock> {
        val result = mutableListOf<DocBlock>()
        val pPr = firstChild(p, "pPr")
        val pStyle = pPr?.let { firstChild(it, "pStyle")?.getAttribute("w:val").orEmpty() }
            ?: ""
        val numPr = pPr?.let { firstChild(it, "numPr") }
        val numId = numPr?.let { firstChild(it, "numId")?.getAttribute("w:val").orEmpty() }.orEmpty()
        val jc = pPr?.let { firstChild(it, "jc")?.getAttribute("w:val").orEmpty() }.orEmpty()
        val spacing = pPr?.let { firstChild(it, "spacing") }
        val spacingAfterTwips = spacing?.getAttribute("w:after")?.toIntOrNull()
        val spacingAfterDp = if (spacingAfterTwips != null) (spacingAfterTwips / 20).coerceIn(0, 48) else 8

        val align = when (jc.lowercase(Locale.US)) {
            "center" -> DocAlign.CENTER
            "right" -> DocAlign.RIGHT
            "both", "distribute" -> DocAlign.JUSTIFY
            else -> DocAlign.LEFT
        }

        val type = when {
            pStyle.equals("Heading1", ignoreCase = true) || pStyle.equals("Title", ignoreCase = true) -> DocBlockType.HEADING_1
            pStyle.equals("Heading2", ignoreCase = true) -> DocBlockType.HEADING_2
            pStyle.equals("Heading3", ignoreCase = true) -> DocBlockType.HEADING_3
            numId == "1" -> DocBlockType.BULLET
            numId.isNotBlank() && numId != "0" -> DocBlockType.NUMBERED
            else -> DocBlockType.PARAGRAPH
        }

        val textBuilder = StringBuilder()
        var bold = type in setOf(DocBlockType.HEADING_1, DocBlockType.HEADING_2, DocBlockType.HEADING_3)
        var italic = false
        var underline = false
        var fontSizeSp = when (type) {
            DocBlockType.HEADING_1 -> 22
            DocBlockType.HEADING_2 -> 18
            DocBlockType.HEADING_3 -> 15
            else -> 12
        }
        var fontFamily = "Sans"
        var textColor = 0xFF1A1C1E

        val rNodes = p.childNodes
        for (i in 0 until rNodes.length) {
            val child = rNodes.item(i)
            if (child.nodeType != Node.ELEMENT_NODE) continue
            val r = child as Element
            if (r.localName != "r") continue

            val rPr = firstChild(r, "rPr")
            if (rPr != null) {
                if (firstChild(rPr, "b") != null) bold = true
                if (firstChild(rPr, "i") != null) italic = true
                if (firstChild(rPr, "u") != null) underline = true
                val sz = firstChild(rPr, "sz")?.getAttribute("w:val")?.toIntOrNull()
                if (sz != null && sz > 0) fontSizeSp = (sz / 2).coerceIn(8, 40)
                val colorHex = firstChild(rPr, "color")?.getAttribute("w:val")
                if (!colorHex.isNullOrBlank() && colorHex != "auto") {
                    ("FF${colorHex.removePrefix("#")}").toLongOrNull(16)?.let { textColor = it }
                }
                val rFonts = firstChild(rPr, "rFonts")?.getAttribute("w:ascii")
                if (!rFonts.isNullOrBlank()) {
                    fontFamily = when {
                        rFonts.contains("serif", ignoreCase = true) ||
                            rFonts.contains("georgia", ignoreCase = true) ||
                            rFonts.contains("times", ignoreCase = true) ||
                            rFonts.contains("cambria", ignoreCase = true) ||
                            rFonts.contains("palatino", ignoreCase = true) -> "Serif"
                        rFonts.contains("mono", ignoreCase = true) ||
                            rFonts.contains("courier", ignoreCase = true) ||
                            rFonts.contains("consolas", ignoreCase = true) -> "Mono"
                        else -> "Sans"
                    }
                }
            }

            // Embedded drawing image check
            val blips = r.getElementsByTagNameNS("*", "blip")
            for (b in 0 until blips.length) {
                val blip = blips.item(b) as Element
                val embedId = blip.getAttribute("r:embed").ifBlank {
                    blip.getAttributeNS("http://schemas.openxmlformats.org/officeDocument/2006/relationships", "embed")
                }
                val target = relsMap[embedId]
                if (!target.isNullOrBlank()) {
                    val path = if (target.startsWith("word/")) target else "word/${target.removePrefix("/")}"
                    zip.getEntry(path)?.let { imgEntry ->
                        val bytes = zip.getInputStream(imgEntry).readBytes()
                        if (bytes.isNotEmpty()) {
                            result.add(
                                DocBlock(
                                    type = DocBlockType.IMAGE,
                                    imageBytes = bytes,
                                    align = align,
                                    spacingAfterDp = spacingAfterDp
                                )
                            )
                        }
                    }
                }
            }

            val runChildren = r.childNodes
            for (j in 0 until runChildren.length) {
                val rc = runChildren.item(j)
                if (rc.nodeType != Node.ELEMENT_NODE) continue
                val rcEl = rc as Element
                when (rcEl.localName) {
                    "t" -> textBuilder.append(rcEl.textContent)
                    "tab" -> textBuilder.append("    ")
                    "br" -> textBuilder.append("\n")
                }
            }
        }

        val text = textBuilder.toString()
        if (text.isNotEmpty() || result.isEmpty()) {
            result.add(
                0,
                DocBlock(
                    type = type,
                    text = text,
                    bold = bold,
                    italic = italic,
                    underline = underline,
                    fontSizeSp = fontSizeSp,
                    fontFamily = fontFamily,
                    textColorArgb = textColor,
                    align = align,
                    spacingAfterDp = spacingAfterDp
                )
            )
        }
        return result
    }

    private fun parseTable(tbl: Element): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val trNodes = tbl.childNodes
        for (i in 0 until trNodes.length) {
            val tr = trNodes.item(i) as? Element ?: continue
            if (tr.localName != "tr") continue
            val row = mutableListOf<String>()
            val tcNodes = tr.childNodes
            for (j in 0 until tcNodes.length) {
                val tc = tcNodes.item(j) as? Element ?: continue
                if (tc.localName != "tc") continue
                val tNodes = tc.getElementsByTagNameNS("*", "t")
                val sb = StringBuilder()
                for (k in 0 until tNodes.length) {
                    if (k > 0) sb.append("")
                    sb.append(tNodes.item(k).textContent)
                }
                row.add(sb.toString().trim())
            }
            if (row.isNotEmpty()) rows.add(row)
        }
        return rows
    }

    private fun readHtmlLikeDoc(title: String, raw: String): ExtraWordDocument {
        val blocks = mutableListOf<DocBlock>()
        val tagRegex = Regex("""<(h1|h2|h3|p|li)[^>]*>(.*?)</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        tagRegex.findAll(raw).forEach { match ->
            val tag = match.groupValues[1].lowercase(Locale.US)
            val text = match.groupValues[2]
                .replace(Regex("""<br\s*/?>""", RegexOption.IGNORE_CASE), "\n")
                .replace(Regex("""<[^>]+>"""), "")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&nbsp;", " ")
                .trim()
            if (text.isNotEmpty()) {
                val type = when (tag) {
                    "h1" -> DocBlockType.HEADING_1
                    "h2" -> DocBlockType.HEADING_2
                    "h3" -> DocBlockType.HEADING_3
                    "li" -> DocBlockType.BULLET
                    else -> DocBlockType.PARAGRAPH
                }
                blocks.add(DocBlock(type = type, text = text))
            }
        }
        return ExtraWordDocument(
            title = title.ifBlank { "Document" },
            blocks = blocks.ifEmpty { listOf(DocBlock(text = raw.replace(Regex("<[^>]+>"), " ").trim())) }
        )
    }

    private fun extractSimpleText(zip: ZipFile, entry: ZipEntry): String = runCatching {
        val doc = parseXml(zip.getInputStream(entry).readBytes())
        val tNodes = doc.getElementsByTagNameNS("*", "t")
        buildString {
            for (i in 0 until tNodes.length) append(tNodes.item(i).textContent)
        }.trim()
    }.getOrDefault("")

    private fun readRelsMap(zip: ZipFile, path: String): Map<String, String> {
        val entry = zip.getEntry(path) ?: return emptyMap()
        val doc = parseXml(zip.getInputStream(entry).readBytes())
        val relNodes = doc.getElementsByTagNameNS("*", "Relationship")
        val map = mutableMapOf<String, String>()
        for (i in 0 until relNodes.length) {
            val el = relNodes.item(i) as Element
            map[el.getAttribute("Id")] = el.getAttribute("Target")
        }
        return map
    }

    private fun buildContentTypes(
        hasHeader: Boolean,
        hasFooter: Boolean,
        images: List<Triple<String, String, ByteArray>>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">""")
        append("""<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>""")
        append("""<Default Extension="xml" ContentType="application/xml"/>""")
        if (images.any { it.second.endsWith(".png") }) {
            append("""<Default Extension="png" ContentType="image/png"/>""")
        }
        if (images.any { it.second.endsWith(".jpg") }) {
            append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
        }
        append("""<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>""")
        append("""<Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>""")
        append("""<Override PartName="/word/numbering.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.numbering+xml"/>""")
        if (hasHeader) {
            append("""<Override PartName="/word/header1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.header+xml"/>""")
        }
        if (hasFooter) {
            append("""<Override PartName="/word/footer1.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.footer+xml"/>""")
        }
        append("</Types>")
    }

    private fun buildRootRels(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""" +
            """<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>""" +
            """</Relationships>"""

    private fun buildDocumentRels(
        hasHeader: Boolean,
        hasFooter: Boolean,
        images: List<Triple<String, String, ByteArray>>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        append("""<Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        append("""<Relationship Id="rIdNumbering" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/numbering" Target="numbering.xml"/>""")
        if (hasHeader) {
            append("""<Relationship Id="rIdHeader1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/header" Target="header1.xml"/>""")
        }
        if (hasFooter) {
            append("""<Relationship Id="rIdFooter1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/footer" Target="footer1.xml"/>""")
        }
        images.forEach { (rId, fileName, _) ->
            append("""<Relationship Id="$rId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/$fileName"/>""")
        }
        append("</Relationships>")
    }

    private fun buildStylesXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:rPr><w:b/><w:sz w:val="44"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:rPr><w:b/><w:sz w:val="36"/></w:rPr></w:style>""" +
            """<w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr></w:style>""" +
            """</w:styles>"""

    private fun buildNumberingXml(): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:numbering xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:abstractNum w:abstractNumId="0"><w:lvl w:ilvl="0"><w:start w:val="1"/><w:numFmt w:val="bullet"/><w:lvlText w:val="•"/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="540" w:hanging="240"/></w:pPr></w:lvl></w:abstractNum>""" +
            """<w:abstractNum w:abstractNumId="1"><w:lvl w:ilvl="0"><w:start w:val="1"/><w:numFmt w:val="decimal"/><w:lvlText w:val="%1."/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="540" w:hanging="240"/></w:pPr></w:lvl></w:abstractNum>""" +
            """<w:num w:numId="1"><w:abstractNumId w:val="0"/></w:num>""" +
            """<w:num w:numId="2"><w:abstractNumId w:val="1"/></w:num>""" +
            """</w:numbering>"""

    private fun buildHeaderFooterXml(rootTag: String, text: String): String =
        """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""" +
            """<w:$rootTag xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">""" +
            """<w:p><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:rPr><w:color w:val="666666"/><w:sz w:val="18"/></w:rPr><w:t>${XlsxCodec.escapeXml(text)}</w:t></w:r></w:p>""" +
            """</w:$rootTag>"""

    private fun buildDocumentXml(
        blocks: List<DocBlock>,
        hasHeader: Boolean,
        hasFooter: Boolean,
        imageRelMap: Map<String, String>
    ): String = buildString {
        append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        append(
            """<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" """ +
                """xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" """ +
                """xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" """ +
                """xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" """ +
                """xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">"""
        )
        append("<w:body>")

        blocks.forEachIndexed { idx, block ->
            when (block.type) {
                DocBlockType.TABLE -> append(buildTableXml(block.tableRows))
                DocBlockType.IMAGE -> {
                    val rId = imageRelMap[block.id]
                    if (rId != null && block.imageBytes != null) {
                        append(buildImageParagraphXml(rId, idx + 1, block.imageBytes, block.align))
                        if (block.imageCaption.isNotBlank()) {
                            append(
                                buildParagraphXml(
                                    block.copy(
                                        type = DocBlockType.PARAGRAPH,
                                        text = block.imageCaption,
                                        italic = true,
                                        fontSizeSp = 10
                                    )
                                )
                            )
                        }
                    }
                }
                else -> append(buildParagraphXml(block))
            }
        }

        append("<w:sectPr>")
        if (hasHeader) append("""<w:headerReference w:type="default" r:id="rIdHeader1"/>""")
        if (hasFooter) append("""<w:footerReference w:type="default" r:id="rIdFooter1"/>""")
        append("""<w:pgSz w:w="11906" w:h="16838"/>""")
        append("""<w:pgMar w:top="1080" w:right="1080" w:bottom="1080" w:left="1080"/>""")
        append("</w:sectPr></w:body></w:document>")
    }

    private fun buildParagraphXml(block: DocBlock): String = buildString {
        val styleId = when (block.type) {
            DocBlockType.HEADING_1 -> "Heading1"
            DocBlockType.HEADING_2 -> "Heading2"
            DocBlockType.HEADING_3 -> "Heading3"
            else -> "Normal"
        }
        val numId = when (block.type) {
            DocBlockType.BULLET -> 1
            DocBlockType.NUMBERED -> 2
            else -> 0
        }
        val afterTwips = (block.spacingAfterDp * 20).coerceIn(0, 960)
        val colorHex = String.format(Locale.US, "%06X", block.textColorArgb and 0xFFFFFFL)
        val fontName = when (block.fontFamily) {
            "Serif" -> "Georgia"
            "Mono" -> "Courier New"
            else -> "Calibri"
        }
        val szHalfPt = (block.fontSizeSp * 2).coerceIn(16, 80)

        append("<w:p><w:pPr>")
        append("""<w:pStyle w:val="$styleId"/>""")
        if (numId > 0) {
            append("""<w:numPr><w:ilvl w:val="0"/><w:numId w:val="$numId"/></w:numPr>""")
        }
        append("""<w:spacing w:after="$afterTwips"/>""")
        append("""<w:jc w:val="${block.align.ooxmlValue}"/>""")
        append("</w:pPr>")

        val lines = block.text.split("\n")
        lines.forEachIndexed { lineIdx, line ->
            append("<w:r><w:rPr>")
            append("""<w:rFonts w:ascii="$fontName" w:hAnsi="$fontName"/>""")
            if (block.bold || block.type in setOf(DocBlockType.HEADING_1, DocBlockType.HEADING_2, DocBlockType.HEADING_3)) {
                append("<w:b/>")
            }
            if (block.italic) append("<w:i/>")
            if (block.underline) append("""<w:u w:val="single"/>""")
            append("""<w:color w:val="$colorHex"/>""")
            append("""<w:sz w:val="$szHalfPt"/>""")
            append("</w:rPr>")
            if (lineIdx > 0) append("<w:br/>")
            append("""<w:t xml:space="preserve">${XlsxCodec.escapeXml(line)}</w:t>""")
            append("</w:r>")
        }
        append("</w:p>")
    }

    private fun buildTableXml(rows: List<List<String>>): String = buildString {
        if (rows.isEmpty()) return@buildString
        val colCount = rows.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1
        append("<w:tbl><w:tblPr>")
        append("""<w:tblW w:w="5000" w:type="pct"/>""")
        append(
            """<w:tblBorders>""" +
                """<w:top w:val="single" w:sz="4" w:color="CCCCCC"/>""" +
                """<w:left w:val="single" w:sz="4" w:color="CCCCCC"/>""" +
                """<w:bottom w:val="single" w:sz="4" w:color="CCCCCC"/>""" +
                """<w:right w:val="single" w:sz="4" w:color="CCCCCC"/>""" +
                """<w:insideH w:val="single" w:sz="4" w:color="DDDDDD"/>""" +
                """<w:insideV w:val="single" w:sz="4" w:color="DDDDDD"/>""" +
                """</w:tblBorders>"""
        )
        append("</w:tblPr>")
        rows.forEachIndexed { rIdx, row ->
            append("<w:tr>")
            for (cIdx in 0 until colCount) {
                val cellText = row.getOrNull(cIdx).orEmpty()
                append("<w:tc><w:tcPr>")
                if (rIdx == 0) {
                    append("""<w:shd w:val="clear" w:color="auto" w:fill="E9EEF6"/>""")
                }
                append("</w:tcPr><w:p><w:r><w:rPr>")
                if (rIdx == 0) append("<w:b/>")
                append("""<w:sz w:val="20"/></w:rPr>""")
                append("""<w:t xml:space="preserve">${XlsxCodec.escapeXml(cellText)}</w:t>""")
                append("</w:r></w:p></w:tc>")
            }
            append("</w:tr>")
        }
        append("</w:tbl>")
    }

    private fun buildImageParagraphXml(
        rId: String,
        docPrId: Int,
        bytes: ByteArray,
        align: DocAlign
    ): String {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) }
        val pxW = opts.outWidth.takeIf { it > 0 } ?: 640
        val pxH = opts.outHeight.takeIf { it > 0 } ?: 480
        val maxEmuW = 5_000_000L // ~5.4 inches
        val aspect = pxH.toDouble() / pxW.toDouble()
        val emuW = maxEmuW
        val emuH = (emuW * aspect).toLong().coerceIn(500_000L, 6_500_000L)

        return """<w:p><w:pPr><w:jc w:val="${align.ooxmlValue}"/></w:pPr><w:r><w:drawing>""" +
            """<wp:inline><wp:extent cx="$emuW" cy="$emuH"/><wp:docPr id="$docPrId" name="Image $docPrId"/>""" +
            """<a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">""" +
            """<pic:pic><pic:nvPicPr><pic:cNvPr id="$docPrId" name="image_$docPrId"/><pic:cNvPicPr/></pic:nvPicPr>""" +
            """<pic:blipFill><a:blip r:embed="$rId"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>""" +
            """<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$emuW" cy="$emuH"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>""" +
            """</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
    }

    private fun firstChild(parent: Element, localName: String): Element? {
        val children = parent.childNodes
        for (i in 0 until children.length) {
            val n = children.item(i)
            if (n.nodeType == Node.ELEMENT_NODE && n.localName == localName) {
                return n as Element
            }
        }
        return null
    }

    private fun parseXml(bytes: ByteArray): Document {
        val factory = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            runCatching { setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        }
        return factory.newDocumentBuilder().parse(ByteArrayInputStream(bytes))
    }
}
