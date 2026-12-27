package com.example.gprs.engine

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.gprs.model.GprsAccuracyMode
import com.example.gprs.model.GprsCameraFacing
import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsFlashMode
import com.example.gprs.model.GprsLocationHistoryItem
import com.example.gprs.model.GprsMapPosition
import com.example.gprs.model.GprsMapSize
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsOverlayPosition
import com.example.gprs.model.GprsPhotoFormat
import com.example.gprs.model.GprsPhotoRecord
import com.example.gprs.model.GprsPhotoResolution
import com.example.gprs.model.GprsSettings
import com.example.gprs.model.GprsTemplate
import com.example.gprs.model.GprsTemplateLayout
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.floor

class GprsRepository(private val context: Context) {

    private val rootDir = File(context.filesDir, "faza_gprs").apply { mkdirs() }
    val photosDir = File(rootDir, "photos").apply { mkdirs() }
    val originalsDir = File(rootDir, "originals").apply { mkdirs() }
    private val shareDir = File(context.cacheDir, "faza_gprs_share").apply { mkdirs() }

    private val settingsFile = File(rootDir, "settings.json")
    private val templatesFile = File(rootDir, "custom_templates.json")
    private val photosIndexFile = File(rootDir, "photos.json")
    private val historyFile = File(rootDir, "history.json")
    private val favouritesFile = File(rootDir, "favourites.json")

    // -------- Atomic JSON Helpers --------

    private fun writeTextAtomic(file: File, content: String) {
        val temp = File(file.parentFile, "${file.name}.tmp")
        temp.writeText(content, Charsets.UTF_8)
        if (!temp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            temp.delete()
        }
    }

    private fun readJsonObject(file: File): JSONObject? = runCatching {
        if (!file.exists()) return null
        JSONObject(file.readText(Charsets.UTF_8))
    }.getOrNull()

    private fun readJsonArray(file: File): JSONArray = runCatching {
        if (!file.exists()) return JSONArray()
        JSONArray(file.readText(Charsets.UTF_8))
    }.getOrDefault(JSONArray())

    // -------- Settings --------

    fun loadSettings(): GprsSettings {
        val obj = readJsonObject(settingsFile) ?: return GprsSettings()
        val favArray = obj.optJSONArray("favouriteTemplateIds")
        val favSet = mutableSetOf<String>()
        if (favArray != null) {
            for (i in 0 until favArray.length()) {
                val id = favArray.optString(i)
                if (id.isNotBlank()) favSet.add(id)
            }
        } else {
            favSet.addAll(GprsSettings().favouriteTemplateIds)
        }
        return GprsSettings(
            defaultCameraFacing = enumOrDefault(obj.optString("defaultCameraFacing"), GprsCameraFacing.BACK),
            photoResolution = enumOrDefault(obj.optString("photoResolution"), GprsPhotoResolution.HIGH),
            defaultFlashMode = enumOrDefault(obj.optString("defaultFlashMode"), GprsFlashMode.AUTO),
            saveOriginalPhoto = obj.optBoolean("saveOriginalPhoto", true),
            shutterSoundEnabled = obj.optBoolean("shutterSoundEnabled", true),
            gpsEnabled = obj.optBoolean("gpsEnabled", true),
            accuracyMode = enumOrDefault(obj.optString("accuracyMode"), GprsAccuracyMode.HIGH),
            autoDetectLocation = obj.optBoolean("autoDetectLocation", true),
            coordFormat = enumOrDefault(obj.optString("coordFormat"), GprsCoordFormat.DECIMAL),
            showAddress = obj.optBoolean("showAddress", true),
            showAltitude = obj.optBoolean("showAltitude", true),
            showCompass = obj.optBoolean("showCompass", true),
            fetchWeatherEnabled = obj.optBoolean("fetchWeatherEnabled", true),
            defaultMapType = enumOrDefault(obj.optString("defaultMapType"), GprsMapType.NORMAL),
            mapPosition = enumOrDefault(obj.optString("mapPosition"), GprsMapPosition.LEFT),
            mapSize = enumOrDefault(obj.optString("mapSize"), GprsMapSize.MEDIUM),
            mapZoomLevel = obj.optInt("mapZoomLevel", 15).coerceIn(3, 18),
            mapVisible = obj.optBoolean("mapVisible", true),
            defaultTemplateId = obj.optString("defaultTemplateId", "classic_gps_map").ifBlank { "classic_gps_map" },
            favouriteTemplateIds = favSet,
            overlayAlpha = obj.optDouble("overlayAlpha", 0.86).toFloat().coerceIn(0.35f, 1.0f),
            textScale = obj.optDouble("textScale", 1.0).toFloat().coerceIn(0.75f, 1.4f),
            watermarkText = obj.optString("watermarkText", "FAZA GPRS"),
            showWatermark = obj.optBoolean("showWatermark", true),
            autoSaveToGallery = obj.optBoolean("autoSaveToGallery", true),
            saveFolderName = sanitizeFolderName(obj.optString("saveFolderName", "FAZA GPRS")),
            photoFormat = enumOrDefault(obj.optString("photoFormat"), GprsPhotoFormat.JPEG),
            jpegQuality = obj.optInt("jpegQuality", 92).coerceIn(55, 100),
            saveLocationHistory = obj.optBoolean("saveLocationHistory", true)
        )
    }

