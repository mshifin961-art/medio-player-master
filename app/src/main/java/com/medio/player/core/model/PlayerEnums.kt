package com.medio.player.core.model

enum class SortMode(val label: String) {
    NAME_ASC("Name (A–Z)"),
    NAME_DESC("Name (Z–A)"),
    DATE_DESC("Newest First"),
    DATE_ASC("Oldest First"),
    SIZE_DESC("Largest First"),
    DURATION_DESC("Longest First"),
    ARTIST_ASC("Artist (A–Z)"),
    ALBUM_ASC("Album (A–Z)")
}

enum class ThemeMode(val label: String) {
    DARK("Obsidian Dark"),
    AMOLED("Pure AMOLED"),
    LIGHT("Clean Light"),
    SYSTEM("System Default")
}

enum class AccentColorOption(val label: String, val hex: Long) {
    CYAN("Electric Cyan", 0xFF00E5FF),
    CORAL("Coral Amber", 0xFFFF7A59),
    VIOLET("Neon Violet", 0xFFA855F7),
    EMERALD("Studio Emerald", 0xFF10B981)
}

enum class AspectRatioMode(val label: String) {
    FIT("Fit"),
    FILL("Fill"),
    ZOOM("Zoom"),
    RATIO_16_9("16:9"),
    RATIO_4_3("4:3")
}

data class AudioTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean
)

data class SubtitleTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val language: String?,
    val isSelected: Boolean
)

data class VideoTrackInfo(
    val groupIndex: Int,
    val trackIndex: Int,
    val label: String,
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val isSelected: Boolean
)

enum class EqualizerPreset(val label: String, val bandOffsetsDb: List<Int>) {
    FLAT("Flat", listOf(0, 0, 0, 0, 0)),
    BASS_BOOST("Bass Boost", listOf(6, 4, 0, 1, 2)),
    ROCK("Rock", listOf(5, 3, -1, 3, 5)),
    POP("Pop", listOf(-1, 3, 5, 3, -1)),
    JAZZ("Jazz", listOf(4, 2, -2, 2, 4)),
    CLASSICAL("Classical", listOf(4, 3, -1, 3, 4)),
    VOCAL("Vocal", listOf(-2, 1, 5, 4, 1)),
    CUSTOM("Custom", listOf(0, 0, 0, 0, 0))
}
