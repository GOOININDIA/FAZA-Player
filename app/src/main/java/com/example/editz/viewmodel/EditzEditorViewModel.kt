package com.example.editz.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.editz.billing.BillingRepository
import com.example.editz.data.EditzProjectRepository
import com.example.editz.engine.AdjustmentMath
import com.example.editz.engine.EditzImageProcessor
import com.example.editz.engine.UndoRedoStack
import com.example.editz.model.AppliedFilter
import com.example.editz.model.CropAspectRatio
import com.example.editz.model.CropTransformState
import com.example.editz.model.EditzAdjustments
import com.example.editz.model.EditzFilterType
import com.example.editz.model.EditzLayer
import com.example.editz.model.EditzProject
import com.example.editz.model.EditzProjectSummary
import com.example.editz.model.EditzToolTab
import com.example.editz.model.LayerBlendMode
import com.example.editz.model.ShapeKind
import com.example.editz.model.StickerAsset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@Immutable
data class EditzEditorUiState(
    val project: EditzProject = EditzProject(),
    val isLoading: Boolean = true,
    val isRenderingPreview: Boolean = false,
    val activeTool: EditzToolTab = EditzToolTab.ADJUST,
    val selectedLayerId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val undoCount: Int = 0,
    val redoCount: Int = 0,
    val previewBitmap: Bitmap? = null,
    val cropSourceBitmap: Bitmap? = null,
    val filterThumbnails: Map<EditzFilterType, Bitmap> = emptyMap(),
    val showProjectsSheet: Boolean = false,
    val statusMessage: String? = null
) {
    val selectedLayer: EditzLayer?
        get() = project.layers.firstOrNull { it.id == selectedLayerId }
}

