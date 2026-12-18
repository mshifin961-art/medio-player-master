package com.medio.player.ui.screens.library

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import com.medio.player.ui.components.MediaInfoSheet
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun VideoLibraryScreen(
    onSearchClick: () -> Unit,
    onPlayVideo: (uri: String, title: String?) -> Unit,
    bottomPadding: PaddingValues,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsState()
    val currentSort by viewModel.videoSort.collectAsState()

    var isGrid by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableIntStateOf(0) }
    var infoItem by remember { mutableStateOf<MediaItem?>(null) }
    var playlistTargets by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var deleteTargets by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<String>>(emptySet()) }

    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectionMode = false
            selectedUris = emptySet()
            viewModel.refresh()
            Toast.makeText(context, "Video(s) deleted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Delete canceled", Toast.LENGTH_SHORT).show()
        }
    }

    val filters = listOf("All Videos", "HD & 4K", "Long (>10m)")
    val filteredVideos = remember(state.videos, selectedFilter) {
        when (selectedFilter) {
            1 -> state.videos.filter { it.width >= 1280 || it.height >= 720 }
            2 -> state.videos.filter { it.duration >= 10 * 60 * 1000L }
            else -> state.videos
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        if (selectionMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { selectionMode = false; selectedUris = emptySet() }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Cancel Selection", tint = colors.textPrimary)
                }
                Text(
                    text = "${selectedUris.size} selected",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (selectedUris.isNotEmpty()) {
                    val chosen = filteredVideos.filter { it.uriString in selectedUris }
                    IconButton(onClick = { playlistTargets = chosen }) {
                        Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = "Add to Playlist", tint = colors.primaryAccent)
                    }
                    IconButton(onClick = { deleteTargets = chosen }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete Selected", tint = colors.secondaryAccent)
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Videos",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { selectionMode = true }) {
                    Icon(Icons.Rounded.Checklist, contentDescription = "Select Multiple", tint = colors.textPrimary)
                }
                IconButton(onClick = { isGrid = !isGrid }) {
                    Icon(
                        imageVector = if (isGrid) Icons.AutoMirrored.Rounded.ViewList else Icons.Rounded.GridView,
                        contentDescription = "Toggle View",
                        tint = colors.textPrimary
                    )
                }
                IconButton(onClick = onSearchClick) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search", tint = colors.textPrimary)
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort", tint = colors.textPrimary)
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        modifier = Modifier.background(colors.surface)
                    ) {
                        listOf(
                            SortMode.DATE_DESC,
                            SortMode.DATE_ASC,
                            SortMode.NAME_ASC,
                            SortMode.NAME_DESC,
                            SortMode.SIZE_DESC,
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
                                    viewModel.setVideoSort(mode)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filters.size) { index ->
                val active = selectedFilter == index
                FilterChip(
                    selected = active,
                    onClick = { selectedFilter = index },
                    label = { Text(filters[index], fontWeight = FontWeight.SemiBold) },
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

        if (filteredVideos.isEmpty()) {
            EmptyStateView(
                title = "No Videos Found",
                subtitle = "Videos stored on your device will appear here.",
                icon = Icons.Rounded.VideoLibrary,
                actionLabel = "Refresh",
                onAction = { viewModel.refresh() }
            )
        } else if (isGrid) {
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
                items(filteredVideos, key = { it.uriString }) { video ->
                    val isSelected = video.uriString in selectedUris
                    VideoGridCard(
                        item = video,
                        isSelected = isSelected,
                        onClick = {
                            if (selectionMode) {
                                selectedUris = if (isSelected) selectedUris - video.uriString else selectedUris + video.uriString
                            } else {
                                onPlayVideo(video.uriString, video.title)
                            }
                        },
                        onLongClick = {
                            selectionMode = true
                            selectedUris = selectedUris + video.uriString
                        },
                        onAddToPlaylist = { playlistTargets = listOf(video) },
                        onInfoClick = { infoItem = video },
                        onDeleteClick = { deleteTargets = listOf(video) }
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 20.dp,
                    end = 20.dp,
                    bottom = bottomPadding.calculateBottomPadding() + 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredVideos, key = { it.uriString }) { video ->
                    val isSelected = video.uriString in selectedUris
                    VideoListRow(
                        item = video,
                        isSelected = isSelected,
                        onClick = {
                            if (selectionMode) {
                                selectedUris = if (isSelected) selectedUris - video.uriString else selectedUris + video.uriString
                            } else {
                                onPlayVideo(video.uriString, video.title)
                            }
                        },
                        onLongClick = {
                            selectionMode = true
                            selectedUris = selectedUris + video.uriString
                        },
                        onAddToPlaylist = { playlistTargets = listOf(video) },
                        onInfoClick = { infoItem = video },
                        onDeleteClick = { deleteTargets = listOf(video) }
                    )
                }
            }
        }
    }

    infoItem?.let { item ->
        MediaInfoSheet(item = item, onDismiss = { infoItem = null })
    }

    if (playlistTargets.isNotEmpty()) {
        var newPlaylistName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { playlistTargets = emptyList() },
            containerColor = colors.surface,
            title = { Text("Add ${playlistTargets.size} Video(s) to Playlist", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.playlists.forEach { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.addItemsToPlaylist(pl.id, playlistTargets)
                                    playlistTargets = emptyList()
                                    selectionMode = false
                                    selectedUris = emptySet()
                                    Toast.makeText(context, "Added to ${pl.name}", Toast.LENGTH_SHORT).show()
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = colors.primaryAccent)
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
                            viewModel.createPlaylistAndAddAll(newPlaylistName, playlistTargets)
                            selectionMode = false
                            selectedUris = emptySet()
                            Toast.makeText(context, "Added to $newPlaylistName", Toast.LENGTH_SHORT).show()
                        }
                        playlistTargets = emptyList()
                    }
                ) { Text("Create & Add", color = colors.primaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { playlistTargets = emptyList() }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }

    if (deleteTargets.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { deleteTargets = emptyList() },
            containerColor = colors.surface,
            title = { Text("Delete ${deleteTargets.size} Video(s)?", color = colors.textPrimary) },
            text = {
                val msg = if (deleteTargets.size == 1) {
                    "Permanently delete \"${deleteTargets.first().title}\" from your device?"
                } else {
                    "Permanently delete ${deleteTargets.size} selected videos from your device?"
                }
                Text(msg, color = colors.textSecondary)
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val uris = deleteTargets.map { it.uri }
                        deleteTargets = emptyList()
                        when (val res = MediaDeleteHelper.requestDelete(context, uris)) {
                            is DeleteMediaResult.Deleted -> {
                                selectionMode = false
                                selectedUris = emptySet()
                                viewModel.refresh()
                                Toast.makeText(context, "Video(s) deleted", Toast.LENGTH_SHORT).show()
                            }
                            is DeleteMediaResult.NeedsConfirmation -> deleteLauncher.launch(res.intentSenderRequest)
                            is DeleteMediaResult.Failed -> Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                        }
                    }
                ) { Text("Delete", color = colors.secondaryAccent) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargets = emptyList() }) { Text("Cancel", color = colors.textTertiary) }
            }
        )
    }
}

