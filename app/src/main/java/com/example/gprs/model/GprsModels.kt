package com.example.gprs.model

import java.util.UUID

enum class GprsRoute {
    CAMERA,
    TEMPLATES,
    MAP_EXPLORER,
    GALLERY,
    EDITOR,
    SETTINGS
}

enum class GprsMapType(val label: String, val shortLabel: String) {
    NORMAL("Normal", "Map"),
    SATELLITE("Satellite", "Sat"),
    TERRAIN("Terrain", "Topo")
}

enum class GprsMapPosition(val label: String) {
    LEFT("Left"),
    RIGHT("Right")
}

enum class GprsMapSize(val label: String, val fraction: Float) {
    SMALL("Small", 0.24f),
    MEDIUM("Medium", 0.31f),
    LARGE("Large", 0.38f)
}

enum class GprsOverlayPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom")
}

enum class GprsCoordFormat(val label: String) {
    DECIMAL("Decimal"),
    DMS("DMS")
}

enum class GprsPhotoFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WEBP", "webp", "image/webp")
}

enum class GprsPhotoResolution(val label: String, val maxLongEdgePx: Int) {
    STANDARD("Standard (1920px)", 1920),
    HIGH("High (2560px)", 2560),
    MAX("Maximum (4096px)", 4096)
}

enum class GprsFlashMode(val label: String) {
    OFF("Off"),
    ON("On"),
    AUTO("Auto")
}

enum class GprsCameraFacing(val label: String) {
    BACK("Rear"),
    FRONT("Front")
}

enum class GprsAccuracyMode(val label: String) {
    HIGH("High (GPS)"),
    BALANCED("Balanced"),
    BATTERY("Battery Saver")
}

enum class GprsCropAspect(val label: String, val ratioWidth: Float?, val ratioHeight: Float?) {
    ORIGINAL("Original", null, null),
    SQUARE("1:1", 1f, 1f),
    FOUR_THREE("4:3", 4f, 3f),
    THREE_FOUR("3:4", 3f, 4f),
    SIXTEEN_NINE("16:9", 16f, 9f)
}

enum class GprsGalleryGrouping(val label: String) {
    DATE("By Date"),
    LOCATION("By Location")
}

enum class GprsTemplateLayout(val label: String) {
    CLASSIC_CARD("Classic Card"),
    SATELLITE_PRO("Satellite Split"),
    MINIMAL_BAR("Minimal Pill"),
    MODERN_GLASS("Modern Badge"),
    TRAVEL_STAMP("Travel Postcard"),
    FIELD_REPORT("Field Report"),
    COORDS_FOCUS("Coordinates Focus"),
    DATE_TIME_HERO("Date & Time"),
    WEATHER_CARD("Weather Strip"),
    FULL_TELEMETRY("Full Telemetry")
}

data class GprsWeatherData(
    val temperatureC: Double,
    val windSpeedKmh: Double,
    val humidityPercent: Int,
    val weatherCode: Int,
    val conditionLabel: String,
    val updatedAtMs: Long = System.currentTimeMillis()
)

data class GprsLocationData(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val altitudeM: Double? = null,
    val speedMps: Float? = null,
    val accuracyM: Float? = null,
    val bearingDeg: Float? = null,
    val address: String = "",
    val locationName: String = "",
    val country: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val provider: String = "",
    val isAvailable: Boolean = false,
    val isManualSearch: Boolean = false,
    val weather: GprsWeatherData? = null
)

data class GprsSearchResult(
    val displayName: String,
    val shortName: String,
    val latitude: Double,
    val longitude: Double,
    val country: String = ""
)

