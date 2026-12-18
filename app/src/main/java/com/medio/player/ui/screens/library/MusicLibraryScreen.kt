package com.medio.player.ui.screens.library

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.SortMode
import com.medio.player.core.utils.DeleteMediaResult
import com.medio.player.core.utils.FormatUtils
import com.medio.player.core.utils.MediaDeleteHelper
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MediaInfoSheet
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun MusicLibraryScreen(
    onSearchClick: () -> Unit,
    onOpenNowPlaying: () -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    bottomPadding: PaddingValues,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()
    val currentSort by viewModel.audioSort.collectAsState()
    val tabs = listOf("Tracks", "Albums", "Artists", "Playlists")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSortMenu by remember { mutableStateOf(false) }
    var infoItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargetItem by remember { mutableStateOf<MediaItem?>(null) }
    var deleteTargetItem by remember { mutableStateOf<MediaItem?>(null) }

    val context = LocalContext.current
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.refresh()
            Toast.makeText(context, "Track deleted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Delete canceled", Toast.LENGTH_SHORT).show()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Music",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSearchClick) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.textPrimary)
            }
            Box {
                IconButton(onClick = { showSortMenu = true }) {
                    Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = colors.textPrimary)
                }
                DropdownMenu(
                    expanded = showSortMenu,
                    onDismissRequest = { showSortMenu = false },
                    modifier = Modifier.background(colors.surface)
                ) {
                    listOf(
                        SortMode.NAME_ASC,
                        SortMode.NAME_DESC,
                        SortMode.ARTIST_ASC,
                        SortMode.ALBUM_ASC,
                        SortMode.DATE_DESC,
                        SortMode.DURATION_DESC
                    ).forEach { mode ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = mode.label,
                                    color = if (currentSort == mode) colors.primaryAccent else colors.textPrimary
                                )
                            },
                            onClick = {
                                viewModel.setAudioSort(mode)
                                showSortMenu = false
                            }
                        )
                    }
                }
            }
        }

        // Pill Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(tabs.size) { index ->
                val active = selectedTab == index
                FilterChip(
                    selected = active,
                    onClick = { selectedTab = index },
                    label = { Text(tabs[index], fontWeight = FontWeight.SemiBold) },
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.surface,
                        labelColor = colors.textTertiary,
                        selectedContainerColor = colors.primaryAccent.copy(alpha = 0.16f),
                        selectedLabelColor = colors.primaryAccent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = active,
                        borderColor = colors.glassBorder,
                        selectedBorderColor = colors.primaryAccent
                    )
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        when (selectedTab) {
            0 -> {
                if (state.audioTracks.isEmpty()) {
                    EmptyStateView(
                        title = "No Music Found",
                        subtitle = "Audio files on your device will appear here once scanned.",
                        actionLabel = "Refresh",
                        onAction = { viewModel.refresh() }
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.shuffleAllAudio(state.audioTracks)
                                        onOpenNowPlaying()
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryAccent,
                                        contentColor = Color(0xFF001F24)
                                    )
                                ) {
                                    Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Shuffle All", fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.weight(1f))
                                Text(
                                    text = "${state.audioTracks.size} tracks",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary
                                )
                            }
                        }

                        items(state.audioTracks, key = { it.uriString }) { track ->
                            val isCurrent = track.uriString == state.currentTrackUri
                            MusicTrackRow(
                                track = track,
                                isPlayingThis = isCurrent,
                                onClick = {
                                    viewModel.playAudio(track, state.audioTracks)
                                    onOpenNowPlaying()
                                },
                                onPlayNext = { viewModel.playNextInQueue(track) },
                                onAddToQueue = { viewModel.addToQueue(track) },
                                onToggleFavorite = { viewModel.toggleFavorite(track) },
                                onAddToPlaylist = { playlistTargetItem = track },
                                onShowInfo = { infoItem = track },
                                onDelete = { deleteTargetItem = track }
                            )
                        }
                    }
                }
            }

            1 -> {
                if (state.albums.isEmpty()) {
                    EmptyStateView(title = "No Albums", subtitle = "Album metadata will appear when audio tracks are scanned.")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 16.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.albums, key = { it.id }) { album ->
                            GlassCard(
                                onClick = {
                                    val albumTracks = state.audioTracks.filter {
                                        (it.albumId ?: (it.album ?: "Unknown Album").hashCode().toLong()) == album.id
                                    }
                                    if (albumTracks.isNotEmpty()) {
                                        viewModel.playAudio(albumTracks.first(), albumTracks)
                                        onOpenNowPlaying()
                                    }
                                }
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .background(colors.surfaceElevated),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Album, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(40.dp))
                                        album.artworkUri?.let { art ->
                                            AsyncImage(
                                                model = art,
                                                contentDescription = album.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = album.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${album.artist} • ${album.songCount} songs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                if (state.artists.isEmpty()) {
                    EmptyStateView(title = "No Artists", subtitle = "Artist information will appear when audio tracks are scanned.")
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.artists, key = { it.name }) { artist ->
                            GlassCard(
                                onClick = {
                                    val artistTracks = state.audioTracks.filter {
                                        (it.artist ?: "Unknown Artist") == artist.name
                                    }
                                    if (artistTracks.isNotEmpty()) {
                                        viewModel.playAudio(artistTracks.first(), artistTracks)
                                        onOpenNowPlaying()
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(colors.primaryAccent.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.primaryAccent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text(
                                            "${artist.albumCount} albums • ${artist.songCount} songs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                if (state.playlists.isEmpty()) {
                    EmptyStateView(
                        title = "No Playlists Yet",
                        subtitle = "Create a playlist from any track's menu or the Playlists screen.",
                        icon = Icons.Rounded.QueueMusic
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = 20.dp,
                            bottom = bottomPadding.calculateBottomPadding() + 16.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.playlists, key = { it.id }) { pl ->
                            GlassCard(onClick = { onOpenPlaylist(pl.id, pl.name) }) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = colors.primaryAccent)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                        Text("${pl.itemCount} items", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    infoItem?.let { item ->
        MediaInfoSheet(item = item, onDismiss = { infoItem = null })
    }

    deleteTargetItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deleteTargetItem = null },
            containerColor = colors.surface,
            title = { Text("Delete Track?", color = colors.textPrimary) },
            text = { Text("Permanently delete \"${item.title}\" from your device?", color = colors.textSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTargetItem = null
                        when (val res = MediaDeleteHelper.requestDelete(context, listOf(item.uri))) {
                            is DeleteMediaResult.Deleted -> {
                                viewModel.refresh()
                                Toast.makeText(context, "Track deleted", Toast.LENGTH_SHORT).show()
                            }
                            is DeleteMediaResult.NeedsConfirmation -> deleteLauncher.launch(res.intentSenderRequest)
                            is DeleteMediaResult.Failed -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Text("Delete", color = colors.secondaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetItem = null }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }

    playlistTargetItem?.let { item ->
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { playlistTargetItem = null },
            containerColor = colors.surface,
            title = { Text("Add to Playlist", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.addItemToPlaylist(pl.id, item)
                                    playlistTargetItem = null
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = colors.primaryAccent)
                            Spacer(Modifier.width(10.dp))
                            Text(pl.name, color = colors.textPrimary)
                        }
                    }
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = { newPlaylistName = it },
                        label = { Text("Or create new playlist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newPlaylistName.isNotBlank()) {
                            viewModel.createPlaylistAndAdd(newPlaylistName, item)
                        }
                        playlistTargetItem = null
                    }
                ) {
                    Text("Create & Add", color = colors.primaryAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { playlistTargetItem = null }) {
                    Text("Cancel", color = colors.textTertiary)
                }
            }
        )
    }
}

@Composable
private fun MusicTrackRow(
    track: MediaItem,
    isPlayingThis: Boolean,
    onClick: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onShowInfo: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalMedioColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isPlayingThis) colors.primaryAccent.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                color = if (isPlayingThis) colors.primaryAccent else colors.textPrimary,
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
        Text(
            text = FormatUtils.formatDuration(track.duration),
            style = MaterialTheme.typography.bodySmall,
            color = colors.textTertiary
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = colors.textTertiary)
            }
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                modifier = Modifier.background(colors.surface)
            ) {
                DropdownMenuItem(text = { Text("Play Next", color = colors.textPrimary) }, onClick = { menuExpanded = false; onPlayNext() })
                DropdownMenuItem(text = { Text("Add to Queue", color = colors.textPrimary) }, onClick = { menuExpanded = false; onAddToQueue() })
                DropdownMenuItem(text = { Text("Toggle Favorite", color = colors.textPrimary) }, onClick = { menuExpanded = false; onToggleFavorite() })
                DropdownMenuItem(text = { Text("Add to Playlist", color = colors.textPrimary) }, onClick = { menuExpanded = false; onAddToPlaylist() })
                DropdownMenuItem(text = { Text("Media Info", color = colors.textPrimary) }, onClick = { menuExpanded = false; onShowInfo() })
                DropdownMenuItem(text = { Text("Delete", color = colors.secondaryAccent) }, onClick = { menuExpanded = false; onDelete() })
            }
        }
    }
}
