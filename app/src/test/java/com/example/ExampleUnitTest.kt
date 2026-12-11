package com.example

import com.example.data.model.BreakSettings
import com.example.data.model.BreakTriggerMode
import com.example.data.repository.UpdateRepository
import com.example.ui.components.formatDuration
import com.example.ui.player.shouldShowNextVideoOverlay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun oneHourVideoDefaultBreakTriggersAtThirtyMinutes() {
        val settings = BreakSettings(
            enabled = true,
            durationSeconds = 10,
            triggerMode = BreakTriggerMode.VIDEO_PERCENTAGE,
            useCustomTimestamp = false,
            positionPercent = 50
        )
        val oneHourMs = 60L * 60L * 1000L // 01:00:00
        val breakMs = settings.computeBreakTriggerMs(oneHourMs)
        assertEquals(30L * 60L * 1000L, breakMs) // 00:30:00, not 01:00:00
        assertEquals("00:30:00", formatDuration(breakMs!!, alwaysShowHours = true))
        assertEquals("30:00", formatDuration(breakMs))
    }

    @Test
    fun disabledBreakReturnsNull() {
        val settings = BreakSettings(enabled = false)
        assertNull(settings.computeBreakTriggerMs(3_600_000L))
    }

    @Test
    fun customBreakTimestampClampedSafely() {
        val settings = BreakSettings(
            enabled = true,
            triggerMode = BreakTriggerMode.CUSTOM_TIMESTAMP,
            useCustomTimestamp = true,
            customTimestampSeconds = 600
        )
        assertEquals(600_000L, settings.computeBreakTriggerMs(3_600_000L))
    }

    @Test
    fun semanticVersionComparisonWorks() {
        val repo = UpdateRepository()
        assertTrue(repo.compareSemanticVersions("1.2.0", "1.1.0") > 0)
        assertEquals(0, repo.compareSemanticVersions("1.1.0", "1.1.0"))
        assertTrue(repo.compareSemanticVersions("1.0.9", "1.1.0") < 0)
        assertTrue(repo.compareSemanticVersions("v1.0", "v1.0 (BETA)") > 0)
        assertTrue(repo.compareSemanticVersions("v1.0.1", "v1.0 (BETA)") > 0)
        assertTrue(repo.compareSemanticVersions("v1.0 (BETA 2)", "v1.0 (BETA)") > 0)
        assertEquals(0, repo.compareSemanticVersions("v1.0 (BETA)", "v1.0 (BETA)"))
    }

    @Test
    fun nextVideoOverlayOnlyShowsInLastTenMinutes() {
        val oneHourMs = 60L * 60L * 1000L // 01:00:00
        val beforeLastTenMs = (50L * 60L * 1000L) - 1_000L // 00:49:59
        val exactLastTenMs = 50L * 60L * 1000L // 00:50:00
        val nearEndMs = 59L * 60L * 1000L // 00:59:00

        assertFalse(shouldShowNextVideoOverlay(true, true, 0L, oneHourMs))
        assertFalse(shouldShowNextVideoOverlay(true, true, beforeLastTenMs, oneHourMs))
        assertTrue(shouldShowNextVideoOverlay(true, true, exactLastTenMs, oneHourMs))
        assertTrue(shouldShowNextVideoOverlay(true, true, nearEndMs, oneHourMs))
        assertFalse(shouldShowNextVideoOverlay(true, false, exactLastTenMs, oneHourMs))
        assertFalse(shouldShowNextVideoOverlay(false, true, exactLastTenMs, oneHourMs))
        assertFalse(shouldShowNextVideoOverlay(true, true, 0L, 0L))
    }
}
