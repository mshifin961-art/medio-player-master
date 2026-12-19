package com.medio.player.core.stream

import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object M3uPlaylistParser {

    fun parse(content: String): List<M3uChannel> {
        if (content.isBlank()) return emptyList()
        val channels = mutableListOf<M3uChannel>()
        var pendingName: String? = null
        var pendingGroup: String? = null
        var pendingLogo: String? = null
        var pendingTvgId: String? = null
        var pendingUserAgent: String? = null
        var pendingReferer: String? = null

        content.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#EXTM3U")) return@forEach

            if (line.startsWith("#EXTINF:", ignoreCase = true)) {
                val metadata = line.substringAfter(':')
                pendingName = metadata.substringAfterLast(',', "Unnamed Channel").trim()
                    .ifEmpty { "Unnamed Channel" }
                pendingGroup = attribute(metadata, "group-title")
                pendingLogo = attribute(metadata, "tvg-logo")
                pendingTvgId = attribute(metadata, "tvg-id")
                return@forEach
            }

            if (line.startsWith("#EXTVLCOPT:", ignoreCase = true)) {
                val opt = line.substringAfter(':')
                when {
                    opt.startsWith("http-user-agent=", ignoreCase = true) ->
                        pendingUserAgent = opt.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                    opt.startsWith("http-referrer=", ignoreCase = true) ->
                        pendingReferer = opt.substringAfter('=').trim().takeIf { it.isNotEmpty() }
                }
                return@forEach
            }

            if (line.startsWith("#")) return@forEach

            if (StreamUrlAnalyzer.analyze(line) != StreamType.INVALID) {
                channels += M3uChannel(
                    name = pendingName ?: line.substringAfterLast('/').substringBefore('?').ifBlank { "Stream" },
                    streamUrl = line,
                    group = pendingGroup,
                    logoUrl = pendingLogo,
                    tvgId = pendingTvgId,
                    userAgent = pendingUserAgent,
                    referer = pendingReferer
                )
            }

            pendingName = null
            pendingGroup = null
            pendingLogo = null
            pendingTvgId = null
            pendingUserAgent = null
            pendingReferer = null
        }

        return channels
    }

    fun downloadAndParse(
        playlistUrl: String,
        headers: Map<String, String> = emptyMap()
    ): List<M3uChannel> {
        val streamType = StreamUrlAnalyzer.analyze(playlistUrl)
        if (streamType == StreamType.INVALID || streamType == StreamType.RTSP) {
            throw IllegalArgumentException("Unsupported or invalid playlist URL.")
        }

        val connection = URL(playlistUrl).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty("User-Agent", headers["User-Agent"] ?: "MEDIO-Player/2.0")
            headers.forEach { (key, value) ->
                if (!key.equals("User-Agent", ignoreCase = true) && value.isNotBlank()) {
                    connection.setRequestProperty(key, value)
                }
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Playlist request failed (HTTP $code)")
            }

            BufferedReader(InputStreamReader(connection.inputStream, Charsets.UTF_8)).use { reader ->
                parse(reader.readText())
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun attribute(metadata: String, name: String): String? {
        val regex = Regex("(?:^|\\s)$name=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
        return regex.find(metadata)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
    }
}
