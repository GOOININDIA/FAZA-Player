package com.example

import com.example.statussaver.StatusMediaFilter
import com.example.statussaver.StatusMediaItem
import com.example.statussaver.StatusMediaType
import com.example.statussaver.StatusSaverRepository
import com.example.statussaver.StatusSaverUiState
import com.example.statussaver.StatusSourceTab
import com.example.statussaver.WhatsAppSource
import com.example.statussaver.classifyStatusMediaType
import com.example.statussaver.formatStatusDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusSaverTest {

    @Test
    fun classifyStatusMediaType_filtersHiddenAndClassifiesMedia() {
        assertNull(classifyStatusMediaType(".nomedia", null))
        assertNull(classifyStatusMediaType(".hidden.jpg", "image/jpeg"))
        assertNull(classifyStatusMediaType("notes.txt", "text/plain"))
        assertEquals(StatusMediaType.IMAGE, classifyStatusMediaType("status_01.jpg", null))
        assertEquals(StatusMediaType.IMAGE, classifyStatusMediaType("photo.WEBP", null))
        assertEquals(StatusMediaType.VIDEO, classifyStatusMediaType("clip_123.mp4", null))
        assertEquals(StatusMediaType.VIDEO, classifyStatusMediaType("reel.3gp", "video/3gpp"))
    }

    @Test
    fun formatStatusDuration_formatsSecondsAndMinutes() {
        assertEquals("0:00", formatStatusDuration(0L))
        assertEquals("0:01", formatStatusDuration(500L))
        assertEquals("0:15", formatStatusDuration(15_000L))
        assertEquals("1:05", formatStatusDuration(65_000L))
    }

    @Test
    fun sanitizeFileName_preservesSafeNamesAndAddsFallbackExtension() {
        assertEquals(
            "IMG-2026-WA0001.jpg",
            StatusSaverRepository.sanitizeFileName("IMG-2026-WA0001.jpg", StatusMediaType.IMAGE)
        )
        assertEquals(
            "bad_name_clip.mp4",
            StatusSaverRepository.sanitizeFileName("bad/name:clip", StatusMediaType.VIDEO)
        )
    }

    @Test
    fun uiState_filtersBySourceAndSplitsImagesAndVideos() {
        val waImg = StatusMediaItem(
            id = "1",
            uriString = "content://wa/1.jpg",
            displayName = "1.jpg",
            mimeType = "image/jpeg",
            mediaType = StatusMediaType.IMAGE,
            source = WhatsAppSource.WHATSAPP,
            sizeBytes = 1024L,
            lastModifiedMs = 2000L
        )
        val bizVid = StatusMediaItem(
            id = "2",
            uriString = "content://w4b/2.mp4",
            displayName = "2.mp4",
            mimeType = "video/mp4",
            mediaType = StatusMediaType.VIDEO,
            source = WhatsAppSource.WHATSAPP_BUSINESS,
            sizeBytes = 8192L,
            lastModifiedMs = 3000L,
            durationMs = 15_000L
        )
        val state = StatusSaverUiState(
            items = listOf(bizVid, waImg),
            selectedSourceTab = StatusSourceTab.ALL,
            selectedMediaFilter = StatusMediaFilter.VIDEOS,
            connectedSources = setOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS)
        )

        assertEquals(1, state.imageCountForSource)
        assertEquals(1, state.videoCountForSource)
        assertEquals(listOf(bizVid), state.displayedItems)
        assertTrue(state.hasAnyAccess)

        val waOnly = state.copy(selectedSourceTab = StatusSourceTab.WHATSAPP)
        assertEquals(1, waOnly.imageCountForSource)
        assertEquals(0, waOnly.videoCountForSource)

        val bizOnly = state.copy(selectedSourceTab = StatusSourceTab.WHATSAPP_BUSINESS)
        assertEquals(0, bizOnly.imageCountForSource)
        assertEquals(1, bizOnly.videoCountForSource)
    }

    @Test
    fun whatsAppSources_exposeExactFolderPathsAndSeparateDedupeKeys() {
        assertEquals(
            "Internal Storage/Android/media/com.whatsapp/WhatsApp/Media/.Statuses/",
            WhatsAppSource.WHATSAPP.displayFolderPath
        )
        assertEquals(
            "Internal Storage/Android/media/com.whatsapp.w4b/WhatsApp Business/Media/.Statuses/",
            WhatsAppSource.WHATSAPP_BUSINESS.displayFolderPath
        )

        val waItem = StatusMediaItem(
            id = "wa1",
            uriString = "content://wa/same.jpg",
            displayName = "same.jpg",
            mimeType = "image/jpeg",
            mediaType = StatusMediaType.IMAGE,
            source = WhatsAppSource.WHATSAPP,
            sizeBytes = 2048L,
            lastModifiedMs = 1000L
        )
        val bizItem = waItem.copy(
            id = "biz1",
            uriString = "content://w4b/same.jpg",
            source = WhatsAppSource.WHATSAPP_BUSINESS
        )
        assertTrue(waItem.dedupeKey != bizItem.dedupeKey)
    }

    @Test
    fun uiState_tracksSeparatePermissionStatesPerSource() {
        val state = StatusSaverUiState(
            selectedSource = WhatsAppSource.WHATSAPP_BUSINESS,
            selectedSourceTab = StatusSourceTab.WHATSAPP_BUSINESS,
            connectedSources = setOf(WhatsAppSource.WHATSAPP),
            revokedSources = setOf(WhatsAppSource.WHATSAPP_BUSINESS),
            installedSources = setOf(WhatsAppSource.WHATSAPP, WhatsAppSource.WHATSAPP_BUSINESS)
        )
        assertEquals(
            com.example.statussaver.StatusSourcePermissionState.GRANTED,
            state.permissionStateFor(WhatsAppSource.WHATSAPP)
        )
        assertEquals(
            com.example.statussaver.StatusSourcePermissionState.REVOKED,
            state.permissionStateFor(WhatsAppSource.WHATSAPP_BUSINESS)
        )
        assertTrue(!state.hasAccessForSelectedSource)

        val uninstalledState = StatusSaverUiState(
            selectedSource = WhatsAppSource.WHATSAPP_BUSINESS,
            selectedSourceTab = StatusSourceTab.WHATSAPP_BUSINESS,
            connectedSources = setOf(WhatsAppSource.WHATSAPP),
            installedSources = setOf(WhatsAppSource.WHATSAPP)
        )
        assertEquals(
            com.example.statussaver.StatusSourcePermissionState.APP_NOT_INSTALLED,
            uninstalledState.activeSourcePermissionState
        )

        val missingFolderState = StatusSaverUiState(
            selectedSource = WhatsAppSource.WHATSAPP,
            selectedSourceTab = StatusSourceTab.WHATSAPP,
            missingFolderSources = setOf(WhatsAppSource.WHATSAPP),
            installedSources = setOf(WhatsAppSource.WHATSAPP)
        )
        assertEquals(
            com.example.statussaver.StatusSourcePermissionState.FOLDER_MISSING,
            missingFolderState.activeSourcePermissionState
        )
    }

    @Test
    fun uiState_mergesSavedTabAndAppliesMediaFilters() {
        val recentSavedImg = StatusMediaItem(
            id = "wa_saved",
            uriString = "content://wa/1.jpg",
            displayName = "1.jpg",
            mimeType = "image/jpeg",
            mediaType = StatusMediaType.IMAGE,
            source = WhatsAppSource.WHATSAPP,
            sizeBytes = 1024L,
            lastModifiedMs = 5000L,
            isSaved = true
        )
        val galleryDuplicateImg = recentSavedImg.copy(
            id = "saved_img_1",
            uriString = "content://media/external/images/1",
            source = WhatsAppSource.CUSTOM
        )
        val galleryOnlyVideo = StatusMediaItem(
            id = "saved_vid_2",
            uriString = "content://media/external/video/2",
            displayName = "2.mp4",
            mimeType = "video/mp4",
            mediaType = StatusMediaType.VIDEO,
            source = WhatsAppSource.CUSTOM,
            sizeBytes = 4096L,
            lastModifiedMs = 6000L,
            durationMs = 9000L,
            isSaved = true
        )
        val state = StatusSaverUiState(
            items = listOf(recentSavedImg),
            savedGalleryItems = listOf(galleryOnlyVideo, galleryDuplicateImg),
            selectedMainTab = com.example.statussaver.StatusMainTab.SAVED,
            selectedMediaFilter = StatusMediaFilter.ALL
        )

        assertEquals(2, state.allSavedItems.size)
        assertEquals(2, state.activeFilterAllCount)
        assertEquals(1, state.activeFilterImageCount)
        assertEquals(1, state.activeFilterVideoCount)
        assertEquals(listOf(galleryOnlyVideo), state.copy(selectedMediaFilter = StatusMediaFilter.VIDEOS).displayedSavedItems)
    }
}
