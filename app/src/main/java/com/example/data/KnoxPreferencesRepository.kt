package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AudioEqConfig
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.model.DragDirection
import com.example.model.EqPreset
import com.example.model.HudLayoutStyle
import com.example.model.HudMode
import com.example.model.KnoxSettingsState
import com.example.model.MacroNode
import com.example.model.MacroNodeType
import com.example.model.SensitivityArea
import com.example.model.SensitivityConfig
import com.example.model.TextureProfile
import com.example.model.VoicePreset
import com.example.model.defaultMacroNodes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.knoxDataStore: DataStore<Preferences> by preferencesDataStore(name = "knox_core_prefs")

class KnoxPreferencesRepository(private val context: Context) {

    private object Keys {
        val HUD_MODE = stringPreferencesKey("hud_mode")
        val HUD_LAYOUT = stringPreferencesKey("hud_layout")
        val AUTO_BRIGHT = booleanPreferencesKey("auto_bright")
        val TOUCH_LOCK = booleanPreferencesKey("touch_lock")
        val SELECTED_GAME = stringPreferencesKey("selected_game")
        val PINNED_GAMES = stringSetPreferencesKey("pinned_games")
        val PLAYED_MINUTES_JSON = stringPreferencesKey("played_minutes_json")

        val CROSSHAIR_ENABLED = booleanPreferencesKey("ch_enabled")
        val CROSSHAIR_STYLE = stringPreferencesKey("ch_style")
        val CROSSHAIR_COLOR = longPreferencesKey("ch_color")
        val CROSSHAIR_SIZE = floatPreferencesKey("ch_size")
        val CROSSHAIR_THICKNESS = floatPreferencesKey("ch_thickness")
        val CROSSHAIR_GAP = floatPreferencesKey("ch_gap")
        val CROSSHAIR_OPACITY = floatPreferencesKey("ch_opacity")

        val SENS_ENABLED = booleanPreferencesKey("sens_enabled")
        val SENS_H = floatPreferencesKey("sens_h")
        val SENS_V = floatPreferencesKey("sens_v")
        val SENS_AREA = stringPreferencesKey("sens_area")
        val SENS_ACCEL = booleanPreferencesKey("sens_accel")
        val SENS_BOOST = floatPreferencesKey("sens_boost")
        val SENS_JITTER = booleanPreferencesKey("sens_jitter")
        val SENS_JITTER_STRENGTH = floatPreferencesKey("sens_jitter_strength")

        val MACRO_NODES_JSON = stringPreferencesKey("macro_nodes_json")

        val TEX_TAB = intPreferencesKey("tex_tab")
        val TEX_QUALITY = floatPreferencesKey("tex_quality")
        val TEX_DOWNSCALE = intPreferencesKey("tex_downscale")
        val TEX_LABEL = stringPreferencesKey("tex_label")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val EQ_BASS = floatPreferencesKey("eq_bass")

        val VOICE_PRESET = stringPreferencesKey("voice_preset")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
    }

