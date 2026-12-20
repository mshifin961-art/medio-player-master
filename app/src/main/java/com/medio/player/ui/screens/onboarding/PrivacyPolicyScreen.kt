package com.medio.player.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MedioLogoMark
import com.medio.player.ui.theme.LocalMedioColors

data class PrivacyPolicySection(
    val title: String,
    val body: String,
    val icon: ImageVector
)

object PrivacyPolicyCatalog {
    const val CURRENT_POLICY_VERSION = 1
    const val EFFECTIVE_YEAR = "2026"

    fun needsConsent(
        acceptedVersion: Int,
        currentVersion: Int = CURRENT_POLICY_VERSION
    ): Boolean = acceptedVersion < currentVersion

    val sections: List<PrivacyPolicySection> = listOf(
        PrivacyPolicySection(
            title = "1. Local-First Media Player",
            body = "MEDIO Player V2 is designed to play audio and video files directly on your device. " +
                "We do not operate user accounts, cloud sync, analytics SDKs, advertising networks, or behavioral tracking.",
            icon = Icons.Rounded.Security
        ),
        PrivacyPolicySection(
            title = "2. Media & Storage Permissions",
            body = "MEDIO requests access to your device's video and audio libraries (READ_MEDIA_VIDEO, READ_MEDIA_AUDIO, " +
                "or READ_EXTERNAL_STORAGE on older Android versions) solely to scan, organize, and play your local media files. " +
                "File deletion occurs only when you explicitly confirm a system deletion prompt.",
            icon = Icons.Rounded.FolderOpen
        ),
        PrivacyPolicySection(
            title = "3. Playback Notifications",
            body = "On Android 13 and above, MEDIO requests notification permission (POST_NOTIFICATIONS) to display " +
                "media playback controls in the notification shade and lock screen during background audio playback.",
            icon = Icons.Rounded.NotificationsActive
        ),
        PrivacyPolicySection(
            title = "4. Data Stored Locally on Your Device",
            body = "Playlists, favorites, playback history and resume positions, equalizer settings, saved stream URLs, " +
                "and your Privacy Policy consent version are stored locally on your device using Room Database and Android DataStore. " +
                "You can clear playback history at any time in Settings.",
            icon = Icons.Rounded.Storage
        ),
        PrivacyPolicySection(
            title = "5. External Apps & Network Streams",
            body = "When you open a file from another app (such as Telegram or a file manager), MEDIO reads only the shared URI " +
                "provided by Android. Network access (INTERNET) is used only when you choose to play a network stream URL or load an M3U/M3U8 playlist. " +
                "Optional custom HTTP headers are kept in memory for playback and are not sent to any third-party tracking service.",
            icon = Icons.Rounded.Public
        ),
        PrivacyPolicySection(
            title = "6. Your Control & Updates",
            body = "You may revoke media or notification permissions at any time from Android system settings. " +
                "If this Privacy Policy is materially updated in the future, MEDIO will ask you to review and accept the updated version.",
            icon = Icons.Rounded.Lock
        )
    )
}

@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    val colors = LocalMedioColors.current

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
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Privacy Policy",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.textPrimary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primaryAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            MedioLogoMark(size = 24.dp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MEDIO Player V2 Privacy Policy",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                            Text(
                                text = "Policy Version ${PrivacyPolicyCatalog.CURRENT_POLICY_VERSION} • Effective ${PrivacyPolicyCatalog.EFFECTIVE_YEAR}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        }
                    }
                }
            }

            items(PrivacyPolicyCatalog.sections, key = { it.title }) { section ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primaryAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = section.icon,
                                contentDescription = null,
                                tint = colors.primaryAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = section.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = section.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
