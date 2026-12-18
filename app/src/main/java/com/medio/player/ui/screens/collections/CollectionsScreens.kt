package com.medio.player.ui.screens.collections

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.core.model.MediaType
import com.medio.player.core.utils.FormatUtils
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onPlayVideo: (String, String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val favorites by viewModel.favorites.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SimpleTopBar(title = "Favorites", onBack = onBack)
        if (favorites.isEmpty()) {
            EmptyStateView(
                title = "No Favorites Yet",
                subtitle = "Tap the heart icon on any song or track to save it here.",
                icon = Icons.Rounded.Favorite
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(favorites, key = { it.uriString }) { item ->
                    GlassCard(
                        onClick = {
                            if (item.mediaType == MediaType.VIDEO) onPlayVideo(item.uriString, item.title)
                            else {
                                viewModel.playAudio(item, favorites.filter { it.mediaType == MediaType.AUDIO })
                                onOpenNowPlaying()
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(item.artist ?: FormatUtils.formatDuration(item.duration), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = { viewModel.toggleFavorite(item) }) {
                                Icon(Icons.Rounded.Favorite, contentDescription = "Remove", tint = colors.secondaryAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentlyPlayedScreen(
    onBack: () -> Unit,
    onPlayVideo: (String, String?) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val history by viewModel.recentHistory.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text("Recently Played", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
            if (history.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearHistory() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = colors.secondaryAccent)
                }
            }
        }

        if (history.isEmpty()) {
            EmptyStateView(
                title = "No Playback History",
                subtitle = "Videos and songs you play will appear here.",
                icon = Icons.Rounded.History
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(history, key = { it.uriString }) { entry ->
                    GlassCard(
                        onClick = {
                            if (entry.mediaType == MediaType.VIDEO) onPlayVideo(entry.uriString, entry.title)
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (entry.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "${FormatUtils.formatDuration(entry.lastPositionMs)} / ${FormatUtils.formatDuration(entry.durationMs)}",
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
}

@Composable
fun PlaylistsScreen(
    onBack: () -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val playlists by viewModel.playlists.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<com.medio.player.core.model.Playlist?>(null) }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = colors.primaryAccent,
                contentColor = Color(0xFF001F24)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New Playlist")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
        ) {
            SimpleTopBar(title = "Playlists", onBack = onBack)
            if (playlists.isEmpty()) {
                EmptyStateView(
                    title = "No Playlists",
                    subtitle = "Tap + to create your first custom playlist.",
                    icon = Icons.AutoMirrored.Rounded.QueueMusic
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(playlists, key = { it.id }) { pl ->
                        GlassCard(onClick = { onOpenPlaylist(pl.id, pl.name) }) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = colors.primaryAccent)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pl.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                    Text("${pl.itemCount} items", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                                }
                                IconButton(onClick = { renameTarget = pl }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Rename", tint = colors.textTertiary)
                                }
                                IconButton(onClick = { viewModel.deletePlaylist(pl.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.textTertiary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = colors.surface,
            title = { Text("New Playlist", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.createPlaylist(name)
                        showCreateDialog = false
                    }
                ) { Text("Create", color = colors.primaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = colors.surface,
            title = { Text("Rename Playlist", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renamePlaylist(target.id, newName)
                        renameTarget = null
                    }
                ) { Text("Save", color = colors.primaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }
}

@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    playlistName: String,
    onBack: () -> Unit,
    onPlayVideo: (String, String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val items by viewModel.observePlaylistItems(playlistId).collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        SimpleTopBar(title = playlistName, onBack = onBack)
        if (items.isEmpty()) {
            EmptyStateView(
                title = "Playlist is Empty",
                subtitle = "Add tracks to this playlist from the Music Library."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.uriString }) { track ->
                    GlassCard(
                        onClick = {
                            if (track.mediaType == MediaType.VIDEO) {
                                onPlayVideo(track.uriString, track.title)
                            } else {
                                viewModel.playAudio(track, items.filter { it.mediaType == MediaType.AUDIO })
                                onOpenNowPlaying()
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (track.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(track.artist ?: FormatUtils.formatDuration(track.duration), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                            }
                            IconButton(onClick = { viewModel.removeItemFromPlaylist(playlistId, track.uriString) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun QueueScreen(
    onBack: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val queue by viewModel.queue.collectAsState()
    val current by viewModel.currentTrack.collectAsState()
    var showSaveDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text("Up Next (${queue.size})", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary, modifier = Modifier.weight(1f))
            if (queue.isNotEmpty()) {
                IconButton(onClick = { showSaveDialog = true }) {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Save as Playlist", tint = colors.primaryAccent)
                }
                IconButton(onClick = { viewModel.clearQueue() }) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Queue", tint = colors.secondaryAccent)
                }
            }
        }

        if (queue.isEmpty()) {
            EmptyStateView(
                title = "Queue is Empty",
                subtitle = "Play any song or add tracks to build your Up Next queue.",
                icon = Icons.AutoMirrored.Rounded.QueueMusic
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(queue, key = { index, item -> "${index}_${item.uriString}" }) { index, item ->
                    val isCurrent = item.uriString == current?.uriString
                    var dragAccum by remember { mutableStateOf(0f) }
                    GlassCard(
                        modifier = Modifier.pointerInput(index, queue.size) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragAccum = 0f },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccum += dragAmount.y
                                    val rowHeightPx = 140f
                                    if (dragAccum > rowHeightPx && index < queue.lastIndex) {
                                        viewModel.moveQueueItem(index, index + 1)
                                        dragAccum = 0f
                                    } else if (dragAccum < -rowHeightPx && index > 0) {
                                        viewModel.moveQueueItem(index, index - 1)
                                        dragAccum = 0f
                                    }
                                }
                            )
                        },
                        onClick = { viewModel.playQueueIndex(index) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(if (isCurrent) colors.primaryAccent.copy(alpha = 0.08f) else Color.Transparent)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.DragHandle,
                                contentDescription = "Drag to reorder",
                                tint = colors.textTertiary
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = if (isCurrent) colors.primaryAccent else colors.textTertiary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) colors.primaryAccent else colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(item.artist ?: "Unknown Artist", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                            }
                            if (index > 0) {
                                IconButton(onClick = { viewModel.moveQueueItem(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move Up", tint = colors.textTertiary)
                                }
                            }
                            if (index < queue.lastIndex) {
                                IconButton(onClick = { viewModel.moveQueueItem(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move Down", tint = colors.textTertiary)
                                }
                            }
                            IconButton(onClick = { viewModel.removeFromQueue(index) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove", tint = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = colors.surface,
            title = { Text("Save Queue as Playlist", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveQueueAsPlaylist(name)
                        showSaveDialog = false
                    }
                ) { Text("Save", color = colors.primaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }
}

@Composable
fun SearchScreen(
    onBack: () -> Unit,
    onPlayVideo: (String, String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: CollectionsViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val query by viewModel.searchQuery.collectAsState()
    val results by viewModel.searchResults.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text("Search videos, songs, artists, albums...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primaryAccent) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
        }

        if (query.isBlank()) {
            EmptyStateView(
                title = "Search Your Library",
                subtitle = "Find videos, tracks, artists, albums, or folders instantly.",
                icon = Icons.Rounded.Search
            )
        } else if (results.isEmpty()) {
            EmptyStateView(
                title = "No Matches",
                subtitle = "Try a different keyword for \"$query\".",
                icon = Icons.Rounded.Search
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { it.uriString }) { item ->
                    GlassCard(
                        onClick = {
                            if (item.mediaType == MediaType.VIDEO) {
                                onPlayVideo(item.uriString, item.title)
                            } else {
                                viewModel.playAudio(item, results.filter { it.mediaType == MediaType.AUDIO })
                                onOpenNowPlaying()
                            }
                        }
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = item.artist ?: item.bucketDisplayName ?: FormatUtils.formatDuration(item.duration),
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
}

@Composable
private fun SimpleTopBar(title: String, onBack: () -> Unit) {
    val colors = LocalMedioColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
