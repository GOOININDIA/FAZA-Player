package com.example.gprs.engine

import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsLocationData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object GprsFormatters {

    fun formatCoordinates(lat: Double, lon: Double, format: GprsCoordFormat): String {
        return when (format) {
            GprsCoordFormat.DECIMAL -> {
                val latDir = if (lat >= 0) "N" else "S"
                val lonDir = if (lon >= 0) "E" else "W"
                String.format(
                    Locale.US,
                    "%.6f° %s, %.6f° %s",
                    abs(lat), latDir, abs(lon), lonDir
                )
            }
            GprsCoordFormat.DMS -> "${toDms(lat, isLat = true)}, ${toDms(lon, isLat = false)}"
        }
    }

    fun formatSingleCoord(value: Double, isLat: Boolean, format: GprsCoordFormat): String {
        val dir = if (isLat) {
            if (value >= 0) "N" else "S"
        } else {
            if (value >= 0) "E" else "W"
        }
        return when (format) {
            GprsCoordFormat.DECIMAL -> String.format(Locale.US, "%.6f° %s", abs(value), dir)
            GprsCoordFormat.DMS -> toDms(value, isLat)
        }
    }

    private fun toDms(decimal: Double, isLat: Boolean): String {
        val absolute = abs(decimal)
        val degrees = floor(absolute).toInt()
        val minutesFull = (absolute - degrees) * 60.0
        val minutes = floor(minutesFull).toInt()
        val seconds = (minutesFull - minutes) * 60.0
        val dir = if (isLat) {
            if (decimal >= 0) "N" else "S"
        } else {
            if (decimal >= 0) "E" else "W"
        }
        return String.format(Locale.US, "%d°%02d'%04.1f\"%s", degrees, minutes, seconds, dir)
    }

    fun compassCardinal(degrees: Float): String {
        val normalized = ((degrees % 360f) + 360f) % 360f
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((normalized + 22.5f) % 360f) / 45f).toInt().coerceIn(0, 7)
        return dirs[index]
    }

    fun formatCompass(degrees: Float?): String {
        if (degrees == null) return "—"
        val norm = ((degrees % 360f) + 360f) % 360f
        return String.format(Locale.US, "%03.0f° %s", norm, compassCardinal(norm))
    }

    fun formatAltitude(altitudeM: Double?): String {
        if (altitudeM == null) return "—"
        return String.format(Locale.US, "%.1f m", altitudeM)
    }

    fun formatAccuracy(accuracyM: Float?): String {
        if (accuracyM == null) return "—"
        return String.format(Locale.US, "±%.0f m", accuracyM)
    }

    fun formatSpeedKmh(speedMps: Float?): String {
        if (speedMps == null) return "0 km/h"
        return String.format(Locale.US, "%.1f km/h", speedMps * 3.6f)
    }

    fun formatDateTime(timestampMs: Long): String {
        val fmt = SimpleDateFormat("dd MMM yyyy • hh:mm:ss a", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun formatDateOnly(timestampMs: Long): String {
        val fmt = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun formatTimeOnly(timestampMs: Long): String {
        val fmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }

    fun formatFileTimestamp(timestampMs: Long): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
        return fmt.format(Date(timestampMs))
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb < 1024.0) {
            String.format(Locale.US, "%.0f KB", kb)
        } else {
            String.format(Locale.US, "%.2f MB", kb / 1024.0)
        }
    }

    fun haversineDistanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun formatDistance(meters: Double): String {
        return if (meters < 1000.0) {
            String.format(Locale.US, "%.0f m", meters)
        } else {
            String.format(Locale.US, "%.2f km", meters / 1000.0)
        }
    }

    fun formatElevationDelta(currentM: Double?, referenceM: Double?): String? {
        if (currentM == null || referenceM == null) return null
        val diff = currentM - referenceM
        val sign = if (diff >= 0) "+" else ""
        return String.format(Locale.US, "%s%.1f m", sign, diff)
    }

    fun weatherCodeToLabel(code: Int): String = when (code) {
        0 -> "Clear Sky"
        1, 2 -> "Partly Cloudy"
        3 -> "Overcast"
        45, 48 -> "Foggy"
        51, 53, 55 -> "Drizzle"
        56, 57 -> "Freezing Drizzle"
        61, 63, 65 -> "Rain"
        66, 67 -> "Freezing Rain"
        71, 73, 75, 77 -> "Snow"
        80, 81, 82 -> "Rain Showers"
        85, 86 -> "Snow Showers"
        95 -> "Thunderstorm"
        96, 99 -> "Heavy Storm"
        else -> "Fair"
    }

    fun locationHeadline(location: GprsLocationData): String {
        return when {
            location.locationName.isNotBlank() -> location.locationName
            location.address.isNotBlank() -> location.address.substringBefore(",").trim()
            location.isAvailable -> "GPS Fix Acquired"
            else -> "Waiting for GPS..."
        }
    }

    fun buildShareSummary(
        locationName: String,
        address: String,
        lat: Double,
        lon: Double,
        hasGps: Boolean,
        altitudeM: Double?,
        compassDeg: Float?,
        weatherSummary: String,
        timestampMs: Long,
        coordFormat: GprsCoordFormat
    ): String {
        return buildString {
            appendLine(locationName.ifBlank { "FAZA GPRS Location" })
            if (address.isNotBlank()) appendLine(address)
            if (hasGps) {
                appendLine("Coordinates: ${formatCoordinates(lat, lon, coordFormat)}")
                appendLine("Map: https://maps.google.com/?q=$lat,$lon")
            }
            if (altitudeM != null) appendLine("Elevation: ${formatAltitude(altitudeM)}")
            if (compassDeg != null) appendLine("Heading: ${formatCompass(compassDeg)}")
            if (weatherSummary.isNotBlank()) appendLine("Weather: $weatherSummary")
            appendLine("Time: ${formatDateTime(timestampMs)}")
        }.trim()
    }
}