    fun saveSettings(settings: GprsSettings) {
        val obj = JSONObject().apply {
            put("defaultCameraFacing", settings.defaultCameraFacing.name)
            put("photoResolution", settings.photoResolution.name)
            put("defaultFlashMode", settings.defaultFlashMode.name)
            put("saveOriginalPhoto", settings.saveOriginalPhoto)
            put("shutterSoundEnabled", settings.shutterSoundEnabled)
            put("gpsEnabled", settings.gpsEnabled)
            put("accuracyMode", settings.accuracyMode.name)
            put("autoDetectLocation", settings.autoDetectLocation)
            put("coordFormat", settings.coordFormat.name)
            put("showAddress", settings.showAddress)
            put("showAltitude", settings.showAltitude)
            put("showCompass", settings.showCompass)
            put("fetchWeatherEnabled", settings.fetchWeatherEnabled)
            put("defaultMapType", settings.defaultMapType.name)
            put("mapPosition", settings.mapPosition.name)
            put("mapSize", settings.mapSize.name)
            put("mapZoomLevel", settings.mapZoomLevel)
            put("mapVisible", settings.mapVisible)
            put("defaultTemplateId", settings.defaultTemplateId)
            put("favouriteTemplateIds", JSONArray(settings.favouriteTemplateIds.toList()))
            put("overlayAlpha", settings.overlayAlpha.toDouble())
            put("textScale", settings.textScale.toDouble())
            put("watermarkText", settings.watermarkText)
            put("showWatermark", settings.showWatermark)
            put("autoSaveToGallery", settings.autoSaveToGallery)
            put("saveFolderName", sanitizeFolderName(settings.saveFolderName))
            put("photoFormat", settings.photoFormat.name)
            put("jpegQuality", settings.jpegQuality)
            put("saveLocationHistory", settings.saveLocationHistory)
        }
        writeTextAtomic(settingsFile, obj.toString())
    }

    // -------- Custom Templates --------

