package com.medio.player.cast

import android.content.Context
import android.net.Uri
import androidx.media3.cast.CastPlayer
import androidx.media3.cast.SessionAvailabilityListener
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.mediarouter.media.MediaRouteSelector
import androidx.mediarouter.media.MediaRouter
import com.google.android.gms.cast.CastMediaControlIntent
import com.google.android.gms.cast.framework.CastContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CastDeviceInfo(
    val id: String,
    val name: String,
    val description: String,
    val isConnected: Boolean
)

data class CastUiState(
    val isCastSupported: Boolean = false,
    val isConnected: Boolean = false,
    val isConnecting: Boolean = false,
    val connectedDeviceName: String? = null,
    val devices: List<CastDeviceInfo> = emptyList(),
    val isPlayingRemotely: Boolean = false,
    val remotePositionMs: Long = 0L,
    val remoteDurationMs: Long = 0L,
    val statusMessage: String? = null
)

object CastMediaUrlPolicy {
    fun isRemoteCastableUrl(uriString: String): Boolean {
        val lower = uriString.trim().lowercase()
        return lower.startsWith("http://") || lower.startsWith("https://")
    }

    fun guessMimeType(uriString: String): String {
        val lower = uriString.lowercase()
        return when {
            lower.contains(".m3u8") -> MimeTypes.APPLICATION_M3U8
            lower.contains(".mpd") -> MimeTypes.APPLICATION_MPD
            lower.contains(".webm") -> MimeTypes.VIDEO_WEBM
            lower.contains(".mkv") -> MimeTypes.VIDEO_MATROSKA
            else -> MimeTypes.VIDEO_MP4
        }
    }
}

/**
 * Coordinates Media3 [CastPlayer] + [MediaRouter] device discovery for VideoPlayerScreen.
 * Gracefully degrades when Google Play Services / Cast is unavailable on the device.
 */
