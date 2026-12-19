package com.medio.player.core.stream

enum class StreamType(val label: String) {
    HLS("HLS (.m3u8)"),
    DASH("MPEG-DASH (.mpd)"),
    RTSP("RTSP"),
    M3U_PLAYLIST("M3U Playlist"),
    DIRECT("Direct Media"),
    HTTP_STREAM("HTTP(S) Stream"),
    INVALID("Invalid URL")
}

data class M3uChannel(
    val name: String,
    val streamUrl: String,
    val group: String? = null,
    val logoUrl: String? = null,
    val tvgId: String? = null,
    val userAgent: String? = null,
    val referer: String? = null
)

data class SavedStream(
    val url: String,
    val title: String,
    val streamType: StreamType,
    val userAgent: String = "",
    val referer: String = "",
    val timestampMs: Long = System.currentTimeMillis()
)
