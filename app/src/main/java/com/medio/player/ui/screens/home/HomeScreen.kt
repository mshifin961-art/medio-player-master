package com.medio.player.ui.screens.home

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.PlaybackHistory
import com.medio.player.core.utils.FormatUtils
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.ErrorStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MedioLogoMark
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun HomeScreen(
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onSearchClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPlaylistsClick: () -> Unit,
    onEqualizerClick: () -> Unit,
    onStreamClick: () -> Unit,
    onPlayVideo: (uri: String, title: String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    bottomPadding: PaddingValues,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Top Brand Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    colors.primaryAccent.copy(alpha = 0.16f),
                                    colors.secondaryAccent.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(1.dp, colors.primaryAccent.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    MedioLogoMark(size = 24.dp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "MEDIO",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp
                            ),
                            color = colors.textPrimary,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(7.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.primaryAccent.copy(alpha = 0.14f))
                                .border(1.dp, colors.primaryAccent.copy(alpha = 0.30f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "V2",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                ),
                                color = colors.primaryAccent
                            )
                        }
                    }
                    Text(
                        text = "AUDIO & VIDEO PLAYER",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onStreamClick) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = "Stream", tint = colors.primaryAccent)
                }
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.textPrimary)
                }
                IconButton(onClick = onSettingsClick) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = colors.textPrimary)
                }
            }
        }

        if (!hasPermission) {
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Media Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Grant storage access to browse your local videos, songs, and folders.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = onRequestPermission,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryAccent,
                                contentColor = Color(0xFF001F24)
                            )
                        ) {
                            Text("Grant Access", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        state.scanError?.let { error ->
            item {
                ErrorStateView(
                    message = error,
                    onRetry = { viewModel.refresh() }
                )
            }
        }

        // Continue Watching Carousel
        if (state.continueWatching.isNotEmpty() || state.recentVideos.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = if (state.continueWatching.isNotEmpty()) "Continue Watching" else "Recent Videos",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (state.continueWatching.isNotEmpty()) {
                            items(state.continueWatching, key = { it.uriString }) { history ->
                                ContinueWatchingCard(
                                    history = history,
                                    onClick = { onPlayVideo(history.uriString, history.title) }
                                )
                            }
                        } else {
                            items(state.recentVideos, key = { it.uriString }) { video ->
                                RecentVideoCard(
                                    item = video,
                                    onClick = { onPlayVideo(video.uriString, video.title) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Access 2x2 Grid
        item {
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(
                    text = "Quick Access",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickAccessTile(
                        title = "Favorites",
                        subtitle = "Saved tracks & clips",
                        icon = Icons.Rounded.Favorite,
                        accent = colors.secondaryAccent,
                        onClick = onFavoritesClick,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Recently Played",
                        subtitle = "Resume history",
                        icon = Icons.Rounded.History,
                        accent = colors.primaryAccent,
                        onClick = onHistoryClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickAccessTile(
                        title = "Playlists",
                        subtitle = "Custom collections",
                        icon = Icons.Rounded.QueueMusic,
                        accent = colors.primaryAccent,
                        onClick = onPlaylistsClick,
                        modifier = Modifier.weight(1f)
                    )
                    QuickAccessTile(
                        title = "Equalizer",
                        subtitle = "Studio sound FX",
                        icon = Icons.Rounded.Equalizer,
                        accent = colors.secondaryAccent,
                        onClick = onEqualizerClick,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                QuickAccessTile(
                    title = "Network Stream",
                    subtitle = "HLS, DASH, RTSP & M3U playlists",
                    icon = Icons.Rounded.LiveTv,
                    accent = colors.primaryAccent,
                    onClick = onStreamClick,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Recently Added Audio
        item {
            Text(
                text = "Recently Added Audio",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        if (state.recentAudio.isEmpty() && !state.isScanning && hasPermission) {
            item {
                EmptyStateView(
                    title = "No Audio Files Found",
                    subtitle = "Add MP3, FLAC, AAC, or WAV files to your device to see them here.",
                    icon = Icons.Rounded.LibraryMusic,
                    actionLabel = "Rescan Library",
                    onAction = { viewModel.refresh() }
                )
            }
        } else {
            items(state.recentAudio, key = { it.uriString }) { track ->
                AudioTrackRowCompact(
                    track = track,
                    onClick = {
                        viewModel.playAudioTrack(track, state.recentAudio)
                        onOpenNowPlaying()
                    },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingCard(
    history: PlaybackHistory,
    onClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(
        modifier = Modifier.width(230.dp),
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.surfaceElevated)
            ) {
                AsyncImage(
                    model = Uri.parse(history.uriString),
                    contentDescription = history.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.primaryAccent.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "Resume",
                        tint = Color(0xFF001F24)
                    )
                }
                Text(
                    text = FormatUtils.formatDuration(history.durationMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                LinearProgressIndicator(
                    progress = { history.progressFraction },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(3.dp),
                    color = colors.primaryAccent,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
            Text(
                text = history.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun RecentVideoCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(
        modifier = Modifier.width(220.dp),
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.surfaceElevated)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.align(Alignment.Center)
                )
                AsyncImage(
                    model = item.uri,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                item.resolutionLabel?.let { res ->
                    Text(
                        text = res,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryAccent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = FormatUtils.formatDuration(item.duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun QuickAccessTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMedioColors.current
    GlassCard(
        modifier = modifier,
        cornerRadius = 16.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AudioTrackRowCompact(
    track: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMedioColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.primaryAccent)
            track.albumArtUri?.let { art ->
                AsyncImage(
                    model = art,
                    contentDescription = track.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = listOfNotNull(track.artist ?: "Unknown Artist", track.album).joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = FormatUtils.formatDuration(track.duration),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary
        )
    }
}
