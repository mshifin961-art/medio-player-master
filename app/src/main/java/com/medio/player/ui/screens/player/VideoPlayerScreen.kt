package com.medio.player.ui.screens.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.os.Build
import android.util.Rational
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.medio.player.core.model.AspectRatioMode
import com.medio.player.core.utils.FormatUtils
import com.medio.player.ui.components.ErrorStateView
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun VideoPlayerScreen(
    mediaUri: String,
    title: String?,
    onBack: () -> Unit,
    viewModel: VideoPlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.attachExternalSubtitle(it) }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentBrightness by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f)
    }

    LaunchedEffect(mediaUri) {
        viewModel.loadVideo(mediaUri, title)
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.saveHistory()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Video Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = viewModel.exoPlayer
                    useController = false
                    keepScreenOn = true
                }
            },
            update = { view ->
                view.resizeMode = when (state.aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                    AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Gesture Detector Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.isLocked, state.gesturesEnabled, state.doubleTapSeekSec) {
                    detectTapGestures(
                        onTap = { viewModel.toggleControls() },
                        onDoubleTap = { offset ->
                            if (!state.isLocked && state.gesturesEnabled) {
                                val isRight = offset.x > size.width / 2f
                                val delta = state.doubleTapSeekSec * 1000L * if (isRight) 1 else -1
                                viewModel.seekBy(delta)
                            }
                        }
                    )
                }
                .pointerInput(state.isLocked, state.gesturesEnabled) {
                    if (!state.isLocked && state.gesturesEnabled) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            val isLeft = change.position.x < size.width / 2f
                            val deltaRatio = -dragAmount / size.height.toFloat()
                            if (isLeft) {
                                currentBrightness = (currentBrightness + deltaRatio).coerceIn(0.05f, 1f)
                                activity?.window?.let { win ->
                                    win.attributes = win.attributes.apply { screenBrightness = currentBrightness }
                                }
                                viewModel.showBrightnessHud((currentBrightness * 100).toInt())
                            } else {
                                val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                val step = if (dragAmount < 0) 1 else -1
                                if (kotlin.math.abs(dragAmount) > 12f) {
                                    val newVol = (curVol + step).coerceIn(0, maxVol)
                                    audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, newVol, 0)
                                    val pct = ((newVol.toFloat() / maxVol.coerceAtLeast(1)) * 100).toInt()
                                    viewModel.showVolumeHud(pct)
                                }
                            }
                        }
                    }
                }
        )

        // Buffering Indicator
        if (state.isBuffering && state.errorMessage == null) {
            CircularProgressIndicator(
                color = colors.primaryAccent,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Error Overlay
        state.errorMessage?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                ErrorStateView(message = err, onRetry = { viewModel.loadVideo(mediaUri, title) })
            }
        }

        // Gesture HUD (Brightness / Volume / Seek)
        val hudText = when {
            state.brightnessPercent != null -> "Brightness ${state.brightnessPercent}%"
            state.volumePercent != null -> "Volume ${state.volumePercent}%"
            state.seekFeedbackText != null -> state.seekFeedbackText!!
            else -> null
        }
        if (hudText != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = when {
                    state.brightnessPercent != null -> Icons.Rounded.BrightnessHigh
                    state.volumePercent != null -> Icons.Rounded.VolumeUp
                    else -> Icons.Rounded.Forward10
                }
                Icon(icon, contentDescription = null, tint = colors.primaryAccent)
                Spacer(Modifier.width(8.dp))
                Text(hudText, color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }

        // Controls Overlay
        AnimatedVisibility(
            visible = state.areControlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (state.isLocked) {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    IconButton(
                        onClick = { viewModel.toggleLock() },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Unlock", tint = colors.primaryAccent)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.7f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Top Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Text(
                            text = state.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showAudioTrackDialog = true }) {
                            Icon(Icons.Rounded.Audiotrack, contentDescription = "Audio Track", tint = Color.White)
                        }
                        IconButton(onClick = { showSubtitleDialog = true }) {
                            Icon(Icons.Rounded.Subtitles, contentDescription = "Subtitles", tint = Color.White)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                            IconButton(
                                onClick = {
                                    activity.enterPictureInPictureMode(
                                        PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                    )
                                }
                            ) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
                            }
                        }
                        IconButton(onClick = { viewModel.toggleLock() }) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = "Lock", tint = Color.White)
                        }
                    }

                    // Center Transport
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.seekBy(-state.doubleTapSeekSec * 1000L) },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Spacer(Modifier.width(28.dp))
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.92f))
                                .clickable { viewModel.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (state.isPlaying) "Pause" else "Play",
                                tint = Color(0xFF001F24),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Spacer(Modifier.width(28.dp))
                        IconButton(
                            onClick = { viewModel.seekBy(state.doubleTapSeekSec * 1000L) },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }

                    // Bottom Scrubber & Quick Tools
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val safeDur = state.duration.coerceAtLeast(1L)
                        Slider(
                            value = state.currentPosition.coerceIn(0L, safeDur).toFloat(),
                            onValueChange = { viewModel.seekTo(it.toLong()) },
                            valueRange = 0f..safeDur.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = colors.primaryAccent,
                                activeTrackColor = colors.primaryAccent,
                                inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                            )
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${FormatUtils.formatDuration(state.currentPosition)} / ${FormatUtils.formatDuration(state.duration)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = state.aspectRatioMode.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.cycleAspectRatio() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            IconButton(onClick = { viewModel.cycleAspectRatio() }) {
                                Icon(Icons.Rounded.AspectRatio, contentDescription = "Aspect Ratio", tint = Color.White)
                            }
                            Text(
                                text = "${state.playbackSpeed}x",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showSpeedDialog = true }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                            IconButton(onClick = { showSpeedDialog = true }) {
                                Icon(Icons.Rounded.Speed, contentDescription = "Speed", tint = Color.White)
                            }
                            IconButton(
                                onClick = {
                                    activity?.let { act ->
                                        val isLand = act.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                        act.requestedOrientation = if (isLand) {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "Rotate", tint = Color.White)
                            }
                            IconButton(onClick = { showSleepDialog = true }) {
                                Icon(
                                    Icons.Rounded.Bedtime,
                                    contentDescription = "Sleep Timer",
                                    tint = if (state.sleepTimerRemainingSec != null) colors.secondaryAccent else Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 2.5f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            containerColor = colors.surface,
            title = { Text("Playback Speed", color = colors.textPrimary) },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Text(
                            text = "${spd}x",
                            color = if (state.playbackSpeed == spd) colors.primaryAccent else colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close", color = colors.primaryAccent) } }
        )
    }

    if (showAudioTrackDialog) {
        AlertDialog(
            onDismissRequest = { showAudioTrackDialog = false },
            containerColor = colors.surface,
            title = { Text("Audio Track", color = colors.textPrimary) },
            text = {
                Column {
                    if (state.audioTracks.isEmpty()) {
                        Text("No alternate audio tracks detected.", color = colors.textTertiary)
                    } else {
                        state.audioTracks.forEach { tr ->
                            Text(
                                text = tr.label,
                                color = if (tr.isSelected) colors.primaryAccent else colors.textPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectAudioTrack(tr)
                                        showAudioTrackDialog = false
                                    }
                                    .padding(vertical = 10.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudioTrackDialog = false }) { Text("Close", color = colors.primaryAccent) } }
        )
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = colors.surface,
            title = { Text("Subtitles", color = colors.textPrimary) },
            text = {
                Column {
                    Text(
                        text = "Disable Subtitles",
                        color = colors.secondaryAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectSubtitleTrack(null)
                                showSubtitleDialog = false
                            }
                            .padding(vertical = 10.dp)
                    )
                    state.subtitleTracks.forEach { sub ->
                        Text(
                            text = sub.label,
                            color = if (sub.isSelected) colors.primaryAccent else colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectSubtitleTrack(sub)
                                    showSubtitleDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "+ Load External Subtitle (.srt / .vtt)",
                        color = colors.primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSubtitleDialog = false
                                subtitlePicker.launch(arrayOf("*/*"))
                            }
                            .padding(vertical = 10.dp)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showSubtitleDialog = false }) { Text("Close", color = colors.primaryAccent) } }
        )
    }

    if (showSleepDialog) {
        val options = listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            containerColor = colors.surface,
            title = { Text("Sleep Timer", color = colors.textPrimary) },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        Text(
                            text = label,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.startSleepTimer(mins)
                                    showSleepDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close", color = colors.primaryAccent) } }
        )
    }
}
