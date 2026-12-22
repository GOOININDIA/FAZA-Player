package com.example.editz.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.editz.billing.BillingRepository
import com.example.editz.data.EditzFileStorage
import com.example.editz.data.SavedGalleryResult
import com.example.editz.engine.EditzImageProcessor
import com.example.editz.model.EditzProject
import com.example.editz.model.ExportConfig
import com.example.editz.model.ExportFormat
import com.example.editz.model.ExportResolution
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
data class EditzExportUiState(
    val config: ExportConfig = ExportConfig(),
    val previewBitmap: Bitmap? = null,
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
    val isPreparing: Boolean = false,
    val isExporting: Boolean = false,
    val savedGalleryResult: SavedGalleryResult? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class EditzExportViewModel @Inject constructor(
    private val imageProcessor: EditzImageProcessor,
    private val fileStorage: EditzFileStorage,
    billingRepository: BillingRepository
) : ViewModel() {

    private var activeProject: EditzProject? = null

    private val _uiState = MutableStateFlow(EditzExportUiState())
    val uiState: StateFlow<EditzExportUiState> = _uiState.asStateFlow()

    val isProUnlocked: StateFlow<Boolean> = billingRepository.isProUnlocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun prepareProject(project: EditzProject) {
        activeProject = project
        _uiState.update {
            it.copy(
                isPreparing = true,
                savedGalleryResult = null,
                errorMessage = null
            )
        }
        renderPreviewForCurrentConfig()
    }

    fun updateFormat(format: ExportFormat) {
        _uiState.update {
            it.copy(
                config = it.config.copy(format = format),
                savedGalleryResult = null,
                errorMessage = null
            )
        }
    }

    fun updateQuality(quality: Int) {
        _uiState.update {
            it.copy(
                config = it.config.copy(quality = quality.coerceIn(10, 100)),
                savedGalleryResult = null,
                errorMessage = null
            )
        }
    }

    fun updateResolution(resolution: ExportResolution) {
        _uiState.update {
            it.copy(
                config = it.config.copy(resolution = resolution),
                savedGalleryResult = null,
                errorMessage = null
            )
        }
        renderPreviewForCurrentConfig()
    }

    fun saveToGallery() {
        val project = activeProject ?: return
        val cfg = _uiState.value.config
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null, savedGalleryResult = null) }
            runCatching {
                val rendered = imageProcessor.renderProject(project, maxLongEdgePx = cfg.resolution.maxLongEdgePx)
                try {
                    fileStorage.saveBitmapToGallery(
                        bitmap = rendered,
                        format = cfg.format,
                        quality = cfg.quality,
                        titlePrefix = project.title
                    )
                } finally {
                    rendered.recycle()
                }
            }.onSuccess { result ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        savedGalleryResult = result
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = err.message ?: "Failed to save image to gallery"
                    )
                }
            }
        }
    }

    fun createShareUri(onReady: (Uri, String) -> Unit) {
        val project = activeProject ?: return
        val cfg = _uiState.value.config
        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true, errorMessage = null) }
            runCatching {
                val rendered = imageProcessor.renderProject(project, maxLongEdgePx = cfg.resolution.maxLongEdgePx)
                try {
                    fileStorage.createShareUri(
                        bitmap = rendered,
                        format = cfg.format,
                        quality = cfg.quality,
                        titlePrefix = project.title
                    )
                } finally {
                    rendered.recycle()
                }
            }.onSuccess { uri ->
                _uiState.update { it.copy(isExporting = false) }
                onReady(uri, cfg.format.mimeType)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isExporting = false,
                        errorMessage = err.message ?: "Failed to prepare share file"
                    )
                }
            }
        }
    }

    private fun renderPreviewForCurrentConfig() {
        val project = activeProject ?: return
        val targetMaxEdge = _uiState.value.config.resolution.maxLongEdgePx
        viewModelScope.launch {
            val previewCap = targetMaxEdge?.coerceAtMost(EditzImageProcessor.DEFAULT_PREVIEW_MAX_LONG_EDGE)
                ?: EditzImageProcessor.DEFAULT_PREVIEW_MAX_LONG_EDGE
            runCatching {
                imageProcessor.renderProject(project, maxLongEdgePx = previewCap)
            }.onSuccess { bmp ->
                _uiState.update {
                    it.copy(
                        previewBitmap = bmp,
                        outputWidth = bmp.width,
                        outputHeight = bmp.height,
                        isPreparing = false
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPreparing = false,
                        errorMessage = err.message ?: "Unable to render export preview"
                    )
                }
            }
        }
    }
}
