package com.medio.player.ui.screens.effects

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medio.player.core.model.EqualizerPreset
import com.medio.player.ui.components.GlassCard
import com.medio.player.ui.theme.LocalMedioColors

@Composable
fun EqualizerScreen(
    onBack: () -> Unit,
    viewModel: EqualizerViewModel = hiltViewModel()
) {
    val colors = LocalMedioColors.current
    val state by viewModel.uiState.collectAsState()
    val fx = state.effects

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
                text = "Audio Effects & EQ",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = fx.equalizerEnabled,
                onCheckedChange = { viewModel.setEqualizerEnabled(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color(0xFF001F24),
                    checkedTrackColor = colors.primaryAccent
                )
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Presets
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EqualizerPreset.entries) { preset ->
                        val active = state.preset == preset
                        FilterChip(
                            selected = active,
                            onClick = { viewModel.selectPreset(preset) },
                            label = { Text(preset.label, fontWeight = FontWeight.SemiBold) },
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
            }

            // Equalizer Bands Card
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Equalizer Bands", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        if (!fx.equalizerSupported) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Start playing an audio track to attach the device hardware equalizer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textTertiary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        fx.bands.forEach { band ->
                            val freqLabel = if (band.centerFreqHz >= 1000) "${band.centerFreqHz / 1000} kHz" else "${band.centerFreqHz} Hz"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = freqLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.weight(0.22f)
                                )
                                Slider(
                                    value = band.levelDb.toFloat(),
                                    onValueChange = { viewModel.setBandLevel(band.index, it.toInt()) },
                                    valueRange = fx.minDb.toFloat()..fx.maxDb.toFloat(),
                                    enabled = fx.equalizerEnabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colors.primaryAccent,
                                        activeTrackColor = colors.primaryAccent
                                    ),
                                    modifier = Modifier.weight(0.62f)
                                )
                                Text(
                                    text = "${if (band.levelDb > 0) "+" else ""}${band.levelDb} dB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.primaryAccent,
                                    modifier = Modifier.weight(0.16f)
                                )
                            }
                        }
                    }
                }
            }

            // Bass Boost & Virtualizer & Loudness
            item {
                EffectSliderCard(
                    title = "Bass Boost",
                    subtitle = if (fx.equalizerSupported && !fx.bassBoostSupported) "Not supported on this device" else "Enhance low-frequency punch",
                    supported = !fx.equalizerSupported || fx.bassBoostSupported,
                    enabled = fx.bassBoostEnabled,
                    onToggle = { viewModel.setBassBoost(it, fx.bassBoostStrength) },
                    value = fx.bassBoostStrength.toFloat(),
                    range = 0f..1000f,
                    valueLabel = "${(fx.bassBoostStrength / 10)}%",
                    onValueChange = { viewModel.setBassBoost(true, it.toInt()) }
                )
            }

            item {
                EffectSliderCard(
                    title = "Spatial Virtualizer",
                    subtitle = if (fx.equalizerSupported && !fx.virtualizerSupported) "Not supported on this device" else "Widen stereo soundstage",
                    supported = !fx.equalizerSupported || fx.virtualizerSupported,
                    enabled = fx.virtualizerEnabled,
                    onToggle = { viewModel.setVirtualizer(it, fx.virtualizerStrength) },
                    value = fx.virtualizerStrength.toFloat(),
                    range = 0f..1000f,
                    valueLabel = "${(fx.virtualizerStrength / 10)}%",
                    onValueChange = { viewModel.setVirtualizer(true, it.toInt()) }
                )
            }

            item {
                EffectSliderCard(
                    title = "Loudness Enhancer",
                    subtitle = if (fx.equalizerSupported && !fx.loudnessSupported) "Not supported on this device" else "Volume normalization & boost",
                    supported = !fx.equalizerSupported || fx.loudnessSupported,
                    enabled = fx.loudnessEnabled,
                    onToggle = { viewModel.setLoudness(it, fx.loudnessGainMb) },
                    value = fx.loudnessGainMb.toFloat(),
                    range = 0f..2000f,
                    valueLabel = "+${fx.loudnessGainMb / 100} dB",
                    onValueChange = { viewModel.setLoudness(true, it.toInt()) }
                )
            }

            // Playback DSP
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Skip Silence", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Automatically trim silent gaps", style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                            }
                            Switch(
                                checked = state.skipSilence,
                                onCheckedChange = { viewModel.setSkipSilence(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF001F24), checkedTrackColor = colors.primaryAccent)
                            )
                        }
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Playback Pitch", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(String.format("%.2fx", state.pitch), style = MaterialTheme.typography.bodySmall, color = colors.primaryAccent)
                            }
                            Slider(
                                value = state.pitch,
                                onValueChange = { viewModel.setPitch(it) },
                                valueRange = 0.5f..2.0f,
                                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                            )
                        }
                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Player Volume", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("${(state.volume * 100).toInt()}%", style = MaterialTheme.typography.bodySmall, color = colors.primaryAccent)
                            }
                            Slider(
                                value = state.volume,
                                onValueChange = { viewModel.setPlayerVolume(it) },
                                valueRange = 0f..1f,
                                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectSliderCard(
    title: String,
    subtitle: String,
    supported: Boolean = true,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    onValueChange: (Float) -> Unit
) {
    val colors = LocalMedioColors.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textTertiary)
                }
                Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = colors.primaryAccent, modifier = Modifier.padding(end = 10.dp))
                Switch(
                    checked = enabled && supported,
                    onCheckedChange = onToggle,
                    enabled = supported,
                    colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF001F24), checkedTrackColor = colors.primaryAccent)
                )
            }
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                enabled = enabled && supported,
                colors = SliderDefaults.colors(thumbColor = colors.primaryAccent, activeTrackColor = colors.primaryAccent)
            )
        }
    }
}