data class GprsTemplate(
    val id: String,
    val name: String,
    val description: String,
    val layout: GprsTemplateLayout,
    val isBuiltIn: Boolean = true,
    val mapTypeOverride: GprsMapType? = null,
    val mapPosition: GprsMapPosition = GprsMapPosition.LEFT,
    val mapSize: GprsMapSize = GprsMapSize.MEDIUM,
    val overlayPosition: GprsOverlayPosition = GprsOverlayPosition.BOTTOM,
    val textScale: Float = 1.0f,
    val overlayAlpha: Float = 0.86f,
    val showMap: Boolean = true,
    val showAddress: Boolean = true,
    val showCoords: Boolean = true,
    val showDateTime: Boolean = true,
    val showAltitude: Boolean = true,
    val showCompass: Boolean = true,
    val showWeather: Boolean = true,
    val showAccuracy: Boolean = false,
    val showSpeed: Boolean = false,
    val showWatermark: Boolean = true,
    val customHeader: String = "",
    val badgeText: String = "GPS"
) {
    companion object {
        val builtInTemplates: List<GprsTemplate> = listOf(
            GprsTemplate(
                id = "classic_gps_map",
                name = "Classic GPS Map",
                description = "Balanced mini-map card with address, coordinates, and timestamp.",
                layout = GprsTemplateLayout.CLASSIC_CARD,
                mapPosition = GprsMapPosition.LEFT,
                mapSize = GprsMapSize.MEDIUM,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = false,
                showAccuracy = true,
                badgeText = "CLASSIC"
            ),
            GprsTemplate(
                id = "satellite_map",
                name = "Satellite Map",
                description = "High-contrast satellite tile preview paired with crisp location details.",
                layout = GprsTemplateLayout.SATELLITE_PRO,
                mapTypeOverride = GprsMapType.SATELLITE,
                mapPosition = GprsMapPosition.RIGHT,
                mapSize = GprsMapSize.LARGE,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = true,
                showAccuracy = true,
                badgeText = "SAT"
            ),
            GprsTemplate(
                id = "minimal_location",
                name = "Minimal Location",
                description = "Clean compact strip showing place name, coordinates, and date.",
                layout = GprsTemplateLayout.MINIMAL_BAR,
                overlayAlpha = 0.78f,
                showMap = false,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = false,
                showCompass = false,
                showWeather = false,
                showWatermark = false,
                badgeText = "MINIMAL"
            ),
            GprsTemplate(
                id = "modern_gps_camera",
                name = "Modern GPS Camera",
                description = "Contemporary split badge with theme accent bar and live telemetry.",
                layout = GprsTemplateLayout.MODERN_GLASS,
                mapPosition = GprsMapPosition.LEFT,
                mapSize = GprsMapSize.MEDIUM,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                overlayAlpha = 0.84f,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = true,
                badgeText = "MODERN"
            ),
            GprsTemplate(
                id = "travel_memories",
                name = "Travel Memories",
                description = "Editorial postcard header with place title, weather, and mini-map.",
                layout = GprsTemplateLayout.TRAVEL_STAMP,
                mapPosition = GprsMapPosition.RIGHT,
                mapSize = GprsMapSize.SMALL,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                textScale = 1.05f,
                showMap = true,
                showAddress = true,
                showCoords = false,
                showDateTime = true,
                showAltitude = false,
                showCompass = false,
                showWeather = true,
                showWatermark = true,
                customHeader = "CAPTURED AT",
                badgeText = "TRAVEL"
            ),
            GprsTemplate(
                id = "professional_field_report",
                name = "Professional Field Report",
                description = "Structured inspection footer with accuracy, altitude, heading, and date.",
                layout = GprsTemplateLayout.FIELD_REPORT,
                mapPosition = GprsMapPosition.LEFT,
                mapSize = GprsMapSize.MEDIUM,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                overlayAlpha = 0.92f,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = true,
                showAccuracy = true,
                showSpeed = true,
                customHeader = "FIELD LOG",
                badgeText = "REPORT"
            ),
            GprsTemplate(
                id = "coordinates_focus",
                name = "Coordinates Focus",
                description = "Large monospace latitude/longitude hero readout with compass bearing.",
                layout = GprsTemplateLayout.COORDS_FOCUS,
                overlayPosition = GprsOverlayPosition.TOP,
                textScale = 1.08f,
                showMap = false,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = false,
                showAccuracy = true,
                badgeText = "LAT/LON"
            ),
            GprsTemplate(
                id = "date_time_stamp",
                name = "Date & Time Stamp",
                description = "Bold calendar timestamp overlay with subtle city and country line.",
                layout = GprsTemplateLayout.DATE_TIME_HERO,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                overlayAlpha = 0.80f,
                showMap = false,
                showAddress = true,
                showCoords = false,
                showDateTime = true,
                showAltitude = false,
                showCompass = false,
                showWeather = false,
                showWatermark = true,
                badgeText = "TIME"
            ),
            GprsTemplate(
                id = "weather_location",
                name = "Weather & Location",
                description = "Live temperature, wind, humidity, and location paired with mini-map.",
                layout = GprsTemplateLayout.WEATHER_CARD,
                mapPosition = GprsMapPosition.RIGHT,
                mapSize = GprsMapSize.SMALL,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = false,
                showCompass = false,
                showWeather = true,
                badgeText = "WEATHER"
            ),
            GprsTemplate(
                id = "full_information_map",
                name = "Full Information Map",
                description = "Complete dashboard showing map, address, coords, elevation, compass, weather & speed.",
                layout = GprsTemplateLayout.FULL_TELEMETRY,
                mapPosition = GprsMapPosition.LEFT,
                mapSize = GprsMapSize.LARGE,
                overlayPosition = GprsOverlayPosition.BOTTOM,
                overlayAlpha = 0.90f,
                textScale = 0.95f,
                showMap = true,
                showAddress = true,
                showCoords = true,
                showDateTime = true,
                showAltitude = true,
                showCompass = true,
                showWeather = true,
                showAccuracy = true,
                showSpeed = true,
                showWatermark = true,
                badgeText = "FULL"
            )
        )

        fun defaultTemplate(): GprsTemplate = builtInTemplates.first()
    }
}

