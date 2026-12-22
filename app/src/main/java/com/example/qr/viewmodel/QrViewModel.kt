package com.example.qr.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.camera.core.ImageProxy
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.qr.data.QrHistoryRepository
import com.example.qr.data.QrStorageHelper
import com.example.qr.engine.DetectedBarcode
import com.example.qr.engine.GalleryScanOutcome
import com.example.qr.engine.PayloadBuildResult
import com.example.qr.engine.QrCodeGenerator
import com.example.qr.engine.QrImageScanner
import com.example.qr.engine.QrPayloadFormatter
import com.example.qr.model.ParsedQrMetadata
import com.example.qr.model.QrBarcodeFormat
import com.example.qr.model.QrColorPresets
import com.example.qr.model.QrGeneratorCategory
import com.example.qr.model.QrGeneratorMode
import com.example.qr.model.QrHistoryItem
import com.example.qr.model.QrScanSource
import com.example.qr.model.WifiSecurityType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class ActiveQrResult(
    val rawValue: String,
    val displayValue: String,
    val format: QrBarcodeFormat,
    val source: QrScanSource,
    val metadata: ParsedQrMetadata,
    val scannedAtMs: Long
)

@Immutable
data class QrGeneratorState(
    val mode: QrGeneratorMode = QrGeneratorMode.QR,
    val category: QrGeneratorCategory = QrGeneratorCategory.TEXT,
    val barcodeFormat: QrBarcodeFormat = QrBarcodeFormat.CODE_128,
    val textInput: String = "",
    val urlInput: String = "",
    val contactName: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val contactOrg: String = "",
    val phoneInput: String = "",
    val emailAddress: String = "",
    val emailSubject: String = "",
    val emailBody: String = "",
    val smsPhone: String = "",
    val smsMessage: String = "",
    val wifiSsid: String = "",
    val wifiPassword: String = "",
    val wifiSecurity: WifiSecurityType = WifiSecurityType.WPA,
    val wifiHidden: Boolean = false,
    val locationLat: String = "",
    val locationLng: String = "",
    val locationLabel: String = "",
    val barcodeInput: String = "",
    val foregroundArgb: Int = QrColorPresets.presets.first().foregroundArgb,
    val backgroundArgb: Int = QrColorPresets.presets.first().backgroundArgb,
    val generatedBitmap: Bitmap? = null,
    val generatedPayload: String? = null,
    val generatedFormat: QrBarcodeFormat = QrBarcodeFormat.QR_CODE,
    val errorMessage: String? = null,
    val isGenerating: Boolean = false,
    val isSaving: Boolean = false
)

@Immutable
data class QrUiState(
    val isCameraScanning: Boolean = false,
    val isFlashOn: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val useFrontCamera: Boolean = false,
    val zoomRatio: Float = 1f,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 4f,
    val isScanningGallery: Boolean = false,
    val showGenerator: Boolean = false,
    val activeResult: ActiveQrResult? = null,
    val generator: QrGeneratorState = QrGeneratorState(),
    val statusMessage: String? = null
)

