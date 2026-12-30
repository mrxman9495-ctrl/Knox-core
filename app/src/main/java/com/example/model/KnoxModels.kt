package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.NeonBalanceAmber
import com.example.ui.theme.NeonBalanceAmberDark
import com.example.ui.theme.NeonCustomAzure
import com.example.ui.theme.NeonCustomAzureDark
import com.example.ui.theme.NeonEcoCyan
import com.example.ui.theme.NeonEcoCyanDark
import com.example.ui.theme.NeonRiseCrimson
import com.example.ui.theme.NeonRiseCrimsonDark

enum class HudMode(
    val label: String,
    val dockLabel: String,
    val accent: Color,
    val accentDark: Color,
    val accentHex: Int,
) {
    ECO("Eco", "BATTERY", NeonEcoCyan, NeonEcoCyanDark, 0xFF00E5C2.toInt()),
    BALANCE("Balance", "DYNAMIC", NeonBalanceAmber, NeonBalanceAmberDark, 0xFFFFA51F.toInt()),
    RISE("Rise", "PERFORMANCE", NeonRiseCrimson, NeonRiseCrimsonDark, 0xFFFF384D.toInt()),
    CUSTOM("Custom", "CUSTOM", NeonCustomAzure, NeonCustomAzureDark, 0xFF29B6F6.toInt()),
}

enum class HudLayoutStyle(val label: String) {
    SIDE_WINGS("Side Wings"),
    BOTTOM_DOCK("Bottom Dock"),
}

enum class CrosshairStyle(val label: String) {
    DOT("Dot"),
    CROSS("Cross"),
    CIRCLE_DOT("Reticle"),
    BRACKET("Bracket"),
    T_SHAPE("T-Shape"),
}

enum class SensitivityArea(val label: String) {
    LEFT("Left"),
    ALL("All"),
    RIGHT("Right"),
    ZONE("Zone"),
}

enum class VoiceCategory(val label: String) {
    WOMEN("Women"),
    MEN("Men"),
    FUN("Fun"),
}

enum class VoicePreset(
    val label: String,
    val category: VoiceCategory,
    val pitchFactor: Float,
    val echoMix: Float = 0f,
    val ringModHz: Float = 0f,
    val drive: Float = 1f,
) {
    // Women
    BRIGHT("Bright", VoiceCategory.WOMEN, 1.28f),
    SOFT("Soft", VoiceCategory.WOMEN, 1.18f, echoMix = 0.14f, drive = 0.88f),
    W_YOUNG("Young", VoiceCategory.WOMEN, 1.36f),
    ANIME("Anime", VoiceCategory.WOMEN, 1.52f),
    ECHO("Echo", VoiceCategory.WOMEN, 1.24f, echoMix = 0.42f),
    SIREN("Siren", VoiceCategory.WOMEN, 1.32f, ringModHz = 18f, echoMix = 0.25f),

    // Men
    DEEP("Deep", VoiceCategory.MEN, 0.78f, drive = 1.15f),
    M_YOUNG("Young", VoiceCategory.MEN, 1.06f),
    NARRATOR("Narrator", VoiceCategory.MEN, 0.84f, echoMix = 0.12f, drive = 1.1f),
    HERO("Hero", VoiceCategory.MEN, 0.80f, echoMix = 0.18f, drive = 1.2f),
    CALM("Calm", VoiceCategory.MEN, 0.90f, drive = 0.92f),
    CAPTAIN("Captain", VoiceCategory.MEN, 0.76f, ringModHz = 6f, drive = 1.25f),
    VILLAIN("Villain", VoiceCategory.MEN, 0.68f, echoMix = 0.28f, ringModHz = 32f, drive = 1.35f),
    GRANDPA("Grandpa", VoiceCategory.MEN, 0.88f, ringModHz = 9f, drive = 1.15f),

    // Fun
    ROBOT("Robot", VoiceCategory.FUN, 1.0f, ringModHz = 75f, drive = 1.2f),
    CHIPMUNK("Chipmunk", VoiceCategory.FUN, 1.72f),
    ALIEN("Alien", VoiceCategory.FUN, 1.16f, ringModHz = 120f, echoMix = 0.30f),
    MONSTER("Monster", VoiceCategory.FUN, 0.58f, echoMix = 0.35f, drive = 1.6f),
    RADIO("Radio", VoiceCategory.FUN, 1.02f, ringModHz = 16f, drive = 1.85f),
    CAVE("Cave", VoiceCategory.FUN, 0.94f, echoMix = 0.58f),
}

