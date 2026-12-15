package com.example.photos

data class PhotoItem(
    val id: String,
    val uriString: String,
    val displayName: String,
    val albumId: String,
    val albumName: String,
    val relativePath: String = "",
    val sizeBytes: Long = 0L,
    val dateModifiedSeconds: Long = 0L,
    val dateTakenSeconds: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "image/*",
    val isPickedPhoto: Boolean = false
) {
    val effectiveDateSeconds: Long
        get() = when {
            dateTakenSeconds > 0L -> dateTakenSeconds
            dateModifiedSeconds > 0L -> dateModifiedSeconds
            else -> 0L
        }
}

data class PhotoAlbum(
    val id: String,
    val name: String,
    val photos: List<PhotoItem>,
    val relativePath: String = "",
    val isSafFolder: Boolean = false,
    val safTreeUri: String? = null
) {
    val photoCount: Int get() = photos.size
    val coverUri: String? get() = photos.firstOrNull()?.uriString
    val latestDateSeconds: Long get() = photos.maxOfOrNull { it.effectiveDateSeconds } ?: 0L
    val oldestDateSeconds: Long get() = photos.minOfOrNull { if (it.effectiveDateSeconds > 0L) it.effectiveDateSeconds else Long.MAX_VALUE }
        ?.takeIf { it != Long.MAX_VALUE } ?: 0L
    val totalSizeBytes: Long get() = photos.sumOf { it.sizeBytes }
}
