package com.example

import com.example.data.model.PhotosSortOption
import com.example.photos.PhotoAlbum
import com.example.photos.PhotoItem
import com.example.util.PhotoAccessLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotosFeatureTest {

    @Test
    fun photoItemComputesEffectiveDateFromDateTakenOrModified() {
        val camPhoto = PhotoItem(
            id = "1",
            uriString = "content://media/external/images/media/1",
            displayName = "IMG_001.jpg",
            albumId = "cam",
            albumName = "Camera",
            relativePath = "DCIM/Camera",
            sizeBytes = 2048L,
            dateModifiedSeconds = 1_700_000_000L,
            dateTakenSeconds = 1_700_000_500L
        )
        val screenshot = PhotoItem(
            id = "2",
            uriString = "content://media/external/images/media/2",
            displayName = "Screenshot_001.png",
            albumId = "scr",
            albumName = "Screenshots",
            relativePath = "Pictures/Screenshots",
            sizeBytes = 1024L,
            dateModifiedSeconds = 1_699_000_000L,
            dateTakenSeconds = 0L
        )

        assertEquals(1_700_000_500L, camPhoto.effectiveDateSeconds)
        assertEquals(1_699_000_000L, screenshot.effectiveDateSeconds)
    }

    @Test
    fun photoAlbumAggregatesDatesAndTotalSize() {
        val camPhoto = PhotoItem(
            id = "1",
            uriString = "content://media/external/images/media/1",
            displayName = "IMG_001.jpg",
            albumId = "cam",
            albumName = "Camera",
            relativePath = "DCIM/Camera",
            sizeBytes = 2048L,
            dateModifiedSeconds = 1_700_000_000L,
            dateTakenSeconds = 1_700_000_500L
        )
        val olderPhoto = PhotoItem(
            id = "2",
            uriString = "content://media/external/images/media/2",
            displayName = "IMG_000.webp",
            albumId = "cam",
            albumName = "Camera",
            relativePath = "DCIM/Camera",
            sizeBytes = 1024L,
            dateModifiedSeconds = 1_699_000_000L,
            dateTakenSeconds = 0L
        )
        val album = PhotoAlbum(
            id = "cam",
            name = "Camera",
            photos = listOf(camPhoto, olderPhoto),
            relativePath = "DCIM/Camera"
        )

        assertEquals(2, album.photoCount)
        assertEquals(1_700_000_500L, album.latestDateSeconds)
        assertEquals(1_699_000_000L, album.oldestDateSeconds)
        assertEquals(3072L, album.totalSizeBytes)
        assertEquals("DCIM/Camera", album.relativePath)
    }

    @Test
    fun photosSortOptionsIncludeNewestOldestAndFolder() {
        val options = PhotosSortOption.entries
        assertTrue(options.contains(PhotosSortOption.NEWEST))
        assertTrue(options.contains(PhotosSortOption.OLDEST))
        assertTrue(options.contains(PhotosSortOption.FOLDER))
        assertEquals(3, PhotoAccessLevel.entries.size)
    }
}
