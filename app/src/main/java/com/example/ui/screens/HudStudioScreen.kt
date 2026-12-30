package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AudioEqConfig
import com.example.model.CrosshairConfig
import com.example.model.DeviceTelemetry
import com.example.model.HudLayoutStyle
import com.example.model.HudMode
import com.example.model.HudPanel
import com.example.model.KnoxSettingsState
import com.example.model.MacroNode
import com.example.model.MacroNodeType
import com.example.model.SensitivityConfig
import com.example.model.VoicePreset
import com.example.ui.components.ArcGauge
import com.example.ui.components.KnoxCrosshairCanvas
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VoiceUiState
import java.util.Locale

@Composable
fun HudStudioScreen(
    settings: KnoxSettingsState,
    telemetry: DeviceTelemetry,
    activePanel: HudPanel,
    selectedMacroId: String?,
    macroVisible: Boolean,
    voiceUi: VoiceUiState,
    overlayRunning: Boolean,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTextureConfig: () -> Unit,
    onSelectMode: (HudMode) -> Unit,
    onSetLayoutStyle: (HudLayoutStyle) -> Unit,
    onOpenPanel: (HudPanel) -> Unit,
    onClosePanel: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleTouchLock: () -> Unit,
    onToggleAutoBright: () -> Unit,
    onBoostMemory: () -> Unit,
    onSetBrightness: (Int) -> Unit,
    onSetVolume: (Int) -> Unit,
    onUpdateCrosshair: (CrosshairConfig) -> Unit,
    onUpdateSensitivity: (SensitivityConfig) -> Unit,
    onUpdateAudioEq: (AudioEqConfig) -> Unit,
    onAddMacroNode: (MacroNodeType) -> Unit,
    onSelectMacroNode: (String?) -> Unit,
    onMoveMacroNode: (String, Float, Float) -> Unit,
    onUpdateMacroNode: (MacroNode) -> Unit,
    onDeleteMacroNode: (String) -> Unit,
    onToggleMacroVisible: () -> Unit,
    onUndoMacro: () -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onSelectVoicePreset: (VoicePreset) -> Unit,
    onToggleRecordVoice: () -> Unit,
    onPlayVoicePreview: () -> Unit,
    onStopVoicePlayback: () -> Unit,
    onRequestMicPermission: () -> Unit,
) {
    BackHandler {
        if (activePanel != HudPanel.NONE) onClosePanel() else onBack()
    }

    val accent = settings.hudMode.accent
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hud_arena_preview)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .testTag("hud_studio_screen"),
    ) {
        // Tactical Arena Preview Background
        AsyncImage(
            model = R.drawable.img_hud_arena_preview,
            contentDescription = "Interactive gaming arena background",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Subtle atmospheric vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, SpaceVoid.copy(alpha = 0.72f)),
                        radius = 1350f,
                    )
                )
        )

        // Live Center Crosshair Preview
        if (settings.crosshair.enabled) {
            KnoxCrosshairCanvas(
                config = settings.crosshair,
                modifier = Modifier
                    .size(110.dp)
                    .align(Alignment.Center),
            )
        }

        // Macro / Drag Overlay Layer when visible or editing
        if (activePanel == HudPanel.MACRO_DRAG || (macroVisible && activePanel == HudPanel.NONE && settings.macroNodes.isNotEmpty())) {
            MacroOverlayNodesLayer(
                nodes = settings.macroNodes,
                selectedId = selectedMacroId,
                interactive = activePanel == HudPanel.MACRO_DRAG,
                accent = accent,
                onSelect = onSelectMacroNode,
                onMove = onMoveMacroNode,
            )
        }

        // Top Bar Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PanelGlass)
                        .testTag("hud_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to launcher",
                        tint = Color.White,
                    )
                }
                IconButton(
                    onClick = {
                        val next = if (settings.hudLayoutStyle == HudLayoutStyle.SIDE_WINGS)
                            HudLayoutStyle.BOTTOM_DOCK else HudLayoutStyle.SIDE_WINGS
                        onSetLayoutStyle(next)
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PanelGlass)
                        .testTag("hud_switch_layout_button"),
                ) {
                    Icon(
                        imageVector = if (settings.hudLayoutStyle == HudLayoutStyle.SIDE_WINGS)
                            Icons.Rounded.ViewAgenda else Icons.Rounded.ViewColumn,
                        contentDescription = "Switch HUD layout style",
                        tint = accent,
                    )
                }
            }

            // Top pill indicator
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(PanelGlass)
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "KNOX ${settings.hudMode.dockLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
                Text(
                    text = "• ${telemetry.fps} FPS",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(
                    onClick = onToggleOverlay,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (overlayRunning) accent.copy(alpha = 0.35f) else PanelGlass),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Layers,
                        contentDescription = "Launch real floating overlay",
                        tint = if (overlayRunning) accent else Color.White,
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PanelGlass),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = Color.White,
                    )
                }
            }
        }

        // Main HUD Style Layer
        if (activePanel == HudPanel.NONE) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                if (settings.hudLayoutStyle == HudLayoutStyle.SIDE_WINGS) {
                    SideWingsHudOverlay(
                        isWide = maxWidth >= 600.dp,
                        accent = accent,
                        settings = settings,
                        telemetry = telemetry,
                        onSelectMode = onSelectMode,
                        onOpenPanel = onOpenPanel,
                        onOpenTextureConfig = onOpenTextureConfig,
                        onToggleDnd = onToggleDnd,
                        onBoostMemory = onBoostMemory,
                        onSetBrightness = onSetBrightness,
                        onSetVolume = onSetVolume,
                    )
                } else {
                    BottomDockHudOverlay(
                        accent = accent,
                        settings = settings,
                        telemetry = telemetry,
                        onSelectMode = onSelectMode,
                        onOpenPanel = onOpenPanel,
                        onOpenTextureConfig = onOpenTextureConfig,
                        onOpenSettings = onOpenSettings,
                        onToggleDnd = onToggleDnd,
                        onToggleTouchLock = onToggleTouchLock,
                        onToggleAutoBright = onToggleAutoBright,
                        onBoostMemory = onBoostMemory,
                        onBackHome = onBack,
                    )
                }
            }
        }

        // Touch Lock Shield Overlay
        AnimatedVisibility(
            visible = settings.touchLockEnabled && activePanel == HudPanel.NONE,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable { onToggleTouchLock() },
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(PanelGlass)
                        .border(1.5.dp, accent, RoundedCornerShape(22.dp))
                        .padding(horizontal = 28.dp, vertical = 22.dp),
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = accent, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("TOUCH LOCK ACTIVE", style = MaterialTheme.typography.labelLarge, color = accent)
                    Text("Tap anywhere to unlock", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }
        }

        // Interactive Tool Panels (Crosshair, Sensitivity, Audio EQ, Macro & Drag, Voice Changer, Monitor)
        when (activePanel) {
            HudPanel.SENSITIVITY -> SensitivityOverlayPanel(
                config = settings.sensitivity,
                accent = accent,
                onUpdate = onUpdateSensitivity,
                onClose = onClosePanel,
            )
            HudPanel.VOICE_CHANGER -> VoiceChangerOverlayPanel(
                enabled = settings.voiceEnabled,
                selectedPreset = settings.selectedVoicePreset,
                voiceUi = voiceUi,
                accent = accent,
                onToggleEnabled = onSetVoiceEnabled,
                onSelectPreset = onSelectVoicePreset,
                onToggleRecord = onToggleRecordVoice,
                onPlay = onPlayVoicePreview,
                onStop = onStopVoicePlayback,
                onRequestMic = onRequestMicPermission,
                onClose = onClosePanel,
            )
            HudPanel.MACRO_DRAG -> MacroToolbarOverlay(
                nodes = settings.macroNodes,
                selectedId = selectedMacroId,
                visible = macroVisible,
                accent = accent,
                onAddTap = { onAddMacroNode(MacroNodeType.TAP) },
                onAddDrag = { onAddMacroNode(MacroNodeType.DRAG) },
                onToggleVisible = onToggleMacroVisible,
                onUndo = onUndoMacro,
                onUpdateNode = onUpdateMacroNode,
                onDeleteNode = onDeleteMacroNode,
                onClose = onClosePanel,
            )
            HudPanel.CROSSHAIR -> CrosshairOverlayPanel(
                config = settings.crosshair,
                accent = accent,
                onUpdate = onUpdateCrosshair,
                onClose = onClosePanel,
            )
            HudPanel.AUDIO_EQ -> AudioEqOverlayPanel(
                config = settings.audioEq,
                accent = accent,
                onUpdate = onUpdateAudioEq,
                onClose = onClosePanel,
            )
            HudPanel.MONITOR -> SystemMonitorOverlayPanel(
                telemetry = telemetry,
                accent = accent,
                onBoostMemory = onBoostMemory,
                onClose = onClosePanel,
            )
            HudPanel.NONE -> Unit
        }
    }
}

