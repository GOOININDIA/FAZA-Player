package com.example.doc

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FazaDocExportTest {

    private fun createTempPageImage(dir: File, name: String, color: Int): File {
        val file = File(dir, name)
        val bmp = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        FileOutputStream(file).use { fos ->
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, fos)
        }
        bmp.recycle()
        return file
    }

    private fun buildDoc(context: Context, pageCount: Int): FazaDocItem {
        val dir = File(context.cacheDir, "test_pages_${System.nanoTime()}").apply { mkdirs() }
        val pages = (1..pageCount).map { idx ->
            val file = createTempPageImage(dir, "page_$idx.jpg", if (idx % 2 == 0) Color.LTGRAY else Color.WHITE)
            FazaDocPage(
                id = "p$idx",
                originalPath = file.absolutePath,
                processedPath = file.absolutePath,
                sizeBytes = file.length()
            )
        }
        return FazaDocItem(
            id = "doc-1",
            title = "Invoice 2026",
            pages = pages
        )
    }

    @Test
    fun singlePageImageJpg_exportsAsSingleJpg() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = buildDoc(context, pageCount = 1)

        val result = FazaDocPdfExporter.exportDocumentFiles(
            context = context,
            document = doc,
            options = DocShareOptions(format = DocExportFormat.IMAGE_JPG, createZip = false)
        )

        assertNotNull(result)
        val (files, mime) = result!!
        assertEquals("image/jpeg", mime)
        assertEquals(1, files.size)
        assertTrue(files.first().name.endsWith(".jpg"))
        assertTrue(files.first().exists() && files.first().length() > 0L)
    }

    @Test
    fun multiPageImageJpg_withoutZip_exportsAsMultipleJpgFiles() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = buildDoc(context, pageCount = 3)

        val result = FazaDocPdfExporter.exportDocumentFiles(
            context = context,
            document = doc,
            options = DocShareOptions(
                format = DocExportFormat.IMAGE_JPG,
                createLongImage = false,
                createZip = false
            )
        )

        assertNotNull(result)
        val (files, mime) = result!!
        assertEquals("image/jpeg", mime)
        assertEquals(3, files.size)
        assertTrue(files.all { it.name.endsWith(".jpg") && it.exists() && it.length() > 0L })
    }

    @Test
    fun multiPageLongImage_withoutZip_exportsAsSingleJpg() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = buildDoc(context, pageCount = 2)

        val result = FazaDocPdfExporter.exportDocumentFiles(
            context = context,
            document = doc,
            options = DocShareOptions(
                format = DocExportFormat.IMAGE_JPG,
                createLongImage = true,
                createZip = false
            )
        )

        assertNotNull(result)
        val (files, mime) = result!!
        assertEquals("image/jpeg", mime)
        assertEquals(1, files.size)
        assertTrue(files.first().name.endsWith(".jpg"))
        assertTrue(files.first().exists() && files.first().length() > 0L)
    }

    @Test
    fun imageJpg_withZipEnabled_exportsAsZip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = buildDoc(context, pageCount = 2)

        val result = FazaDocPdfExporter.exportDocumentFiles(
            context = context,
            document = doc,
            options = DocShareOptions(
                format = DocExportFormat.IMAGE_JPG,
                createLongImage = false,
                createZip = true
            )
        )

        assertNotNull(result)
        val (files, mime) = result!!
        assertEquals("application/zip", mime)
        assertEquals(1, files.size)
        assertTrue(files.first().name.endsWith(".zip"))
        assertTrue(files.first().exists() && files.first().length() > 0L)
    }

    @Test
    fun pdfFormat_withoutZip_exportsAsPdf() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val doc = buildDoc(context, pageCount = 2)

        val result = FazaDocPdfExporter.exportDocumentFiles(
            context = context,
            document = doc,
            options = DocShareOptions(format = DocExportFormat.PDF, createZip = false)
        )

        assertNotNull(result)
        val (files, mime) = result!!
        assertEquals("application/pdf", mime)
        assertEquals(1, files.size)
        assertTrue(files.first().name.endsWith(".pdf"))
        assertTrue(files.first().exists() && files.first().length() > 0L)
    }

    @Test
    fun processPageToFile_appliesRotationAndFilterCleanly() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dir = File(context.cacheDir, "test_process_${System.nanoTime()}").apply { mkdirs() }
        val src = createTempPageImage(dir, "raw.jpg", Color.WHITE)
        val out = File(dir, "proc.jpg")

        val bytes = FazaDocImageEngine.processPageToFile(
            originalPath = src.absolutePath,
            outputFile = out,
            rotationDegrees = 90,
            cropQuad = DocCropQuad.FULL,
            filter = DocFilterPreset.MAGIC_COLOR,
            enhancement = 0.7f,
            darkness = 0.6f,
            shadowRemoval = 0.5f
        )

        assertTrue(bytes > 0L && out.exists())
        val processedBmp = android.graphics.BitmapFactory.decodeFile(out.absolutePath)
        assertNotNull(processedBmp)
        assertEquals(160, processedBmp.width)
        assertEquals(120, processedBmp.height)
        processedBmp.recycle()
    }
}