enum class EqPreset(val label: String, val bands: List<Float>) {
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    FOOTSTEPS("Footsteps", listOf(-0.2f, 0.1f, 0.45f, 0.75f, 0.55f)),
    BASS("Bass Punch", listOf(0.8f, 0.55f, 0.05f, 0.15f, 0.25f)),
    VOCAL("Vocal Clear", listOf(-0.15f, 0.25f, 0.65f, 0.45f, 0.1f)),
}

enum class HudPanel {
    NONE,
    CROSSHAIR,
    SENSITIVITY,
    AUDIO_EQ,
    MACRO_DRAG,
    VOICE_CHANGER,
    MONITOR,
}

data class CrosshairConfig(
    val enabled: Boolean = true,
    val style: CrosshairStyle = CrosshairStyle.CIRCLE_DOT,
    val colorHex: Long = 0xFFFF384D,
    val sizeDp: Float = 26f,
    val thicknessDp: Float = 2f,
    val gapDp: Float = 5f,
    val opacity: Float = 0.92f,
)

data class SensitivityConfig(
    val enabled: Boolean = true,
    val horizontal: Float = 1.50f,
    val vertical: Float = 1.50f,
    val area: SensitivityArea = SensitivityArea.RIGHT,
    val accelerationEnabled: Boolean = true,
    val boost: Float = 1.7f,
    val antiJitterEnabled: Boolean = false,
    val antiJitterStrength: Float = 0.35f,
)

enum class MacroNodeType { TAP, DRAG }
enum class DragDirection { UP, DOWN }

data class MacroNode(
    val id: String,
    val label: String,
    val type: MacroNodeType,
    val xFraction: Float,
    val yFraction: Float,
    val dragDirection: DragDirection = DragDirection.UP,
    val power: Int = 8,
)

data class TextureProfile(
    val tabIndex: Int = 0,
    val qualityLevel: Float = 0.75f, // 0f = Original, 1f = Retro
    val downscalePercent: Int = 75,  // 50..100
    val appliedLabel: String = "Balanced",
)

data class AudioEqConfig(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FOOTSTEPS,
    val bands: List<Float> = EqPreset.FOOTSTEPS.bands,
    val bassBoost: Float = 0.35f,
)

data class InstalledGameInfo(
    val packageName: String,
    val label: String,
    val isCategoryGame: Boolean,
    val isPinned: Boolean,
    val playedMinutes: Int,
)

data class DeviceTelemetry(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val temperatureC: Float = 0f,
    val usedRamGb: Float = 0f,
    val totalRamGb: Float = 0f,
    val ramUsagePercent: Int = 0,
    val cpuMhz: Int = 0,
    val cpuLoadRatio: Float = 0.4f,
    val refreshRateHz: Int = 60,
    val fps: Int = 60,
    val brightnessPercent: Int = 70,
    val volumePercent: Int = 65,
    val isDndEnabled: Boolean = false,
    val clockText: String = "00:00",
)

data class PermissionStatus(
    val overlayGranted: Boolean = false,
    val dndGranted: Boolean = false,
    val writeSettingsGranted: Boolean = false,
    val micGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
)

data class KnoxSettingsState(
    val hudMode: HudMode = HudMode.RISE,
    val hudLayoutStyle: HudLayoutStyle = HudLayoutStyle.SIDE_WINGS,
    val crosshair: CrosshairConfig = CrosshairConfig(),
    val sensitivity: SensitivityConfig = SensitivityConfig(),
    val macroNodes: List<MacroNode> = defaultMacroNodes(),
    val textureProfile: TextureProfile = TextureProfile(),
    val audioEq: AudioEqConfig = AudioEqConfig(),
    val selectedVoicePreset: VoicePreset = VoicePreset.DEEP,
    val voiceEnabled: Boolean = false,
    val autoBrightness: Boolean = false,
    val touchLockEnabled: Boolean = false,
    val selectedGamePackage: String? = null,
    val pinnedPackages: Set<String> = emptySet(),
    val playedMinutesMap: Map<String, Int> = emptyMap(),
)

fun defaultMacroNodes(): List<MacroNode> = listOf(
    MacroNode(
        id = "tap_1",
        label = "T1",
        type = MacroNodeType.TAP,
        xFraction = 0.34f,
        yFraction = 0.58f,
    ),
    MacroNode(
        id = "drag_1",
        label = "D1",
        type = MacroNodeType.DRAG,
        xFraction = 0.78f,
        yFraction = 0.74f,
        dragDirection = DragDirection.UP,
        power = 8,
    ),
)

val CrosshairPalette = listOf(
    0xFFFF384D, // Crimson
    0xFF00E5C2, // Cyan
    0xFF00E676, // Neon Green
    0xFFFFA51F, // Amber
    0xFF29B6F6, // Azure
    0xFFFFFFFF, // Pure White
)
