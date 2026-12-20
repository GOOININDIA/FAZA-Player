package com.example.editor

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.photos.PhotoOutputFormat
import com.example.photos.PhotoResizeEngine
import com.example.photos.PhotoSourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.max

sealed interface EditorExportUiState {
    data object Idle : EditorExportUiState
    data class Exporting(val progress: Float, val stepLabel: String) : EditorExportUiState
    data class Success(val result: EditorExportResult) : EditorExportUiState
    data class Error(val message: String) : EditorExportUiState
}

private data class EditorRenderRequest(
    val sessionId: Long,
    val state: EditorEditState,
    val highRes: Boolean,
    val cropPreviewMode: Boolean,
    val overlayMaskId: String?
)

class FazaEditorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = EditorProjectRepository(appContext)

    private val _favoriteUris = MutableStateFlow<Set<String>>(emptySet())
    val favoriteUris: StateFlow<Set<String>> = _favoriteUris.asStateFlow()

    private val _savedProjects = MutableStateFlow<List<EditorProjectRecord>>(emptyList())
    val savedProjects: StateFlow<List<EditorProjectRecord>> = _savedProjects.asStateFlow()

    private val _recoverableDraft = MutableStateFlow<EditorProjectRecord?>(null)
    val recoverableDraft: StateFlow<EditorProjectRecord?> = _recoverableDraft.asStateFlow()

    private val _customPresets = MutableStateFlow<List<EditorPreset>>(emptyList())
    val customPresets: StateFlow<List<EditorPreset>> = _customPresets.asStateFlow()

    // Active editing session state
    private val _activeSourceInfo = MutableStateFlow<PhotoSourceInfo?>(null)
    val activeSourceInfo: StateFlow<PhotoSourceInfo?> = _activeSourceInfo.asStateFlow()

    private val _originalPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val originalPreviewBitmap: StateFlow<Bitmap?> = _originalPreviewBitmap.asStateFlow()

    private val _editedPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val editedPreviewBitmap: StateFlow<Bitmap?> = _editedPreviewBitmap.asStateFlow()

    private val _isLoadingSession = MutableStateFlow(false)
    val isLoadingSession: StateFlow<Boolean> = _isLoadingSession.asStateFlow()

    private val _isRenderingPreview = MutableStateFlow(false)
    val isRenderingPreview: StateFlow<Boolean> = _isRenderingPreview.asStateFlow()

    private val _editState = MutableStateFlow(EditorEditState())
    val editState: StateFlow<EditorEditState> = _editState.asStateFlow()

    private val _undoStack = MutableStateFlow<List<EditorEditState>>(emptyList())
    private val _hasPendingContinuousUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = MutableStateFlow(false).also { flow ->
        viewModelScope.launch {
            _undoStack.collect { flow.value = it.isNotEmpty() || _hasPendingContinuousUndo.value }
        }
        viewModelScope.launch {
            _hasPendingContinuousUndo.collect { flow.value = it || _undoStack.value.isNotEmpty() }
        }
    }

    private val _redoStack = MutableStateFlow<List<EditorEditState>>(emptyList())
    val canRedo: StateFlow<Boolean> = MutableStateFlow(false).also { flow ->
        viewModelScope.launch {
            _redoStack.collect { flow.value = it.isNotEmpty() }
        }
    }

    private val _exportState = MutableStateFlow<EditorExportUiState>(EditorExportUiState.Idle)
    val exportState: StateFlow<EditorExportUiState> = _exportState.asStateFlow()

    private var workingBaseBitmap: Bitmap? = null
    private var interactiveBaseBitmap: Bitmap? = null
    private var renderWorkerJob: Job? = null
    private var settleHighResJob: Job? = null
    private var draftSaveJob: Job? = null
    private var pendingContinuousBeforeState: EditorEditState? = null
    private var pendingUndoCommitJob: Job? = null
    private var isCropPreviewMode: Boolean = false
    private var maskOverlayPreviewId: String? = null
    @Volatile
    private var activeSessionId: Long = 0L
    @Volatile
    private var pendingRenderRequest: EditorRenderRequest? = null
    private val renderTriggerChannel = Channel<Unit>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            _favoriteUris.value = repository.loadFavoriteUris()
            _savedProjects.value = repository.loadProjects()
            _customPresets.value = repository.loadCustomPresets()
            val draft = repository.loadActiveDraft()
            if (draft != null && draft.editState.hasAnyEdits()) {
                _recoverableDraft.value = draft
            }
        }
    }

    fun toggleFavorite(uriString: String) {
        val current = _favoriteUris.value
        val updated = if (uriString in current) current - uriString else current + uriString
        _favoriteUris.value = updated
        viewModelScope.launch {
            repository.saveFavoriteUris(updated)
        }
    }

    fun dismissRecoverableDraft() {
        _recoverableDraft.value = null
        viewModelScope.launch {
            repository.clearActiveDraft()
        }
    }

    fun recoverDraftSession() {
        val draft = _recoverableDraft.value ?: return
        _recoverableDraft.value = null
        openPhotoForEditing(Uri.parse(draft.photoUriString), overrideState = draft.editState)
    }

    fun openPhotoForEditing(uri: Uri, overrideState: EditorEditState? = null) {
        activeSessionId++
        pendingRenderRequest = null
        settleHighResJob?.cancel()
        renderWorkerJob?.cancel()
        pendingUndoCommitJob?.cancel()
        pendingContinuousBeforeState = null
        _hasPendingContinuousUndo.value = false
        isCropPreviewMode = false
        _isLoadingSession.value = true
        _isRenderingPreview.value = false
        _exportState.value = EditorExportUiState.Idle
        _undoStack.value = emptyList()
        _redoStack.value = emptyList()

        val targetSessionId = activeSessionId
        viewModelScope.launch {
            val info = PhotoResizeEngine.inspectPhoto(appContext, uri)
            if (info == null || targetSessionId != activeSessionId) {
                if (targetSessionId == activeSessionId) {
                    _isLoadingSession.value = false
                    _activeSourceInfo.value = null
                }
                return@launch
            }

            val existingProject = _savedProjects.value.firstOrNull { it.photoUriString == uri.toString() }
            val initialState = overrideState ?: existingProject?.editState ?: EditorEditState()

            val originalThumb = EditorImageEngine.decodeWorkingBitmap(
                context = appContext,
                sourceUri = uri
            )
            if (targetSessionId != activeSessionId) return@launch

            workingBaseBitmap = originalThumb
            interactiveBaseBitmap = originalThumb?.let {
                EditorImageEngine.createInteractiveDraftBitmap(it, maxLongEdge = 420)
            }
            _activeSourceInfo.value = info
            _originalPreviewBitmap.value = originalThumb
            _editState.value = initialState
            _isLoadingSession.value = false

            if (originalThumb != null) {
                startRenderWorker()
                scheduleRender(initialState, highRes = true)
            }
        }
    }

    fun closeEditorSession(saveProjectRecord: Boolean = true) {
        activeSessionId++
        pendingRenderRequest = null
        settleHighResJob?.cancel()
        renderWorkerJob?.cancel()
        pendingUndoCommitJob?.cancel()
        pendingContinuousBeforeState = null
        _hasPendingContinuousUndo.value = false
        isCropPreviewMode = false
        if (saveProjectRecord) {
            persistCurrentProjectSyncAsync()
        }
        viewModelScope.launch {
            repository.clearActiveDraft()
        }
        _activeSourceInfo.value = null
        _editedPreviewBitmap.value = null
        _originalPreviewBitmap.value = null
        _isRenderingPreview.value = false
        maskOverlayPreviewId = null
        workingBaseBitmap = null
        interactiveBaseBitmap = null
        _exportState.value = EditorExportUiState.Idle
    }

    fun setCropPreviewMode(enabled: Boolean) {
        if (isCropPreviewMode == enabled) return
        isCropPreviewMode = enabled
        scheduleRender(_editState.value, highRes = true)
    }

    fun setMaskOverlayPreviewId(maskId: String?) {
        if (maskOverlayPreviewId == maskId) return
        maskOverlayPreviewId = maskId
        scheduleRender(_editState.value, highRes = true)
    }

    fun applyWhiteBalancePreset(preset: WhiteBalancePreset) {
        val current = _editState.value
        if (preset == WhiteBalancePreset.AUTO) {
            val base = workingBaseBitmap ?: return
            val (temp, tint) = EditorImageEngine.computeAutoWhiteBalance(base)
            updateEditState(
                current.copy(wbPreset = preset, temperature = temp, tint = tint),
                recordUndo = true
            )
        } else {
            updateEditState(current.copy(wbPreset = preset), recordUndo = true)
        }
    }

    fun pickWhiteBalanceAt(xNorm: Float, yNorm: Float) {
        val base = workingBaseBitmap ?: return
        val (temp, tint) = EditorImageEngine.sampleWhiteBalanceAt(base, xNorm, yNorm)
        updateEditState(
            _editState.value.copy(
                wbPreset = WhiteBalancePreset.CUSTOM,
                temperature = temp,
                tint = tint
            ),
            recordUndo = true
        )
    }

    fun pickColorRangeMaskAt(maskId: String, xNorm: Float, yNorm: Float) {
        val base = workingBaseBitmap ?: return
        val (h, s, l) = EditorImageEngine.sampleHsvAt(base, xNorm, yNorm)
        val cur = _editState.value
        val updated = cur.masks.map { m ->
            if (m.id == maskId) m.copy(targetHue = h, targetSat = s, targetLuma = l) else m
        }
        updateEditState(cur.copy(masks = updated), recordUndo = true)
    }

    fun pickHslBandAt(xNorm: Float, yNorm: Float): HslColorBand? {
        val base = workingBaseBitmap ?: return null
        val (h, _, _) = EditorImageEngine.sampleHsvAt(base, xNorm, yNorm)
        return EditorImageEngine.bandForHue(h)
    }

    fun applyGeometryPreset(mode: String) {
        val next = EditorImageEngine.computeGeometryAutoPreset(workingBaseBitmap, mode, _editState.value)
        updateEditState(next, recordUndo = true)
    }

    fun updateEditState(
        newState: EditorEditState,
        recordUndo: Boolean = true
    ) {
        val current = _editState.value
        if (current == newState) return

        val onlyResizeDimsChanged = current.copy(
            resizeWidth = newState.resizeWidth,
            resizeHeight = newState.resizeHeight
        ) == newState

        if (recordUndo) {
            pendingUndoCommitJob?.cancel()
            val pending = pendingContinuousBeforeState
            pendingContinuousBeforeState = null
            _hasPendingContinuousUndo.value = false
            val stackUpdate = buildList {
                addAll(_undoStack.value)
                if (pending != null && pending != current) {
                    add(pending)
                }
                add(current)
            }.takeLast(50)
            _undoStack.value = stackUpdate
            _redoStack.value = emptyList()
        } else {
            if (pendingContinuousBeforeState == null) {
                pendingContinuousBeforeState = current
                _hasPendingContinuousUndo.value = true
            }
            _redoStack.value = emptyList()
            pendingUndoCommitJob?.cancel()
            pendingUndoCommitJob = viewModelScope.launch {
                delay(1500L)
                val before = pendingContinuousBeforeState
                pendingContinuousBeforeState = null
                _hasPendingContinuousUndo.value = false
                if (before != null && before != _editState.value) {
                    _undoStack.value = (_undoStack.value + before).takeLast(50)
                }
            }
        }
        _editState.value = newState
        if (!onlyResizeDimsChanged) {
            scheduleRender(newState, highRes = recordUndo)
        }
        scheduleDraftAutoSave(newState)
    }

    /**
     * Called when a continuous slider, tone-curve, or color-wheel gesture ends.
     * Commits undo cleanly and upgrades the preview immediately to full working resolution.
     */
    fun finishContinuousEdit() {
        pendingUndoCommitJob?.cancel()
        val before = pendingContinuousBeforeState
        pendingContinuousBeforeState = null
        _hasPendingContinuousUndo.value = false
        val after = _editState.value
        if (before != null && before != after) {
            _undoStack.value = (_undoStack.value + before).takeLast(50)
            _redoStack.value = emptyList()
        }
        scheduleRender(after, highRes = true)
    }

    /**
     * Updates live slider value cleanly for responsive dragging, recording undo only when gesture finishes
     * or via a lightweight snapshot passed from the UI.
     */
    fun commitUndoSnapshot(beforeDrag: EditorEditState) {
        pendingUndoCommitJob?.cancel()
        pendingContinuousBeforeState = null
        _hasPendingContinuousUndo.value = false
        val after = _editState.value
        if (beforeDrag != after) {
            _undoStack.value = (_undoStack.value + beforeDrag).takeLast(50)
            _redoStack.value = emptyList()
        }
        scheduleRender(after, highRes = true)
    }

    fun undo() {
        val pending = pendingContinuousBeforeState
        if (pending != null && pending != _editState.value) {
            pendingUndoCommitJob?.cancel()
            pendingContinuousBeforeState = null
            _hasPendingContinuousUndo.value = false
            _redoStack.value = _redoStack.value + _editState.value
            _editState.value = pending
            scheduleRender(pending, highRes = true)
            scheduleDraftAutoSave(pending)
            return
        }
        val stack = _undoStack.value
        if (stack.isEmpty()) return
        val prev = stack.last()
        _undoStack.value = stack.dropLast(1)
        _redoStack.value = _redoStack.value + _editState.value
        _editState.value = prev
        scheduleRender(prev, highRes = true)
        scheduleDraftAutoSave(prev)
    }

    fun redo() {
        pendingUndoCommitJob?.cancel()
        pendingContinuousBeforeState = null
        _hasPendingContinuousUndo.value = false
        val stack = _redoStack.value
        if (stack.isEmpty()) return
        val next = stack.last()
        _redoStack.value = stack.dropLast(1)
        _undoStack.value = _undoStack.value + _editState.value
        _editState.value = next
        scheduleRender(next, highRes = true)
        scheduleDraftAutoSave(next)
    }

    fun resetAllEdits() {
        updateEditState(EditorEditState(), recordUndo = true)
    }

    fun applyAutoAdjust() {
        val base = workingBaseBitmap ?: return
        val suggested = EditorImageEngine.computeAutoAdjustments(base, _editState.value)
        updateEditState(suggested, recordUndo = true)
    }

    fun saveCustomPreset(name: String) {
        val cleanName = name.trim().ifBlank { "Custom Look" }
        val s = _editState.value
        val preset = EditorPreset(
            id = "custom_${UUID.randomUUID()}",
            name = cleanName,
            category = PresetCategory.CUSTOM,
            previewColorArgb = 0xFFB31242,
            isCustom = true,
            exposure = s.exposure,
            contrast = s.contrast,
            highlights = s.highlights,
            shadows = s.shadows,
            whites = s.whites,
            blacks = s.blacks,
            temperature = s.temperature,
            tint = s.tint,
            vibrance = s.vibrance,
            saturation = s.saturation,
            clarity = s.clarity,
            dehaze = s.dehaze,
            grain = s.grain,
            vignette = s.vignette,
            splitShadowsHue = s.colorWheels.shadowsHue,
            splitShadowsSat = s.colorWheels.shadowsSat,
            splitHighlightsHue = s.colorWheels.highlightsHue,
            splitHighlightsSat = s.colorWheels.highlightsSat
        )
        viewModelScope.launch {
            _customPresets.value = repository.saveCustomPreset(preset)
            updateEditState(s.copy(activePresetId = preset.id, presetIntensity = 100f), recordUndo = false)
        }
    }

    fun deleteCustomPreset(presetId: String) {
        viewModelScope.launch {
            _customPresets.value = repository.deleteCustomPreset(presetId)
            if (_editState.value.activePresetId == presetId) {
                updateEditState(_editState.value.copy(activePresetId = null), recordUndo = false)
            }
        }
    }

    fun deleteProject(photoUriString: String) {
        viewModelScope.launch {
            _savedProjects.value = repository.deleteProject(photoUriString)
        }
    }

    fun exportPhoto(
        format: PhotoOutputFormat,
        qualityPercent: Int,
        resolutionPreset: EditorExportResolution,
        customWidth: Int,
        customHeight: Int,
        preserveOriginal: Boolean,
        onSavedSuccess: () -> Unit
    ) {
        val info = _activeSourceInfo.value ?: return
        val curState = _editState.value
        val presets = _customPresets.value

        viewModelScope.launch {
            _exportState.value = EditorExportUiState.Exporting(0.05f, "Starting export…")
            persistCurrentProjectSyncAsync()
            val result = EditorImageEngine.exportEditedPhoto(
                context = appContext,
                sourceInfo = info,
                state = curState,
                customPresets = presets,
                format = format,
                qualityPercent = qualityPercent,
                resolutionPreset = resolutionPreset,
                customWidth = customWidth,
                customHeight = customHeight,
                preserveOriginal = preserveOriginal,
                onProgress = { progress, step ->
                    _exportState.value = EditorExportUiState.Exporting(progress, step)
                }
            )
            result.onSuccess { exported ->
                _exportState.value = EditorExportUiState.Success(exported)
                onSavedSuccess()
            }.onFailure { err ->
                _exportState.value = EditorExportUiState.Error(err.message ?: "Export failed.")
            }
        }
    }

    fun resetExportState() {
        _exportState.value = EditorExportUiState.Idle
    }

    private fun startRenderWorker() {
        renderWorkerJob?.cancel()
        renderWorkerJob = viewModelScope.launch {
            for (ignored in renderTriggerChannel) {
                while (true) {
                    val req = pendingRenderRequest ?: break
                    pendingRenderRequest = null
                    if (req.sessionId != activeSessionId) continue

                    val hiResBase = workingBaseBitmap ?: continue
                    val draftBase = interactiveBaseBitmap ?: hiResBase
                    val source = if (req.highRes) hiResBase else draftBase
                    val blurScale = if (req.highRes || draftBase === hiResBase) {
                        1f
                    } else {
                        val draftEdge = max(draftBase.width, draftBase.height).coerceAtLeast(1)
                        val hiEdge = max(hiResBase.width, hiResBase.height).coerceAtLeast(1)
                        (draftEdge.toFloat() / hiEdge.toFloat()).coerceIn(0.25f, 1f)
                    }
                    val presets = _customPresets.value

                    if (req.highRes && _editedPreviewBitmap.value == null) {
                        _isRenderingPreview.value = true
                    }

                    val rendered = withContext(Dispatchers.Default) {
                        runCatching {
                            EditorImageEngine.renderEditedBitmap(
                                source = source,
                                state = req.state,
                                customPresets = presets,
                                applyCropGeometry = true,
                                applyCropBounds = !req.cropPreviewMode,
                                blurRadiusScale = blurScale,
                                overlayMaskId = req.overlayMaskId
                            )
                        }.getOrNull()
                    }

                    if (req.sessionId == activeSessionId && rendered != null) {
                        _editedPreviewBitmap.value = rendered
                    }
                    _isRenderingPreview.value = false
                }
            }
        }
    }

    private fun scheduleRender(state: EditorEditState, highRes: Boolean = false) {
        if (workingBaseBitmap == null) return
        val sid = activeSessionId
        settleHighResJob?.cancel()

        pendingRenderRequest = EditorRenderRequest(
            sessionId = sid,
            state = state,
            highRes = highRes,
            cropPreviewMode = isCropPreviewMode,
            overlayMaskId = maskOverlayPreviewId
        )
        renderTriggerChannel.trySend(Unit)

        if (!highRes) {
            settleHighResJob = viewModelScope.launch {
                delay(180L)
                if (sid == activeSessionId && workingBaseBitmap != null) {
                    pendingRenderRequest = EditorRenderRequest(
                        sessionId = sid,
                        state = _editState.value,
                        highRes = true,
                        cropPreviewMode = isCropPreviewMode,
                        overlayMaskId = maskOverlayPreviewId
                    )
                    renderTriggerChannel.trySend(Unit)
                }
            }
        }
    }

    private fun scheduleDraftAutoSave(state: EditorEditState) {
        val info = _activeSourceInfo.value ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(350L)
            val record = EditorProjectRecord(
                photoUriString = info.uri.toString(),
                displayName = info.displayName,
                originalWidth = info.originalWidth,
                originalHeight = info.originalHeight,
                editState = state,
                updatedAtMillis = System.currentTimeMillis()
            )
            repository.saveActiveDraft(record)
        }
    }

    private fun persistCurrentProjectSyncAsync() {
        val info = _activeSourceInfo.value ?: return
        val state = _editState.value
        if (!state.hasAnyEdits()) return
        val record = EditorProjectRecord(
            photoUriString = info.uri.toString(),
            displayName = info.displayName,
            originalWidth = info.originalWidth,
            originalHeight = info.originalHeight,
            editState = state,
            updatedAtMillis = System.currentTimeMillis()
        )
        viewModelScope.launch {
            _savedProjects.value = repository.saveProject(record)
        }
    }
}
