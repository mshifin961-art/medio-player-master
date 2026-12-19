package com.medio.player.core.stream

import androidx.media3.common.MimeTypes
import java.net.URI

object StreamUrlAnalyzer {

    private val directMediaExtensions = setOf(
        ".mp4", ".m4v", ".webm", ".mkv", ".avi", ".mov",
        ".wmv", ".flv", ".3gp", ".ts", ".m2ts", ".mts",
        ".mpeg", ".mpg", ".vob", ".ogv", ".mp3", ".aac", ".flac", ".ogg"
    )

    fun analyze(input: String): StreamType {
        val url = input.trim()
        if (url.isEmpty()) return StreamType.INVALID

        val uri = try {
            URI(url)
        } catch (_: Exception) {
            return StreamType.INVALID
        }

        val scheme = uri.scheme?.lowercase() ?: return StreamType.INVALID
        val host = uri.host
        if (host.isNullOrBlank() && !url.contains("://")) return StreamType.INVALID
        val path = uri.path?.lowercase() ?: ""

        return when {
            scheme == "rtsp" || scheme == "rtsps" -> {
                if (host.isNullOrBlank()) StreamType.INVALID else StreamType.RTSP
            }
            scheme != "http" && scheme != "https" -> StreamType.INVALID
            host.isNullOrBlank() -> StreamType.INVALID
            path.endsWith(".m3u8") -> StreamType.HLS
            path.endsWith(".m3u") -> StreamType.M3U_PLAYLIST
            path.endsWith(".mpd") -> StreamType.DASH
            directMediaExtensions.any { path.endsWith(it) } -> StreamType.DIRECT
            else -> StreamType.HTTP_STREAM
        }
    }

    fun isNetworkStream(url: String): Boolean {
        val scheme = runCatching { URI(url.trim()).scheme?.lowercase() }.getOrNull() ?: return false
        return scheme == "http" || scheme == "https" || scheme == "rtsp" || scheme == "rtsps"
    }

    fun mimeTypeFor(streamType: StreamType): String? = when (streamType) {
        StreamType.HLS -> MimeTypes.APPLICATION_M3U8
        StreamType.DASH -> MimeTypes.APPLICATION_MPD
        StreamType.RTSP -> MimeTypes.APPLICATION_RTSP
        else -> null
    }

    fun buildHeaders(userAgent: String?, referer: String?): Map<String, String> {
        val headers = LinkedHashMap<String, String>()
        userAgent?.trim()?.takeIf { it.isNotEmpty() }?.let { headers["User-Agent"] = it }
        referer?.trim()?.takeIf { it.isNotEmpty() }?.let { headers["Referer"] = it }
        return headers
    }
}
