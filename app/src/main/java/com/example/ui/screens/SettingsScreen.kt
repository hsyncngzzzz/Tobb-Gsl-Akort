package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.EnvironmentProfile
import com.example.model.NotationStyle
import com.example.model.Temperament
import com.example.ui.TunerUiState
import com.example.ui.theme.LuthierTheme
import com.example.ui.theme.MetricMono
import com.example.ui.theme.ThemeMode
import java.util.Locale
import kotlin.math.abs

@Composable
fun SettingsScreen(
    uiState: TunerUiState,
    onA4Change: (Double) -> Unit,
    onTemperamentChange: (Temperament) -> Unit,
    onEnvironmentChange: (EnvironmentProfile) -> Unit,
    onToleranceChange: (Double) -> Unit,
    onNotationChange: (NotationStyle) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onKeepScreenOnChange: (Boolean) -> Unit,
    onHapticChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings
    val palette = LuthierTheme.palette

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )

            // Section 1: Calibration & Temperament
            SectionHeader(stringResource(R.string.settings_section_calibration))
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_a4_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onA4Change(settings.a4Hz - 0.5) },
                                modifier = Modifier.testTag("a4_decrease_button"),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = stringResource(R.string.settings_a4_decrease))
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f Hz", settings.a4Hz),
                                fontFamily = MetricMono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            IconButton(
                                onClick = { onA4Change(settings.a4Hz + 0.5) },
                                modifier = Modifier.testTag("a4_increase_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.settings_a4_increase))
                            }
                        }
                    }

                    Slider(
                        value = settings.a4Hz.toFloat(),
                        onValueChange = { onA4Change(it.toDouble()) },
                        valueRange = 415f..466f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.testTag("a4_slider"),
                    )

                    // Orchestral presets
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val presets = listOf(415.0, 432.0, 440.0, 442.0, 444.0)
                        presets.forEach { hz ->
                            val selected = abs(settings.a4Hz - hz) < 0.25
                            FilterChip(
                                selected = selected,
                                onClick = { onA4Change(hz) },
                                label = {
                                    Text(
                                        text = "${hz.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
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
                                    .testTag("a4_preset_${hz.toInt()}"),
                            )
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    Text(
                        text = stringResource(R.string.settings_temperament_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Temperament.entries.forEach { temp ->
                        val selected = settings.temperament == temp
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onTemperamentChange(temp) }
                                .padding(vertical = 4.dp)
                                .testTag("temperament_${temp.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onTemperamentChange(temp) },
                            )
                            Column(modifier = Modifier.padding(start = 6.dp)) {
                                Text(
                                    text = stringResource(temp.labelRes),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(temp.descRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText,
                                )
                            }
                        }
                    }
                }
            }

            // Section 2: Microphone & Algorithm
            SectionHeader(stringResource(R.string.settings_section_algorithm))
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
                        text = stringResource(R.string.settings_env_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        EnvironmentProfile.entries.forEach { profile ->
                            val selected = settings.environment == profile
                            FilterChip(
                                selected = selected,
                                onClick = { onEnvironmentChange(profile) },
                                label = {
                                    Text(
                                        text = stringResource(profile.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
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
                                    .testTag("env_${profile.name.lowercase()}"),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_env_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                    )

                    HorizontalDivider(color = palette.hairline)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_tolerance_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = String.format(Locale.US, "±%.1f ¢", settings.toleranceCents),
                            fontFamily = MetricMono,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.inTune,
                        )
                    }
                    Slider(
                        value = settings.toleranceCents.toFloat(),
                        onValueChange = { onToleranceChange((Math.round(it * 2.0) / 2.0)) },
                        valueRange = 1f..5f,
                        steps = 7,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.inTune,
                            activeTrackColor = palette.inTune,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ),
                        modifier = Modifier.testTag("tolerance_slider"),
                    )
                    Text(
                        text = stringResource(R.string.settings_tolerance_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.mutedText,
                    )

                    HorizontalDivider(color = palette.hairline)

                    // Technical transparency card
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_algo_card_title),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.settings_algo_card_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.mutedText,
                                )
                                val sourceText = if (uiState.isUnprocessedSource) {
                                    "UNPROCESSED · ${uiState.activeSampleRate} Hz"
                                } else {
                                    "Acoustic Mic · ${uiState.activeSampleRate} Hz"
                                }
                                Text(
                                    text = "$sourceText · YIN τ≤${settings.environment.yinThreshold}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Section 3: Display & Preferences
            SectionHeader(stringResource(R.string.settings_section_display))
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
                        text = stringResource(R.string.settings_notation_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    NotationStyle.entries.forEach { style ->
                        val selected = settings.notation == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNotationChange(style) }
                                .padding(vertical = 2.dp)
                                .testTag("notation_${style.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = { onNotationChange(style) },
                            )
                            Text(
                                text = stringResource(style.labelRes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(start = 6.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    Text(
                        text = stringResource(R.string.settings_theme_label),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val themeItems = listOf(
                            ThemeMode.DARK to R.string.settings_theme_dark,
                            ThemeMode.LIGHT to R.string.settings_theme_light,
                            ThemeMode.SYSTEM to R.string.settings_theme_system,
                        )
                        themeItems.forEach { (mode, resId) ->
                            val selected = settings.themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeModeChange(mode) },
                                label = {
                                    Text(
                                        text = stringResource(resId),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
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
                                    .testTag("theme_${mode.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(color = palette.hairline)

                    ToggleRow(
                        title = stringResource(R.string.settings_keep_screen_on),
                        subtitle = stringResource(R.string.settings_keep_screen_on_desc),
                        checked = settings.keepScreenOn,
                        onCheckedChange = onKeepScreenOnChange,
                        testTag = "toggle_keep_screen_on",
                    )

                    ToggleRow(
                        title = stringResource(R.string.settings_haptic),
                        subtitle = stringResource(R.string.settings_haptic_desc),
                        checked = settings.hapticOnTune,
                        onCheckedChange = onHapticChange,
                        testTag = "toggle_haptic",
                    )
                }
            }

            // Ad-free Privacy Footer
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, palette.hairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = palette.inTune,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.settings_privacy_footer_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.settings_privacy_footer_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.mutedText,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = LuthierTheme.palette.mutedText,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
