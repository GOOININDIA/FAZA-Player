package com.example.extra.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.extra.model.DocBlock
import com.example.extra.model.DocBlockType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs

/**
 * Positioned text line extracted either by ML Kit OCR or by PDFBox glyph layout analysis.
 */
data class PositionedLine(
    val text: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val midY: Float get() = (top + bottom) / 2f
    val height: Float get() = (bottom - top).coerceAtLeast(1f)
}

/**
 * 100% offline on-device OCR & layout reconstruction engine powered by Google ML Kit Text Recognition.
 * Documents and images never leave the device.
 */
object OcrEngine {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeBitmap(bitmap: Bitmap): List<PositionedLine> {
        val image = InputImage.fromBitmap(bitmap, 0)
        val result = recognizeInputImage(image)
        return extractLines(result)
    }

    suspend fun recognizeFile(context: Context, file: File): List<PositionedLine> {
        val bmp = decodeScaledBitmap(file.absolutePath, maxSide = 2000)
            ?: return runCatching {
                val image = InputImage.fromFilePath(context, Uri.fromFile(file))
                extractLines(recognizeInputImage(image))
            }.getOrDefault(emptyList())
        return try {
            recognizeBitmap(bmp)
        } finally {
            bmp.recycle()
        }
    }

    private suspend fun recognizeInputImage(image: InputImage): Text =
        suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (cont.isActive) cont.resume(result)
                }
                .addOnFailureListener { err ->
                    if (cont.isActive) cont.resumeWithException(err)
                }
        }

    private fun extractLines(result: Text): List<PositionedLine> {
        val out = mutableListOf<PositionedLine>()
        result.textBlocks.forEach { block ->
            block.lines.forEach { line ->
                val box = line.boundingBox
                val t = line.text.trim()
                if (t.isNotEmpty()) {
                    if (box != null) {
                        // Split wide lines into element clusters when there are large horizontal gaps (table cells)
                        val elements = line.elements.sortedBy { it.boundingBox?.left ?: 0 }
                        if (elements.size >= 2) {
                            var groupText = StringBuilder(elements[0].text)
                            var gLeft = (elements[0].boundingBox?.left ?: box.left).toFloat()
                            var gTop = (elements[0].boundingBox?.top ?: box.top).toFloat()
                            var gRight = (elements[0].boundingBox?.right ?: box.right).toFloat()
                            var gBottom = (elements[0].boundingBox?.bottom ?: box.bottom).toFloat()

                            for (idx in 1 until elements.size) {
                                val el = elements[idx]
                                val eb = el.boundingBox
                                val gap = if (eb != null) eb.left - gRight else 0f
                                val approxCharW = ((box.right - box.left).toFloat() / t.length.coerceAtLeast(1)).coerceAtLeast(6f)
                                if (eb != null && gap > approxCharW * 2.3f) {
                                    out.add(PositionedLine(groupText.toString().trim(), gLeft, gTop, gRight, gBottom))
                                    groupText = StringBuilder(el.text)
                                    gLeft = eb.left.toFloat()
                                    gTop = eb.top.toFloat()
                                    gRight = eb.right.toFloat()
                                    gBottom = eb.bottom.toFloat()
                                } else {
                                    groupText.append(' ').append(el.text)
                                    if (eb != null) {
                                        gTop = minOf(gTop, eb.top.toFloat())
                                        gRight = maxOf(gRight, eb.right.toFloat())
                                        gBottom = maxOf(gBottom, eb.bottom.toFloat())
                                    }
                                }
                            }
                            out.add(PositionedLine(groupText.toString().trim(), gLeft, gTop, gRight, gBottom))
                        } else {
                            out.add(
                                PositionedLine(
                                    text = t,
                                    left = box.left.toFloat(),
                                    top = box.top.toFloat(),
                                    right = box.right.toFloat(),
                                    bottom = box.bottom.toFloat()
                                )
                            )
                        }
                    } else {
                        out.add(PositionedLine(t, 0f, out.size * 20f, 300f, out.size * 20f + 16f))
                    }
                }
            }
        }
        return out
    }

    /**
     * Groups positioned text tokens into spreadsheet rows & columns by clustering Y midlines
     * and discovering recurring column X boundaries.
     */
    fun linesToTableRows(lines: List<PositionedLine>): List<List<String>> {
        if (lines.isEmpty()) return emptyList()
        val sortedByY = lines.sortedWith(compareBy({ it.midY }, { it.left }))
        val medianH = sortedByY.map { it.height }.sorted().let { it[it.size / 2] }.coerceAtLeast(8f)
        val rowTolerance = medianH * 0.65f

        val rowGroups = mutableListOf<MutableList<PositionedLine>>()
        for (line in sortedByY) {
            val targetRow = rowGroups.lastOrNull { row ->
                val avgY = row.map { it.midY }.average().toFloat()
                abs(line.midY - avgY) <= rowTolerance
            }
            if (targetRow != null) {
                targetRow.add(line)
            } else {
                rowGroups.add(mutableListOf(line))
            }
        }

        // If every row has only 1 segment, check if delimiter splitting makes cleaner columns
        val multiCellRowCount = rowGroups.count { it.size > 1 }
        if (multiCellRowCount == 0) {
            return rowGroups.map { row ->
                val single = row.joinToString(" ") { it.text }.trim()
                val split = when {
                    single.contains('\t') -> single.split('\t')
                    single.contains('|') -> single.split('|')
                    single.contains(Regex("\\s{2,}")) -> single.split(Regex("\\s{2,}"))
                    else -> listOf(single)
                }.map { it.trim() }.filter { it.isNotEmpty() }
                split.ifEmpty { listOf(single) }
            }
        }

        // Build column anchor positions from all cell left edges
        val allLefts = rowGroups.flatMap { r -> r.map { it.left } }.sorted()
        val colTolerance = maxOf(medianH * 2.1f, 28f)
        val anchors = mutableListOf<Float>()
        for (x in allLefts) {
            val existingIdx = anchors.indexOfFirst { abs(it - x) <= colTolerance }
            if (existingIdx >= 0) {
                anchors[existingIdx] = (anchors[existingIdx] + x) / 2f
            } else {
                anchors.add(x)
            }
        }
        anchors.sort()

        return rowGroups.map { row ->
            val sortedRow = row.sortedBy { it.left }
            val cols = MutableList(anchors.size) { "" }
            for (token in sortedRow) {
                val cIdx = anchors.indices.minByOrNull { abs(anchors[it] - token.left) } ?: 0
                cols[cIdx] = if (cols[cIdx].isEmpty()) token.text else "${cols[cIdx]} ${token.text}"
            }
            // Trim trailing empty cells
            var end = cols.size
            while (end > 1 && cols[end - 1].isEmpty()) end--
            cols.subList(0, end)
        }
    }

    /**
     * Converts positioned text tokens into structured Word document blocks:
     * headings (significantly taller line height), bullet/numbered lists, compact tables, and paragraphs.
     */
    fun linesToWordBlocks(lines: List<PositionedLine>): List<DocBlock> {
        if (lines.isEmpty()) return emptyList()
        val sortedByY = lines.sortedWith(compareBy({ it.midY }, { it.left }))
        val medianH = sortedByY.map { it.height }.sorted().let { it[it.size / 2] }.coerceAtLeast(8f)
        val rowTolerance = medianH * 0.65f

        val rowGroups = mutableListOf<MutableList<PositionedLine>>()
        for (line in sortedByY) {
            val last = rowGroups.lastOrNull()
            if (last != null && abs(line.midY - last.map { it.midY }.average().toFloat()) <= rowTolerance) {
                last.add(line)
            } else {
                rowGroups.add(mutableListOf(line))
            }
        }

        val blocks = mutableListOf<DocBlock>()
        var i = 0
        while (i < rowGroups.size) {
            val row = rowGroups[i].sortedBy { it.left }
            // Group consecutive multi-column rows into a real Word table
            if (row.size >= 2) {
                var j = i
                val tableTokens = mutableListOf<PositionedLine>()
                while (j < rowGroups.size && rowGroups[j].size >= 2) {
                    tableTokens.addAll(rowGroups[j])
                    j++
                }
                if (j - i >= 2) {
                    val tableRows = linesToTableRows(tableTokens)
                    blocks.add(DocBlock(type = DocBlockType.TABLE, tableRows = tableRows))
                    i = j
                    continue
                }
            }

            val lineText = row.joinToString("  ") { it.text }.trim()
            val lineH = row.maxOfOrNull { it.height } ?: medianH
            if (lineText.isEmpty()) {
                i++
                continue
            }

            when {
                lineText.startsWith("•") || lineText.startsWith("- ") || lineText.startsWith("* ") -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.BULLET,
                            text = lineText.removePrefix("•").removePrefix("- ").removePrefix("* ").trim(),
                            fontSizeSp = 12
                        )
                    )
                    i++
                }
                lineText.matches(Regex("""^\d+[.)]\s+.+""")) -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.NUMBERED,
                            text = lineText.replaceFirst(Regex("""^\d+[.)]\s+"""), ""),
                            fontSizeSp = 12
                        )
                    )
                    i++
                }
                lineH >= medianH * 1.48f -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.HEADING_1,
                            text = lineText,
                            bold = true,
                            fontSizeSp = 22,
                            spacingAfterDp = 10
                        )
                    )
                    i++
                }
                lineH >= medianH * 1.24f -> {
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.HEADING_2,
                            text = lineText,
                            bold = true,
                            fontSizeSp = 17,
                            spacingAfterDp = 8
                        )
                    )
                    i++
                }
                else -> {
                    // Merge adjacent body lines that don't have a large vertical gap into one paragraph
                    val paraLines = mutableListOf(lineText)
                    var prevBottom = row.maxOfOrNull { it.bottom } ?: 0f
                    var j = i + 1
                    while (j < rowGroups.size) {
                        val nextRow = rowGroups[j].sortedBy { it.left }
                        val nextTop = nextRow.minOfOrNull { it.top } ?: prevBottom
                        val nextH = nextRow.maxOfOrNull { it.height } ?: medianH
                        val nextText = nextRow.joinToString(" ") { it.text }.trim()
                        val gap = nextTop - prevBottom
                        if (
                            nextRow.size >= 2 ||
                            gap > medianH * 1.05f ||
                            nextH >= medianH * 1.24f ||
                            nextText.startsWith("•") ||
                            nextText.startsWith("- ") ||
                            nextText.matches(Regex("""^\d+[.)]\s+.+"""))
                        ) {
                            break
                        }
                        if (nextText.isNotEmpty()) paraLines.add(nextText)
                        prevBottom = nextRow.maxOfOrNull { it.bottom } ?: prevBottom
                        j++
                    }
                    blocks.add(
                        DocBlock(
                            type = DocBlockType.PARAGRAPH,
                            text = paraLines.joinToString(" "),
                            fontSizeSp = 12,
                            spacingAfterDp = 8
                        )
                    )
                    i = j
                }
            }
        }
        return blocks
    }

    fun decodeScaledBitmap(path: String, maxSide: Int = 1800): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSide || bounds.outHeight / sample > maxSide) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()

    fun compressBitmapToJpeg(bitmap: Bitmap, maxSide: Int = 1280, quality: Int = 85): ByteArray {
        val scale = minOf(
            1f,
            maxSide.toFloat() / maxOf(bitmap.width, bitmap.height).coerceAtLeast(1).toFloat()
        )
        val target = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else {
            bitmap
        }
        return try {
            ByteArrayOutputStream().use { bos ->
                target.compress(Bitmap.CompressFormat.JPEG, quality, bos)
                bos.toByteArray()
            }
        } finally {
            if (target !== bitmap) target.recycle()
        }
    }
}
