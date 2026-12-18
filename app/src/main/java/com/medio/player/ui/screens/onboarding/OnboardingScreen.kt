package com.medio.player.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.components.MedioLogoMark
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun OnboardingScreen(
    hasPermission: Boolean,
    onRequestPermissions: () -> Unit,
    onContinue: () -> Unit
) {
    val colors = LocalMedioColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(colors.background, colors.surface, colors.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.5f))

        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(colors.primaryAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            MedioLogoMark(size = 52.dp)
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "Cinema & Studio Sound,\nPerfected.",
            style = MaterialTheme.typography.displaySmall,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(12.dp))

        Text(
            text = "MEDIO Player V2 brings hardware-accelerated video, multi-band audio effects, and effortless library organization.",
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textTertiary,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(32.dp))

        PermissionRationaleCard(
            icon = Icons.Rounded.FolderOpen,
            title = "Music & Video Access",
            description = "Required to scan, organize, and play local audio and video files stored on your device.",
            accent = colors.primaryAccent
        )

        Spacer(Modifier.height(12.dp))

        PermissionRationaleCard(
            icon = Icons.Rounded.NotificationsActive,
            title = "Media Playback Controls",
            description = "Enables background music playback with lock-screen and notification media controls.",
            accent = colors.secondaryAccent
        )

        Spacer(Modifier.weight(1f))

        Button(
            onClick = {
                if (hasPermission) onContinue() else onRequestPermissions()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primaryAccent,
                contentColor = Color(0xFF001F24)
            )
        ) {
            Text(
                text = if (hasPermission) "Start Listening & Watching" else "Grant Access & Continue",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (!hasPermission) {
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onContinue) {
                Text("Continue without scanning", color = colors.textTertiary)
            }
        }
    }
}

@Composable
private fun PermissionRationaleCard(
    icon: ImageVector,
    title: String,
    description: String,
    accent: Color
) {
    val colors = LocalMedioColors.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(text = description, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
            }
        }
    }
}
