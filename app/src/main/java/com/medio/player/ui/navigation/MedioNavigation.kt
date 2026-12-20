package com.medio.player.ui.navigation

import android.net.Uri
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.medio.player.core.model.MediaType
import com.medio.player.ui.components.MiniPlayerBar
import com.medio.player.ui.screens.MainViewModel
import com.medio.player.ui.screens.collections.FavoritesScreen
import com.medio.player.ui.screens.collections.PlaylistDetailScreen
import com.medio.player.ui.screens.collections.PlaylistsScreen
import com.medio.player.ui.screens.collections.QueueScreen
import com.medio.player.ui.screens.collections.RecentlyPlayedScreen
import com.medio.player.ui.screens.collections.SearchScreen
import com.medio.player.ui.screens.effects.EqualizerScreen
import com.medio.player.ui.screens.home.HomeScreen
import com.medio.player.ui.screens.library.FolderDetailScreen
import com.medio.player.ui.screens.library.FoldersScreen
import com.medio.player.ui.screens.library.MusicLibraryScreen
import com.medio.player.ui.screens.library.VideoLibraryScreen
import com.medio.player.ui.screens.onboarding.OnboardingScreen
import com.medio.player.ui.screens.onboarding.PrivacyPolicyCatalog
import com.medio.player.ui.screens.onboarding.PrivacyPolicyScreen
import com.medio.player.ui.screens.player.NowPlayingScreen
import com.medio.player.ui.screens.player.VideoPlayerScreen
import com.medio.player.ui.screens.settings.AboutScreen
import com.medio.player.ui.screens.settings.SettingsScreen
import com.medio.player.ui.screens.stream.M3uChannelListScreen
import com.medio.player.ui.screens.stream.StreamScreen
import com.medio.player.ui.theme.LocalMedioColors

sealed class MedioScreen(val route: String, val label: String = "", val icon: ImageVector? = null) {
    data object Onboarding : MedioScreen("onboarding")
    data object Home : MedioScreen("home", "Home", Icons.Rounded.Home)
    data object Videos : MedioScreen("videos", "Videos", Icons.Rounded.Movie)
    data object Music : MedioScreen("music", "Music", Icons.Rounded.MusicNote)
    data object Folders : MedioScreen("folders", "Folders", Icons.Rounded.Folder)
    data object Settings : MedioScreen("settings", "Settings", Icons.Rounded.Settings)

    data object Search : MedioScreen("search")
    data object Favorites : MedioScreen("favorites")
    data object History : MedioScreen("history")
    data object Playlists : MedioScreen("playlists")
    data object Equalizer : MedioScreen("equalizer")
    data object Queue : MedioScreen("queue")
    data object NowPlaying : MedioScreen("now_playing")
    data object Stream : MedioScreen("stream")
    data object About : MedioScreen("about")
    data object PrivacyPolicy : MedioScreen("privacy_policy")

    data object M3uChannels : MedioScreen("m3u_channels/{url}") {
        fun createRoute(url: String): String = "m3u_channels/${Uri.encode(url)}"
    }

    data object VideoPlayer : MedioScreen("video_player/{uri}?title={title}") {
        fun createRoute(uri: String, title: String?): String =
            "video_player/${Uri.encode(uri)}?title=${Uri.encode(title.orEmpty())}"
    }

    data object FolderDetail : MedioScreen("folder/{bucketId}?name={name}&type={type}") {
        fun createRoute(bucketId: String, name: String, type: MediaType): String =
            "folder/${Uri.encode(bucketId)}?name=${Uri.encode(name)}&type=${type.name}"
    }

    data object PlaylistDetail : MedioScreen("playlist/{id}?name={name}") {
        fun createRoute(id: Long, name: String): String =
            "playlist/$id?name=${Uri.encode(name)}"
    }
}

