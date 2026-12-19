package com.medio.player.player

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.os.Build
import androidx.media3.common.MimeTypes
import androidx.media3.decoder.ffmpeg.FfmpegLibrary

enum class HevcDecodingMode {
    NON_HEVC,
    HARDWARE_FIRST,
    SOFTWARE_FALLBACK,
    UNSUPPORTED
}

data class HevcHardwareCapability(
    val hasHardwareDecoder: Boolean = false,
    val hardwareDecoderName: String? = null,
    val maxWidth: Int = 0,
    val maxHeight: Int = 0,
    val supportsMainProfile: Boolean = false,
    val supportsMain10Profile: Boolean = false,
    val hasPlatformSoftwareDecoder: Boolean = false,
    val platformSoftwareDecoderName: String? = null
) {
    fun supportsVideo(width: Int, height: Int, is10Bit: Boolean): Boolean {
        if (!hasHardwareDecoder) return false
        if (is10Bit && !supportsMain10Profile) return false
        if (width > 0 && maxWidth > 0 && width > maxWidth) return false
        if (height > 0 && maxHeight > 0 && height > maxHeight) return false
        return true
    }
}

data class HevcSoftwareSupport(
    val ffmpegAvailable: Boolean = false,
    val ffmpegSupportsHevc: Boolean = false,
    val hasPlatformSoftwareDecoder: Boolean = false
) {
    val hasAnySoftwareHevc: Boolean
        get() = (ffmpegAvailable && ffmpegSupportsHevc) || hasPlatformSoftwareDecoder
}

data class DeviceMemoryProfile(
    val totalRamMb: Long = 4096L,
    val isLowRamDevice: Boolean = false
) {
    val useConservativeBuffering: Boolean
        get() = isLowRamDevice || totalRamMb in 1L..2560L
}

data class HevcDecision(
    val mode: HevcDecodingMode,
    val preferSoftwareVideo: Boolean,
    val useConservativeBuffering: Boolean,
    val lowRamWarning: Boolean = false,
    val statusLabel: String,
    val warningMessage: String? = null
)

data class VideoDecoderDiagnostics(
    val videoCodec: String = "Unknown",
    val activeDecoderName: String = "Detecting...",
    val isHardwareAccelerated: Boolean? = null,
    val fallbackStatus: String = "Standard",
    val resolution: String? = null,
    val warningMessage: String? = null
)

object HevcDecoderPolicy {

    fun isHevcMimeType(mimeType: String?): Boolean {
        if (mimeType.isNullOrBlank()) return false
        val normalized = mimeType.lowercase()
        return normalized == MimeTypes.VIDEO_H265.lowercase() ||
            normalized.contains("hevc") ||
            normalized.contains("h265") ||
            normalized.contains("hvc1") ||
            normalized.contains("hev1")
    }

    fun isSoftwareDecoderName(decoderName: String?): Boolean {
        if (decoderName.isNullOrBlank()) return false
        val lower = decoderName.lowercase()
        return lower.startsWith("omx.google.") ||
            lower.startsWith("c2.android.") ||
            lower.contains("ffmpeg") ||
            lower.contains(".sw.") ||
            lower.contains("software")
    }