    val settingsFlow: Flow<KnoxSettingsState> = context.knoxDataStore.data.map { p ->
        val mode = p[Keys.HUD_MODE]?.let { runCatching { HudMode.valueOf(it) }.getOrNull() } ?: HudMode.RISE
        val layout = p[Keys.HUD_LAYOUT]?.let { runCatching { HudLayoutStyle.valueOf(it) }.getOrNull() }
            ?: HudLayoutStyle.SIDE_WINGS

        val chStyle = p[Keys.CROSSHAIR_STYLE]?.let { runCatching { CrosshairStyle.valueOf(it) }.getOrNull() }
            ?: CrosshairStyle.CIRCLE_DOT
        val crosshair = CrosshairConfig(
            enabled = p[Keys.CROSSHAIR_ENABLED] ?: true,
            style = chStyle,
            colorHex = p[Keys.CROSSHAIR_COLOR] ?: 0xFFFF384D,
            sizeDp = p[Keys.CROSSHAIR_SIZE] ?: 26f,
            thicknessDp = p[Keys.CROSSHAIR_THICKNESS] ?: 2f,
            gapDp = p[Keys.CROSSHAIR_GAP] ?: 5f,
            opacity = p[Keys.CROSSHAIR_OPACITY] ?: 0.92f,
        )

        val sensArea = p[Keys.SENS_AREA]?.let { runCatching { SensitivityArea.valueOf(it) }.getOrNull() }
            ?: SensitivityArea.RIGHT
        val sensitivity = SensitivityConfig(
            enabled = p[Keys.SENS_ENABLED] ?: true,
            horizontal = p[Keys.SENS_H] ?: 1.50f,
            vertical = p[Keys.SENS_V] ?: 1.50f,
            area = sensArea,
            accelerationEnabled = p[Keys.SENS_ACCEL] ?: true,
            boost = p[Keys.SENS_BOOST] ?: 1.7f,
            antiJitterEnabled = p[Keys.SENS_JITTER] ?: false,
            antiJitterStrength = p[Keys.SENS_JITTER_STRENGTH] ?: 0.35f,
        )

        val macroNodes = decodeMacroNodes(p[Keys.MACRO_NODES_JSON])

        val textureProfile = TextureProfile(
            tabIndex = p[Keys.TEX_TAB] ?: 0,
            qualityLevel = p[Keys.TEX_QUALITY] ?: 0.78f,
            downscalePercent = p[Keys.TEX_DOWNSCALE] ?: 75,
            appliedLabel = p[Keys.TEX_LABEL] ?: "Retro",
        )

        val eqPreset = p[Keys.EQ_PRESET]?.let { runCatching { EqPreset.valueOf(it) }.getOrNull() }
            ?: EqPreset.FOOTSTEPS
        val eqBands = p[Keys.EQ_BANDS_CSV]?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 5 }
            ?: eqPreset.bands
        val audioEq = AudioEqConfig(
            enabled = p[Keys.EQ_ENABLED] ?: false,
            preset = eqPreset,
            bands = eqBands,
            bassBoost = p[Keys.EQ_BASS] ?: 0.35f,
        )

        val voicePreset = p[Keys.VOICE_PRESET]?.let { runCatching { VoicePreset.valueOf(it) }.getOrNull() }
            ?: VoicePreset.DEEP

