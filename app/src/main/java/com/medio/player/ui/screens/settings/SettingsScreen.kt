package com.medio.player.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.BuildConfig
import com.medio.player.core.model.AccentColorOption
import com.medio.player.core.model.ThemeMode
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MedioLogoMark
import com.medio.player.ui.screens.player.GestureTutorialOverlay
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun SettingsScreen(
    onOpenEqualizer: () -> Unit,
    onOpenAbout: () -> Unit,
    bottomPadding: PaddingValues,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()
    var showGestureTutorialReplay by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 14.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        }

        // Appearance
        item {
            SectionTitle("Appearance")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsRowClickable(
                        icon = Icons.Rounded.ColorLens,
                        title = "Theme Mode",
                        subtitle = state.themeMode.label,
                        onClick = {
                            val modes = ThemeMode.entries
                            val next = modes[(modes.indexOf(state.themeMode) + 1) % modes.size]
                            viewModel.setThemeMode(next)
                        }
                    )
                    Column {
                        Text("Accent Color", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            AccentColorOption.entries.forEach { option ->
                                val selected = state.accentColor == option
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(option.hex))
                                        .then(
                                            if (selected) Modifier.border(3.dp, colors.textPrimary, CircleShape)
                                            else Modifier
                                        )
                                        .clickable { viewModel.setAccentColor(option) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Video Playback
        item {
            SectionTitle("Video Playback")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsRowToggle(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Auto Resume",
                        subtitle = "Resume videos from last watched position",
                        checked = state.autoResume,
                        onCheckedChange = { viewModel.setAutoResume(it) }
                    )
                    SettingsRowToggle(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Auto-Play Next Video",
                        subtitle = "Automatically play the next video in library",
                        checked = state.autoPlayNext,
                        onCheckedChange = { viewModel.setAutoPlayNext(it) }
                    )
                    SettingsRowToggle(
                        icon = Icons.Rounded.TouchApp,
                        title = "Gesture Controls",
                        subtitle = "Swipe for brightness, volume, and seek",
                        checked = state.gesturesEnabled,
                        onCheckedChange = { viewModel.setGesturesEnabled(it) }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.FastForward,
                        title = "Double-Tap Seek",
                        subtitle = "${state.doubleTapSeekSec} seconds",
                        onClick = {
                            val next = when (state.doubleTapSeekSec) {
                                5 -> 10
                                10 -> 15
                                15 -> 30
                                else -> 5
                            }
                            viewModel.setDoubleTapSeekSec(next)
                        }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.FastForward,
                        title = "Swipe-to-Seek Interval",
                        subtitle = "${state.swipeSeekSec} seconds",
                        onClick = {
                            val next = when (state.swipeSeekSec) {
                                5 -> 10
                                10 -> 15
                                15 -> 30
                                30 -> 60
                                else -> 5
                            }
                            viewModel.setSwipeSeekSec(next)
                        }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.Speed,
                        title = "Default Video Speed",
                        subtitle = "${state.defaultSpeed}x",
                        onClick = {
                            val next = when (state.defaultSpeed) {
                                1.0f -> 1.25f
                                1.25f -> 1.5f
                                1.5f -> 2.0f
                                else -> 1.0f
                            }
                            viewModel.setDefaultSpeed(next)
                        }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Default Orientation",
                        subtitle = state.defaultOrientation,
                        onClick = {
                            val next = when (state.defaultOrientation) {
                                "AUTO" -> "LANDSCAPE"
                                "LANDSCAPE" -> "PORTRAIT"
                                else -> "AUTO"
                            }
                            viewModel.setDefaultOrientation(next)
                        }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.Info,
                        title = "Subtitle Font Size",
                        subtitle = "${state.subtitleFontSize.toInt()} sp",
                        onClick = {
                            val next = when (state.subtitleFontSize.toInt()) {
                                14 -> 18f
                                18 -> 22f
                                22 -> 26f
                                else -> 14f
                            }
                            viewModel.setSubtitleFontSize(next)
                        }
                    )
                    SettingsRowToggle(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Auto Picture-in-Picture",
                        subtitle = "Enter PiP automatically when leaving video player",
                        checked = state.pipAutoEnter,
                        onCheckedChange = { viewModel.setPipAutoEnter(it) }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.TouchApp,
                        title = "Gesture Tutorial",
                        subtitle = "Replay interactive video player gesture guide",
                        onClick = { showGestureTutorialReplay = true }
                    )
                }
            }
        }

        // Audio & Effects
        item {
            SectionTitle("Audio & Effects")
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenEqualizer) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Equalizer, contentDescription = null, tint = colors.primaryAccent)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Equalizer & Audio Effects", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Multi-band EQ, Bass Boost, Virtualizer, Pitch", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textTertiary)
                }
            }
        }

        // Library & Storage
        item {
            SectionTitle("Library & Storage")
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsRowToggle(
                        icon = Icons.Rounded.Visibility,
                        title = "Show Hidden Folders",
                        subtitle = "Include folders you marked as hidden",
                        checked = state.showHiddenFolders,
                        onCheckedChange = { viewModel.setShowHiddenFolders(it) }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.Refresh,
                        title = "Rescan Media Library",
                        subtitle = "Scan device storage for new videos and audio",
                        onClick = { viewModel.rescanMedia() }
                    )
                    SettingsRowClickable(
                        icon = Icons.Rounded.CleaningServices,
                        title = "Clear Playback History",
                        subtitle = "Remove all saved watch & listen progress",
                        onClick = { viewModel.clearHistory() }
                    )
                }
            }
        }

        // About
        item {
            SectionTitle("About")
            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenAbout) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MedioLogoMark(size = 28.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MEDIO Player V2", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text(
                            "Version ${BuildConfig.VERSION_NAME} • Features & Developer Info",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "Open About MEDIO",
                        tint = colors.textTertiary
                    )
                }
            }
        }
    }

    if (showGestureTutorialReplay) {
        GestureTutorialOverlay(onDismiss = { showGestureTutorialReplay = false })
    }
    }
}

@Composable
private fun SectionTitle(title: String) {
    val colors = LocalMedioColors.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = colors.primaryAccent,
        modifier = Modifier.padding(bottom = 8.dp, start = 4.dp)
    )
}

@Composable
private fun SettingsRowToggle(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalMedioColors.current
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF001F24), checkedTrackColor = colors.primaryAccent)
        )
    }
}

@Composable
private fun SettingsRowClickable(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary)
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = colors.textTertiary)
    }
}
