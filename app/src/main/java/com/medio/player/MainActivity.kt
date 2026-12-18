package com.medio.player

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.medio.player.ui.navigation.MedioAppContent
import com.medio.player.ui.navigation.MedioScreen
import com.medio.player.ui.screens.MainViewModel
import com.medio.player.ui.theme.MedioTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private var navController: NavHostController? = null
    private var pendingIntent: Intent? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val mediaGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            results[Manifest.permission.READ_MEDIA_VIDEO] == true ||
                results[Manifest.permission.READ_MEDIA_AUDIO] == true
        } else {
            results[Manifest.permission.READ_EXTERNAL_STORAGE] == true
        }
        mainViewModel.setPermissionGranted(mediaGranted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        pendingIntent = intent
        checkCurrentPermissions()

        setContent {
            val themeMode by mainViewModel.themeMode.collectAsState()
            val accentColor by mainViewModel.accentColor.collectAsState()

            MedioTheme(themeMode = themeMode, accentColor = accentColor) {
                val controller = rememberNavController().also { navController = it }

                LaunchedEffect(controller) {
                    pendingIntent?.let { incoming ->
                        pendingIntent = null
                        handleIncomingIntent(incoming)
                    }
                }

                MedioAppContent(
                    navController = controller,
                    mainViewModel = mainViewModel,
                    onRequestPermissions = { requestMediaPermissions() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (navController == null) {
            pendingIntent = intent
        } else {
            handleIncomingIntent(intent)
        }
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
            }
            else -> null
        } ?: return

        val mime = intent.type.orEmpty().lowercase()
        val path = uri.lastPathSegment.orEmpty().lowercase()
        val isVideo = mime.startsWith("video/") ||
            path.endsWith(".mp4") || path.endsWith(".mkv") || path.endsWith(".webm") ||
            path.endsWith(".avi") || path.endsWith(".mov") || path.endsWith(".m4v")

        if (isVideo) {
            navController?.navigate(MedioScreen.VideoPlayer.createRoute(uri.toString(), uri.lastPathSegment))
        } else {
            // Fixed V1 bug: actually load & play the external audio URI instead of opening an empty screen
            mainViewModel.audioPlaybackManager.playExternalUri(uri, uri.lastPathSegment)
            navController?.navigate(MedioScreen.NowPlaying.route)
        }
    }

    private fun checkCurrentPermissions() {
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
        mainViewModel.setPermissionGranted(granted)
    }

    private fun requestMediaPermissions() {
        val permissions = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.READ_MEDIA_VIDEO)
            permissions.add(Manifest.permission.READ_MEDIA_AUDIO)
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }
}
