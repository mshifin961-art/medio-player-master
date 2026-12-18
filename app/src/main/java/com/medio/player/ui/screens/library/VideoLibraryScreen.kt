package com.medio.player.ui.screens.library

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.medio.player.core.model.MediaItem
import com.medio.player.core.model.SortMode
import com.medio.player.core.utils.FormatUtils
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.GlassCard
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
    val state by viewModel.uiState.collectAsState()
    val currentSort by viewModel.videoSort.collectAsState()
    var isGrid by remember { mutableStateOf(true) }
    var showSortMenu by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableIntStateOf(0) }
    var infoItem by remember { mutableStateOf<MediaItem?>(null) }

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
                    Icon(Icons.Rounded.Sort, contentDescription = "Sort", tint = colors.textPrimary)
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
                    VideoGridCard(
                        item = video,
                        onClick = { onPlayVideo(video.uriString, video.title) },
                        onInfoClick = { infoItem = video }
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
                    VideoListRow(
                        item = video,
                        onClick = { onPlayVideo(video.uriString, video.title) },
                        onInfoClick = { infoItem = video }
                    )
                }
            }
        }
    }

    infoItem?.let { item ->
        MediaInfoSheet(item = item, onDismiss = { infoItem = null })
    }
}

@Composable
private fun VideoGridCard(
    item: MediaItem,
    onClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(onClick = onClick) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(colors.surfaceElevated)
            ) {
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
                IconButton(onClick = onInfoClick, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Info, contentDescription = "Info", tint = colors.textTertiary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun VideoListRow(
    item: MediaItem,
    onClick: () -> Unit,
    onInfoClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(onClick = onClick) {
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
            IconButton(onClick = onInfoClick) {
                Icon(Icons.Rounded.Info, contentDescription = "Info", tint = colors.textTertiary)
            }
        }
    }
}
