package com.medio.player

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import com.medio.player.core.utils.UriHelper
import com.medio.player.data.local.datastore.SettingsDataStore
import com.medio.player.player.AudioPlaybackManager
import com.medio.player.ui.components.ErrorStateView
import com.medio.player.ui.screens.player.NowPlayingScreen
import com.medio.player.ui.screens.player.VideoPlayerScreen
import com.medio.player.ui.theme.LocalMedioColors
import com.medio.player.ui.theme.MedioTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Dedicated exported Activity for external "Open With" and "Share" intents
 * (e.g., Telegram, File Manager, Google Files).
 */
@AndroidEntryPoint
class ExternalPlayerActivity : ComponentActivity() {

    @Inject lateinit var audioPlaybackManager: AudioPlaybackManager
    @Inject lateinit var settingsDataStore: SettingsDataStore

    private var resolvedUriString by mutableStateOf<String?>(null)
    private var resolvedTitle by mutableStateOf<String?>(null)
    private var isVideoMedia by mutableStateOf(true)
    private var isLoading by mutableStateOf(true)
    private var errorMessage by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        handleExternalIntent(intent)

        setContent {
            val themeMode by settingsDataStore.themeMode.collectAsState(
                initial = com.medio.player.core.model.ThemeMode.DARK
            )
            val accentColor by settingsDataStore.accentColor.collectAsState(
                initial = com.medio.player.core.model.AccentColorOption.CYAN
            )

            MedioTheme(themeMode = themeMode, accentColor = accentColor) {
                val colors = LocalMedioColors.current
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(colors.background),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = colors.primaryAccent)
                        }
                    }
                    errorMessage != null -> {
                        Box(
                            modifier = Modifier.fillMaxSize().background(colors.background),
                            contentAlignment = Alignment.Center
                        ) {
                            ErrorStateView(
                                message = errorMessage!!,
                                onRetry = { handleExternalIntent(intent) }
                            )
                        }
                    }
                    resolvedUriString != null && isVideoMedia -> {
                        VideoPlayerScreen(
                            mediaUri = resolvedUriString!!,
                            title = resolvedTitle,
                            onBack = { finish() }
                        )
                    }
                    resolvedUriString != null && !isVideoMedia -> {
                        NowPlayingScreen(
                            onBack = { finish() },
                            onOpenEqualizer = { finish() },
                            onOpenQueue = { finish() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleExternalIntent(intent)
    }

    private fun handleExternalIntent(intent: Intent?) {
        if (intent == null) {
            isLoading = false
            errorMessage = "No media intent received."
            return
        }

        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            Intent.ACTION_SEND_MULTIPLE -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java)?.firstOrNull()
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)?.firstOrNull()
                }
            }
            else -> null
        }

        if (uri == null) {
            isLoading = false
            errorMessage = "The selected app did not provide a valid media URI."
            return
        }

        isLoading = true
        errorMessage = null

        UriHelper.takePersistableUriPermission(this, uri)
        val title = UriHelper.resolveDisplayName(this, uri)
        val isVideo = UriHelper.isVideoUri(this, uri, intent.type)

        resolvedTitle = title
        isVideoMedia = isVideo

        if (isVideo) {
            resolvedUriString = uri.toString()
            isLoading = false
        } else {
            lifecycleScope.launch {
                try {
                    val playableUri = if (uri.scheme == "content") {
                        UriHelper.copyUriToCache(this@ExternalPlayerActivity, uri)
                    } else {
                        uri
                    }
                    resolvedUriString = playableUri.toString()
                    audioPlaybackManager.playExternalUri(playableUri, title)
                    isLoading = false
                } catch (e: Exception) {
                    isLoading = false
                    errorMessage = "Could not open shared audio: ${e.localizedMessage ?: "Permission denied"}"
                }
            }
        }
    }
}