data class GprsPhotoRecord(
    val id: String = UUID.randomUUID().toString(),
    val stampedPath: String,
    val originalPath: String? = null,
    val fileName: String,
    val capturedAtMs: Long = System.currentTimeMillis(),
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val hasGps: Boolean = false,
    val altitudeM: Double? = null,
    val compassDeg: Float? = null,
    val address: String = "",
    val locationName: String = "",
    val templateId: String = "classic_gps_map",
    val templateName: String = "Classic GPS Map",
    val mapType: GprsMapType = GprsMapType.NORMAL,
    val weatherSummary: String = "",
    val note: String = "",
    val format: GprsPhotoFormat = GprsPhotoFormat.JPEG,
    val sizeBytes: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val isImported: Boolean = false,
    val exportedGalleryUri: String? = null
)

data class GprsLocationHistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val latitude: Double,
    val longitude: Double,
    val altitudeM: Double? = null,
    val address: String = "",
    val locationName: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val note: String = "",
    val isFavourite: Boolean = false,
    val customLabel: String = ""
)

data class GprsSettings(
    // Camera settings
    val defaultCameraFacing: GprsCameraFacing = GprsCameraFacing.BACK,
    val photoResolution: GprsPhotoResolution = GprsPhotoResolution.HIGH,
    val defaultFlashMode: GprsFlashMode = GprsFlashMode.AUTO,
    val saveOriginalPhoto: Boolean = true,
    val shutterSoundEnabled: Boolean = true,
    // GPS settings
    val gpsEnabled: Boolean = true,
    val accuracyMode: GprsAccuracyMode = GprsAccuracyMode.HIGH,
    val autoDetectLocation: Boolean = true,
    val coordFormat: GprsCoordFormat = GprsCoordFormat.DECIMAL,
    val showAddress: Boolean = true,
    val showAltitude: Boolean = true,
    val showCompass: Boolean = true,
    val fetchWeatherEnabled: Boolean = true,
    // Map settings
    val defaultMapType: GprsMapType = GprsMapType.NORMAL,
    val mapPosition: GprsMapPosition = GprsMapPosition.LEFT,
    val mapSize: GprsMapSize = GprsMapSize.MEDIUM,
    val mapZoomLevel: Int = 15,
    val mapVisible: Boolean = true,
    // Template settings
    val defaultTemplateId: String = "classic_gps_map",
    val favouriteTemplateIds: Set<String> = setOf("classic_gps_map", "satellite_map", "modern_gps_camera"),
    val overlayAlpha: Float = 0.86f,
    val textScale: Float = 1.0f,
    val watermarkText: String = "FAZA GPRS",
    val showWatermark: Boolean = true,
    // Photo settings
    val autoSaveToGallery: Boolean = true,
    val saveFolderName: String = "FAZA GPRS",
    val photoFormat: GprsPhotoFormat = GprsPhotoFormat.JPEG,
    val jpegQuality: Int = 92,
    // Privacy settings
    val saveLocationHistory: Boolean = true
)