        KnoxSettingsState(
            hudMode = mode,
            hudLayoutStyle = layout,
            crosshair = crosshair,
            sensitivity = sensitivity,
            macroNodes = macroNodes,
            textureProfile = textureProfile,
            audioEq = audioEq,
            selectedVoicePreset = voicePreset,
            voiceEnabled = p[Keys.VOICE_ENABLED] ?: false,
            autoBrightness = p[Keys.AUTO_BRIGHT] ?: false,
            touchLockEnabled = p[Keys.TOUCH_LOCK] ?: false,
            selectedGamePackage = p[Keys.SELECTED_GAME],
            pinnedPackages = p[Keys.PINNED_GAMES] ?: emptySet(),
            playedMinutesMap = decodePlayedMap(p[Keys.PLAYED_MINUTES_JSON]),
        )
    }

    suspend fun setHudMode(mode: HudMode) {
        context.knoxDataStore.edit { it[Keys.HUD_MODE] = mode.name }
    }

    suspend fun setHudLayoutStyle(style: HudLayoutStyle) {
        context.knoxDataStore.edit { it[Keys.HUD_LAYOUT] = style.name }
    }

    suspend fun setAutoBrightness(enabled: Boolean) {
        context.knoxDataStore.edit { it[Keys.AUTO_BRIGHT] = enabled }
    }

    suspend fun setTouchLock(enabled: Boolean) {
        context.knoxDataStore.edit { it[Keys.TOUCH_LOCK] = enabled }
    }

    suspend fun setSelectedGame(packageName: String) {
        context.knoxDataStore.edit { it[Keys.SELECTED_GAME] = packageName }
    }

    suspend fun togglePinGame(packageName: String) {
        context.knoxDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_GAMES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.PINNED_GAMES] = current
        }
    }

    suspend fun addPlayedMinutes(packageName: String, deltaMinutes: Int) {
        context.knoxDataStore.edit { prefs ->
            val map = decodePlayedMap(prefs[Keys.PLAYED_MINUTES_JSON]).toMutableMap()
            map[packageName] = (map[packageName] ?: 0) + deltaMinutes
            prefs[Keys.PLAYED_MINUTES_JSON] = encodePlayedMap(map)
        }
    }

    suspend fun saveCrosshair(config: CrosshairConfig) {
        context.knoxDataStore.edit {
            it[Keys.CROSSHAIR_ENABLED] = config.enabled
            it[Keys.CROSSHAIR_STYLE] = config.style.name
            it[Keys.CROSSHAIR_COLOR] = config.colorHex
            it[Keys.CROSSHAIR_SIZE] = config.sizeDp
            it[Keys.CROSSHAIR_THICKNESS] = config.thicknessDp
            it[Keys.CROSSHAIR_GAP] = config.gapDp
            it[Keys.CROSSHAIR_OPACITY] = config.opacity
        }
    }

    suspend fun saveSensitivity(config: SensitivityConfig) {
        context.knoxDataStore.edit {
            it[Keys.SENS_ENABLED] = config.enabled
            it[Keys.SENS_H] = config.horizontal
            it[Keys.SENS_V] = config.vertical
            it[Keys.SENS_AREA] = config.area.name
            it[Keys.SENS_ACCEL] = config.accelerationEnabled
            it[Keys.SENS_BOOST] = config.boost
            it[Keys.SENS_JITTER] = config.antiJitterEnabled
            it[Keys.SENS_JITTER_STRENGTH] = config.antiJitterStrength
        }
    }

    suspend fun saveMacroNodes(nodes: List<MacroNode>) {
        context.knoxDataStore.edit { it[Keys.MACRO_NODES_JSON] = encodeMacroNodes(nodes) }
    }

    suspend fun saveTextureProfile(profile: TextureProfile) {
        context.knoxDataStore.edit {
            it[Keys.TEX_TAB] = profile.tabIndex
            it[Keys.TEX_QUALITY] = profile.qualityLevel
            it[Keys.TEX_DOWNSCALE] = profile.downscalePercent
            it[Keys.TEX_LABEL] = profile.appliedLabel
        }
    }

    suspend fun saveAudioEq(config: AudioEqConfig) {
        context.knoxDataStore.edit {
            it[Keys.EQ_ENABLED] = config.enabled
            it[Keys.EQ_PRESET] = config.preset.name
            it[Keys.EQ_BANDS_CSV] = config.bands.joinToString(",")
            it[Keys.EQ_BASS] = config.bassBoost
        }
    }

    suspend fun saveVoice(enabled: Boolean, preset: VoicePreset) {
        context.knoxDataStore.edit {
            it[Keys.VOICE_ENABLED] = enabled
            it[Keys.VOICE_PRESET] = preset.name
        }
    }

    private fun encodeMacroNodes(nodes: List<MacroNode>): String {
        val arr = JSONArray()
        nodes.forEach { node ->
            val obj = JSONObject()
            obj.put("id", node.id)
            obj.put("label", node.label)
            obj.put("type", node.type.name)
            obj.put("x", node.xFraction.toDouble())
            obj.put("y", node.yFraction.toDouble())
            obj.put("dir", node.dragDirection.name)
            obj.put("power", node.power)
            arr.put(obj)
        }
        return arr.toString()
    }

    private fun decodeMacroNodes(json: String?): List<MacroNode> {
        if (json.isNullOrBlank()) return defaultMacroNodes()
        return runCatching {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        MacroNode(
                            id = o.optString("id", "n_$i"),
                            label = o.optString("label", "T${i + 1}"),
                            type = runCatching { MacroNodeType.valueOf(o.optString("type")) }
                                .getOrDefault(MacroNodeType.TAP),
                            xFraction = o.optDouble("x", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                            yFraction = o.optDouble("y", 0.5).toFloat().coerceIn(0.14f, 0.88f),
                            dragDirection = runCatching { DragDirection.valueOf(o.optString("dir")) }
                                .getOrDefault(DragDirection.UP),
                            power = o.optInt("power", 8).coerceIn(1, 20),
                        )
                    )
                }
            }
        }.getOrElse { defaultMacroNodes() }
    }

    private fun encodePlayedMap(map: Map<String, Int>): String {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodePlayedMap(json: String?): Map<String, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(json)
            val map = mutableMapOf<String, Int>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optInt(k, 0)
            }
            map
        }.getOrDefault(emptyMap())
    }
}
