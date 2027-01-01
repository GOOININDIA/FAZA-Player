package com.example.gprs.viewmodel

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.location.Location
import android.media.MediaActionSound
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gprs.engine.GprsFormatters
import com.example.gprs.engine.GprsLocationSensorManager
import com.example.gprs.engine.GprsRemoteServices
import com.example.gprs.engine.GprsRepository
import com.example.gprs.engine.GprsStampRenderer
import com.example.gprs.engine.GprsThemeColors
import com.example.gprs.model.GprsCameraFacing
import com.example.gprs.model.GprsCropAspect
import com.example.gprs.model.GprsEditorState
import com.example.gprs.model.GprsFlashMode
import com.example.gprs.model.GprsGalleryGrouping
import com.example.gprs.model.GprsLocationData
import com.example.gprs.model.GprsLocationHistoryItem
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsPhotoRecord
import com.example.gprs.model.GprsRoute
import com.example.gprs.model.GprsSearchResult
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class FazaGprsViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repo = GprsRepository(appContext)
    private val remote = GprsRemoteServices(appContext)

    private val _uiState = MutableStateFlow(GprsUiState())
    val uiState: StateFlow<GprsUiState> = _uiState.asStateFlow()

    private val _miniMapBitmap = MutableStateFlow<Bitmap?>(null)
    val miniMapBitmap: StateFlow<Bitmap?> = _miniMapBitmap.asStateFlow()

    private val _explorerMapBitmap = MutableStateFlow<Bitmap?>(null)
    val explorerMapBitmap: StateFlow<Bitmap?> = _explorerMapBitmap.asStateFlow()

    private val _editorPreviewBitmap = MutableStateFlow<Bitmap?>(null)
    val editorPreviewBitmap: StateFlow<Bitmap?> = _editorPreviewBitmap.asStateFlow()

    private var lastGeocodeLocation: Pair<Double, Double>? = null
    private var lastWeatherLocation: Triple<Double, Double, Long>? = null
    private var lastHistoryLocation: Triple<Double, Double, Long>? = null
    private var lastThemeColors: GprsThemeColors? = null

    private var enrichJob: Job? = null
    private var miniMapJob: Job? = null
    private var explorerMapJob: Job? = null
    private var editorPreviewJob: Job? = null
    private var searchJob: Job? = null
    private var shutterSound: MediaActionSound? = null

    private val sensorManager = GprsLocationSensorManager(
        context = appContext,
        onLocationChanged = { loc -> handleDeviceLocation(loc) },
        onCompassChanged = { deg ->
            _uiState.update { it.copy(compassDegrees = deg) }
        }
    )

    init {
        val loadedSettings = repo.loadSettings()
        val loadedCustomTemplates = repo.loadCustomTemplates()
        val loadedPhotos = repo.loadPhotos()
        val loadedHistory = repo.loadHistory()
        val loadedFavs = repo.loadFavourites()

        val initialTemplateId = (GprsTemplate.builtInTemplates + loadedCustomTemplates)
            .firstOrNull { it.id == loadedSettings.defaultTemplateId }?.id
            ?: "classic_gps_map"

        _uiState.update {
            it.copy(
                settings = loadedSettings,
                customTemplates = loadedCustomTemplates,
                activeTemplateId = initialTemplateId,
                activeMapType = loadedSettings.defaultMapType,
                activeMapZoom = loadedSettings.mapZoomLevel,
                cameraFacing = loadedSettings.defaultCameraFacing,
                flashMode = loadedSettings.defaultFlashMode,
                photos = loadedPhotos,
                locationHistory = loadedHistory,
                favouriteLocations = loadedFavs,
                hasCompassSensor = sensorManager.hasCompassSensor,
                isLocationServiceEnabled = sensorManager.isLocationServiceEnabled(),
                isOnline = checkNetworkOnline()
            )
        }
        refreshPermissions()
    }

    fun updateThemeColors(colors: GprsThemeColors) {
        if (lastThemeColors == colors) return
        lastThemeColors = colors
        refreshMiniMap()
        if (_uiState.value.route == GprsRoute.MAP_EXPLORER) {
            refreshExplorerMap()
        }
        if (_uiState.value.route == GprsRoute.EDITOR) {
            refreshEditorPreview()
        }
    }

    fun refreshPermissions() {
        val camGranted = ContextCompat.checkSelfPermission(
            appContext, android.Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val fineGranted = ContextCompat.checkSelfPermission(
            appContext, android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            appContext, android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val locGranted = fineGranted || coarseGranted
        val serviceOn = sensorManager.isLocationServiceEnabled()
        val online = checkNetworkOnline()

        _uiState.update {
            it.copy(
                hasCameraPermission = camGranted,
                hasLocationPermission = locGranted,
                isLocationServiceEnabled = serviceOn,
                isOnline = online
            )
        }
    }

    fun onHostStarted() {
        refreshPermissions()
        val s = _uiState.value
        if (s.settings.gpsEnabled && s.settings.autoDetectLocation && s.hasLocationPermission) {
            sensorManager.startLocation(s.settings.accuracyMode)
        }
        if (s.settings.showCompass) {
            sensorManager.startCompass()
        }
    }

    fun onHostStopped() {
        sensorManager.stopAll()
    }

    fun refreshLocationNow() {
        refreshPermissions()
        val s = _uiState.value
        if (!s.settings.gpsEnabled) {
            postMessage("GPS info is disabled in FAZA GPRS settings.")
            return
        }
        if (!s.hasLocationPermission) {
            postMessage("Grant location permission to detect your GPS coordinates.")
            return
        }
        _uiState.update { it.copy(isRefreshingLocation = true) }
        sensorManager.startLocation(s.settings.accuracyMode)
        viewModelScope.launch {
            kotlinx.coroutines.delay(1400)
            val loc = _uiState.value.location
            if (loc.isAvailable) {
                enrichLocation(loc.latitude, loc.longitude, force = true)
            }
            _uiState.update { it.copy(isRefreshingLocation = false) }
        }
    }

    private fun handleDeviceLocation(loc: Location) {
        val current = _uiState.value
        if (!current.settings.gpsEnabled) return
        if (current.location.isManualSearch) return

        val updated = current.location.copy(
            latitude = loc.latitude,
            longitude = loc.longitude,
            altitudeM = if (loc.hasAltitude()) loc.altitude else current.location.altitudeM,
            speedMps = if (loc.hasSpeed()) loc.speed else null,
            accuracyM = if (loc.hasAccuracy()) loc.accuracy else null,
            bearingDeg = if (loc.hasBearing()) loc.bearing else null,
            timestampMs = System.currentTimeMillis(),
            provider = loc.provider.orEmpty(),
            isAvailable = true,
            isManualSearch = false
        )
        _uiState.update { it.copy(location = updated, isRefreshingLocation = false) }
        enrichLocation(updated.latitude, updated.longitude, force = false)
        recordHistoryIfAllowed(updated)
        refreshMiniMap()
        if (current.route == GprsRoute.MAP_EXPLORER) {
            refreshExplorerMap()
        }
    }

    private fun enrichLocation(lat: Double, lon: Double, force: Boolean) {
        val online = checkNetworkOnline()
        _uiState.update { it.copy(isOnline = online) }

        val prevGeo = lastGeocodeLocation
        val movedForGeo = prevGeo == null ||
            GprsFormatters.haversineDistanceMeters(prevGeo.first, prevGeo.second, lat, lon) > 120.0

        val prevWeather = lastWeatherLocation
        val needWeather = _uiState.value.settings.fetchWeatherEnabled && online && (
            force || prevWeather == null ||
                (System.currentTimeMillis() - prevWeather.third > 10 * 60 * 1000L) ||
                GprsFormatters.haversineDistanceMeters(prevWeather.first, prevWeather.second, lat, lon) > 1500.0
            )

        if (!force && !movedForGeo && !needWeather) return

        enrichJob?.cancel()
        enrichJob = viewModelScope.launch {
            if (force || movedForGeo) {
                lastGeocodeLocation = lat to lon
                val geo = remote.reverseGeocode(lat, lon)
                if (geo != null) {
                    _uiState.update { state ->
                        state.copy(
                            location = state.location.copy(
                                locationName = geo.first.ifBlank { state.location.locationName },
                                address = geo.second.ifBlank { state.location.address },
                                country = geo.third.ifBlank { state.location.country }
                            )
                        )
                    }
                    // Refresh history entry label if just created
                    val firstHist = _uiState.value.locationHistory.firstOrNull()
                    if (firstHist != null && firstHist.address.isBlank() &&
                        GprsFormatters.haversineDistanceMeters(firstHist.latitude, firstHist.longitude, lat, lon) < 30.0
                    ) {
                        val updatedList = _uiState.value.locationHistory.toMutableList()
                        updatedList[0] = firstHist.copy(locationName = geo.first, address = geo.second)
                        _uiState.update { it.copy(locationHistory = updatedList) }
                        repo.saveHistory(updatedList)
                    }
                }
            }
            if (needWeather) {
                lastWeatherLocation = Triple(lat, lon, System.currentTimeMillis())
                val weather = remote.fetchWeather(lat, lon)
                if (weather != null) {
                    _uiState.update { state ->
                        state.copy(location = state.location.copy(weather = weather))
                    }
                }
            }
        }
    }

    private fun recordHistoryIfAllowed(location: GprsLocationData) {
        if (!_uiState.value.settings.saveLocationHistory || !location.isAvailable) return
        val prev = lastHistoryLocation
        val now = System.currentTimeMillis()
        if (prev != null &&
            (now - prev.third < 60_000L) &&
            GprsFormatters.haversineDistanceMeters(prev.first, prev.second, location.latitude, location.longitude) < 120.0
        ) {
            return
        }
        lastHistoryLocation = Triple(location.latitude, location.longitude, now)
        val item = GprsLocationHistoryItem(
            latitude = location.latitude,
            longitude = location.longitude,
            altitudeM = location.altitudeM,
            address = location.address,
            locationName = location.locationName,
            timestampMs = now
        )
        val next = listOf(item) + _uiState.value.locationHistory.take(199)
        _uiState.update { it.copy(locationHistory = next) }
        viewModelScope.launch(Dispatchers.IO) { repo.saveHistory(next) }
    }

    // -------- Map Tile Generation --------

    fun refreshMiniMap() {
        val state = _uiState.value
        val colors = lastThemeColors ?: return
        val mapType = state.effectiveTemplate.mapTypeOverride ?: state.activeMapType
        val loc = state.location
        val zoom = state.activeMapZoom

        miniMapJob?.cancel()
        miniMapJob = viewModelScope.launch {
            val bmp = remote.composeMiniMapBitmap(
                latitude = loc.latitude,
                longitude = loc.longitude,
                zoom = zoom,
                mapType = mapType,
                widthPx = 360,
                heightPx = 360,
                accentColor = colors.primary,
                surfaceColor = colors.surface,
                isDarkSurface = colors.isDark,
                hasGps = loc.isAvailable
            )
            _miniMapBitmap.value = bmp
        }
    }

    fun refreshExplorerMap() {
        val state = _uiState.value
        val colors = lastThemeColors ?: return
        val loc = state.location
        explorerMapJob?.cancel()
        explorerMapJob = viewModelScope.launch {
            val bmp = remote.composeMiniMapBitmap(
                latitude = loc.latitude,
                longitude = loc.longitude,
                zoom = state.activeMapZoom,
                mapType = state.activeMapType,
                widthPx = 760,
                heightPx = 560,
                accentColor = colors.primary,
                surfaceColor = colors.surface,
                isDarkSurface = colors.isDark,
                hasGps = loc.isAvailable
            )
            _explorerMapBitmap.value = bmp
        }
    }

    // -------- Navigation --------

    fun navigateTo(route: GprsRoute) {
        _uiState.update { it.copy(route = route) }
        when (route) {
            GprsRoute.MAP_EXPLORER -> refreshExplorerMap()
            GprsRoute.EDITOR -> refreshEditorPreview()
            GprsRoute.CAMERA -> refreshMiniMap()
            else -> Unit
        }
    }

    fun navigateBack(): Boolean {
        val route = _uiState.value.route
        return if (route == GprsRoute.CAMERA) {
            false
        } else {
            val next = if (route == GprsRoute.EDITOR && _uiState.value.editorState?.isNewlyCaptured == false) {
                GprsRoute.GALLERY
            } else {
                GprsRoute.CAMERA
            }
            navigateTo(next)
            true
        }
    }

    // -------- Camera Controls --------

    fun toggleCameraFacing() {
        _uiState.update {
            it.copy(
                cameraFacing = if (it.cameraFacing == GprsCameraFacing.BACK) {
                    GprsCameraFacing.FRONT
                } else GprsCameraFacing.BACK,
                zoomRatio = 1f
            )
        }
    }

    fun cycleFlashMode() {
        _uiState.update {
            val next = when (it.flashMode) {
                GprsFlashMode.AUTO -> GprsFlashMode.ON
                GprsFlashMode.ON -> GprsFlashMode.OFF
                GprsFlashMode.OFF -> GprsFlashMode.AUTO
            }
            it.copy(flashMode = next)
        }
    }

    fun setZoomRatio(zoom: Float, maxZoom: Float = _uiState.value.maxZoomRatio) {
        _uiState.update {
            it.copy(
                maxZoomRatio = maxZoom.coerceAtLeast(1f),
                zoomRatio = zoom.coerceIn(1f, maxZoom.coerceAtLeast(1f))
            )
        }
    }

    fun cycleCaptureRotation() {
        val next = (_uiState.value.captureRotationDegrees + 90) % 360
        _uiState.update { it.copy(captureRotationDegrees = next) }
        postMessage("Capture rotation: ${next}°")
    }

    fun playShutterSoundIfEnabled() {
        if (!_uiState.value.settings.shutterSoundEnabled) return
        runCatching {
            if (shutterSound == null) {
                shutterSound = MediaActionSound().apply { load(MediaActionSound.SHUTTER_CLICK) }
            }
            shutterSound?.play(MediaActionSound.SHUTTER_CLICK)
        }
    }

    fun createCaptureTempFile(): File {
        val stamp = GprsFormatters.formatFileTimestamp(System.currentTimeMillis())
        return File(repo.originalsDir, "RAW_${stamp}_${UUID.randomUUID().toString().take(6)}.jpg")
    }

    fun onPhotoCapturedFile(rawFile: File) {
        val state = _uiState.value
        val colors = lastThemeColors ?: return
        _uiState.update { it.copy(isCapturing = true) }

        viewModelScope.launch {
            val prepared = withContext(Dispatchers.IO) {
                GprsStampRenderer.decodeOrientedBitmap(rawFile.absolutePath, state.settings.photoResolution.maxLongEdgePx)
            }
            if (prepared == null) {
                _uiState.update { it.copy(isCapturing = false) }
                postMessage("Couldn't process captured photo.")
                return@launch
            }
            // Persist cleaned oriented original if user wants originals saved
            val originalPath = rawFile.absolutePath
            if (state.settings.saveOriginalPhoto) {
                withContext(Dispatchers.IO) {
                    repo.writeExifGps(
                        file = rawFile,
                        hasGps = state.location.isAvailable && state.settings.gpsEnabled,
                        latitude = state.location.latitude,
                        longitude = state.location.longitude,
                        altitudeM = state.location.altitudeM,
                        timestampMs = System.currentTimeMillis(),
                        description = state.location.address
                    )
                }
            }
            prepared.recycle()

            val effective = state.effectiveTemplate
            val mapType = effective.mapTypeOverride ?: state.activeMapType
            val editor = GprsEditorState(
                originalPath = originalPath,
                locationData = state.location.copy(timestampMs = System.currentTimeMillis()),
                template = effective,
                mapType = mapType,
                includeOverlay = state.settings.gpsEnabled,
                rotationDegrees = state.captureRotationDegrees,
                isNewlyCaptured = true
            )
            _uiState.update {
                it.copy(
                    isCapturing = false,
                    editorState = editor,
                    route = GprsRoute.EDITOR
                )
            }
            refreshEditorPreview()
        }
    }

    fun onCaptureFailed(message: String) {
        _uiState.update { it.copy(isCapturing = false) }
        postMessage(message.ifBlank { "Camera capture failed." })
    }

    // -------- Gallery Import --------

    fun importPhotoFromUri(uri: Uri) {
        viewModelScope.launch {
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    val stamp = GprsFormatters.formatFileTimestamp(System.currentTimeMillis())
                    val dest = File(repo.originalsDir, "IMP_${stamp}_${UUID.randomUUID().toString().take(6)}.jpg")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(dest).use { out -> input.copyTo(out) }
                    } ?: return@runCatching null
                    dest
                }.getOrNull()
            }
            if (copied == null) {
                postMessage("Unable to import the selected photo.")
                return@launch
            }
            val state = _uiState.value
            val effective = state.effectiveTemplate
            _uiState.update {
                it.copy(
                    editorState = GprsEditorState(
                        originalPath = copied.absolutePath,
                        locationData = state.location.copy(timestampMs = System.currentTimeMillis()),
                        template = effective,
                        mapType = effective.mapTypeOverride ?: state.activeMapType,
                        includeOverlay = state.settings.gpsEnabled,
                        isNewlyCaptured = true
                    ),
                    route = GprsRoute.EDITOR
                )
            }
            refreshEditorPreview()
        }
    }

    // -------- Editor Actions --------

    fun openPhotoInEditor(record: GprsPhotoRecord) {
        val srcPath = record.originalPath ?: record.stampedPath
        val template = _uiState.value.allTemplates.firstOrNull { it.id == record.templateId }
            ?: _uiState.value.effectiveTemplate
        val locData = GprsLocationData(
            latitude = record.latitude,
            longitude = record.longitude,
            altitudeM = record.altitudeM,
            bearingDeg = record.compassDeg,
            address = record.address,
            locationName = record.locationName,
            timestampMs = record.capturedAtMs,
            isAvailable = record.hasGps
        )
        _uiState.update {
            it.copy(
                editorState = GprsEditorState(
                    sourcePhotoId = record.id,
                    originalPath = srcPath,
                    currentDisplayPath = record.stampedPath,
                    locationData = locData,
                    template = template,
                    mapType = record.mapType,
                    includeOverlay = true,
                    note = record.note,
                    isNewlyCaptured = false
                ),
                route = GprsRoute.EDITOR
            )
        }
        refreshEditorPreview()
    }

    fun updateEditor(transform: (GprsEditorState) -> GprsEditorState) {
        _uiState.update { state ->
            val current = state.editorState ?: return@update state
            state.copy(editorState = transform(current))
        }
        refreshEditorPreview()
    }

    fun rotateEditorLeft() = updateEditor { it.copy(rotationDegrees = (it.rotationDegrees + 270) % 360) }
    fun rotateEditor90() = updateEditor { it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360) }
    fun rotateEditor180() = updateEditor { it.copy(rotationDegrees = (it.rotationDegrees + 180) % 360) }
    fun toggleEditorFlipHorizontal() = updateEditor { it.copy(flipHorizontal = !it.flipHorizontal) }
    fun resetEditorTransform() = updateEditor { it.copy(rotationDegrees = 0, flipHorizontal = false, cropAspect = GprsCropAspect.ORIGINAL) }
    fun setEditorCrop(aspect: GprsCropAspect) = updateEditor { it.copy(cropAspect = aspect) }
    fun toggleEditorOverlay(enabled: Boolean) = updateEditor { it.copy(includeOverlay = enabled) }
    fun setEditorTemplate(template: GprsTemplate) = updateEditor {
        it.copy(template = template, mapType = template.mapTypeOverride ?: it.mapType)
    }
    fun setEditorMapType(mapType: GprsMapType) = updateEditor { it.copy(mapType = mapType) }
    fun setEditorNote(note: String) = updateEditor { it.copy(note = note.take(120)) }

    fun refreshEditorPreview() {
        val state = _uiState.value
        val editor = state.editorState ?: return
        val colors = lastThemeColors ?: return

        editorPreviewJob?.cancel()
        editorPreviewJob = viewModelScope.launch {
            _uiState.update { s -> s.copy(editorState = s.editorState?.copy(isProcessing = true)) }
            val rendered = withContext(Dispatchers.IO) {
                val base = GprsStampRenderer.decodeOrientedBitmap(editor.originalPath, 1400)
                    ?: return@withContext null
                val transformed = GprsStampRenderer.transformBitmap(base, editor.rotationDegrees, editor.cropAspect, editor.flipHorizontal)
                if (transformed != base) base.recycle()

                if (!editor.includeOverlay) {
                    return@withContext transformed
                }
                val mapBmp = if (editor.template.showMap && state.settings.mapVisible) {
                    remote.composeMiniMapBitmap(
                        latitude = editor.locationData.latitude,
                        longitude = editor.locationData.longitude,
                        zoom = state.activeMapZoom,
                        mapType = editor.mapType,
                        widthPx = 380,
                        heightPx = 380,
                        accentColor = colors.primary,
                        surfaceColor = colors.surface,
                        isDarkSurface = colors.isDark,
                        hasGps = editor.locationData.isAvailable
                    )
                } else null

                val stamped = GprsStampRenderer.renderStampedBitmap(
                    base = transformed,
                    location = editor.locationData,
                    compassDeg = editor.locationData.bearingDeg ?: state.compassDegrees.takeIf { state.hasCompassSensor },
                    template = editor.template,
                    settings = state.settings,
                    themeColors = colors,
                    miniMapBitmap = mapBmp,
                    note = editor.note,
                    timestampMs = editor.locationData.timestampMs
                )
                transformed.recycle()
                stamped
            }
            _editorPreviewBitmap.value = rendered
            _uiState.update { s -> s.copy(editorState = s.editorState?.copy(isProcessing = false)) }
        }
    }

    fun saveEditorPhoto(exportToGallery: Boolean = _uiState.value.settings.autoSaveToGallery) {
        val state = _uiState.value
        val editor = state.editorState ?: return
        val colors = lastThemeColors ?: return

        viewModelScope.launch {
            _uiState.update { s -> s.copy(editorState = s.editorState?.copy(isProcessing = true)) }
            val result = withContext(Dispatchers.IO) {
                val maxEdge = state.settings.photoResolution.maxLongEdgePx
                val base = GprsStampRenderer.decodeOrientedBitmap(editor.originalPath, maxEdge)
                    ?: return@withContext null
                val transformed = GprsStampRenderer.transformBitmap(base, editor.rotationDegrees, editor.cropAspect, editor.flipHorizontal)
                if (transformed != base) base.recycle()

                val finalBitmap = if (editor.includeOverlay) {
                    val mapBmp = if (editor.template.showMap && state.settings.mapVisible) {
                        remote.composeMiniMapBitmap(
                            latitude = editor.locationData.latitude,
                            longitude = editor.locationData.longitude,
                            zoom = state.activeMapZoom,
                            mapType = editor.mapType,
                            widthPx = 460,
                            heightPx = 460,
                            accentColor = colors.primary,
                            surfaceColor = colors.surface,
                            isDarkSurface = colors.isDark,
                            hasGps = editor.locationData.isAvailable
                        )
                    } else null
                    val stamped = GprsStampRenderer.renderStampedBitmap(
                        base = transformed,
                        location = editor.locationData,
                        compassDeg = editor.locationData.bearingDeg ?: state.compassDegrees.takeIf { state.hasCompassSensor },
                        template = editor.template,
                        settings = state.settings,
                        themeColors = colors,
                        miniMapBitmap = mapBmp,
                        note = editor.note,
                        timestampMs = editor.locationData.timestampMs
                    )
                    transformed.recycle()
                    stamped
                } else {
                    transformed
                }

                val format = state.settings.photoFormat
                val stamp = GprsFormatters.formatFileTimestamp(editor.locationData.timestampMs)
                val outFileName = "FAZA_GPRS_${stamp}.${format.extension}"
                val savedFile = repo.saveBitmapInternal(
                    bitmap = finalBitmap,
                    targetDir = repo.photosDir,
                    fileName = outFileName,
                    format = format,
                    quality = state.settings.jpegQuality
                )
                val w = finalBitmap.width
                val h = finalBitmap.height
                finalBitmap.recycle()

                repo.writeExifGps(
                    file = savedFile,
                    hasGps = editor.locationData.isAvailable,
                    latitude = editor.locationData.latitude,
                    longitude = editor.locationData.longitude,
                    altitudeM = editor.locationData.altitudeM,
                    timestampMs = editor.locationData.timestampMs,
                    description = editor.locationData.address
                )

                var galleryUri: String? = null
                if (exportToGallery) {
                    galleryUri = repo.exportToDeviceGallery(
                        sourceFile = savedFile,
                        displayName = outFileName,
                        folderName = state.settings.saveFolderName,
                        format = format,
                        isOriginal = false
                    )?.toString()

                    if (state.settings.saveOriginalPhoto && editor.isNewlyCaptured) {
                        val origFile = File(editor.originalPath)
                        if (origFile.exists()) {
                            repo.exportToDeviceGallery(
                                sourceFile = origFile,
                                displayName = "ORIG_${outFileName.substringBeforeLast('.')}.jpg",
                                folderName = state.settings.saveFolderName,
                                format = com.example.gprs.model.GprsPhotoFormat.JPEG,
                                isOriginal = true
                            )
                        }
                    }
                }

                val weatherStr = editor.locationData.weather?.let {
                    "${String.format("%.0f", it.temperatureC)}°C ${it.conditionLabel}"
                }.orEmpty()

                GprsPhotoRecord(
                    stampedPath = savedFile.absolutePath,
                    originalPath = if (state.settings.saveOriginalPhoto) editor.originalPath else null,
                    fileName = outFileName,
                    capturedAtMs = editor.locationData.timestampMs,
                    latitude = editor.locationData.latitude,
                    longitude = editor.locationData.longitude,
                    hasGps = editor.locationData.isAvailable,
                    altitudeM = editor.locationData.altitudeM,
                    compassDeg = editor.locationData.bearingDeg ?: state.compassDegrees.takeIf { state.hasCompassSensor },
                    address = editor.locationData.address,
                    locationName = editor.locationData.locationName,
                    templateId = editor.template.id,
                    templateName = editor.template.name,
                    mapType = editor.mapType,
                    weatherSummary = weatherStr,
                    note = editor.note,
                    format = format,
                    sizeBytes = savedFile.length(),
                    width = w,
                    height = h,
                    isImported = editor.originalPath.contains("IMP_"),
                    exportedGalleryUri = galleryUri
                )
            }

            if (result != null) {
                val updatedPhotos = listOf(result) + _uiState.value.photos
                repo.savePhotos(updatedPhotos)
                _uiState.update {
                    it.copy(
                        photos = updatedPhotos,
                        editorState = null,
                        route = GprsRoute.GALLERY
                    )
                }
                val destNote = if (result.exportedGalleryUri != null) {
                    "Saved to Pictures/${state.settings.saveFolderName}"
                } else {
                    "Saved to FAZA GPRS gallery"
                }
                postMessage(destNote)
            } else {
                _uiState.update { s -> s.copy(editorState = s.editorState?.copy(isProcessing = false)) }
                postMessage("Failed to save photo.")
            }
        }
    }

    fun deletePhoto(record: GprsPhotoRecord) {
        viewModelScope.launch(Dispatchers.IO) { repo.deletePhotoFiles(record) }
        val next = _uiState.value.photos.filterNot { it.id == record.id }
        repo.savePhotos(next)
        _uiState.update { it.copy(photos = next) }
        postMessage("Photo deleted.")
    }

    fun sharePhoto(record: GprsPhotoRecord) {
        repo.sharePhoto(record, _uiState.value.settings.coordFormat)
    }

    fun exportPhotoLocationJson(record: GprsPhotoRecord) {
        repo.exportLocationReport(record, _uiState.value.settings.coordFormat)
    }

    fun exportPhotoToGalleryNow(record: GprsPhotoRecord) {
        viewModelScope.launch {
            val uri = withContext(Dispatchers.IO) {
                val f = File(record.stampedPath)
                if (!f.exists()) null
                else repo.exportToDeviceGallery(f, record.fileName, _uiState.value.settings.saveFolderName, record.format)
            }
            if (uri != null) {
                val updated = _uiState.value.photos.map {
                    if (it.id == record.id) it.copy(exportedGalleryUri = uri.toString()) else it
                }
                repo.savePhotos(updated)
                _uiState.update { it.copy(photos = updated) }
                postMessage("Exported to Pictures/${_uiState.value.settings.saveFolderName}")
            } else {
                postMessage("Could not export photo to gallery.")
            }
        }
    }

    // -------- Templates --------

    fun selectTemplate(templateId: String) {
        val target = _uiState.value.allTemplates.firstOrNull { it.id == templateId } ?: return
        _uiState.update {
            it.copy(
                activeTemplateId = target.id,
                activeMapType = target.mapTypeOverride ?: it.settings.defaultMapType
            )
        }
        refreshMiniMap()
    }

    fun toggleFavouriteTemplate(templateId: String) {
        val cur = _uiState.value.settings.favouriteTemplateIds.toMutableSet()
        if (!cur.add(templateId)) cur.remove(templateId)
        updateSettings { it.copy(favouriteTemplateIds = cur) }
    }

    fun saveCustomTemplate(template: GprsTemplate) {
        val isNew = _uiState.value.customTemplates.none { it.id == template.id }
        val updated = if (isNew) {
            listOf(template.copy(isBuiltIn = false)) + _uiState.value.customTemplates
        } else {
            _uiState.value.customTemplates.map { if (it.id == template.id) template.copy(isBuiltIn = false) else it }
        }
        repo.saveCustomTemplates(updated)
        _uiState.update { it.copy(customTemplates = updated, activeTemplateId = template.id) }
        refreshMiniMap()
        postMessage("Template \"${template.name}\" saved.")
    }

    fun deleteCustomTemplate(templateId: String) {
        val updated = _uiState.value.customTemplates.filterNot { it.id == templateId }
        repo.saveCustomTemplates(updated)
        val fallbackId = if (_uiState.value.activeTemplateId == templateId) "classic_gps_map"
        else _uiState.value.activeTemplateId
        _uiState.update { it.copy(customTemplates = updated, activeTemplateId = fallbackId) }
        postMessage("Custom template deleted.")
    }

    // -------- Map Explorer, Search, Favourites & History --------

    fun setActiveMapType(mapType: GprsMapType) {
        _uiState.update { it.copy(activeMapType = mapType) }
        refreshMiniMap()
        refreshExplorerMap()
    }

    fun adjustMapZoom(delta: Int) {
        _uiState.update { it.copy(activeMapZoom = (it.activeMapZoom + delta).coerceIn(3, 18)) }
        refreshMiniMap()
        refreshExplorerMap()
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun runAddressSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.length < 2) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingAddress = true, isOnline = checkNetworkOnline()) }
            val results = remote.searchAddress(q)
            _uiState.update { it.copy(searchResults = results, isSearchingAddress = false) }
            if (results.isEmpty()) {
                postMessage(if (checkNetworkOnline()) "No matching locations found." else "You're offline. Search needs internet.")
            }
        }
    }

    fun applySearchResult(result: GprsSearchResult) {
        val manualLoc = _uiState.value.location.copy(
            latitude = result.latitude,
            longitude = result.longitude,
            locationName = result.shortName,
            address = result.displayName,
            country = result.country,
            timestampMs = System.currentTimeMillis(),
            provider = "search",
            isAvailable = true,
            isManualSearch = true
        )
        _uiState.update {
            it.copy(
                location = manualLoc,
                searchResults = emptyList(),
                searchQuery = result.shortName
            )
        }
        enrichLocation(result.latitude, result.longitude, force = true)
        refreshMiniMap()
        refreshExplorerMap()
        postMessage("Location set to ${result.shortName}")
    }

    fun returnToLiveGps() {
        _uiState.update {
            it.copy(
                location = it.location.copy(isManualSearch = false),
                searchQuery = "",
                searchResults = emptyList()
            )
        }
        refreshLocationNow()
    }

    fun saveCurrentToFavourites(label: String = "") {
        val loc = _uiState.value.location
        if (!loc.isAvailable) {
            postMessage("No GPS location to save yet.")
            return
        }
        val item = GprsLocationHistoryItem(
            latitude = loc.latitude,
            longitude = loc.longitude,
            altitudeM = loc.altitudeM,
            address = loc.address,
            locationName = loc.locationName.ifBlank { "Saved Place" },
            timestampMs = System.currentTimeMillis(),
            isFavourite = true,
            customLabel = label.trim()
        )
        val next = listOf(item) + _uiState.value.favouriteLocations
        repo.saveFavourites(next)
        _uiState.update { it.copy(favouriteLocations = next) }
        postMessage("Added to favourite locations.")
    }

    fun removeFavouriteLocation(id: String) {
        val next = _uiState.value.favouriteLocations.filterNot { it.id == id }
        repo.saveFavourites(next)
        _uiState.update {
            it.copy(
                favouriteLocations = next,
                distanceReference = if (it.distanceReference?.id == id) null else it.distanceReference
            )
        }
    }

    fun setDistanceReference(item: GprsLocationHistoryItem?) {
        _uiState.update { it.copy(distanceReference = item) }
    }

    fun clearLocationHistory() {
        _uiState.update { it.copy(locationHistory = emptyList(), distanceReference = null) }
        repo.saveHistory(emptyList())
        postMessage("Location history cleared.")
    }

    fun deleteHistoryItem(id: String) {
        val next = _uiState.value.locationHistory.filterNot { it.id == id }
        _uiState.update { it.copy(locationHistory = next) }
        repo.saveHistory(next)
    }

    fun openCurrentInGoogleMaps() {
        val loc = _uiState.value.location
        if (!loc.isAvailable) {
            postMessage("No GPS coordinates available yet.")
            return
        }
        repo.openInGoogleMaps(loc.latitude, loc.longitude, GprsFormatters.locationHeadline(loc))
    }

    fun openPointInGoogleMaps(lat: Double, lon: Double, label: String) {
        repo.openInGoogleMaps(lat, lon, label)
    }

    fun shareCurrentLocation() {
        val s = _uiState.value
        val loc = s.location
        if (!loc.isAvailable) {
            postMessage("No GPS coordinates available to share.")
            return
        }
        val weatherStr = loc.weather?.let { "${String.format("%.0f", it.temperatureC)}°C ${it.conditionLabel}" }.orEmpty()
        val summary = GprsFormatters.buildShareSummary(
            locationName = loc.locationName,
            address = loc.address,
            lat = loc.latitude,
            lon = loc.longitude,
            hasGps = true,
            altitudeM = loc.altitudeM,
            compassDeg = s.compassDegrees.takeIf { s.hasCompassSensor },
            weatherSummary = weatherStr,
            timestampMs = System.currentTimeMillis(),
            coordFormat = s.settings.coordFormat
        )
        repo.shareLocationText("Share GPS Location", summary)
    }

    fun setGalleryGrouping(grouping: GprsGalleryGrouping) {
        _uiState.update { it.copy(galleryGrouping = grouping) }
    }

    // -------- Settings --------

    fun updateSettings(transform: (GprsSettings) -> GprsSettings) {
        val next = transform(_uiState.value.settings)
        _uiState.update { state ->
            state.copy(
                settings = next,
                activeMapType = if (next.defaultMapType != state.settings.defaultMapType) {
                    next.defaultMapType
                } else state.activeMapType,
                activeMapZoom = if (next.mapZoomLevel != state.settings.mapZoomLevel) {
                    next.mapZoomLevel
                } else state.activeMapZoom,
                activeTemplateId = if (next.defaultTemplateId != state.settings.defaultTemplateId) {
                    next.defaultTemplateId
                } else state.activeTemplateId
            )
        }
        repo.saveSettings(next)

        if (!next.gpsEnabled) {
            sensorManager.stopLocation()
        } else if (next.autoDetectLocation && _uiState.value.hasLocationPermission) {
            sensorManager.startLocation(next.accuracyMode)
        }
        if (next.showCompass) sensorManager.startCompass() else sensorManager.stopCompass()
        refreshMiniMap()
    }

    fun clearMapTileCache() {
        viewModelScope.launch(Dispatchers.IO) { remote.clearTileCache() }
        postMessage("Cached map tiles cleared.")
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun checkNetworkOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        super.onCleared()
        sensorManager.stopAll()
        runCatching { shutterSound?.release() }
    }
}
