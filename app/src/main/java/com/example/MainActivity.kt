package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.HudStudioScreen
import com.example.ui.screens.KnoxSplashScreen
import com.example.ui.screens.LauncherScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TextureConfigScreen
import com.example.ui.theme.KnoxCoreTheme
import com.example.ui.theme.PanelElevated
import com.example.viewmodel.KnoxCoreViewModel

private const val ROUTE_SPLASH = "knox_splash"
private const val ROUTE_LAUNCHER = "knox_launcher"
private const val ROUTE_HUD_ARENA = "knox_hud_arena"
private const val ROUTE_TEXTURE = "knox_texture_config"
private const val ROUTE_SETTINGS = "knox_settings"

class MainActivity : ComponentActivity() {
    private val viewModel: KnoxCoreViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KnoxCoreApp(viewModel = viewModel)
        }
    }
}

@Composable
fun KnoxCoreApp(viewModel: KnoxCoreViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val telemetry by viewModel.telemetry.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val games by viewModel.games.collectAsStateWithLifecycle()
    val activeHudPanel by viewModel.activeHudPanel.collectAsStateWithLifecycle()
    val selectedMacroId by viewModel.selectedMacroId.collectAsStateWithLifecycle()
    val macroVisible by viewModel.macroVisible.collectAsStateWithLifecycle()
    val voiceUi by viewModel.voiceUi.collectAsStateWithLifecycle()
    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        viewModel.emitToast(if (granted) "Microphone ready for Voice Studio" else "Microphone permission denied")
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissions()
        if (granted) viewModel.emitToast("Notifications enabled")
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.refreshGamesList()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val accent = settings.hudMode.accent
    val accentDark = settings.hudMode.accentDark

    KnoxCoreTheme(accentColor = accent, accentDark = accentDark) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = ROUTE_SPLASH,
                modifier = Modifier.fillMaxSize(),
            ) {
                composable(ROUTE_SPLASH) {
                    KnoxSplashScreen(
                        onFinished = {
                            navController.navigate(ROUTE_LAUNCHER) {
                                popUpTo(ROUTE_SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(ROUTE_LAUNCHER) {
                    LauncherScreen(
                        settings = settings,
                        telemetry = telemetry,
                        permissions = permissions,
                        games = games,
                        overlayRunning = overlayRunning,
                        onSelectGame = viewModel::selectGame,
                        onTogglePinGame = viewModel::togglePinGame,
                        onLaunchGame = viewModel::launchSelectedGame,
                        onOpenHudArena = { navController.navigate(ROUTE_HUD_ARENA) },
                        onOpenTextureConfig = { navController.navigate(ROUTE_TEXTURE) },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onToggleOverlay = viewModel::toggleFloatingOverlay,
                        onSelectMode = viewModel::setHudMode,
                    )
                }

                composable(ROUTE_HUD_ARENA) {
                    HudStudioScreen(
                        settings = settings,
                        telemetry = telemetry,
                        activePanel = activeHudPanel,
                        selectedMacroId = selectedMacroId,
                        macroVisible = macroVisible,
                        voiceUi = voiceUi,
                        overlayRunning = overlayRunning,
                        onBack = { navController.popBackStack() },
                        onOpenSettings = { navController.navigate(ROUTE_SETTINGS) },
                        onOpenTextureConfig = { navController.navigate(ROUTE_TEXTURE) },
                        onSelectMode = viewModel::setHudMode,
                        onSetLayoutStyle = viewModel::setHudLayoutStyle,
                        onOpenPanel = viewModel::openHudPanel,
                        onClosePanel = viewModel::closeHudPanel,
                        onToggleOverlay = viewModel::toggleFloatingOverlay,
                        onToggleDnd = viewModel::toggleDnd,
                        onToggleTouchLock = { viewModel.setTouchLock(!settings.touchLockEnabled) },
                        onToggleAutoBright = { viewModel.setAutoBrightness(!settings.autoBrightness) },
                        onBoostMemory = viewModel::boostMemory,
                        onSetBrightness = viewModel::setBrightnessPercent,
                        onSetVolume = viewModel::setVolumePercent,
                        onUpdateCrosshair = viewModel::updateCrosshair,
                        onUpdateSensitivity = viewModel::updateSensitivity,
                        onUpdateAudioEq = viewModel::updateAudioEq,
                        onAddMacroNode = viewModel::addMacroNode,
                        onSelectMacroNode = viewModel::selectMacroNode,
                        onMoveMacroNode = viewModel::moveMacroNode,
                        onUpdateMacroNode = viewModel::updateMacroNode,
                        onDeleteMacroNode = viewModel::deleteMacroNode,
                        onToggleMacroVisible = viewModel::toggleMacroVisible,
                        onUndoMacro = viewModel::undoMacroChange,
                        onSetVoiceEnabled = viewModel::setVoiceEnabled,
                        onSelectVoicePreset = viewModel::selectVoicePreset,
                        onToggleRecordVoice = viewModel::toggleRecordVoiceSample,
                        onPlayVoicePreview = { viewModel.playVoicePreview() },
                        onStopVoicePlayback = viewModel::stopVoicePlayback,
                        onRequestMicPermission = {
                            if (!permissions.micGranted) {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                    )
                }

                composable(ROUTE_TEXTURE) {
                    val selectedGame = games.firstOrNull { it.packageName == settings.selectedGamePackage }
                        ?: games.firstOrNull()
                    TextureConfigScreen(
                        profile = settings.textureProfile,
                        selectedGame = selectedGame,
                        accent = accent,
                        onUpdateProfile = viewModel::updateTextureProfile,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(ROUTE_SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        permissions = permissions,
                        overlayRunning = overlayRunning,
                        onSetLayoutStyle = viewModel::setHudLayoutStyle,
                        onToggleOverlay = viewModel::toggleFloatingOverlay,
                        onRequestMicPermission = {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        },
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PanelElevated,
                    contentColor = Color.White,
                    actionColor = accent,
                )
            }
        }
    }
}
