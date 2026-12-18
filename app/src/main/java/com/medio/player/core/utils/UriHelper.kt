package com.medio.player.core.utils

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

object UriHelper {

    private val VIDEO_EXTENSIONS = setOf(
        ".mp4", ".mkv", ".webm", ".avi", ".mov", ".m4v", ".3gp", ".ts", ".m2ts", ".flv", ".wmv"
    )

    fun takePersistableUriPermission(context: Context, uri: Uri) {
        if (uri.scheme != "content") return
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        } catch (_: SecurityException) {
        } catch (_: Exception) {
        }
    }

    fun resolveDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() } ?: "External Media"
    }

    fun isVideoUri(context: Context, uri: Uri, intentMimeType: String?): Boolean {
        val resolvedMime = intentMimeType?.lowercase()
            ?: runCatching { context.contentResolver.getType(uri)?.lowercase() }.getOrNull()
        if (resolvedMime?.startsWith("video/") == true) return true
        if (resolvedMime?.startsWith("audio/") == true) return false

        val name = resolveDisplayName(context, uri).lowercase()
        return VIDEO_EXTENSIONS.any { name.endsWith(it) }
    }

    suspend fun copyUriToCache(context: Context, uri: Uri): Uri = withContext(Dispatchers.IO) {
        if (uri.scheme != "content") return@withContext uri

        val cacheDir = File(context.cacheDir, "shared_media")
        if (!cacheDir.exists()) cacheDir.mkdirs()

        val cutoff = System.currentTimeMillis() - 24 * 60 * 60 * 1000L
        cacheDir.listFiles()?.forEach { file ->
            if (file.lastModified() < cutoff) {
                runCatching { file.delete() }
            }
        }

        val displayName = resolveDisplayName(context, uri)
        val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)
        val targetFile = File(cacheDir, "${System.currentTimeMillis()}_$safeName")

        context.contentResolver.openInputStream(uri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output, bufferSize = 256 * 1024)
            }
        } ?: throw IOException("Unable to open input stream for $uri")

        Uri.fromFile(targetFile)
    }
}
