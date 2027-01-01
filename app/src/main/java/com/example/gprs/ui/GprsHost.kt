package com.example.gprs.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gprs.model.GprsRoute
import com.example.gprs.viewmodel.FazaGprsViewModel

@Composable
fun FazaGprsHost(
    viewModel: FazaGprsViewModel,
    onBackToWork: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val miniMapBitmap by viewModel.miniMapBitmap.collectAsStateWithLifecycle()
    val explorerMapBitmap by viewModel.explorerMapBitmap.collectAsStateWithLifecycle()
    val editorPreviewBitmap by viewModel.editorPreviewBitmap.collectAsStateWithLifecycle()

    val themeColors = rememberGprsThemeColors()
    LaunchedEffect(themeColors) {
        viewModel.updateThemeColors(themeColors)
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage ?: return@LaunchedEffect
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        viewModel.clearStatusMessage()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.refreshPermissions()
        if (!granted) {
            Toast.makeText(context, "Camera permission denied. You can still import photos.", Toast.LENGTH_SHORT).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
        viewModel.onHostStarted()
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.importPhotoFromUri(uri)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onHostStarted()
                Lifecycle.Event.ON_PAUSE -> viewModel.onHostStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        viewModel.onHostStarted()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onHostStopped()
        }
    }

    // Request permissions politely once on opening if not yet granted
    LaunchedEffect(Unit) {
        viewModel.refreshPermissions()
    }

    BackHandler {
        if (!viewModel.navigateBack()) {
            onBackToWork()
        }
    }

    val requestLocation: () -> Unit = {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    val openPhotoPicker: () -> Unit = {
        photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(intent)
        }
    }

    AnimatedContent(
        targetState = state.route,
        transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(150)) },
        label = "faza_gprs_route"
    ) { route ->
        when (route) {
            GprsRoute.CAMERA -> GprsCameraScreen(
                state = state,
                miniMapBitmap = miniMapBitmap,
                onBack = onBackToWork,
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onRequestLocationPermission = requestLocation,
                onOpenTemplates = { viewModel.navigateTo(GprsRoute.TEMPLATES) },
                onOpenMap = { viewModel.navigateTo(GprsRoute.MAP_EXPLORER) },
                onOpenGallery = { viewModel.navigateTo(GprsRoute.GALLERY) },
                onImportPhoto = openPhotoPicker,
                onOpenSettings = { viewModel.navigateTo(GprsRoute.SETTINGS) },
                onRefreshLocation = viewModel::refreshLocationNow,
                onSwitchCamera = viewModel::toggleCameraFacing,
                onCycleFlash = viewModel::cycleFlashMode,
                onCycleCaptureRotation = viewModel::cycleCaptureRotation,
                onZoomChange = viewModel::setZoomRatio,
                onCreateCaptureFile = viewModel::createCaptureTempFile,
                onShutterSound = viewModel::playShutterSoundIfEnabled,
                onPhotoCaptured = viewModel::onPhotoCapturedFile,
                onCaptureError = viewModel::onCaptureFailed
            )

            GprsRoute.TEMPLATES -> GprsTemplatesScreen(
                state = state,
                miniMapBitmap = miniMapBitmap,
                onBack = { viewModel.navigateTo(GprsRoute.CAMERA) },
                onSelectTemplate = viewModel::selectTemplate,
                onToggleFavourite = viewModel::toggleFavouriteTemplate,
                onSaveCustomTemplate = viewModel::saveCustomTemplate,
                onDeleteCustomTemplate = viewModel::deleteCustomTemplate,
                onUpdateSettings = viewModel::updateSettings
            )

            GprsRoute.MAP_EXPLORER -> GprsMapExplorerScreen(
                state = state,
                mapBitmap = explorerMapBitmap,
                onBack = { viewModel.navigateTo(GprsRoute.CAMERA) },
                onMapTypeChange = viewModel::setActiveMapType,
                onZoomDelta = viewModel::adjustMapZoom,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onRunSearch = viewModel::runAddressSearch,
                onSelectSearchResult = viewModel::applySearchResult,
                onReturnToLiveGps = viewModel::returnToLiveGps,
                onSaveFavourite = { viewModel.saveCurrentToFavourites() },
                onRemoveFavourite = viewModel::removeFavouriteLocation,
                onDeleteHistoryItem = viewModel::deleteHistoryItem,
                onClearHistory = viewModel::clearLocationHistory,
                onSetDistanceRef = viewModel::setDistanceReference,
                onOpenInGoogleMaps = viewModel::openPointInGoogleMaps,
                onShareCurrentLocation = viewModel::shareCurrentLocation
            )

            GprsRoute.GALLERY -> GprsGalleryScreen(
                state = state,
                onBack = { viewModel.navigateTo(GprsRoute.CAMERA) },
                onGroupingChange = viewModel::setGalleryGrouping,
                onImportPhoto = openPhotoPicker,
                onEditPhoto = viewModel::openPhotoInEditor,
                onSharePhoto = viewModel::sharePhoto,
                onExportLocationJson = viewModel::exportPhotoLocationJson,
                onExportGallery = viewModel::exportPhotoToGalleryNow,
                onDeletePhoto = viewModel::deletePhoto
            )

            GprsRoute.EDITOR -> GprsEditorScreen(
                state = state,
                previewBitmap = editorPreviewBitmap,
                onRetakeOrBack = { viewModel.navigateBack() },
                onRotateLeft = viewModel::rotateEditorLeft,
                onRotate90 = viewModel::rotateEditor90,
                onRotate180 = viewModel::rotateEditor180,
                onToggleFlipHorizontal = viewModel::toggleEditorFlipHorizontal,
                onResetTransform = viewModel::resetEditorTransform,
                onCropChange = viewModel::setEditorCrop,
                onToggleOverlay = viewModel::toggleEditorOverlay,
                onSelectTemplate = viewModel::setEditorTemplate,
                onSelectMapType = viewModel::setEditorMapType,
                onNoteChange = viewModel::setEditorNote,
                onSavePhoto = { viewModel.saveEditorPhoto() }
            )

            GprsRoute.SETTINGS -> GprsSettingsScreen(
                state = state,
                onBack = { viewModel.navigateTo(GprsRoute.CAMERA) },
                onUpdateSettings = viewModel::updateSettings,
                onOpenTemplates = { viewModel.navigateTo(GprsRoute.TEMPLATES) },
                onOpenGallery = { viewModel.navigateTo(GprsRoute.GALLERY) },
                onOpenAppSettings = openAppSettings,
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onRequestLocationPermission = requestLocation,
                onClearLocationHistory = viewModel::clearLocationHistory,
                onClearTileCache = viewModel::clearMapTileCache
            )
        }
    }
}