@Composable
private fun SideWingsHudOverlay(
    isWide: Boolean,
    accent: Color,
    settings: KnoxSettingsState,
    telemetry: DeviceTelemetry,
    onSelectMode: (HudMode) -> Unit,
    onOpenPanel: (HudPanel) -> Unit,
    onOpenTextureConfig: () -> Unit,
    onToggleDnd: () -> Unit,
    onBoostMemory: () -> Unit,
    onSetBrightness: (Int) -> Unit,
    onSetVolume: (Int) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Curved neon wing accents along left & right edges (mirrors Video 1)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val wingWidth = if (isWide) 68.dp.toPx() else 28.dp.toPx()

            val leftWing = Path().apply {
                moveTo(0f, 0f)
                lineTo(wingWidth * 0.45f, 0f)
                quadraticTo(wingWidth * 1.4f, h * 0.5f, wingWidth * 0.45f, h)
                lineTo(0f, h)
                close()
            }
            drawPath(
                path = leftWing,
                brush = Brush.horizontalGradient(
                    colors = listOf(accent.copy(alpha = 0.24f), Color.Transparent),
                ),
            )
            drawPath(
                path = leftWing,
                color = accent.copy(alpha = 0.72f),
                style = Stroke(width = 2.dp.toPx()),
            )

            val rightWing = Path().apply {
                moveTo(w, 0f)
                lineTo(w - wingWidth * 0.45f, 0f)
                quadraticTo(w - wingWidth * 1.4f, h * 0.5f, w - wingWidth * 0.45f, h)
                lineTo(w, h)
                close()
            }
            drawPath(
                path = rightWing,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, accent.copy(alpha = 0.24f)),
                ),
            )
            drawPath(
                path = rightWing,
                color = accent.copy(alpha = 0.72f),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Left Wing Panel
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .width(if (isWide) 216.dp else 166.dp)
                .verticalScroll(rememberScrollState())
                .padding(start = 10.dp, top = 58.dp, bottom = 58.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // CPU Arc Gauge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PanelGlass.copy(alpha = 0.88f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp)) {
                    ArcGauge(telemetry.cpuLoadRatio, accent, Modifier.fillMaxSize())
                    Text(
                        text = "CPU",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                    )
                }
                Column {
                    Text(
                        text = "${telemetry.cpuMhz}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "MHz • ${settings.hudMode.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }

            // Mode selector buttons (Eco / Balance / Rise / Custom)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PanelGlass.copy(alpha = 0.88f))
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HudMode.entries.forEach { mode ->
                    val selected = mode == settings.hudMode
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) mode.accent.copy(alpha = 0.25f) else Color.Transparent)
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) mode.accent else Color.Transparent,
                                shape = RoundedCornerShape(9.dp),
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) mode.accent else Color.White.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            // Left Quick Tools
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(
                    icon = Icons.Rounded.CenterFocusStrong,
                    label = "Aim",
                    active = settings.crosshair.enabled,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_crosshair"),
                    onClick = { onOpenPanel(HudPanel.CROSSHAIR) },
                )
                CompactHudButton(
                    icon = Icons.Rounded.Tune,
                    label = "Sensi",
                    active = settings.sensitivity.enabled,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_sensitivity"),
                    onClick = { onOpenPanel(HudPanel.SENSITIVITY) },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(
                    icon = Icons.Rounded.GraphicEq,
                    label = "EQ",
                    active = settings.audioEq.enabled,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_eq"),
                    onClick = { onOpenPanel(HudPanel.AUDIO_EQ) },
                )
                CompactHudButton(
                    icon = Icons.Rounded.TouchApp,
                    label = "Macro",
                    active = false,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_macro"),
                    onClick = { onOpenPanel(HudPanel.MACRO_DRAG) },
                )
            }

            // Brightness slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelGlass.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.BrightnessHigh, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Slider(
                    value = telemetry.brightnessPercent.toFloat(),
                    onValueChange = { onSetBrightness(it.toInt()) },
                    valueRange = 5f..100f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Right Wing Panel
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .width(if (isWide) 216.dp else 166.dp)
                .verticalScroll(rememberScrollState())
                .padding(end = 10.dp, top = 58.dp, bottom = 58.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // RAM Arc Gauge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(PanelGlass.copy(alpha = 0.88f))
                    .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(50.dp)) {
                    ArcGauge(telemetry.ramUsagePercent / 100f, accent, Modifier.fillMaxSize())
                    Text("RAM", style = MaterialTheme.typography.labelSmall, color = accent)
                }
                Column {
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f", telemetry.usedRamGb),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Text(
                        text = String.format(Locale.getDefault(), "GB / %.0f GB", telemetry.totalRamGb),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                    )
                }
            }

            // Right Quick Tools Grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(
                    icon = Icons.Rounded.Memory,
                    label = "Monitor",
                    active = false,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_monitor"),
                    onClick = { onOpenPanel(HudPanel.MONITOR) },
                )
                CompactHudButton(
                    icon = Icons.Rounded.Speed,
                    label = "${telemetry.refreshRateHz}Hz",
                    active = true,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenPanel(HudPanel.MONITOR) },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(
                    icon = Icons.Rounded.DoNotDisturbOn,
                    label = "DND",
                    active = telemetry.isDndEnabled,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = onToggleDnd,
                )
                CompactHudButton(
                    icon = Icons.Rounded.Mic,
                    label = "Voice",
                    active = settings.voiceEnabled,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_voice"),
                    onClick = { onOpenPanel(HudPanel.VOICE_CHANGER) },
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(
                    icon = Icons.Rounded.Texture,
                    label = "Texture",
                    active = false,
                    accent = accent,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenTextureConfig,
                )
                CompactHudButton(
                    icon = Icons.Rounded.CleaningServices,
                    label = "Clear",
                    active = false,
                    accent = accent,
                    modifier = Modifier.weight(1f).testTag("hud_tool_clear_ram"),
                    onClick = onBoostMemory,
                )
            }

            // Volume slider
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(PanelGlass.copy(alpha = 0.85f))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Slider(
                    value = telemetry.volumePercent.toFloat(),
                    onValueChange = { onSetVolume(it.toInt()) },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Bottom Telemetry Pill Bar
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PanelGlass.copy(alpha = 0.92f))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("KNOX", style = MaterialTheme.typography.labelLarge, color = accent)
            Text(telemetry.clockText, style = MaterialTheme.typography.labelMedium, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = SignalGood, modifier = Modifier.size(14.dp))
                Text("${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.Thermostat, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                Text(String.format(Locale.getDefault(), "%.0f°C", telemetry.temperatureC), style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
            Text("${telemetry.fps} FPS", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = accent)
        }
    }
}

