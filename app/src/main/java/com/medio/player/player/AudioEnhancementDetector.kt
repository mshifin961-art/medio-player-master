package com.medio.player.player

import android.content.Context
import android.media.AudioManager
import android.media.Spatializer
import android.media.audiofx.AudioEffect
import android.os.Build

enum class AudioEnhancementStatus(val label: String) {
    AVAILABLE("Device Audio Enhancement Available"),
    SYSTEM_MANAGED("System-managed audio processing"),
    NOT_AVAILABLE("Not available on this device")
}

/**
 * Read-only detector for device-level audio enhancement / spatial audio / OEM Dolby Atmos
 * availability. Never creates, overrides, or force-enables vendor audio effects.
 */
object AudioEnhancementDetector {

    private val SPATIAL_KEYWORDS = listOf(
        "dolby",
        "atmos",
        "dax",
        "spatial",
        "dts",
        "dirac",
        "surround"
    )

    fun detect(context: Context): AudioEnhancementStatus {
        val spatializerActive = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S_V2) {
            runCatching {
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val spatializer = audioManager?.spatializer
                spatializer != null &&
                    spatializer.immersiveAudioLevel != Spatializer.SPATIALIZER_IMMERSIVE_LEVEL_NONE &&
                    spatializer.isAvailable
            }.getOrDefault(false)
        } else {
            false
        }

        val effectNames = runCatching {
            AudioEffect.queryEffects()
                ?.mapNotNull { descriptor ->
                    listOfNotNull(descriptor.name, descriptor.implementor)
                        .joinToString(" ")
                        .takeIf { it.isNotBlank() }
                }
                .orEmpty()
        }.getOrDefault(emptyList())

        return classify(
            effectDescriptors = effectNames,
            spatializerAvailable = spatializerActive
        )
    }

    internal fun classify(
        effectDescriptors: List<String>,
        spatializerAvailable: Boolean
    ): AudioEnhancementStatus {
        if (spatializerAvailable) {
            return AudioEnhancementStatus.AVAILABLE
        }
        val hasSpatialDescriptor = effectDescriptors.any { desc ->
            val lower = desc.lowercase()
            SPATIAL_KEYWORDS.any { keyword -> lower.contains(keyword) }
        }
        if (hasSpatialDescriptor) {
            return AudioEnhancementStatus.AVAILABLE
        }
        if (effectDescriptors.isNotEmpty()) {
            return AudioEnhancementStatus.SYSTEM_MANAGED
        }
        return AudioEnhancementStatus.NOT_AVAILABLE
    }
}