@Composable
private fun VideoGridCard(
    item: MediaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onInfoClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.primaryAccent else colors.glassBorder)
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
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = colors.primaryAccent,
                        modifier = Modifier.align(Alignment.TopEnd).padding(6.dp)
                    )
                }
                item.resolutionLabel?.let { res ->
                    Text(
                        text = res,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.primaryAccent,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp)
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
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.bucketDisplayName ?: FormatUtils.formatFileSize(item.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        modifier = Modifier.background(colors.surface)
                    ) {
                        DropdownMenuItem(text = { Text("Add to Playlist", color = colors.textPrimary) }, onClick = { menuExpanded = false; onAddToPlaylist() })
                        DropdownMenuItem(text = { Text("Media Info", color = colors.textPrimary) }, onClick = { menuExpanded = false; onInfoClick() })
                        DropdownMenuItem(text = { Text("Delete", color = colors.secondaryAccent) }, onClick = { menuExpanded = false; onDeleteClick() })
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    item: MediaItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onInfoClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.primaryAccent else colors.glassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(116.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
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
                Text(
                    text = FormatUtils.formatDuration(item.duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(item.resolutionLabel, FormatUtils.formatFileSize(item.size), item.bucketDisplayName).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = "More", tint = colors.textTertiary)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier.background(colors.surface)
                ) {
                    DropdownMenuItem(text = { Text("Add to Playlist", color = colors.textPrimary) }, onClick = { menuExpanded = false; onAddToPlaylist() })
                    DropdownMenuItem(text = { Text("Media Info", color = colors.textPrimary) }, onClick = { menuExpanded = false; onInfoClick() })
                    DropdownMenuItem(text = { Text("Delete", color = colors.secondaryAccent) }, onClick = { menuExpanded = false; onDeleteClick() })
                }
            }
        }
    }
}