    fun loadCustomTemplates(): List<GprsTemplate> {
        val arr = readJsonArray(templatesFile)
        val result = mutableListOf<GprsTemplate>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            result.add(
                GprsTemplate(
                    id = o.optString("id"),
                    name = o.optString("name", "Custom Template"),
                    description = o.optString("description", "Custom GPS overlay template"),
                    layout = enumOrDefault(o.optString("layout"), GprsTemplateLayout.CLASSIC_CARD),
                    isBuiltIn = false,
                    mapTypeOverride = o.optString("mapTypeOverride").takeIf { it.isNotBlank() }?.let {
                        enumOrDefault(it, GprsMapType.NORMAL)
                    },
                    mapPosition = enumOrDefault(o.optString("mapPosition"), GprsMapPosition.LEFT),
                    mapSize = enumOrDefault(o.optString("mapSize"), GprsMapSize.MEDIUM),
                    overlayPosition = enumOrDefault(o.optString("overlayPosition"), GprsOverlayPosition.BOTTOM),
                    textScale = o.optDouble("textScale", 1.0).toFloat().coerceIn(0.75f, 1.4f),
                    overlayAlpha = o.optDouble("overlayAlpha", 0.86).toFloat().coerceIn(0.35f, 1.0f),
                    showMap = o.optBoolean("showMap", true),
                    showAddress = o.optBoolean("showAddress", true),
                    showCoords = o.optBoolean("showCoords", true),
                    showDateTime = o.optBoolean("showDateTime", true),
                    showAltitude = o.optBoolean("showAltitude", true),
                    showCompass = o.optBoolean("showCompass", true),
                    showWeather = o.optBoolean("showWeather", true),
                    showAccuracy = o.optBoolean("showAccuracy", false),
                    showSpeed = o.optBoolean("showSpeed", false),
                    showWatermark = o.optBoolean("showWatermark", true),
                    customHeader = o.optString("customHeader", ""),
                    badgeText = o.optString("badgeText", "CUSTOM")
                )
            )
        }
        return result
    }

    fun saveCustomTemplates(templates: List<GprsTemplate>) {
        val arr = JSONArray()
        templates.filter { !it.isBuiltIn }.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("name", t.name)
                put("description", t.description)
                put("layout", t.layout.name)
                put("mapTypeOverride", t.mapTypeOverride?.name ?: "")
                put("mapPosition", t.mapPosition.name)
                put("mapSize", t.mapSize.name)
                put("overlayPosition", t.overlayPosition.name)
                put("textScale", t.textScale.toDouble())
                put("overlayAlpha", t.overlayAlpha.toDouble())
                put("showMap", t.showMap)
                put("showAddress", t.showAddress)
                put("showCoords", t.showCoords)
                put("showDateTime", t.showDateTime)
                put("showAltitude", t.showAltitude)
                put("showCompass", t.showCompass)
                put("showWeather", t.showWeather)
                put("showAccuracy", t.showAccuracy)
                put("showSpeed", t.showSpeed)
                put("showWatermark", t.showWatermark)
                put("customHeader", t.customHeader)
                put("badgeText", t.badgeText)
            })
        }
        writeTextAtomic(templatesFile, arr.toString())
    }

    // -------- Photos Index --------

    fun loadPhotos(): List<GprsPhotoRecord> {
        val arr = readJsonArray(photosIndexFile)
        val list = mutableListOf<GprsPhotoRecord>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val stampedPath = o.optString("stampedPath")
            if (stampedPath.isBlank() || !File(stampedPath).exists()) continue
            list.add(
                GprsPhotoRecord(
                    id = o.optString("id"),
                    stampedPath = stampedPath,
                    originalPath = o.optString("originalPath").takeIf { it.isNotBlank() && File(it).exists() },
                    fileName = o.optString("fileName"),
                    capturedAtMs = o.optLong("capturedAtMs", System.currentTimeMillis()),
                    latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0),
                    hasGps = o.optBoolean("hasGps", false),
                    altitudeM = if (o.has("altitudeM") && !o.isNull("altitudeM")) o.optDouble("altitudeM") else null,
                    compassDeg = if (o.has("compassDeg") && !o.isNull("compassDeg")) o.optDouble("compassDeg").toFloat() else null,
                    address = o.optString("address", ""),
                    locationName = o.optString("locationName", ""),
                    templateId = o.optString("templateId", "classic_gps_map"),
                    templateName = o.optString("templateName", "Classic GPS Map"),
                    mapType = enumOrDefault(o.optString("mapType"), GprsMapType.NORMAL),
                    weatherSummary = o.optString("weatherSummary", ""),
                    note = o.optString("note", ""),
                    format = enumOrDefault(o.optString("format"), GprsPhotoFormat.JPEG),
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    width = o.optInt("width", 0),
                    height = o.optInt("height", 0),
                    isImported = o.optBoolean("isImported", false),
                    exportedGalleryUri = o.optString("exportedGalleryUri").takeIf { it.isNotBlank() }
                )
            )
        }
        return list.sortedByDescending { it.capturedAtMs }
    }

    fun savePhotos(photos: List<GprsPhotoRecord>) {
        val arr = JSONArray()
        photos.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("stampedPath", p.stampedPath)
                put("originalPath", p.originalPath ?: "")
                put("fileName", p.fileName)
                put("capturedAtMs", p.capturedAtMs)
                put("latitude", p.latitude)
                put("longitude", p.longitude)
                put("hasGps", p.hasGps)
                if (p.altitudeM != null) put("altitudeM", p.altitudeM)
                if (p.compassDeg != null) put("compassDeg", p.compassDeg.toDouble())
                put("address", p.address)
                put("locationName", p.locationName)
                put("templateId", p.templateId)
                put("templateName", p.templateName)
                put("mapType", p.mapType.name)
                put("weatherSummary", p.weatherSummary)
                put("note", p.note)
                put("format", p.format.name)
                put("sizeBytes", p.sizeBytes)
                put("width", p.width)
                put("height", p.height)
                put("isImported", p.isImported)
                put("exportedGalleryUri", p.exportedGalleryUri ?: "")
            })
        }
        writeTextAtomic(photosIndexFile, arr.toString())
    }

    fun deletePhotoFiles(record: GprsPhotoRecord) {
        runCatching { File(record.stampedPath).takeIf { isInsideRoot(it) }?.delete() }
        record.originalPath?.let { path ->
            runCatching { File(path).takeIf { isInsideRoot(it) }?.delete() }
        }
    }

    private fun isInsideRoot(file: File): Boolean = runCatching {
        file.canonicalPath.startsWith(rootDir.canonicalPath)
    }.getOrDefault(false)

    // -------- Location History & Favourites --------

    fun loadHistory(): List<GprsLocationHistoryItem> = loadLocationList(historyFile)
        .sortedByDescending { it.timestampMs }

    fun saveHistory(items: List<GprsLocationHistoryItem>) {
        saveLocationList(historyFile, items.take(200))
    }

    fun loadFavourites(): List<GprsLocationHistoryItem> = loadLocationList(favouritesFile)
        .sortedByDescending { it.timestampMs }

    fun saveFavourites(items: List<GprsLocationHistoryItem>) {
        saveLocationList(favouritesFile, items.take(200))
    }

    private fun loadLocationList(file: File): List<GprsLocationHistoryItem> {
        val arr = readJsonArray(file)
        val list = mutableListOf<GprsLocationHistoryItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            list.add(
                GprsLocationHistoryItem(
                    id = o.optString("id"),
                    latitude = o.optDouble("latitude", 0.0),
                    longitude = o.optDouble("longitude", 0.0),
                    altitudeM = if (o.has("altitudeM") && !o.isNull("altitudeM")) o.optDouble("altitudeM") else null,
                    address = o.optString("address", ""),
                    locationName = o.optString("locationName", ""),
                    timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                    note = o.optString("note", ""),
                    isFavourite = o.optBoolean("isFavourite", false),
                    customLabel = o.optString("customLabel", "")
                )
            )
        }
        return list
    }

    private fun saveLocationList(file: File, items: List<GprsLocationHistoryItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("latitude", item.latitude)
                put("longitude", item.longitude)
                if (item.altitudeM != null) put("altitudeM", item.altitudeM)
                put("address", item.address)
                put("locationName", item.locationName)
                put("timestampMs", item.timestampMs)
                put("note", item.note)
                put("isFavourite", item.isFavourite)
                put("customLabel", item.customLabel)
            })
        }
        writeTextAtomic(file, arr.toString())
    }

    // -------- Photo Saving, EXIF & MediaStore Export --------

    fun saveBitmapInternal(
        bitmap: Bitmap,
        targetDir: File,
        fileName: String,
        format: GprsPhotoFormat,
        quality: Int
    ): File {
        targetDir.mkdirs()
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(targetDir, safeName)
        FileOutputStream(file).use { out ->
            val compressFormat = when (format) {
                GprsPhotoFormat.JPEG -> Bitmap.CompressFormat.JPEG
                GprsPhotoFormat.PNG -> Bitmap.CompressFormat.PNG
                GprsPhotoFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }
            bitmap.compress(compressFormat, quality.coerceIn(55, 100), out)
        }
        return file
    }

    fun writeExifGps(
        file: File,
        hasGps: Boolean,
        latitude: Double,
        longitude: Double,
        altitudeM: Double?,
        timestampMs: Long,
        description: String
    ) {
        if (!file.name.endsWith(".jpg", ignoreCase = true) && !file.name.endsWith(".jpeg", ignoreCase = true)) {
            return
        }
        runCatching {
            val exif = ExifInterface(file.absolutePath)
            val dateFmt = SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US).apply {
                timeZone = TimeZone.getDefault()
            }
            val dateStr = dateFmt.format(Date(timestampMs))
            exif.setAttribute(ExifInterface.TAG_DATETIME, dateStr)
            exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, dateStr)
            if (description.isNotBlank()) {
                exif.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, description.take(240))
            }
            if (hasGps) {
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, decimalToExifDms(latitude))
                exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, if (latitude >= 0) "N" else "S")
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, decimalToExifDms(longitude))
                exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, if (longitude >= 0) "E" else "W")
                if (altitudeM != null) {
                    val altRatio = "${floor(abs(altitudeM) * 100).toLong()}/100"
                    exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE, altRatio)
                    exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF, if (altitudeM >= 0) "0" else "1")
                }
            }
            exif.saveAttributes()
        }
    }

    private fun decimalToExifDms(decimal: Double): String {
        val absolute = abs(decimal)
        val degrees = floor(absolute).toLong()
        val minutesFull = (absolute - degrees) * 60.0
        val minutes = floor(minutesFull).toLong()
        val seconds = floor((minutesFull - minutes) * 60.0 * 10000.0).toLong()
        return "$degrees/1,$minutes/1,$seconds/10000"
    }

    fun exportToDeviceGallery(
        sourceFile: File,
        displayName: String,
        folderName: String,
        format: GprsPhotoFormat,
        isOriginal: Boolean = false
    ): Uri? {
        val safeFolder = sanitizeFolderName(folderName)
        val subFolder = if (isOriginal) "$safeFolder/Originals" else safeFolder
        return runCatching {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/$subFolder"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@runCatching null
            resolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }.getOrNull()
    }

    // -------- Sharing & Location Metadata Export --------

    fun sharePhoto(record: GprsPhotoRecord, coordFormat: GprsCoordFormat) {
        val src = File(record.stampedPath)
        if (!src.exists()) return
        val shareFile = File(shareDir, src.name)
        runCatching { src.copyTo(shareFile, overwrite = true) }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )
        val summary = GprsFormatters.buildShareSummary(
            locationName = record.locationName,
            address = record.address,
            lat = record.latitude,
            lon = record.longitude,
            hasGps = record.hasGps,
            altitudeM = record.altitudeM,
            compassDeg = record.compassDeg,
            weatherSummary = record.weatherSummary,
            timestampMs = record.capturedAtMs,
            coordFormat = coordFormat
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = record.format.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share GPS Photo").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun exportLocationReport(record: GprsPhotoRecord, coordFormat: GprsCoordFormat) {
        val report = JSONObject().apply {
            put("app", "FAZA GPRS")
            put("fileName", record.fileName)
            put("capturedAt", GprsFormatters.formatDateTime(record.capturedAtMs))
            put("capturedAtMs", record.capturedAtMs)
            put("locationName", record.locationName)
            put("address", record.address)
            put("hasGps", record.hasGps)
            put("latitude", record.latitude)
            put("longitude", record.longitude)
            put("formattedCoordinates", GprsFormatters.formatCoordinates(record.latitude, record.longitude, coordFormat))
            if (record.altitudeM != null) put("altitudeMeters", record.altitudeM)
            if (record.compassDeg != null) {
                put("compassDegrees", record.compassDeg.toDouble())
                put("compassDirection", GprsFormatters.compassCardinal(record.compassDeg))
            }
            put("weather", record.weatherSummary)
            put("template", record.templateName)
            put("mapType", record.mapType.label)
            put("note", record.note)
            if (record.hasGps) {
                put("googleMapsUrl", "https://maps.google.com/?q=${record.latitude},${record.longitude}")
            }
        }
        val reportFile = File(shareDir, "${record.fileName.substringBeforeLast('.')}_location.json")
        reportFile.writeText(report.toString(2), Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            reportFile
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FAZA GPRS Location Report")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Export Location Data").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun shareLocationText(title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun openInGoogleMaps(latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label.ifBlank { "FAZA GPRS Location" })
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            if (mapIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mapIntent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
        if (!launched) {
            val webUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, webUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    fun sanitizeFolderName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9 _-]"), "")
        return cleaned.ifBlank { "FAZA GPRS" }.take(32)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T {
        return enumValues<T>().firstOrNull { it.name == name } ?: default
    }
}
