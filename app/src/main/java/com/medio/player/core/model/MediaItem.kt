package com.medio.player.core.model

import android.net.Uri

enum class MediaType {
    VIDEO,
    AUDIO
}

enum class MediaSourceType {
    LOCAL,
    STREAM
}

data class MediaItem(
    val id: Long,
    val uriString: String,
    val title: String,
    val displayName: String,
    val artist: String? = null,
    val album: String? = null,
    val albumId: Long? = null,
    val artistId: Long? = null,
    val trackNumber: Int = 0,
    val year: Int = 0,
    val duration: Long = 0L,
    val size: Long = 0L,
    val dateAdded: Long = 0L,
    val dateModified: Long = 0L,
    val mimeType: String? = null,
    val width: Int = 0,
    val height: Int = 0,
    val bitrate: Int = 0,
    val bucketId: String? = null,
    val bucketDisplayName: String? = null,
    val relativePath: String? = null,
    val mediaType: MediaType,
    val sourceType: MediaSourceType = MediaSourceType.LOCAL
) {
    val uri: Uri
        get() = Uri.parse(uriString)

    val albumArtUri: Uri?
        get() = if (mediaType == MediaType.AUDIO && albumId != null && albumId > 0L) {
            Uri.parse("content://media/external/audio/albumart/$albumId")
        } else {
            null
        }

    val resolutionLabel: String?
        get() = when {
            width >= 3840 || height >= 2160 -> "4K"
            width >= 2560 || height >= 1440 -> "2K"
            width >= 1920 || height >= 1080 -> "1080p"
            width >= 1280 || height >= 720 -> "720p"
            width > 0 && height > 0 -> "${height}p"
            else -> null
        }
}
