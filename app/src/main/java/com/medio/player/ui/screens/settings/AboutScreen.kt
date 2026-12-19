package com.medio.player.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.medio.player.BuildConfig
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MedioLogoMark
import com.medio.player.ui.theme.LocalMedioColors

data class AboutFeatureItem(
    val title: String,
    val detail: String,
    val icon: ImageVector
)

data class AboutFeatureGroup(
    val category: String,
    val items: List<AboutFeatureItem>
)

object AboutCatalog {
    const val APP_NAME = "MEDIO Player V2"
    const val DEVELOPER = "Shifin"
    const val CREATED_YEAR = "2026"
    const val APP_DESCRIPTION = "A modern Android media player for video and music playback."

    fun formatVersionLabel(versionName: String, versionCode: Int): String =
        "Version $versionName (Build $versionCode)"

    val featureGroups: List<AboutFeatureGroup> = listOf(
        AboutFeatureGroup(
            category = "Video Playback & Engine",
            items = listOf(
                AboutFeatureItem(
                    title = "Video & Music Playback",
                    detail = "Powered by AndroidX Media3 ExoPlayer with smooth local and stream playback.",
                    icon = Icons.Rounded.Movie
                ),
                AboutFeatureItem(
                    title = "Multiple Video & Audio Formats",
                    detail = "Supports MP4, MKV, WebM, MP3, FLAC, AAC, WAV plus AC-3, E-AC-3, DTS, and TrueHD via FFmpeg.",
                    icon = Icons.Rounded.Audiotrack
                ),
                AboutFeatureItem(
                    title = "HEVC Hardware Decoding & Software Fallback",
                    detail = "Prefers hardware MediaCodec with automatic software fallback and low-RAM buffering.",
                    icon = Icons.Rounded.HighQuality
                ),
                AboutFeatureItem(
                    title = "Subtitles & Synchronization",
                    detail = "Embedded and external (.srt, .vtt, .ass) subtitles with -5s to +5s sync adjustment.",
                    icon = Icons.Rounded.Subtitles
                ),
                AboutFeatureItem(
                    title = "Playback Speed Controls",
                    detail = "Variable speed from 0.25x to 3.0x plus long-press 2.0x boost in video player.",
                    icon = Icons.Rounded.Speed
                ),
                AboutFeatureItem(
                    title = "Gesture Controls",
                    detail = "Vertical brightness/volume swipes, double-tap skip, and configurable swipe-to-seek.",
                    icon = Icons.Rounded.TouchApp
                ),
                AboutFeatureItem(
                    title = "Pinch-to-Zoom & Panning",
                    detail = "Smooth 1x–4x pinch zoom with bounded panning and auto-hiding zoom reset.",
                    icon = Icons.Rounded.ZoomIn
                ),
                AboutFeatureItem(
                    title = "Picture-in-Picture & Screen Awake",
                    detail = "PiP transport actions, immersive fullscreen, and active-playback screen-awake handling.",
                    icon = Icons.Rounded.PictureInPictureAlt
                )
            )
        ),
        AboutFeatureGroup(
            category = "Audio & Studio Effects",
            items = listOf(
                AboutFeatureItem(
                    title = "Equalizer & Audio Effects",
                    detail = "Multi-band EQ presets, Bass Boost, Virtualizer, Loudness Enhancer, Pitch, and Skip Silence.",
                    icon = Icons.Rounded.Equalizer
                ),
                AboutFeatureItem(
                    title = "Device Audio Enhancement Detection",
                    detail = "Detects system-managed spatial audio / Dolby Atmos availability without bypassing native FX.",
                    icon = Icons.Rounded.Audiotrack
                ),
                AboutFeatureItem(
                    title = "Synchronized Lyrics",
                    detail = "Parses external .lrc files and embedded lyrics off the main thread.",
                    icon = Icons.Rounded.Lyrics
                )
            )
        ),
        AboutFeatureGroup(
            category = "Library, Queue & Streaming",
            items = listOf(
                AboutFeatureItem(
                    title = "Playlists, Queue, Shuffle & Repeat",
                    detail = "Custom audio/video playlists, drag-and-drop queue reordering, shuffle, and repeat modes.",
                    icon = Icons.Rounded.QueueMusic
                ),
                AboutFeatureItem(
                    title = "Network Streaming",
                    detail = "HLS (.m3u8), MPEG-DASH (.mpd), RTSP, M3U playlists, saved URLs, and optional request headers.",
                    icon = Icons.Rounded.LiveTv
                ),
                AboutFeatureItem(
                    title = "External Opening & Folder Browsing",
                    detail = "Open media directly from Telegram or File Manager, plus folders, favorites, and resume history.",
                    icon = Icons.Rounded.Share
                ),
                AboutFeatureItem(
                    title = "Media Library Management",
                    detail = "Automatic MediaStore scanning, search, hidden folder toggle, and confirmed file deletion.",
                    icon = Icons.Rounded.FolderOpen
                )
            )
        )
    )
}

@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val colors = LocalMedioColors.current
    val versionText = AboutCatalog.formatVersionLabel(
        versionName = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = "About MEDIO",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Brand Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 22.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            colors.primaryAccent.copy(alpha = 0.22f),
                                            colors.secondaryAccent.copy(alpha = 0.08f)
                                        )
                                    )
                                )
                                .border(1.5.dp, colors.primaryAccent.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            MedioLogoMark(size = 52.dp)
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = AboutCatalog.APP_NAME,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp
                            ),
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.primaryAccent.copy(alpha = 0.14f))
                                .border(1.dp, colors.primaryAccent.copy(alpha = 0.30f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = versionText,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.primaryAccent
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = AboutCatalog.APP_DESCRIPTION,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // App & Developer Metadata Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = colors.secondaryAccent)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Developed by ${AboutCatalog.DEVELOPER}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        AboutMetaRow("App Name", AboutCatalog.APP_NAME)
                        AboutMetaRow("Developer", AboutCatalog.DEVELOPER)
                        AboutMetaRow("Created Year", AboutCatalog.CREATED_YEAR)
                        AboutMetaRow("Current Version", versionText, showDivider = false)
                    }
                }
            }

            // Feature Groups
            AboutCatalog.featureGroups.forEach { group ->
                item {
                    Text(
                        text = group.category,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.primaryAccent,
                        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
                    )
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            group.items.forEachIndexed { idx, feature ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.primaryAccent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = feature.icon,
                                            contentDescription = null,
                                            tint = colors.primaryAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = feature.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = colors.textPrimary
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = feature.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                                if (idx < group.items.lastIndex) {
                                    HorizontalDivider(color = colors.glassBorder)
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AboutMetaRow(
    label: String,
    value: String,
    showDivider: Boolean = true
) {
    val colors = LocalMedioColors.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
            Spacer(Modifier.width(12.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary
            )
        }
        if (showDivider) {
            HorizontalDivider(color = colors.glassBorder)
        }
    }
}
