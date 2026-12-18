package com.medio.player.core.model

data class MediaFolder(
    val bucketId: String,
    val bucketDisplayName: String,
    val relativePath: String? = null,
    val mediaCount: Int,
    val totalDurationMs: Long = 0L,
    val firstItemUri: String? = null,
    val mediaType: MediaType,
    val isHidden: Boolean = false
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val songCount: Int,
    val artworkUri: String?
)

data class Artist(
    val id: Long,
    val name: String,
    val albumCount: Int,
    val songCount: Int
)

data class Playlist(
    val id: Long = 0L,
    val name: String,
    val itemCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class PlaybackHistory(
    val uriString: String,
    val title: String,
    val artist: String? = null,
    val mediaType: MediaType,
    val lastPositionMs: Long,
    val durationMs: Long,
    val lastPlayedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (lastPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}
