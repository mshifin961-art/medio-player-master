package com.medio.player.player

import android.content.Context
import android.util.Log
import androidx.media3.common.MimeTypes
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector

/**
 * RenderersFactory for MEDIO Player V2 that:
 * - Prefers hardware MediaCodec decoding by default (EXTENSION_RENDERER_MODE_ON),
 *   allowing FFmpeg to handle unsupported audio formats (AC-3, E-AC-3, DTS, TrueHD)
 *   and serve as a fallback.
 * - Switches to software-first video decoding when [preferSoftwareVideo] is enabled
 *   (e.g., when hardware HEVC is unavailable, unsupported for 10-bit/profile, or fails).
 */
class MedioRenderersFactory(
    context: Context,
    private val preferSoftwareVideo: Boolean = false
) : DefaultRenderersFactory(context) {

    init {
        setEnableDecoderFallback(true)
        setExtensionRendererMode(
            if (preferSoftwareVideo) EXTENSION_RENDERER_MODE_PREFER
            else EXTENSION_RENDERER_MODE_ON
        )
        if (preferSoftwareVideo) {
            setMediaCodecSelector(SoftwarePreferredHevcSelector)
        }
        logFfmpegCapabilities()
    }

    private fun logFfmpegCapabilities() {
        val available = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)
        if (!available) {
            Log.w(TAG, "FFmpeg native library not available; using platform codecs.")
            return
        }
        val version = runCatching { FfmpegLibrary.getVersion() }.getOrNull()
        val ac3 = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_AC3) }.getOrDefault(false)
        val eac3 = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_E_AC3) }.getOrDefault(false)
        val dts = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_DTS) }.getOrDefault(false)
        val trueHd = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.AUDIO_TRUEHD) }.getOrDefault(false)
        val hevc = runCatching { FfmpegLibrary.supportsFormat(MimeTypes.VIDEO_H265) }.getOrDefault(false)
        Log.i(
            TAG,
            "FFmpeg ready (version=$version, preferSwVideo=$preferSoftwareVideo) | " +
                "AC3=$ac3, E-AC3=$eac3, DTS=$dts, TrueHD=$trueHd, HEVC=$hevc"
        )
    }

    private object SoftwarePreferredHevcSelector : MediaCodecSelector {
        override fun getDecoderInfos(
            mimeType: String,
            requiresSecureDecoder: Boolean,
            requiresTunnelingDecoder: Boolean
        ): List<MediaCodecInfo> {
            val base = MediaCodecSelector.DEFAULT.getDecoderInfos(
                mimeType,
                requiresSecureDecoder,
                requiresTunnelingDecoder
            )
            if (!HevcDecoderPolicy.isHevcMimeType(mimeType)) return base
            val softwareFirst = base.sortedByDescending { info ->
                info.softwareOnly || HevcDecoderPolicy.isSoftwareDecoderName(info.name)
            }
            return softwareFirst
        }
    }

    companion object {
        private const val TAG = "MedioFFmpeg"
    }
}