@Composable
fun MedioAppContent(
    navController: NavHostController,
    mainViewModel: MainViewModel,
    onRequestPermissions: () -> Unit
) {
    val colors = LocalMedioColors.current
    val onboardingCompleted by mainViewModel.onboardingCompleted.collectAsState()
    val acceptedPolicyVersion by mainViewModel.acceptedPrivacyPolicyVersion.collectAsState()
    val needsPolicyConsent = PrivacyPolicyCatalog.needsConsent(acceptedPolicyVersion)
    val hasPermission by mainViewModel.hasMediaPermission.collectAsState()
    val currentTrack by mainViewModel.currentTrack.collectAsState()
    val isPlaying by mainViewModel.isPlaying.collectAsState()
    val currentPosition by mainViewModel.currentPosition.collectAsState()
    val duration by mainViewModel.duration.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val topLevelTabs = listOf(
        MedioScreen.Home,
        MedioScreen.Videos,
        MedioScreen.Music,
        MedioScreen.Folders,
        MedioScreen.Settings
    )
    val showBottomChrome = currentRoute in topLevelTabs.map { it.route }
    val startDest = if (onboardingCompleted && !needsPolicyConsent) {
        MedioScreen.Home.route
    } else {
        MedioScreen.Onboarding.route
    }

    LaunchedEffect(onboardingCompleted, needsPolicyConsent) {
        if (onboardingCompleted && !needsPolicyConsent && currentRoute == MedioScreen.Onboarding.route) {
            navController.navigate(MedioScreen.Home.route) {
                popUpTo(MedioScreen.Onboarding.route) { inclusive = true }
            }
        }
    }

    Scaffold(
        containerColor = colors.background,
        bottomBar = {
            if (showBottomChrome) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    currentTrack?.let { track ->
                        val progress = if (duration > 0L) currentPosition.toFloat() / duration.toFloat() else 0f
                        MiniPlayerBar(
                            track = track,
                            isPlaying = isPlaying,
                            progressFraction = progress,
                            onClick = { navController.navigate(MedioScreen.NowPlaying.route) },
                            onSkipPrevious = { mainViewModel.skipPrevious() },
                            onTogglePlayPause = { mainViewModel.togglePlayPause() },
                            onSkipNext = { mainViewModel.skipNext() },
                            onStop = { mainViewModel.stopPlayback() }
                        )
                    }

                    // Floating Bottom Navigation Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(22.dp))
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        topLevelTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = tab.icon!!,
                                    contentDescription = tab.label,
                                    tint = if (selected) colors.primaryAccent else colors.textTertiary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) colors.primaryAccent else colors.textTertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showBottomChrome) Modifier.statusBarsPadding() else Modifier)
        ) {
            NavHost(
                navController = navController,
                startDestination = startDest
            ) {
                composable(MedioScreen.Onboarding.route) {
                    OnboardingScreen(
                        hasPermission = hasPermission,
                        isPolicyAccepted = !needsPolicyConsent,
                        onAcceptPolicy = { mainViewModel.acceptPrivacyPolicy() },
                        onReadPrivacyPolicy = { navController.navigate(MedioScreen.PrivacyPolicy.route) },
                        onRequestPermissions = onRequestPermissions,
                        onContinue = {
                            mainViewModel.completeOnboarding()
                            navController.navigate(MedioScreen.Home.route) {
                                popUpTo(MedioScreen.Onboarding.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(MedioScreen.PrivacyPolicy.route) {
                    PrivacyPolicyScreen(onBack = { navController.popBackStack() })
                }

                composable(MedioScreen.Home.route) {
                    HomeScreen(
                        hasPermission = hasPermission,
                        onRequestPermission = onRequestPermissions,
                        onSearchClick = { navController.navigate(MedioScreen.Search.route) },
                        onSettingsClick = { navController.navigate(MedioScreen.Settings.route) },
                        onFavoritesClick = { navController.navigate(MedioScreen.Favorites.route) },
                        onHistoryClick = { navController.navigate(MedioScreen.History.route) },
                        onPlaylistsClick = { navController.navigate(MedioScreen.Playlists.route) },
                        onEqualizerClick = { navController.navigate(MedioScreen.Equalizer.route) },
                        onStreamClick = { navController.navigate(MedioScreen.Stream.route) },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) },
                        bottomPadding = innerPadding
                    )
                }

                composable(MedioScreen.Videos.route) {
                    VideoLibraryScreen(
                        onSearchClick = { navController.navigate(MedioScreen.Search.route) },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        bottomPadding = innerPadding
                    )
                }

                composable(MedioScreen.Music.route) {
                    MusicLibraryScreen(
                        onSearchClick = { navController.navigate(MedioScreen.Search.route) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) },
                        onOpenPlaylist = { id, name -> navController.navigate(MedioScreen.PlaylistDetail.createRoute(id, name)) },
                        bottomPadding = innerPadding
                    )
                }

                composable(MedioScreen.Folders.route) {
                    FoldersScreen(
                        onOpenFolder = { id, name, type ->
                            navController.navigate(MedioScreen.FolderDetail.createRoute(id, name, type))
                        },
                        bottomPadding = innerPadding
                    )
                }

                composable(MedioScreen.Settings.route) {
                    SettingsScreen(
                        onOpenEqualizer = { navController.navigate(MedioScreen.Equalizer.route) },
                        onOpenAbout = { navController.navigate(MedioScreen.About.route) },
                        bottomPadding = innerPadding
                    )
                }

                composable(MedioScreen.About.route) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }

                composable(MedioScreen.NowPlaying.route) {
                    NowPlayingScreen(
                        onBack = { navController.popBackStack() },
                        onOpenEqualizer = { navController.navigate(MedioScreen.Equalizer.route) },
                        onOpenQueue = { navController.navigate(MedioScreen.Queue.route) }
                    )
                }

                composable(MedioScreen.Equalizer.route) {
                    EqualizerScreen(onBack = { navController.popBackStack() })
                }

                composable(MedioScreen.Queue.route) {
                    QueueScreen(onBack = { navController.popBackStack() })
                }

                composable(MedioScreen.Favorites.route) {
                    FavoritesScreen(
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) }
                    )
                }

                composable(MedioScreen.History.route) {
                    RecentlyPlayedScreen(
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) }
                    )
                }

                composable(MedioScreen.Playlists.route) {
                    PlaylistsScreen(
                        onBack = { navController.popBackStack() },
                        onOpenPlaylist = { id, name -> navController.navigate(MedioScreen.PlaylistDetail.createRoute(id, name)) }
                    )
                }

                composable(MedioScreen.Search.route) {
                    SearchScreen(
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) }
                    )
                }

                composable(MedioScreen.Stream.route) {
                    StreamScreen(
                        onBack = { navController.popBackStack() },
                        onPlayStream = { url, title ->
                            navController.navigate(MedioScreen.VideoPlayer.createRoute(url, title))
                        },
                        onOpenM3uPlaylist = { url ->
                            navController.navigate(MedioScreen.M3uChannels.createRoute(url))
                        }
                    )
                }

                composable(
                    route = MedioScreen.M3uChannels.route,
                    arguments = listOf(navArgument("url") { type = NavType.StringType })
                ) { entry ->
                    val url = Uri.decode(entry.arguments?.getString("url").orEmpty())
                    M3uChannelListScreen(
                        playlistUrl = url,
                        onBack = { navController.popBackStack() },
                        onChannelSelected = { streamUrl, title ->
                            navController.navigate(MedioScreen.VideoPlayer.createRoute(streamUrl, title))
                        }
                    )
                }

                composable(
                    route = MedioScreen.VideoPlayer.route,
                    arguments = listOf(
                        navArgument("uri") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { entry ->
                    val uri = Uri.decode(entry.arguments?.getString("uri").orEmpty())
                    val title = Uri.decode(entry.arguments?.getString("title").orEmpty())
                    VideoPlayerScreen(
                        mediaUri = uri,
                        title = title,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = MedioScreen.FolderDetail.route,
                    arguments = listOf(
                        navArgument("bucketId") { type = NavType.StringType },
                        navArgument("name") { type = NavType.StringType; defaultValue = "Folder" },
                        navArgument("type") { type = NavType.StringType; defaultValue = MediaType.VIDEO.name }
                    )
                ) { entry ->
                    val bucketId = Uri.decode(entry.arguments?.getString("bucketId").orEmpty())
                    val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                    val type = runCatching {
                        MediaType.valueOf(entry.arguments?.getString("type") ?: MediaType.VIDEO.name)
                    }.getOrDefault(MediaType.VIDEO)
                    FolderDetailScreen(
                        bucketId = bucketId,
                        folderName = name,
                        mediaType = type,
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) }
                    )
                }

                composable(
                    route = MedioScreen.PlaylistDetail.route,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("name") { type = NavType.StringType; defaultValue = "Playlist" }
                    )
                ) { entry ->
                    val id = entry.arguments?.getLong("id") ?: 0L
                    val name = Uri.decode(entry.arguments?.getString("name").orEmpty())
                    PlaylistDetailScreen(
                        playlistId = id,
                        playlistName = name,
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { uri, title -> navController.navigate(MedioScreen.VideoPlayer.createRoute(uri, title)) },
                        onOpenNowPlaying = { navController.navigate(MedioScreen.NowPlaying.route) }
                    )
                }
            }
        }
    }
}