@Composable
private fun BottomDockHudOverlay(
    accent: Color,
    settings: KnoxSettingsState,
    telemetry: DeviceTelemetry,
    onSelectMode: (HudMode) -> Unit,
    onOpenPanel: (HudPanel) -> Unit,
    onOpenTextureConfig: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDnd: () -> Unit,
    onToggleTouchLock: () -> Unit,
    onToggleAutoBright: () -> Unit,
    onBoostMemory: () -> Unit,
    onBackHome: () -> Unit,
) {
    // Mirrors Video 2 bottom angled futuristic dock
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Bottom,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(PanelGlass.copy(alpha = 0.94f))
                .border(1.5.dp, accent.copy(alpha = 0.72f), RoundedCornerShape(24.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Mode strip matching BATTERY / DYNAMIC / PERFORMANCE
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(HudMode.ECO, HudMode.BALANCE, HudMode.RISE).forEach { mode ->
                    val selected = settings.hudMode == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) mode.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.05f))
                            .border(
                                1.dp,
                                if (selected) mode.accent else Color.White.copy(alpha = 0.1f),
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectMode(mode) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = mode.dockLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                            color = if (selected) mode.accent else TextSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Center Battery + Clock + Temp readout
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(telemetry.clockText, style = MaterialTheme.typography.labelMedium, color = Color.White)
                Text("BAT ${telemetry.batteryPercent}%", style = MaterialTheme.typography.labelMedium, color = SignalGood)
                Text(
                    String.format(Locale.getDefault(), "%.1f°C • %d FPS", telemetry.temperatureC, telemetry.fps),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                )
            }

            // Row 1 quick toggles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(Icons.Rounded.Memory, "Monitor", false, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.MONITOR)
                }
                CompactHudButton(Icons.Rounded.CenterFocusStrong, "Aim", settings.crosshair.enabled, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.CROSSHAIR)
                }
                CompactHudButton(Icons.Rounded.Tune, "Sensi", settings.sensitivity.enabled, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.SENSITIVITY)
                }
                CompactHudButton(Icons.Rounded.BrightnessHigh, "Auto", settings.autoBrightness, accent, Modifier.weight(1f)) {
                    onToggleAutoBright()
                }
                CompactHudButton(Icons.Rounded.Settings, "Config", false, accent, Modifier.weight(1f), onOpenSettings)
            }

            // Row 2 quick toggles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CompactHudButton(Icons.Rounded.GraphicEq, "EQ", settings.audioEq.enabled, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.AUDIO_EQ)
                }
                CompactHudButton(Icons.Rounded.Mic, "Voice", settings.voiceEnabled, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.VOICE_CHANGER)
                }
                CompactHudButton(Icons.Rounded.TouchApp, "Macro", false, accent, Modifier.weight(1f)) {
                    onOpenPanel(HudPanel.MACRO_DRAG)
                }
                CompactHudButton(Icons.Rounded.Lock, "Lock", settings.touchLockEnabled, accent, Modifier.weight(1f), onToggleTouchLock)
                CompactHudButton(Icons.Rounded.DoNotDisturbOn, "DND", telemetry.isDndEnabled, accent, Modifier.weight(1f), onToggleDnd)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CPU ${telemetry.cpuMhz} MHz",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
                Text(
                    text = "KNOX CORE",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onBackHome),
                )
                Text(
                    text = String.format(Locale.getDefault(), "RAM %.1f GB", telemetry.usedRamGb),
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.clickable(onClick = onBoostMemory),
                )
            }
        }
    }
}

@Composable
private fun CompactHudButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.06f))
            .border(
                width = 1.dp,
                color = if (active) accent else Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) accent else Color.White,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) accent else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
