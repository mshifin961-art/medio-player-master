package com.medio.player.core.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.charset.StandardCharsets

data class LyricLine(
    val timestampMs: Long,
    val text: String
)

object LrcParser {

    private val TIME_TAG_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{2,3}))?]""")

    fun parse(rawText: String): List<LyricLine> {
        if (rawText.isBlank()) return emptyList()
        val result = mutableListOf<LyricLine>()
        val lines = rawText.lines()

        for (line in lines) {
            val matches = TIME_TAG_REGEX.findAll(line).toList()
            if (matches.isEmpty()) continue
            val cleanText = TIME_TAG_REGEX.replace(line, "").trim()
            if (cleanText.isEmpty()) continue

            for (match in matches) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val millis = when (fracRaw.length) {
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val totalMs = min * 60_000L + sec * 1_000L + millis
                result.add(LyricLine(totalMs, cleanText))
            }
        }

        if (result.isNotEmpty()) {
            return result.sortedBy { it.timestampMs }
        }

        return lines
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[") }
            .mapIndexed { idx, text -> LyricLine(idx.toLong() * -1L - 1L, text) }
    }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty() || lines.first().timestampMs < 0L) return -1
        var active = -1
        for (i in lines.indices) {
            if (lines[i].timestampMs <= positionMs) active = i else break
        }
        return active
    }

    fun loadFromUri(context: Context, uri: Uri): List<LyricLine> {
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(StandardCharsets.UTF_8)
            }
        }.getOrNull() ?: return emptyList()
        return parse(text)
    }

    fun findSiblingLrc(trackUri: Uri): List<LyricLine> {
        if (trackUri.scheme != "file") return emptyList()
        val path = trackUri.path ?: return emptyList()
        val dotIdx = path.lastIndexOf('.')
        val lrcPath = if (dotIdx > 0) path.substring(0, dotIdx) + ".lrc" else "$path.lrc"
        val file = File(lrcPath)
        if (!file.exists() || !file.canRead()) return emptyList()
        return runCatching { parse(file.readText(StandardCharsets.UTF_8)) }.getOrDefault(emptyList())
    }
}