class MedioCastManager(
    context: Context,
    private val onLocalPauseRequested: () -> Unit,
    private val currentMediaProvider: () -> Triple<String, String, Long>
) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(CastUiState())
    val state: StateFlow<CastUiState> = _state.asStateFlow()

    private var castContext: CastContext? = null
    private var castPlayer: CastPlayer? = null
    private var mediaRouter: MediaRouter? = null
    private var selector: MediaRouteSelector? = null
    private var isScanning = false

    private val routeCallback = object : MediaRouter.Callback() {
        override fun onRouteAdded(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteRemoved(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteChanged(router: MediaRouter, route: MediaRouter.RouteInfo) = refreshRoutes()
        override fun onRouteSelected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            _state.update { it.copy(isConnecting = true, statusMessage = "Connecting to ${route.name}...") }
            refreshRoutes()
        }

        override fun onRouteUnselected(router: MediaRouter, route: MediaRouter.RouteInfo, reason: Int) {
            refreshRoutes()
        }
    }

    private val castPlayerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlayingRemotely = isPlaying) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val player = castPlayer ?: return
            _state.update {
                it.copy(
                    isPlayingRemotely = player.isPlaying,
                    remoteDurationMs = player.duration.coerceAtLeast(0L),
                    remotePositionMs = player.currentPosition.coerceAtLeast(0L)
                )
            }
        }
    }

    private val sessionAvailabilityListener = object : SessionAvailabilityListener {
        override fun onCastSessionAvailable() {
            val session = castContext?.sessionManager?.currentCastSession
            val deviceName = session?.castDevice?.friendlyName ?: "Cast Device"
            onLocalPauseRequested()
            val (uri, title, positionMs) = currentMediaProvider()

            if (!CastMediaUrlPolicy.isRemoteCastableUrl(uri)) {
                _state.update {
                    it.copy(
                        isConnected = true,
                        isConnecting = false,
                        connectedDeviceName = deviceName,
                        statusMessage = "Connected to $deviceName. Remote Cast receivers only support http/https stream URLs; local files cannot be fetched directly by Chromecast."
                    )
                }
                refreshRoutes()
                return
            }

            val mediaItem = MediaItem.Builder()
                .setUri(Uri.parse(uri))
                .setMimeType(CastMediaUrlPolicy.guessMimeType(uri))
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title).build())
                .build()

            castPlayer?.let { player ->
                player.setMediaItem(mediaItem, positionMs.coerceAtLeast(0L))
                player.prepare()
                player.play()
            }

            _state.update {
                it.copy(
                    isConnected = true,
                    isConnecting = false,
                    connectedDeviceName = deviceName,
                    isPlayingRemotely = true,
                    statusMessage = "Casting to $deviceName"
                )
            }
            refreshRoutes()
        }

        override fun onCastSessionUnavailable() {
            _state.update {
                it.copy(
                    isConnected = false,
                    isConnecting = false,
                    connectedDeviceName = null,
                    isPlayingRemotely = false,
                    statusMessage = null
                )
            }
            refreshRoutes()
        }
    }

    init {
        val initialized = runCatching {
            val ctx = CastContext.getSharedInstance(appContext)
            castContext = ctx
            selector = MediaRouteSelector.Builder()
                .addControlCategory(
                    CastMediaControlIntent.categoryForCast(
                        CastMediaControlIntent.DEFAULT_MEDIA_RECEIVER_APPLICATION_ID
                    )
                )
                .build()
            mediaRouter = MediaRouter.getInstance(appContext)
            castPlayer = CastPlayer(ctx).apply {
                addListener(castPlayerListener)
                setSessionAvailabilityListener(sessionAvailabilityListener)
            }
            true
        }.getOrDefault(false)

        _state.update { it.copy(isCastSupported = initialized) }
    }

    fun startDiscovery() {
        val router = mediaRouter ?: return
        val sel = selector ?: return
        if (!isScanning) {
            runCatching {
                router.addCallback(
                    sel,
                    routeCallback,
                    MediaRouter.CALLBACK_FLAG_REQUEST_DISCOVERY or MediaRouter.CALLBACK_FLAG_PERFORM_ACTIVE_SCAN
                )
                isScanning = true
            }
        }
        refreshRoutes()
    }

    fun stopDiscovery() {
        if (isScanning) {
            runCatching { mediaRouter?.removeCallback(routeCallback) }
            isScanning = false
        }
    }

    fun refreshRoutes() {
        val router = mediaRouter ?: return
        val sel = selector ?: return
        val activeSessionDevice = castContext?.sessionManager?.currentCastSession?.castDevice?.friendlyName
        val routes = router.routes
            .filter { !it.isDefault && it.matchesSelector(sel) && it.isEnabled }
            .map { route ->
                CastDeviceInfo(
                    id = route.id,
                    name = route.name,
                    description = route.description.orEmpty().ifBlank { "Google Cast Device" },
                    isConnected = route.isSelected || (activeSessionDevice != null && activeSessionDevice == route.name)
                )
            }
        _state.update { current ->
            current.copy(
                devices = routes,
                isConnected = activeSessionDevice != null,
                connectedDeviceName = activeSessionDevice ?: current.connectedDeviceName
            )
        }
    }

    fun connectToDevice(deviceId: String) {
        val router = mediaRouter ?: return
        val route = router.routes.firstOrNull { it.id == deviceId } ?: return
        runCatching {
            _state.update { it.copy(isConnecting = true, statusMessage = "Connecting to ${route.name}...") }
            router.selectRoute(route)
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isConnecting = false,
                    statusMessage = err.localizedMessage ?: "Failed to connect to ${route.name}"
                )
            }
        }
    }

    fun disconnect() {
        runCatching {
            castContext?.sessionManager?.endCurrentSession(true)
            mediaRouter?.unselect(MediaRouter.UNSELECT_REASON_DISCONNECTED)
        }
        _state.update {
            it.copy(
                isConnected = false,
                isConnecting = false,
                connectedDeviceName = null,
                isPlayingRemotely = false,
                statusMessage = "Disconnected from Cast device"
            )
        }
        refreshRoutes()
    }

    fun togglePlayPauseRemote() {
        val player = castPlayer ?: return
        if (player.isPlaying) player.pause() else player.play()
    }

    fun seekRemote(positionMs: Long) {
        val player = castPlayer ?: return
        player.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(remotePositionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun pollRemoteProgress() {
        val player = castPlayer ?: return
        if (_state.value.isConnected) {
            _state.update {
                it.copy(
                    isPlayingRemotely = player.isPlaying,
                    remotePositionMs = player.currentPosition.coerceAtLeast(0L),
                    remoteDurationMs = player.duration.coerceAtLeast(0L)
                )
            }
        }
    }

    fun release() {
        stopDiscovery()
        runCatching {
            castPlayer?.setSessionAvailabilityListener(null)
            castPlayer?.removeListener(castPlayerListener)
            castPlayer?.release()
        }
        castPlayer = null
    }
}