data class GprsEditorState(
    val sourcePhotoId: String? = null,
    val originalPath: String,
    val currentDisplayPath: String? = null,
    val locationData: GprsLocationData,
    val template: GprsTemplate,
    val mapType: GprsMapType,
    val includeOverlay: Boolean = true,
    val rotationDegrees: Int = 0,
    val flipHorizontal: Boolean = false,
    val cropAspect: GprsCropAspect = GprsCropAspect.ORIGINAL,
    val note: String = "",
    val isNewlyCaptured: Boolean = false,
    val isProcessing: Boolean = false
)

data class GprsUiState(
    val route: GprsRoute = GprsRoute.CAMERA,
    val settings: GprsSettings = GprsSettings(),
    val location: GprsLocationData = GprsLocationData(),
    val compassDegrees: Float = 0f,
    val hasCompassSensor: Boolean = true,
    val hasCameraPermission: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isLocationServiceEnabled: Boolean = true,
    val isOnline: Boolean = true,
    val isCapturing: Boolean = false,
    val isRefreshingLocation: Boolean = false,
    val cameraFacing: GprsCameraFacing = GprsCameraFacing.BACK,
    val flashMode: GprsFlashMode = GprsFlashMode.AUTO,
    val zoomRatio: Float = 1f,
    val maxZoomRatio: Float = 8f,
    val captureRotationDegrees: Int = 0,
    val activeTemplateId: String = "classic_gps_map",
    val customTemplates: List<GprsTemplate> = emptyList(),
    val activeMapType: GprsMapType = GprsMapType.NORMAL,
    val activeMapZoom: Int = 15,
    val photos: List<GprsPhotoRecord> = emptyList(),
    val locationHistory: List<GprsLocationHistoryItem> = emptyList(),
    val favouriteLocations: List<GprsLocationHistoryItem> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<GprsSearchResult> = emptyList(),
    val isSearchingAddress: Boolean = false,
    val distanceReference: GprsLocationHistoryItem? = null,
    val galleryGrouping: GprsGalleryGrouping = GprsGalleryGrouping.DATE,
    val editorState: GprsEditorState? = null,
    val miniMapKey: String = "",
    val statusMessage: String? = null
) {
    val allTemplates: List<GprsTemplate>
        get() = GprsTemplate.builtInTemplates + customTemplates

    val activeTemplate: GprsTemplate
        get() = allTemplates.firstOrNull { it.id == activeTemplateId } ?: GprsTemplate.defaultTemplate()

    val effectiveTemplate: GprsTemplate
        get() = activeTemplate.copy(
            mapPosition = if (activeTemplate.isBuiltIn) activeTemplate.mapPosition else activeTemplate.mapPosition,
            overlayAlpha = settings.overlayAlpha,
            textScale = settings.textScale,
            showMap = activeTemplate.showMap && settings.mapVisible,
            showAddress = activeTemplate.showAddress && settings.showAddress,
            showAltitude = activeTemplate.showAltitude && settings.showAltitude,
            showCompass = activeTemplate.showCompass && settings.showCompass,
            showWeather = activeTemplate.showWeather && settings.fetchWeatherEnabled,
            showWatermark = activeTemplate.showWatermark && settings.showWatermark
        )
}
