package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppDestination
import com.example.ui.TunerHapticEvent
import com.example.ui.TunerViewModel
import com.example.ui.screens.DroneScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TunerScreen
import com.example.ui.theme.LuthierAkortTheme
import com.example.ui.theme.ThemeMode

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val NAV_ITEMS = listOf(
    NavItem(
        destination = AppDestination.TUNER,
        labelRes = R.string.nav_tuner,
        selectedIcon = Icons.Filled.GraphicEq,
        unselectedIcon = Icons.Outlined.GraphicEq,
        testTag = "nav_tuner",
    ),
    NavItem(
        destination = AppDestination.DRONE,
        labelRes = R.string.nav_drone,
        selectedIcon = Icons.Filled.MusicNote,
        unselectedIcon = Icons.Outlined.MusicNote,
        testTag = "nav_drone",
    ),
    NavItem(
        destination = AppDestination.SETTINGS,
        labelRes = R.string.nav_settings,
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings,
        testTag = "nav_settings",
    ),
)

class MainActivity : ComponentActivity() {
    private val viewModel: TunerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current
            val view = LocalView.current
            val lifecycleOwner = LocalLifecycleOwner.current

            val isDark = when (uiState.settings.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            DisposableEffect(isDark) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
                onDispose {}
            }

            // Keep screen awake during active tuning when enabled
            DisposableEffect(uiState.settings.keepScreenOn, uiState.currentDestination, uiState.isListening) {
                val keepOn = uiState.settings.keepScreenOn &&
                    (uiState.currentDestination == AppDestination.TUNER || uiState.activeDrone != null)
                if (keepOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }

            // Subtle tactile tick when locked in tune
            LaunchedEffect(Unit) {
                viewModel.hapticEvents.collect { event ->
                    when (event) {
                        TunerHapticEvent.LockedInTune -> {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                    }
                }
            }

            var permissionPermanentlyDenied by remember { mutableStateOf(false) }

            val micPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
            ) { granted ->
                viewModel.onPermissionChanged(granted)
                if (!granted) {
                    val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                        this@MainActivity,
                        Manifest.permission.RECORD_AUDIO,
                    )
                    permissionPermanentlyDenied = !shouldShowRationale
                } else {
                    permissionPermanentlyDenied = false
                }
            }

            // Sync permission and mic lifecycle cleanly with Activity lifecycle
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_RESUME -> {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) permissionPermanentlyDenied = false
                            viewModel.onPermissionChanged(granted)
                            viewModel.onAppResumed()
                        }
                        Lifecycle.Event.ON_PAUSE -> {
                            viewModel.onAppPaused()
                        }
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Navigate back to Tuner tab from secondary screens
            BackHandler(enabled = uiState.currentDestination != AppDestination.TUNER) {
                viewModel.navigateTo(AppDestination.TUNER)
            }

            LuthierAkortTheme(themeMode = uiState.settings.themeMode) {
                LuthierAppShell(
                    uiState = uiState,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                    onRequestPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onOpenAppSettings = {
                        val intent = Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", packageName, null),
                        )
                        startActivity(intent)
                    },
                    onNavigate = viewModel::navigateTo,
                    viewModel = viewModel,
                )
            }
        }
    }
}

@Composable
private fun LuthierAppShell(
    uiState: com.example.ui.TunerUiState,
    permissionPermanentlyDenied: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onNavigate: (AppDestination) -> Unit,
    viewModel: TunerViewModel,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { onNavigate(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = uiState.currentDestination == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { onNavigate(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = { Text(stringResource(item.labelRes), maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = uiState.currentDestination,
                        animationSpec = tween(durationMillis = 180),
                        label = "destination_fade",
                    ) { dest ->
                        when (dest) {
                            AppDestination.TUNER -> TunerScreen(
                                uiState = uiState,
                                permissionPermanentlyDenied = permissionPermanentlyDenied,
                                onRequestPermission = onRequestPermission,
                                onOpenAppSettings = onOpenAppSettings,
                                onSelectInstrument = viewModel::selectInstrument,
                                onToggleStringLock = viewModel::toggleStringLock,
                                onPreviewString = viewModel::previewStringTone,
                                onToggleMicPaused = viewModel::toggleMicPaused,
                                onRetryMic = viewModel::retryMic,
                                onOpenCalibration = { onNavigate(AppDestination.SETTINGS) },
                            )
                            AppDestination.DRONE -> DroneScreen(
                                uiState = uiState,
                                onToggleDrone = viewModel::toggleDrone,
                                onStopDrone = viewModel::stopDrone,
                                onSelectTimbre = viewModel::setDroneTimbre,
                                onVolumeChange = viewModel::setDroneVolume,
                                onOctaveChange = viewModel::setDroneOctave,
                            )
                            AppDestination.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onA4Change = viewModel::setA4Hz,
                                onTemperamentChange = viewModel::setTemperament,
                                onEnvironmentChange = viewModel::setEnvironment,
                                onToleranceChange = viewModel::setToleranceCents,
                                onNotationChange = viewModel::setNotation,
                                onThemeModeChange = viewModel::setThemeMode,
                                onKeepScreenOnChange = viewModel::setKeepScreenOn,
                                onHapticChange = viewModel::setHapticOnTune,
                            )
                        }
                    }
                }
            }
        }
    }
}
