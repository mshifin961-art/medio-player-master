package com.medio.player.player

import android.content.Context
import android.util.Log
import androidx.media3.common.MimeTypes
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultRenderersFactory

class MedioRenderersFactory(context: Context) : DefaultRenderersFactory(context) {

    init {
        setEnableDecoderFallback(true)
        setExtensionRendererMode(EXTENSION_RENDERER_MODE_PREFER)
        logFfmpegCapabilities()
    }

    private fun logFfmpegCapabilities() {
        val available = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)
        if (!available) {
            Log.w(TAG, "FFmpeg native library not available; falling back to platform codecs.")
            return
        }
        val version = runCatching { FfmpegLibrary.getVersion() }.getOrNull()
        val ac3 = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_AC3) }.getOrDefault(false)
        val eac3 = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3) }.getOrDefault(false)
        val dts = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_DTS) }.getOrDefault(false)
        val trueHd = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_TRUEHD) }.getOrDefault(false)
        Log.i(TAG, "FFmpeg ready (version=$version) | AC3=$ac3, E-AC3=$eac3, DTS=$dts, TrueHD=$trueHd")
    }

    companion object {
        private const val TAG = "MedioFFmpeg"
    }
}
