package com.medio.player.ui.screens.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medio.player.ui.theme.LocalMedioColors

enum class GestureDemoType {
    DOUBLE_TAP,
    LONG_PRESS_2X,
    SWIPE_SEEK,
    VOLUME_SWIPE,
    PINCH_ZOOM
}

data class GestureTutorialStep(
    val title: String,
    val description: String,
    val demoType: GestureDemoType
)

object GestureTutorialCatalog {
    val steps: List<GestureTutorialStep> = listOf(
        GestureTutorialStep(
            title = "Double Tap to Seek",
            description = "Double-tap the left or right side of the screen to skip backward or forward.",
            demoType = GestureDemoType.DOUBLE_TAP
        ),
        GestureTutorialStep(
            title = "Long Press for 2X",
            description = "Press and hold the video to play at 2.0x speed. Release anytime to return to normal.",
            demoType = GestureDemoType.LONG_PRESS_2X
        ),
        GestureTutorialStep(
            title = "Swipe to Seek",
            description = "Swipe horizontally left or right anywhere on the player to jump backward or forward.",
            demoType = GestureDemoType.SWIPE_SEEK
        ),
        GestureTutorialStep(
            title = "Volume Control",
            description = "Swipe up or down on the right side of the screen to smoothly adjust media volume.",
            demoType = GestureDemoType.VOLUME_SWIPE
        ),
        GestureTutorialStep(
            title = "Pinch to Zoom",
            description = "Pinch with two fingers to zoom from 1x to 4x, and drag with two fingers to pan.",
            demoType = GestureDemoType.PINCH_ZOOM
        )
    )

    fun shouldShowTutorial(
        hasCompletedBefore: Boolean,
        isReplayRequested: Boolean
    ): Boolean = !hasCompletedBefore || isReplayRequested
}

@Composable
fun GestureTutorialOverlay(
    onDismiss: () -> Unit
) {
    val colors = LocalMedioColors.current
    var currentStepIndex by remember { mutableIntStateOf(0) }
    val steps = GestureTutorialCatalog.steps
    val step = steps[currentStepIndex]
    val isLastStep = currentStepIndex == steps.lastIndex

    // Consume all pointer events on the backdrop so tutorial taps/drags never trigger underlying player gestures
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.84f))
            .pointerInput(Unit) {
                awaitEachGesture {
                    do {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
                .border(1.dp, colors.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Step ${currentStepIndex + 1} of ${steps.size}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.primaryAccent
                )
                TextButton(onClick = onDismiss) {
                    Text("Skip", color = colors.textTertiary)
                }
            }

            Spacer(Modifier.height(8.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "gestureTutorialStep"
            ) { activeStep ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GestureDemoStage(demoType = activeStep.demoType)

                    Spacer(Modifier.height(18.dp))

                    Text(
                        text = activeStep.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = activeStep.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                steps.indices.forEach { index ->
                    val width by animateDpAsState(
                        targetValue = if (index == currentStepIndex) 22.dp else 8.dp,
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(
                                if (index == currentStepIndex) colors.primaryAccent
                                else colors.textTertiary.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (currentStepIndex > 0) {
                    TextButton(onClick = { currentStepIndex-- }) {
                        Text("Back", color = colors.textSecondary)
                    }
                } else {
                    Spacer(Modifier.width(64.dp))
                }

                Button(
                    onClick = {
                        if (isLastStep) {
                            onDismiss()
                        } else {
                            currentStepIndex++
                        }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryAccent,
                        contentColor = Color(0xFF001F24)
                    )
                ) {
                    Text(
                        text = if (isLastStep) "Finish" else "Next",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GestureDemoStage(demoType: GestureDemoType) {
    val colors = LocalMedioColors.current
    val transition = rememberInfiniteTransition(label = "gestureDemo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "demoPhase"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "demoPulse"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(144.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        when (demoType) {
            GestureDemoType.DOUBLE_TAP -> {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = colors.primaryAccent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Left 2x Tap", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .scale(pulse)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, tint = colors.primaryAccent)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Right 2x Tap", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }

            GestureDemoType.LONG_PRESS_2X -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .scale(pulse)
                            .clip(CircleShape)
                            .background(colors.primaryAccent.copy(alpha = 0.22f))
                            .border(1.5.dp, colors.primaryAccent, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = colors.primaryAccent)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.primaryAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.FastForward, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("2.0x Speed", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            GestureDemoType.SWIPE_SEEK -> {
                val offsetX = (-48f + phase * 96f).dp
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Icon(Icons.Rounded.FastRewind, contentDescription = null, tint = Color.White.copy(alpha = 0.45f))
                        Box(
                            modifier = Modifier
                                .offset(x = offsetX)
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color(0xFF001F24), modifier = Modifier.size(20.dp))
                        }
                        Icon(Icons.Rounded.FastForward, contentDescription = null, tint = Color.White.copy(alpha = 0.45f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Swipe Left / Right", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                }
            }

            GestureDemoType.VOLUME_SWIPE -> {
                val offsetY = (24f - phase * 48f).dp
                val barLevel = (0.25f + phase * 0.65f).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = colors.primaryAccent)
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .width(8.dp)
                                .height(72.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(barLevel)
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.primaryAccent)
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .offset(y = offsetY)
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.primaryAccent.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = Color(0xFF001F24), modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                        Text("Right Side", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
                    }
                }
            }

            GestureDemoType.PINCH_ZOOM -> {
                val spread = (14f + phase * 26f).dp
                val boxScale = 0.85f + phase * 0.35f
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .scale(boxScale)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.5.dp, colors.primaryAccent.copy(alpha = 0.65f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.ZoomOutMap, contentDescription = null, tint = colors.primaryAccent, modifier = Modifier.alpha(0.9f))
                    }
                    Box(
                        modifier = Modifier
                            .offset(x = -spread, y = -spread / 2)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = spread, y = spread / 2)
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                }
            }
        }
    }
}
