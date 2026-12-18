package com.medio.player.core.utils

import android.content.Context
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

object SubtitleEncodingUtils {

    private const val MAX_SUBTITLE_BYTES = 32 * 1024 * 1024

    fun normalizeToUtf8(context: Context, uri: Uri, displayName: String): Uri {
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                readUpToLimit(input, MAX_SUBTITLE_BYTES)
            }
        } catch (_: Exception) {
            null
        } ?: return uri

        if (bytes.isEmpty()) return uri
        if (isValidUtf8(bytes) && !hasUnicodeBom(bytes)) return uri

        val decoded = decode(bytes) ?: return uri
        val utf8Bytes = decoded.toByteArray(StandardCharsets.UTF_8)

        return try {
            val cacheDir = File(context.cacheDir, "medio_subtitles")
            if (!cacheDir.exists()) cacheDir.mkdirs()

            val hash = sha256(bytes)
            val safeName = displayName
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
                .take(80)
                .ifBlank { "subtitle.srt" }
            val normalizedFile = File(cacheDir, "${hash}_$safeName")

            if (!normalizedFile.exists() || normalizedFile.length() != utf8Bytes.size.toLong()) {
                FileOutputStream(normalizedFile).use { it.write(utf8Bytes) }
            }
            Uri.fromFile(normalizedFile)
        } catch (_: Exception) {
            uri
        }
    }

    private fun decode(bytes: ByteArray): String? {
        val charset = detectCharset(bytes) ?: return null
        val payload = stripBom(bytes, charset)
        return try {
            charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(payload))
                .toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun detectCharset(bytes: ByteArray): Charset? {
        when {
            startsWith(bytes, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) -> return StandardCharsets.UTF_8
            startsWith(bytes, byteArrayOf(0xFF.toByte(), 0xFE.toByte())) -> return StandardCharsets.UTF_16LE
            startsWith(bytes, byteArrayOf(0xFE.toByte(), 0xFF.toByte())) -> return StandardCharsets.UTF_16BE
        }
        if (isValidUtf8(bytes)) return StandardCharsets.UTF_8

        val candidates = listOf(
            "windows-1256", "windows-1251", "windows-1255", "windows-1253",
            "windows-1254", "windows-1252", "windows-1250", "ISO-8859-1",
            "ISO-8859-6", "KOI8-R", "Shift_JIS", "EUC-KR", "GB18030", "Big5"
        )
        return candidates
            .mapNotNull { runCatching { Charset.forName(it) }.getOrNull() }
            .maxByOrNull { decodingScore(bytes, it) }
    }

    private fun decodingScore(bytes: ByteArray, charset: Charset): Int {
        return try {
            val text = charset.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes))
                .toString()
            var score = 0
            for (ch in text) {
                when {
                    ch == '\uFFFD' -> score -= 100
                    ch.isISOControl() && ch != '\n' && ch != '\r' && ch != '\t' -> score -= 5
                    ch in '\u0600'..'\u06FF' -> score += 5
                    ch in '\u0400'..'\u04FF' -> score += 4
                    Character.isLetterOrDigit(ch) -> score += 1
                }
            }
            score
        } catch (_: Exception) {
            Int.MIN_VALUE
        }
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean = try {
        StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
        true
    } catch (_: Exception) {
        false
    }

    private fun hasUnicodeBom(bytes: ByteArray): Boolean =
        startsWith(bytes, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) ||
            startsWith(bytes, byteArrayOf(0xFF.toByte(), 0xFE.toByte())) ||
            startsWith(bytes, byteArrayOf(0xFE.toByte(), 0xFF.toByte()))

    private fun stripBom(bytes: ByteArray, charset: Charset): ByteArray {
        val skip = when {
            charset == StandardCharsets.UTF_8 && startsWith(bytes, byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())) -> 3
            charset == StandardCharsets.UTF_16LE && startsWith(bytes, byteArrayOf(0xFF.toByte(), 0xFE.toByte())) -> 2
            charset == StandardCharsets.UTF_16BE && startsWith(bytes, byteArrayOf(0xFE.toByte(), 0xFF.toByte())) -> 2
            else -> 0
        }
        return if (skip == 0) bytes else bytes.copyOfRange(skip, bytes.size)
    }

    private fun startsWith(bytes: ByteArray, prefix: ByteArray): Boolean {
        if (bytes.size < prefix.size) return false
        return prefix.indices.all { bytes[it] == prefix[it] }
    }

    private fun readUpToLimit(input: InputStream, maxBytes: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxBytes) return ByteArray(0)
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
