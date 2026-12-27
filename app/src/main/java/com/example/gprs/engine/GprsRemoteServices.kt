package com.example.gprs.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.location.Address
import android.location.Geocoder
import android.os.Build
import android.util.LruCache
import com.example.gprs.model.GprsMapType
import com.example.gprs.model.GprsSearchResult
import com.example.gprs.model.GprsWeatherData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.tan

class GprsRemoteServices(private val context: Context) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()

    private val tileCacheDir = File(context.cacheDir, "faza_gprs_tiles").apply { mkdirs() }
    private val memoryTiles = LruCache<String, Bitmap>(48)

    private val userAgent = "FAZA-GPRS/1.9 (Android; apk.faza.go)"

    suspend fun fetchMapTile(mapType: GprsMapType, zoom: Int, x: Int, y: Int): Bitmap? =
        withContext(Dispatchers.IO) {
            val z = zoom.coerceIn(1, 18)
            val maxIndex = (1 shl z)
            val wrappedX = ((x % maxIndex) + maxIndex) % maxIndex
            if (y < 0 || y >= maxIndex) return@withContext null

            val key = "${mapType.name}_${z}_${wrappedX}_${y}"
            memoryTiles.get(key)?.let { return@withContext it }

            val diskFile = File(tileCacheDir, "$key.img")
            if (diskFile.exists() && diskFile.length() > 120L) {
                val cached = BitmapFactory.decodeFile(diskFile.absolutePath)
                if (cached != null) {
                    memoryTiles.put(key, cached)
                    return@withContext cached
                }
            }

            val url = when (mapType) {
                GprsMapType.NORMAL -> "https://tile.openstreetmap.org/$z/$wrappedX/$y.png"
                GprsMapType.SATELLITE -> "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/$z/$y/$wrappedX"
                GprsMapType.TERRAIN -> "https://tile.opentopomap.org/$z/$wrappedX/$y.png"
            }

            runCatching {
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                        ?: return@runCatching null
                    runCatching { diskFile.writeBytes(bytes) }
                    memoryTiles.put(key, bmp)
                    bmp
                }
            }.getOrNull()
        }

    suspend fun composeMiniMapBitmap(
        latitude: Double,
        longitude: Double,
        zoom: Int,
        mapType: GprsMapType,
        widthPx: Int,
        heightPx: Int,
        accentColor: Int,
        surfaceColor: Int,
        isDarkSurface: Boolean,
        hasGps: Boolean = true
    ): Bitmap = withContext(Dispatchers.IO) {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(120)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        if (!hasGps) {
            drawOfflineGridBackground(canvas, w, h, accentColor, surfaceColor, isDarkSurface)
            drawPin(canvas, w / 2f, h / 2f, accentColor, w.coerceAtMost(h) * 0.09f)
            return@withContext out
        }

        val z = zoom.coerceIn(3, 18)
        val tileSize = 256.0
        val worldX = lonToTileX(longitude, z) * tileSize
        val worldY = latToTileY(latitude, z) * tileSize

        val centerTileX = floor(worldX / tileSize).toInt()
        val centerTileY = floor(worldY / tileSize).toInt()

        var anyTileDrawn = false
        val scale = (w.coerceAtLeast(h) / 256f).coerceIn(0.85f, 1.85f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        // Pre-fill styled backdrop in case any tile is offline
        drawOfflineGridBackground(canvas, w, h, accentColor, surfaceColor, isDarkSurface)

        for (dy in -1..1) {
            for (dx in -1..1) {
                val tx = centerTileX + dx
                val ty = centerTileY + dy
                val bmp = fetchMapTile(mapType, z, tx, ty) ?: continue
                anyTileDrawn = true
                val left = (w / 2.0) + ((tx * tileSize - worldX) * scale)
                val top = (h / 2.0) + ((ty * tileSize - worldY) * scale)
                val dst = RectF(
                    left.toFloat(),
                    top.toFloat(),
                    (left + tileSize * scale).toFloat(),
                    (top + tileSize * scale).toFloat()
                )
                canvas.drawBitmap(bmp, null, dst, paint)
            }
        }

        if (!anyTileDrawn) {
            // Draw stylized subtle latitude/longitude markers for offline readability
            val txtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isDarkSurface) Color.argb(180, 235, 235, 245) else Color.argb(180, 35, 35, 50)
                textSize = (h * 0.085f).coerceIn(14f, 28f)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                String.format(Locale.US, "%.3f, %.3f", latitude, longitude),
                w / 2f,
                h - txtPaint.textSize * 0.7f,
                txtPaint
            )
        } else if (mapType == GprsMapType.SATELLITE) {
            // Slight dark vignette border for contrast
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.argb(70, 0, 0, 0)
                strokeWidth = 6f
            }
            canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), stroke)
        }

        drawPin(canvas, w / 2f, h / 2f, accentColor, w.coerceAtMost(h) * 0.085f)
        out
    }

    private fun drawOfflineGridBackground(
        canvas: Canvas,
        w: Int,
        h: Int,
        accentColor: Int,
        surfaceColor: Int,
        isDark: Boolean
    ) {
        val bgTop = if (isDark) adjustAlpha(surfaceColor, 255) else Color.rgb(234, 241, 246)
        val bgBot = if (isDark) blendColor(surfaceColor, accentColor, 0.14f) else blendColor(Color.WHITE, accentColor, 0.12f)
        val bgPaint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), bgTop, bgBot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, if (isDark) 52 else 40)
            strokeWidth = 1.5f
        }
        val step = (w.coerceAtMost(h) / 5f).coerceAtLeast(24f)
        var x = step
        while (x < w) {
            canvas.drawLine(x, 0f, x, h.toFloat(), gridPaint)
            x += step
        }
        var y = step
        while (y < h) {
            canvas.drawLine(0f, y, w.toFloat(), y, gridPaint)
            y += step
        }

        val roadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isDark) Color.argb(65, 255, 255, 255) else Color.argb(95, 255, 255, 255)
            strokeWidth = 5f
            style = Paint.Style.STROKE
            pathEffect = DashPathEffect(floatArrayOf(18f, 12f), 0f)
        }
        val path = Path().apply {
            moveTo(0f, h * 0.72f)
            quadTo(w * 0.35f, h * 0.42f, w.toFloat(), h * 0.28f)
        }
        canvas.drawPath(path, roadPaint)
    }

    private fun drawPin(canvas: Canvas, cx: Float, cy: Float, accentColor: Int, radius: Float) {
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustAlpha(accentColor, 68)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 2.2f, haloPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 1.15f, borderPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius * 0.78f, dotPaint)
    }

    suspend fun fetchWeather(latitude: Double, longitude: Double): GprsWeatherData? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = String.format(
                    Locale.US,
                    "https://api.open-meteo.com/v1/forecast?latitude=%.5f&longitude=%.5f&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m",
                    latitude,
                    longitude
                )
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string() ?: return@runCatching null
                    val json = JSONObject(body)
                    val cur = json.optJSONObject("current") ?: return@runCatching null
                    val code = cur.optInt("weather_code", 0)
                    GprsWeatherData(
                        temperatureC = cur.optDouble("temperature_2m", 0.0),
                        windSpeedKmh = cur.optDouble("wind_speed_10m", 0.0),
                        humidityPercent = cur.optInt("relative_humidity_2m", 0),
                        weatherCode = code,
                        conditionLabel = GprsFormatters.weatherCodeToLabel(code),
                        updatedAtMs = System.currentTimeMillis()
                    )
                }
            }.getOrNull()
        }

    suspend fun searchAddress(query: String): List<GprsSearchResult> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext emptyList()
            runCatching {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&limit=8&q=$encoded"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching emptyList()
                    val arr = JSONArray(resp.body?.string() ?: "[]")
                    val results = mutableListOf<GprsSearchResult>()
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val lat = o.optString("lat").toDoubleOrNull() ?: continue
                        val lon = o.optString("lon").toDoubleOrNull() ?: continue
                        val display = o.optString("display_name")
                        val shortName = o.optString("name").ifBlank {
                            display.substringBefore(",").trim()
                        }
                        val country = display.substringAfterLast(",").trim()
                        results.add(
                            GprsSearchResult(
                                displayName = display,
                                shortName = shortName,
                                latitude = lat,
                                longitude = lon,
                                country = country
                            )
                        )
                    }
                    results
                }
            }.getOrDefault(emptyList())
        }

    suspend fun reverseGeocode(latitude: Double, longitude: Double): Triple<String, String, String>? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            val geocoder = Geocoder(context, Locale.getDefault())
            val address: Address? = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        })
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
            }.getOrNull()

            if (address == null) return@withContext null
            val full = (0..address.maxAddressLineIndex)
                .mapNotNull { address.getAddressLine(it) }
                .joinToString(", ")
                .ifBlank {
                    listOfNotNull(address.subLocality, address.locality, address.adminArea, address.countryName)
                        .joinToString(", ")
                }
            val name = listOfNotNull(
                address.featureName?.takeIf { it.length > 2 && !it.all { ch -> ch.isDigit() } },
                address.subLocality,
                address.locality,
                address.adminArea
            ).firstOrNull().orEmpty()
            Triple(name, full, address.countryName.orEmpty())
        }

    fun clearTileCache() {
        memoryTiles.evictAll()
        runCatching { tileCacheDir.listFiles()?.forEach { it.delete() } }
    }

    private fun lonToTileX(lon: Double, zoom: Int): Double {
        return (lon + 180.0) / 360.0 * (1 shl zoom)
    }

    private fun latToTileY(lat: Double, zoom: Int): Double {
        val clamped = lat.coerceIn(-85.05112878, 85.05112878)
        val latRad = Math.toRadians(clamped)
        return (1.0 - asinh(tan(latRad)) / PI) / 2.0 * (1 shl zoom)
    }

    private fun adjustAlpha(color: Int, alpha: Int): Int {
        return Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun blendColor(a: Int, b: Int, ratio: Float): Int {
        val r = (Color.red(a) * (1 - ratio) + Color.red(b) * ratio).toInt()
        val g = (Color.green(a) * (1 - ratio) + Color.green(b) * ratio).toInt()
        val bl = (Color.blue(a) * (1 - ratio) + Color.blue(b) * ratio).toInt()
        return Color.rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), bl.coerceIn(0, 255))
    }
}
