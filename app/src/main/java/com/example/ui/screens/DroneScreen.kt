package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ToneTimbre
import com.example.model.equalTemperamentFreq
import com.example.model.formatStringChipLabel
import com.example.model.formatStringSubLabel
import com.example.model.noteName
import com.example.ui.TunerUiState
import com.example.ui.theme.DisplaySerif
import com.example.ui.theme.LuthierTheme
import com.example.ui.theme.MetricMono
import java.util.Locale

@Composable
fun DroneScreen(
    uiState: TunerUiState,
    onToggleDrone: (keyId: String, label: String, frequencies: List<Double>) -> Unit,
    onStopDrone: () -> Unit,
    onSelectTimbre: (ToneTimbre) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOctaveChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LuthierTheme.palette
    val settings = uiState.settings
    val activeDrone = uiState.activeDrone

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Minimal airy pastel header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.drone_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.drone_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.mutedText,
                    maxLines = 2,
                )
            }

            // Now Playing / Stop Control Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = if (activeDrone != null) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    1.dp,
                    if (activeDrone != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else palette.hairline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = if (activeDrone != null) Icons.Outlined.GraphicEq else Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = if (activeDrone != null) MaterialTheme.colorScheme.primary else palette.mutedText,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                text = activeDrone?.label ?: stringResource(R.string.drone_idle_status),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (activeDrone != null) {
                                val freqSummary = activeDrone.frequencies.joinToString(" + ") {
                                    String.format(Locale.US, "%.1f Hz", it)
                                }
                                Text(
                                    text = "${stringResource(R.string.drone_playing_status)} · $freqSummary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }

                    if (activeDrone != null) {
                        Button(
                            onClick = onStopDrone,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("drone_stop_button"),
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.drone_stop_button), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Instrument Strings Grid
            if (settings.instrument.strings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${stringResource(settings.instrument.labelRes)} · ${stringResource(R.string.drone_strings_label)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    val rows = settings.instrument.strings.chunked(if (settings.instrument.strings.size <= 4) 4 else 3)
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { strItem ->
                                val freq = settings.instrument.targetFrequency(
                                    strItem,
                                    settings.a4Hz,
                                    settings.temperament,
                                )
                                val keyId = "str_${settings.instrument.name}_${strItem.id}"
                                val isPlaying = activeDrone?.keyId == keyId
                                val chipLabel = formatStringChipLabel(strItem.midiNote, settings.notation)
                                val subLabel = formatStringSubLabel(strItem.midiNote, settings.notation)

                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = if (isPlaying) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = BorderStroke(
                                        if (isPlaying) 1.5.dp else 1.dp,
                                        if (isPlaying) MaterialTheme.colorScheme.primary else palette.hairline,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(MaterialTheme.shapes.large)
                                        .clickable {
                                            onToggleDrone(keyId, "$chipLabel ($subLabel)", listOf(freq))
                                        }
                                        .testTag("drone_string_${strItem.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            fontFamily = DisplaySerif,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 26.sp,
                                            color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = subLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.mutedText,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f", freq),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPlaying) MaterialTheme.colorScheme.onPrimaryContainer else palette.mutedText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Double-Stop Pure Fifths for bowed string instruments (Violin, Viola, Cello)
            if (settings.instrument.supportsFifthDrones && settings.instrument.strings.size >= 4) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.drone_fifths_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.drone_fifths_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val strings = settings.instrument.strings
                        for (idx in 0 until strings.size - 1) {
                            val low = strings[idx]
                            val high = strings[idx + 1]
                            val fLow = settings.instrument.targetFrequency(low, settings.a4Hz, settings.temperament)
                            val fHigh = settings.instrument.targetFrequency(high, settings.a4Hz, settings.temperament)
                            val pairLabel = "${formatStringChipLabel(low.midiNote, settings.notation)} + ${formatStringChipLabel(high.midiNote, settings.notation)}"
                            val keyId = "fifth_${settings.instrument.name}_${low.id}_${high.id}"
                            val isPlaying = activeDrone?.keyId == keyId

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPlaying) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    if (isPlaying) 1.5.dp else 1.dp,
                                    if (isPlaying) MaterialTheme.colorScheme.primary else palette.hairline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        onToggleDrone(keyId, pairLabel, listOf(fLow, fHigh))
                                    }
                                    .testTag("drone_fifth_${low.id}_${high.id}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = pairLabel,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "3 : 2",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timbre & Volume Card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.drone_timbre_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ToneTimbre.entries.forEach { timbre ->
                            val selected = settings.droneTimbre == timbre
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectTimbre(timbre) },
                                label = {
                                    Text(
                                        text = stringResource(timbre.labelRes),
                                        maxLines = 1,
                                        softWrap = false,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = palette.hairline,
                                    selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("timbre_${timbre.name.lowercase()}"),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VolumeUp,
                            contentDescription = stringResource(R.string.drone_volume_label),
                            tint = palette.mutedText,
                            modifier = Modifier.size(20.dp),
                        )
                        Slider(
                            value = settings.droneVolume,
                            onValueChange = onVolumeChange,
                            valueRange = 0.1f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("drone_volume_slider"),
                        )
                        Text(
                            text = "${(settings.droneVolume * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            // Chromatic 12-note pad with Octave Stepper
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.drone_chromatic_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onOctaveChange(uiState.droneOctave - 1) },
                            enabled = uiState.droneOctave > 2,
                            modifier = Modifier.testTag("octave_down_button"),
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.drone_octave_down))
                        }
                        Text(
                            text = "C${uiState.droneOctave}",
                            fontFamily = MetricMono,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        IconButton(
                            onClick = { onOctaveChange(uiState.droneOctave + 1) },
                            enabled = uiState.droneOctave < 6,
                            modifier = Modifier.testTag("octave_up_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.drone_octave_up))
                        }
                    }
                }

                for (rowIdx in 0..2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (colIdx in 0..3) {
                            val semitone = rowIdx * 4 + colIdx
                            val midi = (uiState.droneOctave + 1) * 12 + semitone
                            val (primaryName, _) = noteName(midi, settings.notation)
                            val freq = equalTemperamentFreq(midi, settings.a4Hz)
                            val keyId = "chrom_$midi"
                            val isPlaying = activeDrone?.keyId == keyId

                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPlaying) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    if (isPlaying) 1.5.dp else 1.dp,
                                    if (isPlaying) MaterialTheme.colorScheme.primary else palette.hairline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(MaterialTheme.shapes.medium)
                                    .clickable {
                                        onToggleDrone(keyId, "$primaryName${uiState.droneOctave}", listOf(freq))
                                    }
                                    .testTag("chrom_note_$semitone"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = primaryName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = String.format(Locale.US, "%.0f", freq),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.mutedText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
