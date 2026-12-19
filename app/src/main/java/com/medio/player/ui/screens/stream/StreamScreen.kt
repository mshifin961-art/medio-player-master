package com.medio.player.ui.screens.stream

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.core.stream.SavedStream
import com.medio.player.core.stream.StreamType
import com.medio.player.core.stream.StreamUrlAnalyzer
import com.medio.player.ui.components.EmptyStateView
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun StreamScreen(
    onBack: () -> Unit,
    onPlayStream: (url: String, title: String?) -> Unit,
    onOpenM3uPlaylist: (url: String) -> Unit,
    viewModel: StreamViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val savedStreams by viewModel.savedStreams.collectAsState()
    val recentStreams by viewModel.recentStreams.collectAsState()

    var urlInput by rememberSaveable { mutableStateOf("") }
    var titleInput by rememberSaveable { mutableStateOf("") }
    var userAgentInput by rememberSaveable { mutableStateOf("") }
    var refererInput by rememberSaveable { mutableStateOf("") }
    var showHeaders by rememberSaveable { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val detectedType = remember(urlInput) { StreamUrlAnalyzer.analyze(urlInput) }

    fun launchStream(url: String, title: String?, ua: String?, ref: String?, forcePlaylist: Boolean = false) {
        val type = viewModel.prepareAndRecordStream(url, title, ua, ref)
        if (type == StreamType.INVALID) {
            validationError = "Enter a valid http://, https://, or rtsp:// stream URL."
            return
        }
        validationError = null
        if (forcePlaylist || type == StreamType.M3U_PLAYLIST) {
            onOpenM3uPlaylist(url.trim())
        } else {
            onPlayStream(url.trim(), title?.takeIf { it.isNotBlank() } ?: type.label)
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
            Icon(Icons.Rounded.LiveTv, contentDescription = null, tint = colors.primaryAccent)
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Network Stream",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "HLS • DASH • RTSP • M3U / M3U8",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryAccent
                            )
                            if (urlInput.isNotBlank()) {
                                Text(
                                    text = detectedType.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (detectedType == StreamType.INVALID) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        colors.secondaryAccent
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(colors.surfaceElevated)
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                validationError = null
                            },
                            label = { Text("Stream or M3U URL") },
                            placeholder = { Text("https://... (.m3u8, .mpd, .m3u) or rtsp://...") },
                            leadingIcon = { Icon(Icons.Rounded.Link, contentDescription = null, tint = colors.primaryAccent) },
                            trailingIcon = {
                                if (urlInput.isNotEmpty()) {
                                    IconButton(onClick = { urlInput = ""; validationError = null }) {
                                        Icon(Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textTertiary)
                                    }
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Stream Name (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showHeaders = !showHeaders }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Request Headers (Optional)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                            Icon(
                                imageVector = if (showHeaders) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.textTertiary
                            )
                        }

                        AnimatedVisibility(visible = showHeaders) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = userAgentInput,
                                    onValueChange = { userAgentInput = it },
                                    label = { Text("User-Agent") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = refererInput,
                                    onValueChange = { refererInput = it },
                                    label = { Text("Referer") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        validationError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    launchStream(urlInput, titleInput, userAgentInput, refererInput)
                                },
                                enabled = urlInput.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryAccent,
                                    contentColor = Color(0xFF001F24)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (detectedType == StreamType.M3U_PLAYLIST) "Open Playlist" else "Play Stream",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            IconButton(
                                onClick = {
                                    if (detectedType == StreamType.INVALID) {
                                        validationError = "Enter a valid stream URL before saving."
                                    } else {
                                        viewModel.saveStream(urlInput, titleInput, userAgentInput, refererInput)
                                    }
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                            ) {
                                Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save Stream", tint = colors.primaryAccent)
                            }
                        }

                        if (detectedType == StreamType.HLS) {
                            OutlinedButton(
                                onClick = {
                                    launchStream(urlInput, titleInput, userAgentInput, refererInput, forcePlaylist = true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = null, tint = colors.primaryAccent)
                                Spacer(Modifier.width(8.dp))
                                Text("Load M3U8 as Channel Playlist", color = colors.primaryAccent)
                            }
                        }
                    }
                }
            }

            if (savedStreams.isNotEmpty()) {
                item {
                    Text("Saved Streams", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                }
                items(savedStreams, key = { "saved_${it.url}" }) { item ->
                    StreamEntryCard(
                        item = item,
                        onPlay = {
                            launchStream(item.url, item.title, item.userAgent, item.referer)
                        },
                        onDelete = { viewModel.removeSavedStream(item.url) }
                    )
                }
            }

            if (recentStreams.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Recently Played Streams", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        }
                        IconButton(onClick = { viewModel.clearRecentStreams() }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear Recent", tint = colors.secondaryAccent)
                        }
                    }
                }
                items(recentStreams, key = { "recent_${it.url}" }) { item ->
                    StreamEntryCard(
                        item = item,
                        onPlay = {
                            launchStream(item.url, item.title, item.userAgent, item.referer)
                        },
                        onDelete = null
                    )
                }
            }

            if (savedStreams.isEmpty() && recentStreams.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Ready to Stream",
                        subtitle = "Paste an HLS (.m3u8), DASH (.mpd), RTSP, or IPTV M3U playlist URL above.",
                        icon = Icons.Rounded.LiveTv
                    )
                }
            }
        }
    }
}

@Composable
private fun StreamEntryCard(
    item: SavedStream,
    onPlay: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val colors = LocalMedioColors.current
    GlassCard(onClick = onPlay) {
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
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.streamType.label} • ${item.url}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = colors.textTertiary)
                }
            }
        }
    }
}
