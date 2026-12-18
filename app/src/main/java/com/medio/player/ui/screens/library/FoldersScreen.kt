package com.medio.player.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.core.model.MediaType
import com.medio.player.core.utils.FormatUtils
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun FoldersScreen(
    onOpenFolder: (bucketId: String, name: String, mediaType: MediaType) -> Unit,
    bottomPadding: PaddingValues,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Text(
            text = "Folders",
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
        )

        if (state.folders.isEmpty()) {
            EmptyStateView(
                title = "No Media Folders",
                subtitle = "Folders containing audio or video files will appear here.",
                icon = Icons.Rounded.Folder,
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
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.folders, key = { "${it.mediaType}_${it.bucketId}" }) { folder ->
                    GlassCard(
                        onClick = { onOpenFolder(folder.bucketId, folder.bucketDisplayName, folder.mediaType) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (folder.mediaType == MediaType.VIDEO) colors.primaryAccent.copy(alpha = 0.14f)
                                        else colors.secondaryAccent.copy(alpha = 0.14f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (folder.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                    contentDescription = null,
                                    tint = if (folder.mediaType == MediaType.VIDEO) colors.primaryAccent else colors.secondaryAccent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = folder.bucketDisplayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${folder.mediaCount} ${if (folder.mediaType == MediaType.VIDEO) "videos" else "tracks"} • ${FormatUtils.formatDuration(folder.totalDurationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (folder.isHidden) viewModel.unhideFolder(folder.bucketId)
                                    else viewModel.hideFolder(folder.bucketId, folder.bucketDisplayName)
                                }
                            ) {
                                Icon(
                                    imageVector = if (folder.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (folder.isHidden) "Unhide Folder" else "Hide Folder",
                                    tint = colors.textTertiary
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
fun FolderDetailScreen(
    bucketId: String,
    folderName: String,
    mediaType: MediaType,
    onBack: () -> Unit,
    onPlayVideo: (uri: String, title: String?) -> Unit,
    onOpenNowPlaying: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val items by viewModel.folderItems.collectAsState()

    LaunchedEffect(bucketId, mediaType) {
        viewModel.loadFolderItems(bucketId, mediaType)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.textPrimary)
            }
            Text(
                text = folderName,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (items.isEmpty()) {
            EmptyStateView(
                title = "Empty Folder",
                subtitle = "No playable files found in this folder."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.uriString }) { item ->
                    GlassCard(
                        onClick = {
                            if (item.mediaType == MediaType.VIDEO) {
                                onPlayVideo(item.uriString, item.title)
                            } else {
                                viewModel.playAudio(item, items)
                                onOpenNowPlaying()
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (item.mediaType == MediaType.VIDEO) Icons.Rounded.VideoLibrary else Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.primaryAccent
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(FormatUtils.formatDuration(item.duration), style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                            }
                        }
                    }
                }
            }
        }
    }
}
