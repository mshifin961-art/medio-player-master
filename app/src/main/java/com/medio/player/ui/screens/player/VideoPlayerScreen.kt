package com.medio.player.ui.screens.player

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.util.TypedValue
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.CastConnected
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.ZoomOutMap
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.medio.player.cast.MedioCastManager
import com.medio.player.core.model.AspectRatioMode
import com.medio.player.core.utils.FormatUtils
import com.medio.player.player.SeekPreviewBucketCalculator
import com.medio.player.player.VideoSeekPreviewExtractor
import com.medio.player.ui.components.ErrorStateView
import com.medio.player.ui.components.MediaInfoSheet
import com.medio.player.ui.theme.LocalMedioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun VideoPlayerScreen(
    mediaUri: String,
    title: String?,
    onBack: () -> Unit,
    playlistUris: List<String> = emptyList(),
    viewModel: VideoPlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val view = LocalView.current
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()

    var showSpeedDialog by remember { mutableStateOf(false) }
    var showAudioTrackDialog by remember { mutableStateOf(false) }
    var showVideoTrackDialog by remember { mutableStateOf(false) }
    var showSubtitleDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showInfoSheet by remember { mutableStateOf(false) }
    var showCastDialog by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val previewExtractor = remember { VideoSeekPreviewExtractor(context.applicationContext) }
    val sliderInteractionSource = remember { MutableInteractionSource() }
    val isSliderPressed by sliderInteractionSource.collectIsPressedAsState()
    val isSliderDragged by sliderInteractionSource.collectIsDraggedAsState()
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showRemainingTime by remember(mediaUri) { mutableStateOf(false) }
    val isTimelineActive = isScrubbing || isSliderPressed || isSliderDragged

    val castManager = remember {
        MedioCastManager(
            context = context,
            onLocalPauseRequested = { viewModel.pauseLocalForCast() },
            currentMediaProvider = {
                val cur = viewModel.uiState.value
                Triple(mediaUri, cur.title, cur.currentPosition)
            }
        )
    }
    val castState by castManager.state.collectAsState()

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var zoomResetState by remember { mutableStateOf(ZoomResetState()) }
    var swipeSeekAccum by remember { mutableFloatStateOf(0f) }

    val currentGesturesEnabled by rememberUpdatedState(state.gesturesEnabled)
    val currentDoubleTapSeekSec by rememberUpdatedState(state.doubleTapSeekSec)
    val currentSwipeSeekSec by rememberUpdatedState(state.swipeSeekSec)

    val scrubBucketMs = remember(scrubPositionMs, state.duration) {
        SeekPreviewBucketCalculator.quantizeBucketMs(scrubPositionMs, state.duration)
    }

    LaunchedEffect(isScrubbing, scrubBucketMs, mediaUri, state.duration) {
        if (isScrubbing && state.duration > 0L) {
            previewBitmap = previewExtractor.getFrameForPosition(mediaUri, scrubPositionMs, state.duration)
        }
    }

    LaunchedEffect(isSliderPressed, isSliderDragged) {
        if (isSliderPressed || isSliderDragged) {
            if (!isScrubbing) {
                scrubPositionMs = if (castState.isConnected) castState.remotePositionMs else state.currentPosition
                isScrubbing = true
            }
        } else if (isScrubbing) {
            isScrubbing = false
        }
    }

    LaunchedEffect(isTimelineActive) {
        viewModel.setScrubbing(isTimelineActive)
    }

    LaunchedEffect(showCastDialog) {
        if (showCastDialog) {
            castManager.startDiscovery()
        } else {
            castManager.stopDiscovery()
        }
    }

    LaunchedEffect(castState.isConnected) {
        while (castState.isConnected) {
            castManager.pollRemoteProgress()
            delay(1000L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            castManager.release()
            coroutineScope.launch { previewExtractor.release() }
        }
    }

    LaunchedEffect(zoomResetState.isResetButtonVisible, zoomResetState.interactionVersion) {
        if (zoomResetState.isResetButtonVisible) {
            delay(ZoomResetState.AUTO_HIDE_DELAY_MS)
            zoomResetState = zoomResetState.onAutoHideTimeout()
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { viewModel.attachExternalSubtitle(it) }
    }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var currentBrightness by remember {
        mutableFloatStateOf(activity?.window?.attributes?.screenBrightness?.takeIf { it >= 0f } ?: 0.5f)
    }

    LaunchedEffect(mediaUri) {
        viewModel.loadVideo(mediaUri, title, playlistUris)
    }

    LaunchedEffect(state.defaultOrientation) {
        activity?.requestedOrientation = when (state.defaultOrientation) {
            "LANDSCAPE" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    val pipState = PipActionState(
        isPlaying = state.isPlaying,
        hasPreviousVideo = state.hasPreviousVideo,
        hasNextVideo = state.hasNextVideo,
        seekSeconds = state.doubleTapSeekSec
    )
    val latestPipState by rememberUpdatedState(pipState)
    var isInPipMode by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                activity?.isInPictureInPictureMode == true
        )
    }

    LaunchedEffect(
        state.pipAutoEnter,
        state.isPlaying,
        state.hasPreviousVideo,
        state.hasNextVideo,
        state.doubleTapSeekSec
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
            runCatching {
                activity.setPictureInPictureParams(
                    PipParamsHelper.buildParams(
                        activity = activity,
                        state = pipState,
                        sessionToken = viewModel.pipSessionToken,
                        autoEnterEnabled = state.pipAutoEnter
                    )
                )
            }
        }
    }

    DisposableEffect(activity, viewModel) {
        val componentActivity = activity as? ComponentActivity
        val pipListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
            if (!info.isInPictureInPictureMode) {
                val window = activity?.window
                if (window != null) {
                    WindowCompat.getInsetsController(window, view).apply {
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.systemBars())
                    }
                }
            }
        }
        componentActivity?.addOnPictureInPictureModeChangedListener(pipListener)

        val dispatcher = PipCommandDispatcher(viewModel.pipSessionToken)
        val callbacks = object : PipCommandCallbacks {
            override fun onTogglePlayPause() = viewModel.togglePlayPause()
            override fun onPrevious() = viewModel.playPreviousVideo()
            override fun onNext() = viewModel.playNextVideo()
            override fun onSeekBy(deltaMs: Long) = viewModel.seekBy(deltaMs)
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val token = intent?.getStringExtra(PipCommandDispatcher.EXTRA_SESSION_TOKEN)
                dispatcher.dispatch(intent?.action, token, latestPipState, callbacks)
            }
        }
        val filter = IntentFilter().apply {
            PipActionType.entries.forEach { addAction(it.actionString) }
        }
        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        onDispose {
            componentActivity?.removeOnPictureInPictureModeChangedListener(pipListener)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    var isHostVisible by remember { mutableStateOf(true) }

    DisposableEffect(activity, view) {
        val window = activity?.window
        val insetsController = if (window != null) WindowCompat.getInsetsController(window, view) else null
        val previousBehavior = insetsController?.systemBarsBehavior

        fun enterImmersiveMode() {
            insetsController?.apply {
                systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        enterImmersiveMode()

        val lifecycleOwner = activity as? LifecycleOwner
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> isHostVisible = true
                Lifecycle.Event.ON_RESUME -> {
                    isHostVisible = true
                    enterImmersiveMode()
                }
                Lifecycle.Event.ON_STOP -> isHostVisible = false
                else -> Unit
            }
        }
        lifecycleOwner?.lifecycle?.addObserver(lifecycleObserver)

        onDispose {
            isHostVisible = false
            lifecycleOwner?.lifecycle?.removeObserver(lifecycleObserver)
            insetsController?.apply {
                show(WindowInsetsCompat.Type.systemBars())
                if (previousBehavior != null) {
                    systemBarsBehavior = previousBehavior
                }
            }
            viewModel.saveHistory()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    DisposableEffect(activity, isHostVisible, state.isPlaying) {
        val window = activity?.window
        val keepOn = KeepScreenOnPolicy.shouldKeepScreenOn(
            isScreenVisible = isHostVisible,
            isPlaying = state.isPlaying
        )
        if (window != null) {
            if (keepOn) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = viewModel.exoPlayer
                    useController = false
                }
            },
            update = { view ->
                val activeVersion = state.playerVersion
                if (activeVersion >= 0 && view.player !== viewModel.exoPlayer) {
                    view.player = viewModel.exoPlayer
                }
                view.resizeMode = when (state.aspectRatioMode) {
                    AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectRatioMode.FILL -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectRatioMode.ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    AspectRatioMode.RATIO_16_9 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                    AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FIXED_HEIGHT
                }
                view.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, state.subtitleFontSize)
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = zoomScale,
                    scaleY = zoomScale,
                    translationX = panOffset.x,
                    translationY = panOffset.y
                )
        )

        // Gesture Layer:
        // 1) Two-finger pinch-to-zoom (1x-4x) & bounded two-finger pan (never consumes 1-finger events)
        // 2) One-finger tap, 3-zone double-tap (left/right skip + center zoom toggle), long-press 2x
        // 3) One-finger axis-locked horizontal seek & vertical brightness/volume (active at both 1x and zoomed)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(state.isLocked) {
                    if (state.isLocked) return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        do {
                            val event = awaitPointerEvent()
                            val pointerCount = event.changes.count { it.pressed }
                            if (pointerCount >= 2) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val nextScale = VideoGestureMath.clampZoomScale(zoomScale * zoomChange)
                                zoomScale = nextScale
                                if (nextScale <= 1.02f) {
                                    panOffset = Offset.Zero
                                    zoomResetState = zoomResetState.onZoomReturnedToOneX()
                                } else {
                                    panOffset = VideoGestureMath.clampPanOffset(
                                        currentOffset = panOffset,
                                        panDelta = panChange,
                                        zoomScale = nextScale,
                                        viewportWidth = size.width.toFloat(),
                                        viewportHeight = size.height.toFloat()
                                    )
                                    zoomResetState = zoomResetState.onZoomInteraction(nextScale)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(state.isLocked) {
                    if (state.isLocked) return@pointerInput
                    detectTapGestures(
                        onTap = { viewModel.toggleControls() },
                        onDoubleTap = { offset ->
                            when (VideoGestureMath.classifyDoubleTapZone(offset.x, size.width.toFloat())) {
                                DoubleTapZone.LEFT_SKIP_BACK -> {
                                    if (currentGesturesEnabled) {
                                        viewModel.seekBy(-currentDoubleTapSeekSec * 1000L)
                                    }
                                }
                                DoubleTapZone.RIGHT_SKIP_FORWARD -> {
                                    if (currentGesturesEnabled) {
                                        viewModel.seekBy(currentDoubleTapSeekSec * 1000L)
                                    }
                                }
                                DoubleTapZone.CENTER_ZOOM_TOGGLE -> {
                                    val nextScale = VideoGestureMath.toggleCenterZoom(zoomScale)
                                    zoomScale = nextScale
                                    if (nextScale <= 1.02f) {
                                        panOffset = Offset.Zero
                                        zoomResetState = zoomResetState.onZoomReturnedToOneX()
                                    } else {
                                        panOffset = Offset.Zero
                                        zoomResetState = zoomResetState.onZoomInteraction(nextScale)
                                    }
                                }
                            }
                        },
                        onLongPress = {
                            if (currentGesturesEnabled) {
                                viewModel.setSpeedBoost(true)
                            }
                        },
                        onPress = {
                            tryAwaitRelease()
                            if (viewModel.uiState.value.isSpeedBoosted) {
                                viewModel.setSpeedBoost(false)
                            }
                        }
                    )
                }
                .pointerInput(state.isLocked) {
                    if (state.isLocked) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        var prevPos = down.position
                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedAxis = DragAxis.NONE
                        swipeSeekAccum = 0f
                        var volStartFraction = 0f
                        var volCumulativeDy = 0f
                        var lastAppliedVolIndex = -1
                        var lastShownVolPct = -1

                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty() || pressed.size >= 2) break
                            if (!currentGesturesEnabled || viewModel.uiState.value.isSpeedBoosted) {
                                prevPos = pressed.first().position
                                continue
                            }

                            val change = pressed.first()
                            val dx = change.position.x - prevPos.x
                            val dy = change.position.y - prevPos.y
                            prevPos = change.position
                            totalDx += dx
                            totalDy += dy

                            if (lockedAxis == DragAxis.NONE) {
                                lockedAxis = VideoGestureMath.classifyDragAxis(
                                    totalDx = totalDx,
                                    totalDy = totalDy,
                                    startX = startX,
                                    viewportWidth = size.width.toFloat(),
                                    touchSlop = viewConfiguration.touchSlop
                                )
                                if (lockedAxis == DragAxis.VERTICAL_RIGHT_VOLUME) {
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                                    volStartFraction = curVol.toFloat() / maxVol.toFloat()
                                    volCumulativeDy = 0f
                                    lastAppliedVolIndex = curVol
                                    lastShownVolPct = VolumeGestureMath.streamIndexToPercent(curVol, maxVol)
                                    viewModel.showVolumeHud(lastShownVolPct)
                                }
                            }

                            when (lockedAxis) {
                                DragAxis.HORIZONTAL_SEEK -> {
                                    change.consume()
                                    swipeSeekAccum += dx
                                    val threshold = size.width * 0.14f
                                    if (abs(swipeSeekAccum) >= threshold) {
                                        val forward = swipeSeekAccum > 0f
                                        val sec = currentSwipeSeekSec
                                        val deltaMs = sec * 1000L * if (forward) 1 else -1
                                        viewModel.seekBy(deltaMs)
                                        swipeSeekAccum = 0f
                                    }
                                }
                                DragAxis.VERTICAL_LEFT_BRIGHTNESS -> {
                                    change.consume()
                                    val deltaRatio = -dy / size.height.toFloat()
                                    currentBrightness = (currentBrightness + deltaRatio).coerceIn(0.05f, 1f)
                                    activity?.window?.let { win ->
                                        win.attributes = win.attributes.apply { screenBrightness = currentBrightness }
                                    }
                                    viewModel.showBrightnessHud((currentBrightness * 100).toInt())
                                }
                                DragAxis.VERTICAL_RIGHT_VOLUME -> {
                                    change.consume()
                                    volCumulativeDy += dy
                                    val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                                    val targetFraction = VolumeGestureMath.computeVolumeFraction(
                                        startFraction = volStartFraction,
                                        cumulativeDy = volCumulativeDy,
                                        viewportHeight = size.height.toFloat()
                                    )
                                    val targetIndex = VolumeGestureMath.fractionToStreamIndex(targetFraction, maxVol)
                                    if (targetIndex != lastAppliedVolIndex) {
                                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
                                        lastAppliedVolIndex = targetIndex
                                    }
                                    val pct = VolumeGestureMath.streamIndexToPercent(targetIndex, maxVol)
                                    if (pct != lastShownVolPct) {
                                        lastShownVolPct = pct
                                        viewModel.showVolumeHud(pct)
                                    } else {
                                        viewModel.showVolumeHud(lastShownVolPct)
                                    }
                                }
                                DragAxis.NONE -> Unit
                            }
                        }
                    }
                }
        )

        if (state.isBuffering && state.errorMessage == null) {
            CircularProgressIndicator(color = colors.primaryAccent, modifier = Modifier.align(Alignment.Center))
        }

        // Reset Zoom Pill (auto-hides after 2.5s of zoom inactivity)
        if (zoomResetState.isResetButtonVisible && zoomScale > ZoomResetState.ZOOM_THRESHOLD && !state.isLocked) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .clickable {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                        zoomResetState = zoomResetState.onZoomReturnedToOneX()
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.ZoomOutMap, contentDescription = "Reset Zoom", tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = String.format("Reset Zoom (%.1fx)", zoomScale),
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        state.errorMessage?.let { err ->
            Box(
                modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                ErrorStateView(message = err, onRetry = { viewModel.loadVideo(mediaUri, title, playlistUris) })
            }
        }

        // Custom MEDIO-style Seek Feedback Overlay (no emoji)
        AnimatedVisibility(
            visible = state.seekFeedback != null && state.speedBoostFeedback == null && state.brightnessPercent == null && state.volumePercent == null,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            state.seekFeedback?.let { fb ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black.copy(alpha = 0.80f))
                        .border(1.dp, colors.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (fb.isForward) Icons.Rounded.FastForward else Icons.Rounded.FastRewind,
                        contentDescription = if (fb.isForward) "Seek Forward" else "Seek Backward",
                        tint = colors.primaryAccent,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (fb.isForward) "+${fb.seconds}s" else "-${fb.seconds}s",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        // 1) Independent 2X Speed Boost HUD (never shares animation or icon state with Volume/Brightness)
        AnimatedVisibility(
            visible = state.isSpeedBoosted && state.speedBoostFeedback != null,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.80f))
                    .border(1.dp, colors.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = "2x Speed",
                    tint = colors.primaryAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = state.speedBoostFeedback ?: "2.0x Speed Boost",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        // 2) Independent Volume HUD (retains last value during fadeOut so icon/label never flicker)
        var lastVolumePercent by remember { mutableStateOf(0) }
        state.volumePercent?.let { lastVolumePercent = it }
        AnimatedVisibility(
            visible = state.volumePercent != null && !state.isSpeedBoosted,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val volPct = lastVolumePercent.coerceIn(0, 100)
            val volIcon = when {
                volPct <= 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                volPct < 50 -> Icons.AutoMirrored.Rounded.VolumeDown
                else -> Icons.AutoMirrored.Rounded.VolumeUp
            }
            val volLabel = if (volPct <= 0) "Muted (0%)" else "Volume $volPct%"

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.80f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(volIcon, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = volLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(volPct / 100f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.primaryAccent)
                    )
                }
            }
        }

        // 3) Independent Brightness HUD
        var lastBrightnessPercent by remember { mutableStateOf(50) }
        state.brightnessPercent?.let { lastBrightnessPercent = it }
        AnimatedVisibility(
            visible = state.brightnessPercent != null && !state.isSpeedBoosted,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val brightPct = lastBrightnessPercent.coerceIn(0, 100)
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.80f))
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Brightness $brightPct%",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(brightPct / 100f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.primaryAccent)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.areControlsVisible && !isInPipMode,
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
                val activeDuration = if (castState.isConnected && castState.remoteDurationMs > 0L) {
                    castState.remoteDurationMs
                } else {
                    state.duration
                }
                val safeDur = activeDuration.coerceAtLeast(1L)
                val activePosition = if (castState.isConnected) castState.remotePositionMs else state.currentPosition
                val displayedPos = if (isScrubbing) scrubPositionMs else activePosition

                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                )
                            )
                            .statusBarsPadding()
                            .navigationBarsPadding()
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
                            if (state.videoTracks.size > 1) {
                                IconButton(onClick = { showVideoTrackDialog = true }) {
                                    Icon(Icons.Rounded.HighQuality, contentDescription = "Video Quality", tint = Color.White)
                                }
                            }
                            IconButton(onClick = { showCastDialog = true }) {
                                Icon(
                                    imageVector = if (castState.isConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                    contentDescription = "Cast",
                                    tint = if (castState.isConnected) colors.primaryAccent else Color.White
                                )
                            }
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
                                            PipParamsHelper.buildParams(
                                                activity = activity,
                                                state = pipState,
                                                sessionToken = viewModel.pipSessionToken,
                                                autoEnterEnabled = state.pipAutoEnter
                                            )
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
                                }
                            }
                            IconButton(onClick = { showInfoSheet = true }) {
                                Icon(Icons.Rounded.Info, contentDescription = "Video Info", tint = Color.White)
                            }
                            IconButton(onClick = { viewModel.toggleLock() }) {
                                Icon(Icons.Rounded.LockOpen, contentDescription = "Lock", tint = Color.White)
                            }
                        }

                        // Center Transport (fixed 68.dp slot height so hiding during seek preview never shifts layout)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(68.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.animation.AnimatedVisibility(
                                visible = !isTimelineActive,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = { viewModel.playPreviousVideo() },
                                        enabled = state.hasPreviousVideo,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.SkipPrevious,
                                            contentDescription = "Previous Video",
                                            tint = if (state.hasPreviousVideo) Color.White else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    IconButton(
                                        onClick = { viewModel.seekBy(-state.doubleTapSeekSec * 1000L) },
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Replay10, contentDescription = "Rewind", tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(Modifier.width(18.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(colors.primaryAccent.copy(alpha = 0.92f))
                                            .clickable {
                                                if (castState.isConnected) castManager.togglePlayPauseRemote()
                                                else viewModel.togglePlayPause()
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val showPause = if (castState.isConnected) castState.isPlayingRemotely else state.isPlaying
                                        Icon(
                                            imageVector = if (showPause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = if (showPause) "Pause" else "Play",
                                            tint = Color(0xFF001F24),
                                            modifier = Modifier.size(38.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(18.dp))
                                    IconButton(
                                        onClick = { viewModel.seekBy(state.doubleTapSeekSec * 1000L) },
                                        modifier = Modifier.size(52.dp)
                                    ) {
                                        Icon(Icons.Rounded.Forward10, contentDescription = "Forward", tint = Color.White, modifier = Modifier.size(32.dp))
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    IconButton(
                                        onClick = { viewModel.playNextVideo() },
                                        enabled = state.hasNextVideo,
                                        modifier = Modifier.size(46.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.SkipNext,
                                            contentDescription = "Next Video",
                                            tint = if (state.hasNextVideo) Color.White else Color.White.copy(alpha = 0.35f),
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Scrubber & Quick Tools (constant height; preview renders in overlay above)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Slider(
                                value = displayedPos.coerceIn(0L, safeDur).toFloat(),
                                onValueChange = {
                                    isScrubbing = true
                                    scrubPositionMs = it.toLong()
                                },
                                onValueChangeFinished = {
                                    if (castState.isConnected) {
                                        castManager.seekRemote(scrubPositionMs)
                                    } else {
                                        viewModel.seekTo(scrubPositionMs)
                                    }
                                    isScrubbing = false
                                },
                                valueRange = 0f..safeDur.toFloat(),
                                interactionSource = sliderInteractionSource,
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
                                    text = PlaybackDurationFormatter.format(
                                        positionMs = displayedPos,
                                        durationMs = activeDuration,
                                        showRemaining = showRemainingTime
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showRemainingTime = !showRemainingTime }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                )
                                Spacer(Modifier.weight(1f))
                                IconButton(onClick = { viewModel.cycleRepeatMode() }) {
                                    Icon(
                                        imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                                        contentDescription = "Repeat",
                                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) colors.primaryAccent else Color.White
                                    )
                                }
                                Text(
                                    text = state.aspectRatioMode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primaryAccent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { viewModel.cycleAspectRatio() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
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
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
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

                    // Overlay-based YouTube-style Seek Preview (zero impact on Column layout measurements)
                    BoxWithConstraints(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 112.dp)
                    ) {
                        val maxWidthPx = with(density) { maxWidth.toPx() }
                        val previewWidthDp = if (previewBitmap != null) 156.dp else 88.dp
                        val previewWidthPx = with(density) { previewWidthDp.toPx() }
                        val thumbFraction = SeekPreviewBucketCalculator.computePreviewOffsetFraction(scrubPositionMs, safeDur)
                        val rawX = (thumbFraction * maxWidthPx - previewWidthPx / 2f)
                        val clampedX = rawX.coerceIn(0f, (maxWidthPx - previewWidthPx).coerceAtLeast(0f))

                        androidx.compose.animation.AnimatedVisibility(
                            visible = isTimelineActive && activeDuration > 0L,
                            enter = fadeIn() + scaleIn(initialScale = 0.94f),
                            exit = fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .offset { IntOffset(clampedX.roundToInt(), 0) }
                                    .width(previewWidthDp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.88f))
                                    .border(1.dp, colors.primaryAccent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                    .padding(4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                previewBitmap?.let { bmp ->
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Seek Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = FormatUtils.formatDuration(scrubPositionMs),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.showGestureTutorial && !isInPipMode) {
            GestureTutorialOverlay(
                onDismiss = { viewModel.dismissGestureTutorial() }
            )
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

    if (showVideoTrackDialog) {
        AlertDialog(
            onDismissRequest = { showVideoTrackDialog = false },
            containerColor = colors.surface,
            title = { Text("Video Quality", color = colors.textPrimary) },
            text = {
                Column {
                    Text(
                        text = "Auto",
                        color = colors.primaryAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                viewModel.selectVideoTrack(null)
                                showVideoTrackDialog = false
                            }
                            .padding(vertical = 10.dp)
                    )
                    state.videoTracks.forEach { vt ->
                        Text(
                            text = vt.label,
                            color = if (vt.isSelected) colors.primaryAccent else colors.textPrimary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectVideoTrack(vt)
                                    showVideoTrackDialog = false
                                }
                                .padding(vertical = 10.dp)
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVideoTrackDialog = false }) { Text("Close", color = colors.primaryAccent) } }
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
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = state.audioEnhancementStatus.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showAudioTrackDialog = false }) { Text("Close", color = colors.primaryAccent) } }
        )
    }

    if (showSubtitleDialog) {
        AlertDialog(
            onDismissRequest = { showSubtitleDialog = false },
            containerColor = colors.surface,
            title = { Text("Subtitles & Sync", color = colors.textPrimary) },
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
                            .padding(vertical = 8.dp)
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
                                .padding(vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "+ Load External Subtitle (.srt / .vtt / .ass)",
                        color = colors.primaryAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSubtitleDialog = false
                                subtitlePicker.launch(arrayOf("*/*"))
                            }
                            .padding(vertical = 8.dp)
                    )
                    if (state.hasExternalSubtitle) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Subtitle Sync: ${String.format("%.1fs", state.subtitleDelayMs / 1000f)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            TextButton(onClick = { viewModel.adjustSubtitleDelay(-500L) }) { Text("-0.5s", color = colors.primaryAccent) }
                            TextButton(onClick = { viewModel.adjustSubtitleDelay(-100L) }) { Text("-0.1s", color = colors.primaryAccent) }
                            TextButton(onClick = { viewModel.resetSubtitleDelay() }) { Text("0s", color = colors.textPrimary) }
                            TextButton(onClick = { viewModel.adjustSubtitleDelay(100L) }) { Text("+0.1s", color = colors.primaryAccent) }
                            TextButton(onClick = { viewModel.adjustSubtitleDelay(500L) }) { Text("+0.5s", color = colors.primaryAccent) }
                        }
                    }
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

    if (showInfoSheet) {
        state.currentMediaItem?.let { item ->
            MediaInfoSheet(
                item = item,
                decoderDiagnostics = state.decoderDiagnostics,
                onDismiss = { showInfoSheet = false }
            )
        }
    }

    if (showCastDialog) {
        AlertDialog(
            onDismissRequest = { showCastDialog = false },
            containerColor = colors.surface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (castState.isConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                        contentDescription = null,
                        tint = colors.primaryAccent
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (castState.isConnected) "Casting Active" else "Cast to Device",
                        color = colors.textPrimary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!castState.isCastSupported) {
                        Text(
                            text = "Google Cast is unavailable on this device (Google Play Services Cast SDK could not initialize).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    } else {
                        castState.statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.primaryAccent
                            )
                        }

                        if (castState.devices.isEmpty()) {
                            Text(
                                text = "Searching for Cast-compatible devices on your Wi-Fi network. Make sure your TV or Chromecast is powered on and connected to the same Wi-Fi.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        } else {
                            castState.devices.forEach { device ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (device.isConnected) colors.primaryAccent.copy(alpha = 0.14f)
                                            else colors.surfaceElevated
                                        )
                                        .clickable {
                                            if (!device.isConnected) {
                                                castManager.connectToDevice(device.id)
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (device.isConnected) Icons.Rounded.CastConnected else Icons.Rounded.Cast,
                                        contentDescription = null,
                                        tint = if (device.isConnected) colors.primaryAccent else colors.textSecondary
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = device.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        Text(
                                            text = if (device.isConnected) "Connected" else device.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (device.isConnected) colors.primaryAccent else colors.textTertiary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (castState.isConnected) {
                    TextButton(
                        onClick = {
                            castManager.disconnect()
                            showCastDialog = false
                        }
                    ) {
                        Text("Disconnect", color = colors.secondaryAccent)
                    }
                } else {
                    TextButton(onClick = { showCastDialog = false }) {
                        Text("Close", color = colors.primaryAccent)
                    }
                }
            },
            dismissButton = {
                if (castState.isConnected) {
                    TextButton(onClick = { showCastDialog = false }) {
                        Text("Done", color = colors.primaryAccent)
                    }
                }
            }
        )
    }
}
