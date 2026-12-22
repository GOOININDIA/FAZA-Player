package com.example.qr

import android.content.Context
import android.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FazaDatabase
import com.example.data.model.ThemeMode
import com.example.qr.data.QrHistoryRepository
import com.example.qr.data.QrStorageHelper
import com.example.qr.engine.PayloadBuildResult
import com.example.qr.engine.QrCodeGenerator
import com.example.qr.engine.QrImageScanner
import com.example.qr.engine.QrPayloadFormatter
import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrContentType
import com.example.qr.model.QrScanSource
import com.example.qr.model.WifiSecurityType
import com.example.qr.ui.FazaQrScreen
import com.example.qr.viewmodel.QrViewModel
import com.example.ui.theme.FazaPlayerTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class FazaQrTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun payloadFormatter_buildsAndParsesAllQrCategories() {
        val url = QrPayloadFormatter.buildUrlPayload("example.com/path")
        assertTrue(url is PayloadBuildResult.Valid)
        val parsedUrl = QrPayloadFormatter.parseScannedValue(
            (url as PayloadBuildResult.Valid).payload,
            QrBarcodeFormat.QR_CODE
        )
        assertEquals(QrContentType.URL, parsedUrl.contentType)
        assertEquals("https://example.com/path", parsedUrl.launchableUrl)

        val wifi = QrPayloadFormatter.buildWifiPayload("Faza;Net", "pass:123", WifiSecurityType.WPA, false)
        assertTrue(wifi is PayloadBuildResult.Valid)
        val parsedWifi = QrPayloadFormatter.parseScannedValue(
            (wifi as PayloadBuildResult.Valid).payload,
            QrBarcodeFormat.QR_CODE
        )
        assertEquals(QrContentType.WIFI, parsedWifi.contentType)
        assertEquals("Faza;Net", parsedWifi.headline)

        val vcard = QrPayloadFormatter.buildContactPayload("Amina", "+8801711000000", "amina@example.com", "FAZA")
        assertTrue(vcard is PayloadBuildResult.Valid)
        val parsedContact = QrPayloadFormatter.parseScannedValue(
            (vcard as PayloadBuildResult.Valid).payload,
            QrBarcodeFormat.QR_CODE
        )
        assertEquals(QrContentType.CONTACT, parsedContact.contentType)
        assertEquals("Amina", parsedContact.headline)

        val geo = QrPayloadFormatter.buildLocationPayload("22.5726", "88.3639", "Kolkata")
        assertTrue(geo is PayloadBuildResult.Valid)
        val parsedGeo = QrPayloadFormatter.parseScannedValue(
            (geo as PayloadBuildResult.Valid).payload,
            QrBarcodeFormat.QR_CODE
        )
        assertEquals(QrContentType.LOCATION, parsedGeo.contentType)
    }

    @Test
    fun payloadFormatter_validatesAllSupportedBarcodeFormats() {
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.EAN_13, "5901234123457") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.EAN_13, "5901234123450") is PayloadBuildResult.Invalid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.EAN_8, "96385074") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.UPC_A, "036000291452") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.UPC_E, "04210007") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.UPC_E, "04210005") is PayloadBuildResult.Invalid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.CODE_128, "FAZA-128") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.CODE_39, "FAZA-39") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.CODE_93, "FAZA93") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.CODABAR, "A12345B") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.ITF, "123456") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.ITF, "12345") is PayloadBuildResult.Invalid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.PDF417, "FAZA PDF417") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.DATA_MATRIX, "DM-2026") is PayloadBuildResult.Valid)
        assertTrue(QrPayloadFormatter.validateBarcodeInput(QrBarcodeFormat.AZTEC, "AZTEC-PASS") is PayloadBuildResult.Valid)
    }

    @Test
    fun codeGenerator_rendersQrAndBarcodeBitmapsOfflineWithCustomColors() = runBlocking {
        val generator = QrCodeGenerator()
        val formatsToSamples = listOf(
            QrBarcodeFormat.QR_CODE to "https://example.com",
            QrBarcodeFormat.EAN_13 to "5901234123457",
            QrBarcodeFormat.EAN_8 to "96385074",
            QrBarcodeFormat.UPC_A to "036000291452",
            QrBarcodeFormat.UPC_E to "04210007",
            QrBarcodeFormat.CODE_128 to "FAZA-128004",
            QrBarcodeFormat.CODE_39 to "FAZA-39",
            QrBarcodeFormat.CODE_93 to "FAZA93",
            QrBarcodeFormat.CODABAR to "12345678",
            QrBarcodeFormat.ITF to "1234567890",
            QrBarcodeFormat.PDF417 to "FAZA PDF417",
            QrBarcodeFormat.DATA_MATRIX to "DM-2026",
            QrBarcodeFormat.AZTEC to "AZTEC-PASS"
        )
        for ((format, payload) in formatsToSamples) {
            val result = generator.generateBitmap(
                content = payload,
                format = format,
                foregroundArgb = Color.BLUE,
                backgroundArgb = Color.WHITE
            )
            assertTrue("Failed generating ${format.displayName}: ${result.exceptionOrNull()}", result.isSuccess)
            val bmp = result.getOrNull()
            assertNotNull(bmp)
            assertTrue((bmp?.width ?: 0) > 100)
            assertTrue((bmp?.height ?: 0) > 100)
        }
    }

    @Test
    fun qrScreen_endToEndHistoryGeneratorAndResultDialogFlow() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, FazaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = QrHistoryRepository(db.qrHistoryDao())
            val (firstId, secondId) = runBlocking {
                val id1 = repo.recordScan(
                    rawValue = "https://faza.example.com",
                    displayValue = "https://faza.example.com",
                    format = QrBarcodeFormat.QR_CODE,
                    contentType = QrContentType.URL,
                    source = QrScanSource.GALLERY,
                    scannedAtMs = 1_700_000_000_000L
                )
                val id2 = repo.recordScan(
                    rawValue = "5901234123457",
                    displayValue = "5901234123457",
                    format = QrBarcodeFormat.EAN_13,
                    contentType = QrContentType.PRODUCT,
                    source = QrScanSource.CAMERA,
                    scannedAtMs = 1_700_000_100_000L
                )
                id1 to id2
            }

            val vm = QrViewModel(
                historyRepository = repo,
                imageScanner = QrImageScanner(context),
                codeGenerator = QrCodeGenerator(),
                storageHelper = QrStorageHelper(context)
            )

            composeRule.setContent {
                FazaPlayerTheme(themeMode = ThemeMode.DARK) {
                    FazaQrScreen(
                        viewModel = vm,
                        onBack = {}
                    )
                }
            }
            composeRule.waitForIdle()

            // Main screen elements visible
            composeRule.onNodeWithText("FAZA QR").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_scanner_viewport_card").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_scan_button").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_generate_button").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_gallery_button").assertIsDisplayed()

            // Tap first history entry to open result dialog and verify Copy & Open URL
            composeRule.onNodeWithTag("qr_history_item_$firstId").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_result_dialog").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_result_copy_button").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_result_open_url_button").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_result_close_button").performClick()
            composeRule.waitForIdle()

            // Delete one history entry
            composeRule.onNodeWithTag("qr_delete_history_$secondId").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                runBlocking { repo.observeHistory().first().size == 1 }
            }

            // Open Generator, generate a URL QR code, verify preview card & save/share actions
            composeRule.onNodeWithTag("qr_generate_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_generator_screen").assertIsDisplayed()
            composeRule.onNodeWithTag("qr_category_url").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_input_url").performTextReplacement("faza.app")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_create_code_button").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val gen = vm.uiState.value.generator
                if (!gen.errorMessage.isNullOrBlank()) {
                    throw AssertionError("QR generation failed: ${gen.errorMessage}")
                }
                gen.generatedBitmap != null
            }
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_generated_preview_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("qr_save_image_button").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("qr_share_image_button").performScrollTo().assertIsDisplayed()

            // Also switch to Barcode mode and generate Code 128
            composeRule.onNodeWithTag("qr_gen_mode_barcode").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_input_barcode").performTextReplacement("FAZA-TEST-128")
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_create_code_button").performScrollTo().performClick()
            composeRule.waitUntil(timeoutMillis = 5_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val gen = vm.uiState.value.generator
                if (!gen.errorMessage.isNullOrBlank()) {
                    throw AssertionError("Barcode generation failed: ${gen.errorMessage}")
                }
                gen.generatedFormat == QrBarcodeFormat.CODE_128
            }
            composeRule.onNodeWithTag("qr_generator_back_button").performClick()
            composeRule.waitForIdle()

            // Clear remaining history via Clear All dialog
            composeRule.onNodeWithTag("qr_clear_history_button").performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag("qr_confirm_clear_history_button").performClick()
            composeRule.waitUntil(timeoutMillis = 3_000) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                runBlocking { repo.observeHistory().first().isEmpty() }
            }
        } finally {
            db.close()
        }
    }
}
