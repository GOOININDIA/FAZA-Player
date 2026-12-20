package com.example.ui.editor

import androidx.compose.animation.Crossfade
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.editor.FazaEditorViewModel
import com.example.photos.PhotoAlbum
import com.example.util.PhotoAccessLevel

@Composable
fun FazaEditorHostScreen(
    editorViewModel: FazaEditorViewModel,
    albums: List<PhotoAlbum>,
    isScanningPhotos: Boolean,
    photoAccessLevel: PhotoAccessLevel,
    onRefreshPhotoScan: () -> Unit,
    onPhotoExported: () -> Unit,
    onBack: () -> Unit
) {
    val favoriteUris by editorViewModel.favoriteUris.collectAsStateWithLifecycle()
    val savedProjects by editorViewModel.savedProjects.collectAsStateWithLifecycle()
    val recoverableDraft by editorViewModel.recoverableDraft.collectAsStateWithLifecycle()

    val activeSourceInfo by editorViewModel.activeSourceInfo.collectAsStateWithLifecycle()
    val originalPreview by editorViewModel.originalPreviewBitmap.collectAsStateWithLifecycle()
    val editedPreview by editorViewModel.editedPreviewBitmap.collectAsStateWithLifecycle()
    val isLoadingSession by editorViewModel.isLoadingSession.collectAsStateWithLifecycle()
    val isRenderingPreview by editorViewModel.isRenderingPreview.collectAsStateWithLifecycle()
    val editState by editorViewModel.editState.collectAsStateWithLifecycle()
    val customPresets by editorViewModel.customPresets.collectAsStateWithLifecycle()
    val canUndo by editorViewModel.canUndo.collectAsStateWithLifecycle()
    val canRedo by editorViewModel.canRedo.collectAsStateWithLifecycle()
    val exportState by editorViewModel.exportState.collectAsStateWithLifecycle()

    val inWorkspace = activeSourceInfo != null || isLoadingSession

    Crossfade(
        targetState = inWorkspace,
        label = "faza_editor_gallery_workspace_switch"
    ) { showWorkspace ->
        if (showWorkspace) {
            FazaEditorWorkspaceScreen(
                sourceInfo = activeSourceInfo,
                originalBitmap = originalPreview,
                editedBitmap = editedPreview,
                isLoadingSession = isLoadingSession,
                isRenderingPreview = isRenderingPreview,
                editState = editState,
                customPresets = customPresets,
                canUndo = canUndo,
                canRedo = canRedo,
                exportState = exportState,
                onUpdateState = editorViewModel::updateEditState,
                onSliderDragFinished = editorViewModel::finishContinuousEdit,
                onCommitUndo = editorViewModel::commitUndoSnapshot,
                onCropModeChanged = editorViewModel::setCropPreviewMode,
                onMaskOverlayPreviewChanged = editorViewModel::setMaskOverlayPreviewId,
                onApplyWhiteBalancePreset = editorViewModel::applyWhiteBalancePreset,
                onPickWhiteBalanceAt = editorViewModel::pickWhiteBalanceAt,
                onPickColorRangeAt = editorViewModel::pickColorRangeMaskAt,
                onPickHslBandAt = editorViewModel::pickHslBandAt,
                onApplyGeometryPreset = editorViewModel::applyGeometryPreset,
                onUndo = editorViewModel::undo,
                onRedo = editorViewModel::redo,
                onResetAll = editorViewModel::resetAllEdits,
                onAutoAdjust = editorViewModel::applyAutoAdjust,
                onSaveCustomPreset = editorViewModel::saveCustomPreset,
                onDeleteCustomPreset = editorViewModel::deleteCustomPreset,
                onExport = { fmt, q, res, cw, ch, preserve ->
                    editorViewModel.exportPhoto(
                        format = fmt,
                        qualityPercent = q,
                        resolutionPreset = res,
                        customWidth = cw,
                        customHeight = ch,
                        preserveOriginal = preserve,
                        onSavedSuccess = onPhotoExported
                    )
                },
                onResetExportState = editorViewModel::resetExportState,
                onBack = { editorViewModel.closeEditorSession(saveProjectRecord = true) }
            )
        } else {
            FazaEditorGalleryScreen(
                albums = albums,
                isScanning = isScanningPhotos,
                photoAccessLevel = photoAccessLevel,
                favoriteUris = favoriteUris,
                savedProjects = savedProjects,
                recoverableDraft = recoverableDraft,
                onToggleFavorite = editorViewModel::toggleFavorite,
                onDeleteProject = editorViewModel::deleteProject,
                onResumeDraft = editorViewModel::recoverDraftSession,
                onDismissDraft = editorViewModel::dismissRecoverableDraft,
                onRefreshScan = onRefreshPhotoScan,
                onOpenPhoto = { uri -> editorViewModel.openPhotoForEditing(uri) },
                onBack = onBack
            )
        }
    }
}
