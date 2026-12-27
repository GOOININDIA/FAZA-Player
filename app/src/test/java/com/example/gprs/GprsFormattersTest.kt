package com.example.gprs

import com.example.gprs.engine.GprsFormatters
import com.example.gprs.model.GprsCoordFormat
import com.example.gprs.model.GprsTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GprsFormattersTest {

    @Test
    fun builtInTemplates_hasAllTenRequestedTemplates() {
        val names = GprsTemplate.builtInTemplates.map { it.name }
        assertEquals(10, names.size)
        assertTrue(names.contains("Classic GPS Map"))
        assertTrue(names.contains("Satellite Map"))
        assertTrue(names.contains("Minimal Location"))
        assertTrue(names.contains("Modern GPS Camera"))
        assertTrue(names.contains("Travel Memories"))
        assertTrue(names.contains("Professional Field Report"))
        assertTrue(names.contains("Coordinates Focus"))
        assertTrue(names.contains("Date & Time Stamp"))
        assertTrue(names.contains("Weather & Location"))
        assertTrue(names.contains("Full Information Map"))
    }

    @Test
    fun formatCoordinates_decimalAndDms() {
        val dec = GprsFormatters.formatCoordinates(23.8103, 90.4125, GprsCoordFormat.DECIMAL)
        assertTrue(dec.contains("23.810300° N"))
        assertTrue(dec.contains("90.412500° E"))

        val dms = GprsFormatters.formatCoordinates(23.8103, -90.4125, GprsCoordFormat.DMS)
        assertTrue(dms.contains("23°48'"))
        assertTrue(dms.contains("N"))
        assertTrue(dms.contains("90°24'"))
        assertTrue(dms.contains("W"))
    }

    @Test
    fun compassAndDistance_computeCorrectly() {
        assertEquals("N", GprsFormatters.compassCardinal(359f))
        assertEquals("E", GprsFormatters.compassCardinal(90f))
        assertEquals("SW", GprsFormatters.compassCardinal(225f))

        val dist = GprsFormatters.haversineDistanceMeters(23.8103, 90.4125, 23.8203, 90.4125)
        assertTrue(dist in 1050.0..1180.0)
        assertEquals("1.11 km", GprsFormatters.formatDistance(1112.0))
        assertEquals("+12.5 m", GprsFormatters.formatElevationDelta(102.5, 90.0))
    }
}
