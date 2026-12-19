package com.medio.player.ui.screens.stream

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.core.stream.M3uChannel
import com.medio.player.core.stream.StreamSessionHeaders
import com.medio.player.core.stream.StreamUrlAnalyzer
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.ErrorStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun M3uChannelListScreen(
    playlistUrl: String,
    onBack: () -> Unit,
    onChannelSelected: (streamUrl: String, title: String) -> Unit,
    viewModel: StreamViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.playlistState.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var showSearch by remember { mutableStateOf(false) }

    LaunchedEffect(playlistUrl) {
        viewModel.loadPlaylist(playlistUrl)
    }

    val filteredChannels = remember(state.channels, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            state.channels
        } else {
            state.channels.filter { ch ->
                ch.name.contains(q, ignoreCase = true) ||
                    channelGroupMatch(ch, q) ||
                    ch.tvgId?.contains(q, ignoreCase = true) == true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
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
                text = "Channels",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            if (!state.isLoading && state.errorMessage == null && state.channels.isNotEmpty()) {
                IconButton(onClick = { showSearch = !showSearch }) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search Channels", tint = colors.textPrimary)
                }
            }
        }

        if (showSearch && state.channels.isNotEmpty()) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search channels or groups...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.primaryAccent) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = colors.primaryAccent)
                        Spacer(Modifier.height(12.dp))
                        Text("Loading playlist...", color = colors.textSecondary)
                    }
                }
            }

            state.errorMessage != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    ErrorStateView(
                        message = state.errorMessage!!,
                        onRetry = { viewModel.loadPlaylist(playlistUrl) }
                    )
                }
            }

            state.channels.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "No Channels Found",
                        subtitle = "The playlist did not contain any valid stream URLs.",
                        icon = Icons.AutoMirrored.Rounded.QueueMusic,
                        actionLabel = "Retry",
                        onAction = { viewModel.loadPlaylist(playlistUrl) }
                    )
                }
            }

            filteredChannels.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "No Matching Channels",
                        subtitle = "Try a different keyword for \"$searchQuery\".",
                        icon = Icons.Rounded.Search
                    )
                }
            }

            else -> {
                Text(
                    text = "${filteredChannels.size} channels",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textTertiary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                )
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredChannels, key = { "${it.name}_${it.streamUrl}" }) { channel ->
                        ChannelRowCard(
                            channel = channel,
                            onClick = {
                                val headers = StreamUrlAnalyzer.buildHeaders(channel.userAgent, channel.referer)
                                if (headers.isNotEmpty()) {
                                    StreamSessionHeaders.put(channel.streamUrl, headers)
                                }
                                viewModel.prepareAndRecordStream(
                                    url = channel.streamUrl,
                                    title = channel.name,
                                    userAgent = channel.userAgent,
                                    referer = channel.referer
                                )
                                onChannelSelected(channel.streamUrl, channel.name)
                            }
                        )
                    }
                }
            }
        }
    }
}

private fun channelGroupMatch(channel: M3uChannel, query: String): Boolean =
    channel.group?.contains(query, ignoreCase = true) == true

@Composable
private fun ChannelRowCard(
    channel: M3uChannel,
    onClick: () -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = colors.primaryAccent)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                channel.group?.let { group ->
                    Text(
                        text = group,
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
