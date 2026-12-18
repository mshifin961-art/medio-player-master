package com.medio.player.core.utils

import android.content.Context
import android.net.Uri
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.Locale

object SubtitleSyncUtils {

    private val SRT_TIME_REGEX = Regex("""(\d{2}):(\d{2}):(\d{2}),(\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2}),(\d{3})""")
    private val VTT_TIME_REGEX = Regex("""(\d{2}):(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2})\.(\d{3})""")

    fun applyDelayToSubtitleUri(context: Context, sourceUri: Uri, delayMs: Long, isVtt: Boolean): Uri {
        if (delayMs == 0L) return sourceUri
        val text = runCatching {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                input.readBytes().toString(StandardCharsets.UTF_8)
            }
        }.getOrNull() ?: return sourceUri

        val shifted = shiftSubtitleText(text, delayMs, isVtt)
        return try {
            val dir = File(context.cacheDir, "medio_subtitles")
            if (!dir.exists()) dir.mkdirs()
            val ext = if (isVtt) "vtt" else "srt"
            val outFile = File(dir, "synced_${sourceUri.hashCode()}_$delayMs.$ext")
            outFile.writeText(shifted, StandardCharsets.UTF_8)
            Uri.fromFile(outFile)
        } catch (_: Exception) {
            sourceUri
        }
    }

    fun shiftSubtitleText(text: String, delayMs: Long, isVtt: Boolean): String {
        val regex = if (isVtt) VTT_TIME_REGEX else SRT_TIME_REGEX
        val sep = if (isVtt) "." else ","
        return regex.replace(text) { match ->
            val startMs = toMillis(match.groupValues[1], match.groupValues[2], match.groupValues[3], match.groupValues[4])
            val endMs = toMillis(match.groupValues[5], match.groupValues[6], match.groupValues[7], match.groupValues[8])
            val newStart = (startMs + delayMs).coerceAtLeast(0L)
            val newEnd = (endMs + delayMs).coerceAtLeast(newStart)
            "${formatTimestamp(newStart, sep)} --> ${formatTimestamp(newEnd, sep)}"
        }
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long =
        h.toLong() * 3_600_000L + m.toLong() * 60_000L + s.toLong() * 1_000L + ms.toLong()

    private fun formatTimestamp(totalMs: Long, msSep: String): String {
        val hours = totalMs / 3_600_000L
        val minutes = (totalMs % 3_600_000L) / 60_000L
        val seconds = (totalMs % 60_000L) / 1_000L
        val millis = totalMs % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d%s%03d", hours, minutes, seconds, msSep, millis)
    }
}