@HiltViewModel
class QrViewModel @Inject constructor(
    private val historyRepository: QrHistoryRepository,
    private val imageScanner: QrImageScanner,
    private val codeGenerator: QrCodeGenerator,
    private val storageHelper: QrStorageHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(QrUiState())
    val uiState: StateFlow<QrUiState> = _uiState.asStateFlow()

    val historyItems: StateFlow<List<QrHistoryItem>> = historyRepository.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val sessionSeenCodes = LinkedHashSet<String>()

    fun startCameraScanning() {
        sessionSeenCodes.clear()
        _uiState.update {
            it.copy(
                isCameraScanning = true,
                statusMessage = null
            )
        }
    }

    fun stopCameraScanning() {
        _uiState.update {
            it.copy(
                isCameraScanning = false,
                isFlashOn = false
            )
        }
    }

    fun toggleFlash() {
        _uiState.update { state ->
            if (!state.hasFlashUnit || state.useFrontCamera) state
            else state.copy(isFlashOn = !state.isFlashOn)
        }
    }

    fun switchCamera() {
        _uiState.update { state ->
            state.copy(
                useFrontCamera = !state.useFrontCamera,
                isFlashOn = false,
                zoomRatio = 1f
            )
        }
    }

    fun updateCameraCapabilities(hasFlash: Boolean, minZoom: Float, maxZoom: Float) {
        _uiState.update { state ->
            val safeMin = minZoom.coerceAtLeast(1f)
            val safeMax = maxZoom.coerceAtLeast(safeMin)
            state.copy(
                hasFlashUnit = hasFlash,
                minZoomRatio = safeMin,
                maxZoomRatio = safeMax,
                zoomRatio = state.zoomRatio.coerceIn(safeMin, safeMax),
                isFlashOn = if (hasFlash && !state.useFrontCamera) state.isFlashOn else false
            )
        }
    }

    fun setZoomRatio(targetZoom: Float) {
        _uiState.update { state ->
            state.copy(
                zoomRatio = targetZoom.coerceIn(state.minZoomRatio, state.maxZoomRatio)
            )
        }
    }

    fun analyzeCameraFrame(imageProxy: ImageProxy, onComplete: () -> Unit) {
        val state = _uiState.value
        if (!state.isCameraScanning || state.activeResult != null) {
            imageProxy.close()
            onComplete()
            return
        }
        imageScanner.analyzeCameraFrame(
            imageProxy = imageProxy,
            onDetected = { detectedList ->
                handleCameraDetections(detectedList)
            },
            onComplete = onComplete
        )
    }

    private fun handleCameraDetections(detectedList: List<DetectedBarcode>) {
        if (!_uiState.value.isCameraScanning || _uiState.value.activeResult != null) return
        val firstNew = detectedList.firstOrNull { code ->
            val sessionKey = "${code.format.name}::${code.rawValue}"
            !sessionSeenCodes.contains(sessionKey)
        } ?: return

        sessionSeenCodes.add("${firstNew.format.name}::${firstNew.rawValue}")
        recordAndPresentDetection(firstNew, QrScanSource.CAMERA)
    }

    fun scanGalleryImage(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningGallery = true, statusMessage = null) }
            when (val outcome = imageScanner.scanGalleryUri(uri)) {
                is GalleryScanOutcome.Success -> {
                    val primary = outcome.codes.first()
                    _uiState.update { it.copy(isScanningGallery = false) }
                    recordAndPresentDetection(primary, QrScanSource.GALLERY)
                }
                GalleryScanOutcome.NoCodeFound -> {
                    _uiState.update {
                        it.copy(
                            isScanningGallery = false,
                            statusMessage = "No readable QR code or barcode was found in that image"
                        )
                    }
                }
                is GalleryScanOutcome.Error -> {
                    _uiState.update {
                        it.copy(
                            isScanningGallery = false,
                            statusMessage = outcome.message
                        )
                    }
                }
            }
        }
    }

    private fun recordAndPresentDetection(code: DetectedBarcode, source: QrScanSource) {
        val parsed = QrPayloadFormatter.parseScannedValue(code.rawValue, code.format)
        val now = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                activeResult = ActiveQrResult(
                    rawValue = code.rawValue,
                    displayValue = code.displayValue,
                    format = code.format,
                    source = source,
                    metadata = parsed,
                    scannedAtMs = now
                )
            )
        }
        viewModelScope.launch {
            historyRepository.recordScan(
                rawValue = code.rawValue,
                displayValue = code.displayValue,
                format = code.format,
                contentType = parsed.contentType,
                source = source,
                scannedAtMs = now
            )
        }
    }

    fun openHistoryItem(item: QrHistoryItem) {
        val parsed = QrPayloadFormatter.parseScannedValue(item.rawValue, item.format)
        _uiState.update {
            it.copy(
                activeResult = ActiveQrResult(
                    rawValue = item.rawValue,
                    displayValue = item.displayValue,
                    format = item.format,
                    source = item.source,
                    metadata = parsed,
                    scannedAtMs = item.scannedAtMs
                )
            )
        }
    }

    fun dismissActiveResult() {
        _uiState.update { it.copy(activeResult = null) }
    }

    fun resetSessionAndKeepScanning() {
        sessionSeenCodes.clear()
        _uiState.update {
            it.copy(
                activeResult = null,
                isCameraScanning = true
            )
        }
    }

    fun deleteHistoryItem(id: Long) {
        viewModelScope.launch {
            historyRepository.deleteEntry(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearAll()
            _uiState.update { it.copy(statusMessage = "Scan history cleared") }
        }
    }

    fun setShowGenerator(show: Boolean) {
        _uiState.update {
            it.copy(
                showGenerator = show,
                isCameraScanning = if (show) false else it.isCameraScanning,
                isFlashOn = if (show) false else it.isFlashOn
            )
        }
    }

    fun updateGenerator(transform: (QrGeneratorState) -> QrGeneratorState) {
        _uiState.update { state ->
            state.copy(generator = transform(state.generator).copy(errorMessage = null))
        }
    }

    fun generateCode() {
        val gen = _uiState.value.generator
        val targetFormat: QrBarcodeFormat
        val buildResult: PayloadBuildResult

        if (gen.mode == QrGeneratorMode.QR) {
            targetFormat = QrBarcodeFormat.QR_CODE
            buildResult = when (gen.category) {
                QrGeneratorCategory.TEXT -> QrPayloadFormatter.buildTextPayload(gen.textInput)
                QrGeneratorCategory.URL -> QrPayloadFormatter.buildUrlPayload(gen.urlInput)
                QrGeneratorCategory.CONTACT -> QrPayloadFormatter.buildContactPayload(
                    name = gen.contactName,
                    phone = gen.contactPhone,
                    email = gen.contactEmail,
                    organization = gen.contactOrg
                )
                QrGeneratorCategory.PHONE -> QrPayloadFormatter.buildPhonePayload(gen.phoneInput)
                QrGeneratorCategory.EMAIL -> QrPayloadFormatter.buildEmailPayload(
                    address = gen.emailAddress,
                    subject = gen.emailSubject,
                    body = gen.emailBody
                )
                QrGeneratorCategory.SMS -> QrPayloadFormatter.buildSmsPayload(gen.smsPhone, gen.smsMessage)
                QrGeneratorCategory.WIFI -> QrPayloadFormatter.buildWifiPayload(
                    ssid = gen.wifiSsid,
                    password = gen.wifiPassword,
                    security = gen.wifiSecurity,
                    hidden = gen.wifiHidden
                )
                QrGeneratorCategory.LOCATION -> QrPayloadFormatter.buildLocationPayload(
                    latitude = gen.locationLat,
                    longitude = gen.locationLng,
                    label = gen.locationLabel
                )
            }
        } else {
            targetFormat = gen.barcodeFormat
            buildResult = QrPayloadFormatter.validateBarcodeInput(targetFormat, gen.barcodeInput)
        }

        when (buildResult) {
            is PayloadBuildResult.Invalid -> {
                _uiState.update {
                    it.copy(generator = it.generator.copy(errorMessage = buildResult.reason))
                }
            }
            is PayloadBuildResult.Valid -> {
                val payload = buildResult.payload
                val fg = gen.foregroundArgb
                val bg = gen.backgroundArgb
                viewModelScope.launch {
                    _uiState.update {
                        it.copy(generator = it.generator.copy(isGenerating = true, errorMessage = null))
                    }
                    codeGenerator.generateBitmap(
                        content = payload,
                        format = targetFormat,
                        foregroundArgb = fg,
                        backgroundArgb = bg
                    ).onSuccess { bitmap ->
                        _uiState.update {
                            it.copy(
                                generator = it.generator.copy(
                                    isGenerating = false,
                                    generatedBitmap = bitmap,
                                    generatedPayload = payload,
                                    generatedFormat = targetFormat,
                                    errorMessage = null
                                )
                            )
                        }
                    }.onFailure { err ->
                        _uiState.update {
                            it.copy(
                                generator = it.generator.copy(
                                    isGenerating = false,
                                    errorMessage = err.localizedMessage ?: "Unsupported content for ${targetFormat.displayName}"
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun saveGeneratedToGallery() {
        val gen = _uiState.value.generator
        val bitmap = gen.generatedBitmap ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(generator = it.generator.copy(isSaving = true)) }
            runCatching {
                storageHelper.saveCodeToGallery(bitmap, gen.generatedFormat)
            }.onSuccess { saved ->
                _uiState.update {
                    it.copy(
                        generator = it.generator.copy(isSaving = false),
                        statusMessage = "Saved ${saved.displayName} to Pictures/FAZA QR"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        generator = it.generator.copy(isSaving = false),
                        statusMessage = err.localizedMessage ?: "Unable to save image"
                    )
                }
            }
        }
    }

    fun prepareShareGeneratedImage(onUriReady: (Uri) -> Unit) {
        val gen = _uiState.value.generator
        val bitmap = gen.generatedBitmap ?: return
        viewModelScope.launch {
            runCatching {
                storageHelper.createShareImageUri(bitmap, gen.generatedFormat)
            }.onSuccess { uri ->
                onUriReady(uri)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = err.localizedMessage ?: "Unable to prepare image for sharing")
                }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }
}
