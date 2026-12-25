package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.InstrumentProfile
import com.example.model.InstrumentString
import com.example.model.TuningDirection
import com.example.model.formatStringChipLabel
import com.example.model.formatStringSubLabel
import com.example.ui.TunerUiState
import com.example.ui.components.AnalogTuningArc
import com.example.ui.components.MicroStrobeStrip
import com.example.ui.theme.DisplaySerif
import com.example.ui.theme.LuthierTheme
import com.example.ui.theme.MetricMono
import java.util.Locale

@Composable
fun TunerScreen(
    uiState: TunerUiState,
    permissionPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onSelectInstrument: (InstrumentProfile) -> Unit,
    onToggleStringLock: (String?) -> Unit,
    onPreviewString: (InstrumentString) -> Unit,
    onToggleMicPaused: () -> Unit,
    onRetryMic: () -> Unit,
    onOpenCalibration: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!uiState.hasMicPermission) {
        MicPermissionScreen(
            permanentlyDenied = permissionPermanentlyDenied,
            onRequestPermission = onRequestPermission,
            onOpenAppSettings = onOpenAppSettings,
            modifier = modifier,
        )
        return
    }

    val palette = LuthierTheme.palette
    val reading = uiState.currentReading
    val statusColor by animateColorAsState(
        targetValue = when (reading?.direction) {
            TuningDirection.IN_TUNE -> palette.inTune
            TuningDirection.FLAT_MINOR, TuningDirection.SHARP_MINOR -> palette.slightDrift
            TuningDirection.FLAT_MAJOR, TuningDirection.SHARP_MAJOR -> palette.outOfTune
            null -> palette.mutedText
        },
        animationSpec = tween(200),
        label = "status_color",
    )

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
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Minimal Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = onOpenCalibration,
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.testTag("a4_badge_button"),
                    ) {
                        val a4Text = if (uiState.settings.a4Hz % 1.0 == 0.0) {
                            String.format(Locale.US, "A4 %.0f", uiState.settings.a4Hz)
                        } else {
                            String.format(Locale.US, "A4 %.1f", uiState.settings.a4Hz)
                        }
                        Text(
                            text = a4Text,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }

                    IconButton(
                        onClick = onToggleMicPaused,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = if (uiState.isMicPaused) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = if (uiState.isMicPaused) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ),
                        modifier = Modifier.testTag("mic_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (uiState.isMicPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = stringResource(
                                if (uiState.isMicPaused) R.string.action_resume_mic else R.string.action_pause_mic
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Clean borderless pastel instrument pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InstrumentProfile.entries.forEach { profile ->
                    val selected = uiState.settings.instrument == profile
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectInstrument(profile) },
                        label = {
                            Text(
                                text = stringResource(profile.labelRes),
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        border = null,
                        modifier = Modifier.testTag("instrument_chip_${profile.name.lowercase()}"),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Microphone error banner (only shown on failure)
            AnimatedVisibility(visible = uiState.isMicError, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = palette.outOfTuneContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = palette.outOfTune,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.mic_error_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.mic_error_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = onRetryMic,
                            modifier = Modifier.testTag("mic_retry_button"),
                        ) {
                            Text(stringResource(R.string.mic_error_retry))
                        }
                    }
                }
            }

            // Spacious Milk-White Hero Tuning Card
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (reading?.direction == TuningDirection.IN_TUNE && !reading.isHeld) {
                        palette.inTune.copy(alpha = 0.45f)
                    } else {
                        palette.hairline
                    },
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Calm Analog Arc
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp),
                    ) {
                        AnalogTuningArc(
                            cents = reading?.noteDisplay?.centsDeviation?.toFloat(),
                            direction = reading?.direction,
                            toleranceCents = uiState.settings.toleranceCents.toFloat(),
                            isHeld = reading?.isHeld ?: false,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Big Serene Note Readout
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        val noteText = reading?.noteDisplay?.primaryLabel ?: "—"
                        Text(
                            text = noteText,
                            fontFamily = DisplaySerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 76.sp,
                            lineHeight = 76.sp,
                            color = if (reading != null) {
                                if (reading.isHeld) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.onSurface
                            } else {
                                palette.mutedText.copy(alpha = 0.45f)
                            },
                        )
                        if (reading != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (reading.noteDisplay.secondaryLabel != null) {
                                    "${reading.noteDisplay.secondaryLabel}${reading.noteDisplay.octave}"
                                } else {
                                    "${reading.noteDisplay.octave}"
                                },
                                fontFamily = MetricMono,
                                fontWeight = FontWeight.Medium,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(bottom = 14.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Clean Frequency & Cents Line
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val hzString = if (reading != null) {
                            String.format(Locale.US, "%.1f %s", reading.frequencyHz, stringResource(R.string.label_hz_unit))
                        } else {
                            "— Hz"
                        }
                        val centString = if (reading != null) {
                            String.format(Locale.US, "%+.1f %s", reading.noteDisplay.centsDeviation, stringResource(R.string.label_cent_unit))
                        } else {
                            "0.0 ¢"
                        }
                        Text(
                            text = hzString,
                            fontFamily = MetricMono,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .size(3.5.dp)
                                .clip(CircleShape)
                                .background(palette.hairline),
                        )
                        Text(
                            text = centString,
                            fontFamily = MetricMono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = if (reading != null) statusColor else palette.mutedText,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Single Soft Pastel Status Pill
                    val pillBg = when (reading?.direction) {
                        TuningDirection.IN_TUNE -> palette.inTuneContainer
                        TuningDirection.FLAT_MAJOR, TuningDirection.SHARP_MAJOR -> palette.outOfTuneContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerLow
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = pillBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            when (reading?.direction) {
                                TuningDirection.IN_TUNE -> Icon(
                                    Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = palette.inTune,
                                    modifier = Modifier.size(16.dp),
                                )
                                TuningDirection.FLAT_MINOR, TuningDirection.FLAT_MAJOR -> Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                TuningDirection.SHARP_MINOR, TuningDirection.SHARP_MAJOR -> Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = statusColor,
                                    modifier = Modifier.size(15.dp),
                                )
                                null -> Unit
                            }
                            Text(
                                text = stringResource(
                                    when (reading?.direction) {
                                        TuningDirection.IN_TUNE -> R.string.status_in_tune
                                        TuningDirection.FLAT_MINOR -> R.string.status_flat_minor
                                        TuningDirection.SHARP_MINOR -> R.string.status_sharp_minor
                                        TuningDirection.FLAT_MAJOR -> R.string.status_flat_major
                                        TuningDirection.SHARP_MAJOR -> R.string.status_sharp_major
                                        null -> if (uiState.isMicPaused) R.string.status_paused else R.string.status_waiting
                                    }
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (reading != null) statusColor else palette.mutedText,
                                maxLines = 1,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Delicate slim micro-strobe ribbon
                    MicroStrobeStrip(
                        cents = reading?.noteDisplay?.centsDeviation?.toFloat(),
                        direction = reading?.direction,
                        isActive = uiState.isListening && reading != null && !reading.isHeld,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Whisper-thin live microphone level bar
                    LinearProgressIndicator(
                        progress = { if (uiState.isMicPaused) 0f else uiState.signalNormalized },
                        color = if (reading?.direction == TuningDirection.IN_TUNE) {
                            palette.inTune.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth(0.42f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Minimal String Selector Row
            if (uiState.settings.instrument.strings.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.label_strings_hint),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.mutedText,
                    )
                    Surface(
                        onClick = { onToggleStringLock(null) },
                        shape = RoundedCornerShape(50),
                        color = if (uiState.lockedStringId == null) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        modifier = Modifier.testTag("auto_mode_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (uiState.lockedStringId == null) {
                                    Icons.Outlined.LockOpen
                                } else {
                                    Icons.Outlined.Lock
                                },
                                contentDescription = null,
                                tint = if (uiState.lockedStringId == null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    palette.mutedText
                                },
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (uiState.lockedStringId == null) R.string.status_auto else R.string.status_locked
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.lockedStringId == null) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val stringsList = uiState.settings.instrument.strings
                val rowSize = if (stringsList.size <= 4) 4 else 3
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    stringsList.chunked(rowSize).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            rowItems.forEach { stringItem ->
                                val isLocked = uiState.lockedStringId == stringItem.id
                                val isDetected = reading?.noteDisplay?.stringId == stringItem.id
                                val isTuned = isDetected && reading.direction == TuningDirection.IN_TUNE
                                val isPlayingPreview = uiState.activeDrone?.keyId == "preview_${stringItem.id}"

                                PastelStringCard(
                                    label = formatStringChipLabel(stringItem.midiNote, uiState.settings.notation),
                                    subLabel = formatStringSubLabel(stringItem.midiNote, uiState.settings.notation),
                                    isLocked = isLocked,
                                    isDetected = isDetected,
                                    isTuned = isTuned,
                                    isPlaying = isPlayingPreview,
                                    onLockClick = { onToggleStringLock(stringItem.id) },
                                    onPreviewClick = { onPreviewString(stringItem) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun PastelStringCard(
    label: String,
    subLabel: String,
    isLocked: Boolean,
    isDetected: Boolean,
    isTuned: Boolean,
    isPlaying: Boolean,
    onLockClick: () -> Unit,
    onPreviewClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LuthierTheme.palette
    val bgColor = when {
        isTuned -> palette.inTuneContainer
        isLocked -> MaterialTheme.colorScheme.primaryContainer
        isDetected -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        isTuned -> palette.inTune.copy(alpha = 0.55f)
        isLocked -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
        else -> palette.hairline
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = bgColor,
        border = BorderStroke(if (isLocked || isTuned) 1.5.dp else 1.dp, borderColor),
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onLockClick)
            .testTag("string_card_$label"),
    ) {
        Column(
            modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                fontFamily = DisplaySerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 24.sp,
                lineHeight = 26.sp,
                color = if (isTuned) palette.inTune else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.mutedText,
                maxLines = 1,
            )
            IconButton(
                onClick = onPreviewClick,
                modifier = Modifier.testTag("preview_string_$label"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.action_play_ref),
                    tint = if (isPlaying) MaterialTheme.colorScheme.primary else palette.mutedText.copy(alpha = 0.75f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MicPermissionScreen(
    permanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LuthierTheme.palette
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_violin_atelier_1798223431463)
    } else {
        null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(MaterialTheme.shapes.extraLarge),
            ) {
                AsyncImage(
                    model = R.drawable.img_violin_atelier_1798223431463,
                    contentDescription = stringResource(R.string.cd_violin_illustration),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = stringResource(R.string.perm_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(
                    if (permanentlyDenied) R.string.perm_denied_hint else R.string.perm_subtitle
                ),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            ) {
                Text(
                    text = stringResource(R.string.perm_privacy_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = if (permanentlyDenied) onOpenAppSettings else onRequestPermission,
                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 15.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_mic_permission_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        if (permanentlyDenied) R.string.perm_settings_button else R.string.perm_grant_button
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
