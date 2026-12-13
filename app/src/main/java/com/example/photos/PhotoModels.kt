package com.example.photos

data class PhotoItem(
    val id: String,
    val uriString: String,
    val displayName: String,
    val albumId: String,
    val albumName: String,
    val sizeBytes: Long = 0L,
    val dateModifiedSeconds: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val mimeType: String = "image/*",
    val isPickedPhoto: Boolean = false
)

data class PhotoAlbum(
    val id: String,
    val name: String,
    val photos: List<PhotoItem>,
    val isSafFolder: Boolean = false,
    val safTreeUri: String? = null
) {
    val photoCount: Int get() = photos.size
    val coverUri: String? get() = photos.firstOrNull()?.uriString
}