    fun decide(
        mimeType: String?,
        width: Int,
        height: Int,
        is10Bit: Boolean,
        hardware: HevcHardwareCapability,
        software: HevcSoftwareSupport,
        memory: DeviceMemoryProfile,
        hardwareFailedPreviously: Boolean = false,
        softwareFailedPreviously: Boolean = false
    ): HevcDecision {
        val conservativeBuffer = memory.useConservativeBuffering

        if (!isHevcMimeType(mimeType)) {
            return HevcDecision(
                mode = HevcDecodingMode.NON_HEVC,
                preferSoftwareVideo = false,
                useConservativeBuffering = conservativeBuffer,
                statusLabel = "Standard"
            )
        }

        if (!hardwareFailedPreviously && hardware.supportsVideo(width, height, is10Bit)) {
            return HevcDecision(
                mode = HevcDecodingMode.HARDWARE_FIRST,
                preferSoftwareVideo = false,
                useConservativeBuffering = conservativeBuffer,
                statusLabel = "Hardware Active"
            )
        }

        // Hardware unavailable, incompatible (e.g. 10-bit or resolution), or failed at runtime.
        if (softwareFailedPreviously || !software.hasAnySoftwareHevc) {
            val reason = when {
                softwareFailedPreviously -> "Software HEVC fallback failed to initialize."
                else -> "No compatible hardware or software HEVC decoder is available for this video."
            }
            return HevcDecision(
                mode = HevcDecodingMode.UNSUPPORTED,
                preferSoftwareVideo = false,
                useConservativeBuffering = conservativeBuffer,
                statusLabel = "Unsupported Profile / Decoder",
                warningMessage = reason
            )
        }

        val isHeavyForLowRam = conservativeBuffer &&
            (width >= 3840 || height >= 2160 || (is10Bit && height >= 1080))

        val fallbackReason = when {
            hardwareFailedPreviously -> "Software Fallback (Hardware decoder failed)"
            !hardware.hasHardwareDecoder -> "Software Fallback (No hardware HEVC decoder)"
            is10Bit && !hardware.supportsMain10Profile -> "Software Fallback (10-bit HEVC unsupported in hardware)"
            else -> "Software Fallback (Resolution exceeds hardware limits)"
        }

        val warning = if (isHeavyForLowRam) {
            "Low-RAM device (≤2 GB): software decoding high-resolution/10-bit HEVC may drop frames."
        } else {
            null
        }

        return HevcDecision(
            mode = HevcDecodingMode.SOFTWARE_FALLBACK,
            preferSoftwareVideo = true,
            useConservativeBuffering = conservativeBuffer,
            lowRamWarning = isHeavyForLowRam,
            statusLabel = fallbackReason,
            warningMessage = warning
        )
    }

    fun inspectHardwareCapability(): HevcHardwareCapability {
        var hwName: String? = null
        var maxW = 0
        var maxH = 0
        var mainSupported = false
        var main10Supported = false
        var swName: String? = null

        val codecs = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }
            .getOrDefault(emptyArray())

        for (info in codecs) {
            if (info.isEncoder) continue
            val supportsHevc = info.supportedTypes.any { it.equals(MimeTypes.VIDEO_H265, ignoreCase = true) }
            if (!supportsHevc) continue

            val isSw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                info.isSoftwareOnly
            } else {
                isSoftwareDecoderName(info.name)
            }

            if (isSw) {
                if (swName == null) swName = info.name
                continue
            }

            if (hwName == null) hwName = info.name
            val caps = runCatching { info.getCapabilitiesForType(MimeTypes.VIDEO_H265) }.getOrNull() ?: continue
            caps.videoCapabilities?.let { vc ->
                maxW = maxOf(maxW, vc.supportedWidths.upper)
                maxH = maxOf(maxH, vc.supportedHeights.upper)
            }
            for (pl in caps.profileLevels) {
                when (pl.profile) {
                    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain -> mainSupported = true
                    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10,
                    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10,
                    MediaCodecInfo.CodecProfileLevel.HEVCProfileMain10HDR10Plus -> {
                        mainSupported = true
                        main10Supported = true
                    }
                }
            }
        }

        return HevcHardwareCapability(
            hasHardwareDecoder = hwName != null,
            hardwareDecoderName = hwName,
            maxWidth = maxW,
            maxHeight = maxH,
            supportsMainProfile = mainSupported,
            supportsMain10Profile = main10Supported,
            hasPlatformSoftwareDecoder = swName != null,
            platformSoftwareDecoderName = swName
        )
    }

    fun inspectSoftwareSupport(hardware: HevcHardwareCapability): HevcSoftwareSupport {
        val ffmpegAvail = runCatching { FfmpegLibrary.isAvailable() }.getOrDefault(false)
        val ffmpegHevc = if (ffmpegAvail) {
            runCatching { FfmpegLibrary.supportsFormat(MimeTypes.VIDEO_H265) }.getOrDefault(false)
        } else {
            false
        }
        return HevcSoftwareSupport(
            ffmpegAvailable = ffmpegAvail,
            ffmpegSupportsHevc = ffmpegHevc,
            hasPlatformSoftwareDecoder = hardware.hasPlatformSoftwareDecoder
        )
    }

    fun inspectMemoryProfile(context: Context): DeviceMemoryProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return DeviceMemoryProfile()
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        return DeviceMemoryProfile(
            totalRamMb = totalMb,
            isLowRamDevice = am.isLowRamDevice || totalMb <= 2560L
        )
    }
}
