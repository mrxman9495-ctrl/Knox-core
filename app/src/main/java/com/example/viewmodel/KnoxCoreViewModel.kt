package com.example.viewmodel

import android.app.Application
import android.view.Choreographer
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.KnoxPreferencesRepository
import com.example.model.AudioEqConfig
import com.example.model.CrosshairConfig
import com.example.model.DeviceTelemetry
import com.example.model.DragDirection
import com.example.model.HudLayoutStyle
import com.example.model.HudMode
import com.example.model.HudPanel
import com.example.model.InstalledGameInfo
import com.example.model.KnoxSettingsState
import com.example.model.MacroNode
import com.example.model.MacroNodeType
import com.example.model.PermissionStatus
import com.example.model.SensitivityConfig
import com.example.model.TextureProfile
import com.example.model.VoicePreset
import com.example.overlay.KnoxHudOverlayService
import com.example.system.KnoxAudioEqManager
import com.example.system.SystemTelemetryMonitor
import com.example.system.VoiceEffectsEngine
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoiceUiState(
    val isRecording: Boolean = false,
    val isPlaying: Boolean = false,
    val hasSample: Boolean = false,
    val level: Float = 0f,
    val statusText: String = "Ready • Tap Record to test effect",
)

class KnoxCoreViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = KnoxPreferencesRepository(appContext)
    val telemetryMonitor = SystemTelemetryMonitor(appContext)
    private val audioEqManager = KnoxAudioEqManager()
    private val voiceEngine = VoiceEffectsEngine()

    val settings: StateFlow<KnoxSettingsState> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = KnoxSettingsState(),
        )

    private val _telemetry = MutableStateFlow(telemetryMonitor.readTelemetry(60))
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    private val _permissions = MutableStateFlow(telemetryMonitor.checkPermissions())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    private val _games = MutableStateFlow<List<InstalledGameInfo>>(emptyList())
    val games: StateFlow<List<InstalledGameInfo>> = _games.asStateFlow()

    private val _activeHudPanel = MutableStateFlow(HudPanel.NONE)
    val activeHudPanel: StateFlow<HudPanel> = _activeHudPanel.asStateFlow()

    private val _selectedMacroId = MutableStateFlow<String?>(null)
    val selectedMacroId: StateFlow<String?> = _selectedMacroId.asStateFlow()

    private val _macroVisible = MutableStateFlow(true)
    val macroVisible: StateFlow<Boolean> = _macroVisible.asStateFlow()

    private val _voiceUi = MutableStateFlow(VoiceUiState())
    val voiceUi: StateFlow<VoiceUiState> = _voiceUi.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val overlayRunning: StateFlow<Boolean> = KnoxHudOverlayService.isRunning

    private var fpsCount = 0
    private var measuredFps = 60
    private var lastFpsNano = System.nanoTime()
    private var macroHistoryStack = mutableListOf<List<MacroNode>>()

    private val fpsCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            fpsCount++
            val elapsed = frameTimeNanos - lastFpsNano
            if (elapsed >= 1_000_000_000L) {
                measuredFps = ((fpsCount * 1_000_000_000L) / elapsed).toInt().coerceIn(1, 144)
                fpsCount = 0
                lastFpsNano = frameTimeNanos
            }
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    init {
        Choreographer.getInstance().postFrameCallback(fpsCallback)
        startTelemetryLoop()
        viewModelScope.launch {
            settings.collect { s ->
                refreshGamesList(s.pinnedPackages, s.playedMinutesMap)
            }
        }
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (isActive) {
                _telemetry.value = telemetryMonitor.readTelemetry(measuredFps)
                delay(1000L)
            }
        }
    }

    fun refreshPermissions() {
        _permissions.value = telemetryMonitor.checkPermissions()
    }

    fun refreshGamesList(
        pinned: Set<String> = settings.value.pinnedPackages,
        played: Map<String, Int> = settings.value.playedMinutesMap,
    ) {
        viewModelScope.launch {
            _games.value = telemetryMonitor.scanLaunchableApps(pinned, played)
        }
    }

    fun selectGame(packageName: String) {
        viewModelScope.launch { repository.setSelectedGame(packageName) }
    }

    fun togglePinGame(packageName: String) {
        viewModelScope.launch { repository.togglePinGame(packageName) }
    }

    fun launchSelectedGame(packageName: String) {
        val launched = telemetryMonitor.launchApp(packageName)
        if (launched) {
            viewModelScope.launch { repository.addPlayedMinutes(packageName, 1) }
            if (telemetryMonitor.checkPermissions().overlayGranted) {
                KnoxHudOverlayService.start(appContext)
                emitToast("Knox Core HUD overlay started")
            } else {
                emitToast("Grant overlay permission to float HUD over games")
            }
        } else {
            emitToast("Could not launch selected app")
        }
    }

    fun toggleFloatingOverlay() {
        refreshPermissions()
        if (overlayRunning.value) {
            KnoxHudOverlayService.stop(appContext)
            emitToast("Floating HUD stopped")
        } else {
            val started = KnoxHudOverlayService.start(appContext)
            if (started) {
                emitToast("Floating HUD active")
            } else {
                emitToast("Enable Display Over Other Apps permission first")
            }
        }
    }

    fun setHudMode(mode: HudMode) {
        viewModelScope.launch { repository.setHudMode(mode) }
    }

    fun setHudLayoutStyle(style: HudLayoutStyle) {
        viewModelScope.launch { repository.setHudLayoutStyle(style) }
    }

    fun setAutoBrightness(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoBrightness(enabled) }
    }

    fun setTouchLock(enabled: Boolean) {
        viewModelScope.launch { repository.setTouchLock(enabled) }
    }

    fun setVolumePercent(percent: Int) {
        telemetryMonitor.setVolumePercent(percent)
        _telemetry.value = _telemetry.value.copy(volumePercent = percent.coerceIn(0, 100))
    }

    fun setBrightnessPercent(percent: Int) {
        val applied = telemetryMonitor.setSystemBrightnessPercent(percent)
        _telemetry.value = _telemetry.value.copy(brightnessPercent = percent.coerceIn(5, 100))
        if (!applied) {
            emitToast("Grant Modify System Settings for global brightness")
        }
    }

    fun toggleDnd() {
        val next = !_telemetry.value.isDndEnabled
        val ok = telemetryMonitor.toggleDnd(next)
        if (ok) {
            _telemetry.value = _telemetry.value.copy(isDndEnabled = next)
            emitToast(if (next) "Do Not Disturb ON" else "Do Not Disturb OFF")
        } else {
            emitToast("Grant Do Not Disturb access in Settings")
        }
    }

    fun boostMemory() {
        val freed = telemetryMonitor.trimAppMemoryAndReportFreedMb()
        _telemetry.value = telemetryMonitor.readTelemetry(measuredFps)
        emitToast(if (freed > 0) "Cleared ${freed} MB app cache" else "Memory already clean")
    }

    fun openHudPanel(panel: HudPanel) {
        _activeHudPanel.value = if (_activeHudPanel.value == panel) HudPanel.NONE else panel
    }

    fun closeHudPanel() {
        _activeHudPanel.value = HudPanel.NONE
    }

    fun updateCrosshair(config: CrosshairConfig) {
        viewModelScope.launch { repository.saveCrosshair(config) }
    }

    fun updateSensitivity(config: SensitivityConfig) {
        viewModelScope.launch { repository.saveSensitivity(config) }
    }

    fun updateTextureProfile(profile: TextureProfile, notify: Boolean = false) {
        viewModelScope.launch {
            repository.saveTextureProfile(profile)
            if (notify) emitToast("Profile saved: ${profile.appliedLabel}")
        }
    }

    fun updateAudioEq(config: AudioEqConfig) {
        viewModelScope.launch {
            repository.saveAudioEq(config)
            val ok = audioEqManager.apply(config)
            if (!ok && config.enabled) {
                emitToast("EQ saved (global hardware session unavailable)")
            }
        }
    }

    fun selectMacroNode(id: String?) {
        _selectedMacroId.value = id
    }

    fun toggleMacroVisible() {
        _macroVisible.value = !_macroVisible.value
    }

    fun addMacroNode(type: MacroNodeType) {
        val current = settings.value.macroNodes
        pushMacroUndo(current)
        val count = current.count { it.type == type } + 1
        val id = "${type.name.lowercase()}_${System.currentTimeMillis()}"
        val node = MacroNode(
            id = id,
            label = if (type == MacroNodeType.TAP) "T$count" else "D$count",
            type = type,
            xFraction = if (type == MacroNodeType.TAP) 0.42f + (count * 0.04f).coerceAtMost(0.25f) else 0.72f,
            yFraction = 0.50f + (count * 0.05f).coerceAtMost(0.25f),
            dragDirection = DragDirection.UP,
            power = 8,
        )
        _selectedMacroId.value = id
        viewModelScope.launch { repository.saveMacroNodes(current + node) }
    }

    fun moveMacroNode(id: String, xFraction: Float, yFraction: Float) {
        val updated = settings.value.macroNodes.map {
            if (it.id == id) it.copy(
                xFraction = xFraction.coerceIn(0.08f, 0.92f),
                yFraction = yFraction.coerceIn(0.16f, 0.86f),
            ) else it
        }
        viewModelScope.launch { repository.saveMacroNodes(updated) }
    }

    fun updateMacroNode(node: MacroNode) {
        val updated = settings.value.macroNodes.map { if (it.id == node.id) node else it }
        viewModelScope.launch { repository.saveMacroNodes(updated) }
    }

    fun deleteMacroNode(id: String) {
        val current = settings.value.macroNodes
        pushMacroUndo(current)
        val updated = current.filterNot { it.id == id }
        if (_selectedMacroId.value == id) _selectedMacroId.value = updated.firstOrNull()?.id
        viewModelScope.launch { repository.saveMacroNodes(updated) }
    }

    fun undoMacroChange() {
        val prev = macroHistoryStack.removeLastOrNull() ?: return
        viewModelScope.launch { repository.saveMacroNodes(prev) }
    }

    private fun pushMacroUndo(snapshot: List<MacroNode>) {
        if (macroHistoryStack.size > 15) macroHistoryStack.removeAt(0)
        macroHistoryStack.add(snapshot)
    }

    fun setVoiceEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.saveVoice(enabled, settings.value.selectedVoicePreset) }
    }

    fun selectVoicePreset(preset: VoicePreset) {
        viewModelScope.launch { repository.saveVoice(settings.value.voiceEnabled, preset) }
        if (_voiceUi.value.hasSample && !_voiceUi.value.isRecording) {
            playVoicePreview(preset)
        }
    }

    fun toggleRecordVoiceSample() {
        refreshPermissions()
        if (!_permissions.value.micGranted) {
            emitToast("Grant Microphone permission to record voice preview")
            return
        }
        if (_voiceUi.value.isRecording) {
            voiceEngine.stopRecording()
            return
        }
        viewModelScope.launch {
            _voiceUi.value = _voiceUi.value.copy(
                isRecording = true,
                statusText = "Recording... Speak for up to 5s",
            )
            val ok = voiceEngine.recordForPreview(maxDurationMs = 5000L) { level ->
                _voiceUi.value = _voiceUi.value.copy(level = level)
            }
            _voiceUi.value = _voiceUi.value.copy(
                isRecording = false,
                hasSample = ok || voiceEngine.hasRecording(),
                level = 0f,
                statusText = if (ok) "Sample ready • Tap any preset to hear!" else "Mic sample too short",
            )
        }
    }

    fun playVoicePreview(preset: VoicePreset = settings.value.selectedVoicePreset) {
        if (!voiceEngine.hasRecording()) {
            emitToast("Record a short voice clip first")
            return
        }
        viewModelScope.launch {
            _voiceUi.value = _voiceUi.value.copy(
                isPlaying = true,
                statusText = "Playing: ${preset.label}",
            )
            voiceEngine.playWithPreset(preset)
            _voiceUi.value = _voiceUi.value.copy(
                isPlaying = false,
                statusText = "Ready • ${preset.label} preset",
            )
        }
    }

    fun stopVoicePlayback() {
        voiceEngine.stopPlayback()
        _voiceUi.value = _voiceUi.value.copy(isPlaying = false, statusText = "Ready")
    }

    fun emitToast(message: String) {
        _toastMessage.value = message
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    override fun onCleared() {
        Choreographer.getInstance().removeFrameCallback(fpsCallback)
        audioEqManager.release()
        voiceEngine.stopRecording()
        voiceEngine.stopPlayback()
        super.onCleared()
    }
}