@HiltViewModel
class EditzEditorViewModel @Inject constructor(
    private val repository: EditzProjectRepository,
    private val imageProcessor: EditzImageProcessor,
    billingRepository: BillingRepository
) : ViewModel() {

    private val undoStack = UndoRedoStack(EditzProject(), maxSteps = 30)

    private val _uiState = MutableStateFlow(EditzEditorUiState())
    val uiState: StateFlow<EditzEditorUiState> = _uiState.asStateFlow()

    val savedProjects: StateFlow<List<EditzProjectSummary>> = repository.observeProjectSummaries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isProUnlocked: StateFlow<Boolean> = billingRepository.isProUnlocked
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    private var restoreJob: Job? = null
    private var renderJob: Job? = null
    private var settleHighResJob: Job? = null
    private var autoSaveJob: Job? = null
    private var filterThumbJob: Job? = null
    private var cropBaseJob: Job? = null
    private var lastThumbBasePath: String? = "__uninitialized__"

    // Transient drag/slider snapshot so continuous drags push 1 undo step on release
    private var pendingHistoryBase: EditzProject? = null

    init {
        restoreLastActiveProject()
    }

    private fun restoreLastActiveProject() {
        restoreJob?.cancel()
        restoreJob = viewModelScope.launch {
            val restored = repository.getLatestActiveProject()
            if (restored != null) {
                undoStack.reset(restored)
                _uiState.update {
                    it.copy(
                        project = restored,
                        isLoading = false,
                        selectedLayerId = restored.layers.lastOrNull()?.id,
                        canUndo = undoStack.canUndo,
                        canRedo = undoStack.canRedo,
                        undoCount = undoStack.undoCount,
                        redoCount = undoStack.redoCount
                    )
                }
                schedulePreviewRender(fast = false)
                refreshFilterThumbnailsIfNeeded(restored.baseImagePath)
            } else {
                val fresh = EditzProject()
                undoStack.reset(fresh)
                _uiState.update {
                    it.copy(
                        project = fresh,
                        isLoading = false,
                        canUndo = false,
                        canRedo = false,
                        undoCount = 0,
                        redoCount = 0
                    )
                }
                refreshFilterThumbnailsIfNeeded(null)
            }
        }
    }

    fun selectTool(tab: EditzToolTab) {
        _uiState.update { it.copy(activeTool = tab) }
        if (tab == EditzToolTab.CROP) {
            refreshCropSourceBitmap()
        }
    }

    fun setShowProjectsSheet(show: Boolean) {
        _uiState.update { it.copy(showProjectsSheet = show) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun importBasePhoto(uri: Uri) {
        restoreJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPreview = true, statusMessage = null) }
            runCatching {
                val newProjectId = UUID.randomUUID().toString()
                val imported = repository.importImageForProject(uri, newProjectId)
                val newProject = EditzProject(
                    id = newProjectId,
                    title = "Photo Edit",
                    baseImagePath = imported.localPath,
                    sourceWidth = imported.width,
                    sourceHeight = imported.height
                )
                undoStack.reset(newProject)
                repository.saveProject(newProject)
                _uiState.update {
                    it.copy(
                        project = newProject,
                        selectedLayerId = null,
                        canUndo = undoStack.canUndo,
                        canRedo = undoStack.canRedo,
                        undoCount = undoStack.undoCount,
                        redoCount = undoStack.redoCount,
                        showProjectsSheet = false
                    )
                }
                schedulePreviewRender(fast = false)
                refreshFilterThumbnailsIfNeeded(imported.localPath)
                if (_uiState.value.activeTool == EditzToolTab.CROP) {
                    refreshCropSourceBitmap()
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isRenderingPreview = false,
                        statusMessage = err.message ?: "Unable to import photo"
                    )
                }
            }
        }
    }

    fun createBlankProject() {
        restoreJob?.cancel()
        val fresh = EditzProject(
            id = UUID.randomUUID().toString(),
            title = "Canvas Edit",
            baseImagePath = null,
            isBlankCanvas = true,
            sourceWidth = 1080,
            sourceHeight = 1350
        )
        undoStack.reset(fresh)
        _uiState.update {
            it.copy(
                project = fresh,
                isLoading = false,
                selectedLayerId = null,
                canUndo = false,
                canRedo = false,
                undoCount = 0,
                redoCount = 0,
                showProjectsSheet = false
            )
        }
        schedulePreviewRender(fast = false)
        refreshFilterThumbnailsIfNeeded(null)
        viewModelScope.launch {
            repository.saveProject(fresh)
        }
    }

    fun openSavedProject(projectId: String) {
        restoreJob?.cancel()
        viewModelScope.launch {
            val loaded = repository.loadProject(projectId) ?: return@launch
            undoStack.reset(loaded)
            repository.saveProject(loaded)
            _uiState.update {
                it.copy(
                    project = loaded,
                    selectedLayerId = loaded.layers.lastOrNull()?.id,
                    canUndo = undoStack.canUndo,
                    canRedo = undoStack.canRedo,
                    undoCount = undoStack.undoCount,
                    redoCount = undoStack.redoCount,
                    showProjectsSheet = false
                )
            }
            schedulePreviewRender(fast = false)
            refreshFilterThumbnailsIfNeeded(loaded.baseImagePath)
            if (_uiState.value.activeTool == EditzToolTab.CROP) {
                refreshCropSourceBitmap()
            }
        }
    }

    fun deleteSavedProject(projectId: String) {
        viewModelScope.launch {
            val wasCurrent = _uiState.value.project.id == projectId
            repository.deleteProject(projectId)
            if (wasCurrent) {
                restoreLastActiveProject()
            }
        }
    }

    fun addImageLayer(uri: Uri) {
        viewModelScope.launch {
            val current = _uiState.value.project
            if (!current.hasMedia && current.baseImagePath == null) {
                importBasePhoto(uri)
                return@launch
            }
            runCatching {
                val imported = repository.importImageForProject(uri, current.id)
                val layer = EditzLayer.ImageLayer(
                    name = "Photo ${current.layers.count { it is EditzLayer.ImageLayer } + 1}",
                    imagePath = imported.localPath
                )
                commitProjectChange(
                    next = current.copy(layers = current.layers + layer),
                    selectedLayerId = layer.id
                )
            }.onFailure { err ->
                _uiState.update {
                    it.copy(statusMessage = err.message ?: "Unable to add image layer")
                }
            }
        }
    }

    // --- Undo / Redo ---

    fun undo() {
        val prev = undoStack.undo() ?: return
        applyHistoryRestore(prev)
    }

    fun redo() {
        val next = undoStack.redo() ?: return
        applyHistoryRestore(next)
    }

    private fun applyHistoryRestore(restored: EditzProject) {
        pendingHistoryBase = null
        val selectedStillExists = _uiState.value.selectedLayerId?.let { selId ->
            restored.layers.any { it.id == selId }
        } ?: false
        _uiState.update {
            it.copy(
                project = restored,
                selectedLayerId = if (selectedStillExists) it.selectedLayerId else restored.layers.lastOrNull()?.id,
                canUndo = undoStack.canUndo,
                canRedo = undoStack.canRedo,
                undoCount = undoStack.undoCount,
                redoCount = undoStack.redoCount
            )
        }
        schedulePreviewRender(fast = false)
        scheduleAutoSave()
        if (_uiState.value.activeTool == EditzToolTab.CROP) {
            refreshCropSourceBitmap()
        }
    }

    // --- Adjustments ---

    fun updateAdjustments(adjustments: EditzAdjustments, commitHistory: Boolean) {
        if (!commitHistory) {
            updateTransientProject { it.copy(adjustments = adjustments) }
        } else {
            finalizeTransientProject { it.copy(adjustments = adjustments) }
        }
    }

    fun resetAdjustments() {
        commitProjectChange(_uiState.value.project.copy(adjustments = EditzAdjustments()))
    }

    // --- Non-destructive Filter Stack ---

    fun toggleFilterInStack(filterType: EditzFilterType) {
        val current = _uiState.value.project
        val existing = current.filterStack.firstOrNull { it.type == filterType }
        val nextStack = if (existing != null) {
            current.filterStack.filterNot { it.id == existing.id }
        } else {
            current.filterStack + AppliedFilter(type = filterType, intensity = 1f)
        }
        commitProjectChange(current.copy(filterStack = nextStack))
    }

    fun setFilterIntensity(filterId: String, intensity: Float, commitHistory: Boolean) {
        val clamped = intensity.coerceIn(0f, 1f)
        val transform: (EditzProject) -> EditzProject = { project ->
            project.copy(
                filterStack = project.filterStack.map { f ->
                    if (f.id == filterId) f.copy(intensity = clamped) else f
                }
            )
        }
        if (!commitHistory) {
            updateTransientProject(transform)
        } else {
            finalizeTransientProject(transform)
        }
    }

    fun removeFilter(filterId: String) {
        val current = _uiState.value.project
        commitProjectChange(current.copy(filterStack = current.filterStack.filterNot { it.id == filterId }))
    }

    fun moveFilterUp(filterId: String) {
        val current = _uiState.value.project
        val list = current.filterStack.toMutableList()
        val idx = list.indexOfFirst { it.id == filterId }
        if (idx > 0) {
            val item = list.removeAt(idx)
            list.add(idx - 1, item)
            commitProjectChange(current.copy(filterStack = list))
        }
    }

    fun clearFilters() {
        val current = _uiState.value.project
        if (current.filterStack.isNotEmpty()) {
            commitProjectChange(current.copy(filterStack = emptyList()))
        }
    }

    // --- Crop, Rotate & Flip ---

    fun setCropAspectRatio(ratio: CropAspectRatio) {
        val current = _uiState.value.project
        val (orientedW, orientedH) = orientedDimensions(current)
        val fitted = AdjustmentMath.fitNormalizedCropRect(
            current = current.cropTransform.toNormalizedRect(),
            sourceWidth = orientedW,
            sourceHeight = orientedH,
            targetAspectRatio = ratio.ratio
        )
        commitProjectChange(
            current.copy(
                cropTransform = current.cropTransform.copy(
                    left = fitted.left,
                    top = fitted.top,
                    right = fitted.right,
                    bottom = fitted.bottom,
                    aspectRatio = ratio
                )
            )
        )
    }

    fun updateCropRect(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        commitHistory: Boolean
    ) {
        val transform: (EditzProject) -> EditzProject = { project ->
            val (orientedW, orientedH) = orientedDimensions(project)
            val fitted = AdjustmentMath.fitNormalizedCropRect(
                current = AdjustmentMath.NormalizedRect(left, top, right, bottom),
                sourceWidth = orientedW,
                sourceHeight = orientedH,
                targetAspectRatio = project.cropTransform.aspectRatio.ratio
            )
            project.copy(
                cropTransform = project.cropTransform.copy(
                    left = fitted.left,
                    top = fitted.top,
                    right = fitted.right,
                    bottom = fitted.bottom
                )
            )
        }
        if (!commitHistory) {
            updateTransientProject(transform)
        } else {
            finalizeTransientProject(transform)
        }
    }

    fun rotate90(clockwise: Boolean = true) {
        val current = _uiState.value.project
        val delta = if (clockwise) 90 else -90
        val nextRot = (((current.cropTransform.rotationDegrees + delta) % 360) + 360) % 360
        commitProjectChange(
            current.copy(
                cropTransform = current.cropTransform.copy(
                    rotationDegrees = nextRot,
                    left = 0f,
                    top = 0f,
                    right = 1f,
                    bottom = 1f
                )
            )
        )
        refreshCropSourceBitmap()
    }

    fun toggleFlipHorizontal() {
        val current = _uiState.value.project
        commitProjectChange(
            current.copy(
                cropTransform = current.cropTransform.copy(
                    flipHorizontal = !current.cropTransform.flipHorizontal
                )
            )
        )
        refreshCropSourceBitmap()
    }

    fun toggleFlipVertical() {
        val current = _uiState.value.project
        commitProjectChange(
            current.copy(
                cropTransform = current.cropTransform.copy(
                    flipVertical = !current.cropTransform.flipVertical
                )
            )
        )
        refreshCropSourceBitmap()
    }

    fun resetCropTransform() {
        val current = _uiState.value.project
        commitProjectChange(current.copy(cropTransform = CropTransformState()))
        refreshCropSourceBitmap()
    }

    // --- Layers Management ---

    fun selectLayer(layerId: String?) {
        _uiState.update { it.copy(selectedLayerId = layerId) }
    }

    fun toggleLayerVisibility(layerId: String) {
        val current = _uiState.value.project
        val nextLayers = current.layers.map {
            if (it.id == layerId) it.withCommon(isVisible = !it.isVisible) else it
        }
        commitProjectChange(current.copy(layers = nextLayers))
    }

    fun toggleLayerLock(layerId: String) {
        val current = _uiState.value.project
        val nextLayers = current.layers.map {
            if (it.id == layerId) it.withCommon(isLocked = !it.isLocked) else it
        }
        commitProjectChange(current.copy(layers = nextLayers))
    }

    fun setLayerOpacity(layerId: String, opacity: Float, commitHistory: Boolean) {
        val transform: (EditzProject) -> EditzProject = { project ->
            project.copy(
                layers = project.layers.map { layer ->
                    if (layer.id == layerId && !layer.isLocked) {
                        layer.withCommon(opacity = opacity)
                    } else {
                        layer
                    }
                }
            )
        }
        if (!commitHistory) updateTransientProject(transform) else finalizeTransientProject(transform)
    }

    fun setLayerBlendMode(layerId: String, blendMode: LayerBlendMode) {
        val current = _uiState.value.project
        val nextLayers = current.layers.map {
            if (it.id == layerId && !it.isLocked) it.withCommon(blendMode = blendMode) else it
        }
        commitProjectChange(current.copy(layers = nextLayers))
    }

    fun moveLayerUp(layerId: String) {
        val current = _uiState.value.project
        val list = current.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == layerId }
        if (idx in 0 until list.lastIndex) {
            val layer = list.removeAt(idx)
            list.add(idx + 1, layer)
            commitProjectChange(current.copy(layers = list))
        }
    }

    fun moveLayerDown(layerId: String) {
        val current = _uiState.value.project
        val list = current.layers.toMutableList()
        val idx = list.indexOfFirst { it.id == layerId }
        if (idx > 0) {
            val layer = list.removeAt(idx)
            list.add(idx - 1, layer)
            commitProjectChange(current.copy(layers = list))
        }
    }

    fun deleteLayer(layerId: String) {
        val current = _uiState.value.project
        val nextLayers = current.layers.filterNot { it.id == layerId }
        val nextSelected = if (_uiState.value.selectedLayerId == layerId) {
            nextLayers.lastOrNull()?.id
        } else {
            _uiState.value.selectedLayerId
        }
        commitProjectChange(current.copy(layers = nextLayers), selectedLayerId = nextSelected)
    }

    fun transformSelectedLayer(
        dxNorm: Float,
        dyNorm: Float,
        scaleFactor: Float,
        rotationDelta: Float,
        commitHistory: Boolean
    ) {
        if (commitHistory && pendingHistoryBase == null) return
        val layerId = _uiState.value.selectedLayerId ?: return
        val transform: (EditzProject) -> EditzProject = { project ->
            project.copy(
                layers = project.layers.map { layer ->
                    if (layer.id == layerId && !layer.isLocked && layer.isVisible) {
                        layer.withCommon(
                            normalizedX = layer.normalizedX + dxNorm,
                            normalizedY = layer.normalizedY + dyNorm,
                            scale = layer.scale * scaleFactor,
                            rotationDegrees = layer.rotationDegrees + rotationDelta
                        )
                    } else {
                        layer
                    }
                }
            )
        }
        if (!commitHistory) updateTransientProject(transform) else finalizeTransientProject(transform)
    }

    // --- Text, Stickers & Shapes ---

    fun addTextLayer(initialText: String = "FAZA Editz") {
        val current = _uiState.value.project
        val count = current.layers.count { it is EditzLayer.TextLayer } + 1
        val layer = EditzLayer.TextLayer(
            name = "Text $count",
            text = initialText
        )
        commitProjectChange(
            next = current.copy(layers = current.layers + layer),
            selectedLayerId = layer.id
        )
    }

    fun updateTextLayer(
        layerId: String,
        commitHistory: Boolean = true,
        transform: (EditzLayer.TextLayer) -> EditzLayer.TextLayer
    ) {
        val updater: (EditzProject) -> EditzProject = { project ->
            project.copy(
                layers = project.layers.map { layer ->
                    if (layer is EditzLayer.TextLayer && layer.id == layerId && !layer.isLocked) {
                        transform(layer)
                    } else {
                        layer
                    }
                }
            )
        }
        if (commitHistory) finalizeTransientProject(updater) else updateTransientProject(updater)
    }

    fun addStickerLayer(sticker: StickerAsset) {
        val current = _uiState.value.project
        val layer = EditzLayer.StickerLayer(
            name = sticker.displayName,
            sticker = sticker
        )
        commitProjectChange(
            next = current.copy(layers = current.layers + layer),
            selectedLayerId = layer.id
        )
    }

    fun updateStickerTint(layerId: String, tintArgb: Long?) {
        val current = _uiState.value.project
        commitProjectChange(
            current.copy(
                layers = current.layers.map { layer ->
                    if (layer is EditzLayer.StickerLayer && layer.id == layerId && !layer.isLocked) {
                        layer.copy(tintArgb = tintArgb)
                    } else {
                        layer
                    }
                }
            )
        )
    }

    fun addShapeLayer(shapeKind: ShapeKind) {
        val current = _uiState.value.project
        val count = current.layers.count { it is EditzLayer.ShapeLayer } + 1
        val layer = EditzLayer.ShapeLayer(
            name = "${shapeKind.label} $count",
            shapeKind = shapeKind,
            fillColorArgb = if (shapeKind == ShapeKind.LINE) 0x00000000 else 0x66B31242,
            strokeColorArgb = 0xFFFFFFFF,
            strokeWidthDp = if (shapeKind == ShapeKind.LINE) 6f else 4f,
            widthFraction = if (shapeKind == ShapeKind.LINE) 0.44f else 0.34f,
            heightFraction = if (shapeKind == ShapeKind.CIRCLE) 0.34f else 0.24f
        )
        commitProjectChange(
            next = current.copy(layers = current.layers + layer),
            selectedLayerId = layer.id
        )
    }

    fun updateShapeLayer(
        layerId: String,
        commitHistory: Boolean = true,
        transform: (EditzLayer.ShapeLayer) -> EditzLayer.ShapeLayer
    ) {
        val updater: (EditzProject) -> EditzProject = { project ->
            project.copy(
                layers = project.layers.map { layer ->
                    if (layer is EditzLayer.ShapeLayer && layer.id == layerId && !layer.isLocked) {
                        transform(layer)
                    } else {
                        layer
                    }
                }
            )
        }
        if (commitHistory) finalizeTransientProject(updater) else updateTransientProject(updater)
    }

    fun flushAutoSave() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            repository.saveProject(_uiState.value.project)
        }
    }

    // --- Internal state helpers ---

    private fun updateTransientProject(transform: (EditzProject) -> EditzProject) {
        if (pendingHistoryBase == null) {
            pendingHistoryBase = undoStack.current
        }
        val next = transform(_uiState.value.project)
        _uiState.update { it.copy(project = next) }
        schedulePreviewRender(fast = true)
    }

    private fun finalizeTransientProject(transform: (EditzProject) -> EditzProject) {
        val base = pendingHistoryBase ?: undoStack.current
        pendingHistoryBase = null
        val next = transform(_uiState.value.project)
        if (next != base) {
            undoStack.push(next)
        }
        _uiState.update {
            it.copy(
                project = next,
                canUndo = undoStack.canUndo,
                canRedo = undoStack.canRedo,
                undoCount = undoStack.undoCount,
                redoCount = undoStack.redoCount
            )
        }
        schedulePreviewRender(fast = false)
        scheduleAutoSave()
    }

    private fun commitProjectChange(
        next: EditzProject,
        selectedLayerId: String? = _uiState.value.selectedLayerId
    ) {
        pendingHistoryBase = null
        undoStack.push(next)
        _uiState.update {
            it.copy(
                project = next,
                selectedLayerId = selectedLayerId,
                canUndo = undoStack.canUndo,
                canRedo = undoStack.canRedo,
                undoCount = undoStack.undoCount,
                redoCount = undoStack.redoCount
            )
        }
        schedulePreviewRender(fast = false)
        scheduleAutoSave()
    }

    private fun schedulePreviewRender(fast: Boolean) {
        renderJob?.cancel()
        settleHighResJob?.cancel()
        val targetProject = _uiState.value.project
        if (!targetProject.hasMedia) {
            _uiState.update { it.copy(previewBitmap = null, isRenderingPreview = false) }
            return
        }
        val maxEdge = if (fast) 960 else EditzImageProcessor.DEFAULT_PREVIEW_MAX_LONG_EDGE
        renderJob = viewModelScope.launch {
            _uiState.update { it.copy(isRenderingPreview = true) }
            val rendered = runCatching {
                imageProcessor.renderProject(targetProject, maxLongEdgePx = maxEdge)
            }.getOrNull()
            _uiState.update {
                it.copy(
                    previewBitmap = rendered ?: it.previewBitmap,
                    isRenderingPreview = false
                )
            }
        }
        if (fast) {
            settleHighResJob = viewModelScope.launch {
                delay(240)
                val settledProject = _uiState.value.project
                if (settledProject.hasMedia) {
                    val hiRes = runCatching {
                        imageProcessor.renderProject(
                            settledProject,
                            maxLongEdgePx = EditzImageProcessor.DEFAULT_PREVIEW_MAX_LONG_EDGE
                        )
                    }.getOrNull()
                    if (hiRes != null) {
                        _uiState.update { it.copy(previewBitmap = hiRes) }
                    }
                }
            }
        }
    }

    private fun refreshCropSourceBitmap() {
        cropBaseJob?.cancel()
        val project = _uiState.value.project
        if (!project.hasMedia) return
        cropBaseJob = viewModelScope.launch {
            val bmp = runCatching {
                imageProcessor.renderOrientedSourceForCrop(project, maxLongEdgePx = 1440)
            }.getOrNull()
            if (bmp != null) {
                _uiState.update { it.copy(cropSourceBitmap = bmp) }
            }
        }
    }

    private fun refreshFilterThumbnailsIfNeeded(baseImagePath: String?) {
        if (lastThumbBasePath == baseImagePath && _uiState.value.filterThumbnails.isNotEmpty()) return
        lastThumbBasePath = baseImagePath
        filterThumbJob?.cancel()
        filterThumbJob = viewModelScope.launch {
            val map = buildMap {
                EditzFilterType.entries.forEach { filter ->
                    runCatching {
                        imageProcessor.renderFilterThumbnail(baseImagePath, filter.matrix, thumbEdgePx = 136)
                    }.getOrNull()?.let { bmp ->
                        put(filter, bmp)
                    }
                }
            }
            _uiState.update { it.copy(filterThumbnails = map) }
        }
    }

    private fun scheduleAutoSave() {
        autoSaveJob?.cancel()
        val projectToSave = _uiState.value.project
        autoSaveJob = viewModelScope.launch {
            delay(450)
            repository.saveProject(projectToSave)
        }
    }

    private fun orientedDimensions(project: EditzProject): Pair<Int, Int> {
        val rot = ((project.cropTransform.rotationDegrees % 180) + 180) % 180
        return if (rot == 90) {
            project.sourceHeight to project.sourceWidth
        } else {
            project.sourceWidth to project.sourceHeight
        }
    }
}
