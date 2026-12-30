package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AudioEqConfig
import com.example.model.CrosshairConfig
import com.example.model.CrosshairPalette
import com.example.model.CrosshairStyle
import com.example.model.DeviceTelemetry
import com.example.model.DragDirection
import com.example.model.EqPreset
import com.example.model.MacroNode
import com.example.model.MacroNodeType
import com.example.model.SensitivityArea
import com.example.model.SensitivityConfig
import com.example.model.VoiceCategory
import com.example.model.VoicePreset
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.SignalDanger
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.VoiceUiState
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
private fun FloatingPanelCard(
    title: String,
    accent: Color,
    onClose: () -> Unit,
    headerAction: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.42f))
            .clickable(onClick = onClose)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF010141E))
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .clickable(enabled = false) {}
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close panel", tint = TextSecondary)
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                }
                headerAction?.invoke()
            }
            content()
        }
    }
}

/**
 * Mirrors Image 3: Sensitivity Panel with Horizontal/Vertical sliders, Area tabs,
 * Acceleration Boost + Live Curve Graph, and Anti-jitter toggle.
 */
@Composable
fun SensitivityOverlayPanel(
    config: SensitivityConfig,
    accent: Color,
    onUpdate: (SensitivityConfig) -> Unit,
    onClose: () -> Unit,
) {
    FloatingPanelCard(
        title = stringResource(R.string.label_sensitivity),
        accent = accent,
        onClose = onClose,
        headerAction = {
            Switch(
                checked = config.enabled,
                onCheckedChange = { onUpdate(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = SpaceVoid,
                    checkedTrackColor = accent,
                ),
            )
        },
    ) {
        LabeledSliderRow(
            label = "Horizontal",
            valueText = String.format(Locale.getDefault(), "%.2fx", config.horizontal),
            value = config.horizontal,
            range = 0.5f..3.0f,
            accent = accent,
            onChange = { onUpdate(config.copy(horizontal = it)) },
        )
        LabeledSliderRow(
            label = "Vertical",
            valueText = String.format(Locale.getDefault(), "%.2fx", config.vertical),
            value = config.vertical,
            range = 0.5f..3.0f,
            accent = accent,
            onChange = { onUpdate(config.copy(vertical = it)) },
        )

        // Area Segmented Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PanelElevated)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Area",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
            SensitivityArea.entries.forEach { area ->
                val selected = config.area == area
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { onUpdate(config.copy(area = area)) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = area.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) Color.White else TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        // Acceleration Card + Curve Graph
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PanelElevated)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Acceleration", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Switch(
                    checked = config.accelerationEnabled,
                    onCheckedChange = { onUpdate(config.copy(accelerationEnabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SpaceVoid,
                        checkedTrackColor = accent,
                    ),
                )
            }
            LabeledSliderRow(
                label = "Boost",
                valueText = String.format(Locale.getDefault(), "%.1fx", config.boost),
                value = config.boost,
                range = 1.0f..3.0f,
                accent = accent,
                onChange = { onUpdate(config.copy(boost = it)) },
            )
            AccelerationCurveChart(
                boost = config.boost,
                enabled = config.accelerationEnabled,
                accent = accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            )
        }

        // Anti-jitter Toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(PanelElevated)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Anti-jitter", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Switch(
                    checked = config.antiJitterEnabled,
                    onCheckedChange = { onUpdate(config.copy(antiJitterEnabled = it)) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = SpaceVoid,
                        checkedTrackColor = accent,
                    ),
                )
            }
            if (config.antiJitterEnabled) {
                LabeledSliderRow(
                    label = "Smoothing",
                    valueText = "${(config.antiJitterStrength * 100).roundToInt()}%",
                    value = config.antiJitterStrength,
                    range = 0.05f..0.9f,
                    accent = accent,
                    onChange = { onUpdate(config.copy(antiJitterStrength = it)) },
                )
            }
        }
    }
}

@Composable
private fun AccelerationCurveChart(
    boost: Float,
    enabled: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val leftPad = 24.dp.toPx()
                val usableW = w - leftPad
                val bottomY = h - 6.dp.toPx()

                // Baseline grid lines
                drawLine(Color.White.copy(alpha = 0.1f), Offset(leftPad, bottomY), Offset(w, bottomY), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.08f), Offset(leftPad, h * 0.5f), Offset(w, h * 0.5f), 1.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.08f), Offset(leftPad, 10.dp.toPx()), Offset(w, 10.dp.toPx()), 1.dp.toPx())

                val curvePath = Path()
                val fillPath = Path()
                val steps = 40
                val exponent = if (enabled) (1.0f + (boost - 1.0f) * 0.7f) else 1.0f

                for (i in 0..steps) {
                    val t = i.toFloat() / steps
                    val normY = if (enabled) {
                        ((1f + (boost - 1f) * t.pow(1.45f / exponent.coerceAtLeast(0.6f))) - 1f) / 2f
                    } else 0f
                    val px = leftPad + usableW * t
                    val py = bottomY - (normY.coerceIn(0f, 1f) * (bottomY - 12.dp.toPx()))
                    if (i == 0) {
                        curvePath.moveTo(px, py)
                        fillPath.moveTo(px, bottomY)
                        fillPath.lineTo(px, py)
                    } else {
                        curvePath.lineTo(px, py)
                        fillPath.lineTo(px, py)
                    }
                    if (i == steps) {
                        fillPath.lineTo(px, bottomY)
                        fillPath.close()
                        drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(px, py))
                    }
                }
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(listOf(accent.copy(alpha = 0.35f), Color.Transparent)),
                )
                drawPath(
                    curvePath,
                    color = if (enabled) accent else TextSecondary,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            Text("3x", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.align(Alignment.TopStart))
            Text("1x", style = MaterialTheme.typography.labelSmall, color = TextSecondary, modifier = Modifier.align(Alignment.BottomStart))
            Text(
                text = String.format(Locale.getDefault(), "%.1fx", boost),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp),
            )
        }
        Row(modifier = Modifier.fillMaxWidth().padding(start = 24.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Slow", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            Text("Fast", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}

/**
 * Mirrors Image 5: Voice Changer Studio with real local AudioRecord/AudioTrack DSP preview.
 */
@Composable
fun VoiceChangerOverlayPanel(
    enabled: Boolean,
    selectedPreset: VoicePreset,
    voiceUi: VoiceUiState,
    accent: Color,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (VoicePreset) -> Unit,
    onToggleRecord: () -> Unit,
    onPlay: () -> Unit,
    onStop: () -> Unit,
    onRequestMic: () -> Unit,
    onClose: () -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(selectedPreset.category) }
    val presets = remember(selectedCategory) {
        VoicePreset.entries.filter { it.category == selectedCategory }
    }

    FloatingPanelCard(
        title = stringResource(R.string.label_voice_changer),
        accent = accent,
        onClose = onClose,
        headerAction = {
            Switch(
                checked = enabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(checkedThumbColor = SpaceVoid, checkedTrackColor = accent),
            )
        },
    ) {
        // Live status bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (voiceUi.isRecording) SignalDanger else SignalGood)
            )
            Text(
                text = voiceUi.statusText,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }

        // Category Tabs (Women / Men / Fun)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PanelElevated)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            VoiceCategory.entries.forEach { cat ->
                val selected = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                        .clickable { selectedCategory = cat }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = cat.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) Color.White else TextSecondary,
                    )
                }
            }
        }

        // Two-column Preset Grid
        val rows = presets.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { preset ->
                        val active = preset == selectedPreset
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) accent.copy(alpha = 0.22f) else PanelElevated)
                                .border(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) accent else Color.White.copy(alpha = 0.06f),
                                    shape = RoundedCornerShape(14.dp),
                                )
                                .clickable { onSelectPreset(preset) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (active) accent else Color.White,
                            )
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Real Mic Level Meter + Record / Preview Controls
        if (voiceUi.isRecording) {
            LinearProgressIndicator(
                progress = { voiceUi.level.coerceIn(0.05f, 1f) },
                color = SignalDanger,
                trackColor = PanelElevated,
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    onRequestMic()
                    onToggleRecord()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (voiceUi.isRecording) SignalDanger else accent,
                    contentColor = SpaceVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("voice_record_button"),
            ) {
                Icon(
                    imageVector = if (voiceUi.isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (voiceUi.isRecording) "STOP" else "RECORD",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            Button(
                onClick = if (voiceUi.isPlaying) onStop else onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PanelElevated,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("voice_play_button"),
            ) {
                Icon(
                    imageVector = if (voiceUi.isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (voiceUi.isPlaying) "STOP" else "PREVIEW",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Text(
            text = stringResource(R.string.desc_voice_honest),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary.copy(alpha = 0.78f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Mirrors Image 4: Macro & Drag interactive floating toolbar + draggable screen targets.
 */
@Composable
fun MacroOverlayNodesLayer(
    nodes: List<MacroNode>,
    selectedId: String?,
    interactive: Boolean,
    accent: Color,
    onSelect: (String) -> Unit,
    onMove: (String, Float, Float) -> Unit,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val wPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val hPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        nodes.forEach { node ->
            val selected = node.id == selectedId && interactive
            val sizeDp = if (node.type == MacroNodeType.DRAG) 84.dp else 64.dp
            val sizePx = with(density) { sizeDp.toPx() }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (node.xFraction * wPx - sizePx / 2f).roundToInt(),
                            y = (node.yFraction * hPx - sizePx / 2f).roundToInt(),
                        )
                    }
                    .size(sizeDp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = if (interactive) 0.56f else 0.34f))
                    .border(
                        width = if (selected) 2.5.dp else 1.5.dp,
                        color = if (selected) accent else Color.White.copy(alpha = 0.75f),
                        shape = CircleShape,
                    )
                    .then(
                        if (interactive) {
                            Modifier
                                .clickable { onSelect(node.id) }
                                .pointerInput(node.id, wPx, hPx) {
                                    detectDragGestures(
                                        onDragStart = { onSelect(node.id) },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            onMove(
                                                node.id,
                                                node.xFraction + (dragAmount.x / wPx),
                                                node.yFraction + (dragAmount.y / hPx),
                                            )
                                        },
                                    )
                                }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (node.type == MacroNodeType.TAP) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(node.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("TAP", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = if (node.dragDirection == DragDirection.UP)
                                Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                            contentDescription = "Drag direction",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "${node.power}",
                            style = MaterialTheme.typography.labelMedium,
                            color = accent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MacroToolbarOverlay(
    nodes: List<MacroNode>,
    selectedId: String?,
    visible: Boolean,
    accent: Color,
    onAddTap: () -> Unit,
    onAddDrag: () -> Unit,
    onToggleVisible: () -> Unit,
    onUndo: () -> Unit,
    onUpdateNode: (MacroNode) -> Unit,
    onDeleteNode: (String) -> Unit,
    onClose: () -> Unit,
) {
    val selectedNode = nodes.firstOrNull { it.id == selectedId } ?: nodes.firstOrNull()

    Box(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(top = 60.dp, start = 12.dp, end = 12.dp)) {
        Column(
            modifier = Modifier.align(Alignment.TopCenter).widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Top Macro Bar (mirrors Image 4)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xEB10141E))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                IconButton(onClick = onAddTap) {
                    Icon(Icons.Rounded.AddCircleOutline, contentDescription = "Add tap node", tint = Color.White)
                }
                IconButton(onClick = onAddDrag) {
                    Icon(Icons.Rounded.TouchApp, contentDescription = "Add drag node", tint = accent)
                }
                IconButton(onClick = onToggleVisible) {
                    Icon(
                        if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = "Toggle nodes visibility",
                        tint = Color.White,
                    )
                }
                IconButton(onClick = onUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo macro edit", tint = Color.White)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close editor", tint = TextSecondary)
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Save macro layout", tint = SpaceVoid)
                }
            }

            // Active Drag / Tap Power Config Bar
            if (selectedNode != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xEB10141E))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (selectedNode.type == MacroNodeType.DRAG) "Drag" else selectedNode.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent,
                    )
                    if (selectedNode.type == MacroNodeType.DRAG) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(PanelElevated)
                                .padding(2.dp),
                        ) {
                            listOf(DragDirection.UP, DragDirection.DOWN).forEach { dir ->
                                val isSel = selectedNode.dragDirection == dir
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) Color.White.copy(alpha = 0.16f) else Color.Transparent)
                                        .clickable { onUpdateNode(selectedNode.copy(dragDirection = dir)) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = if (dir == DragDirection.UP) "Up" else "Down",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSel) Color.White else TextSecondary,
                                    )
                                }
                            }
                        }
                        Slider(
                            value = selectedNode.power.toFloat(),
                            onValueChange = { onUpdateNode(selectedNode.copy(power = it.roundToInt())) },
                            valueRange = 1f..20f,
                            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${selectedNode.power}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                        Text("Drag circle to position", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    }
                    IconButton(onClick = { onDeleteNode(selectedNode.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete node", tint = SignalDanger)
                    }
                }
            }

            Text(
                text = stringResource(R.string.desc_macro_honest),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
fun CrosshairOverlayPanel(
    config: CrosshairConfig,
    accent: Color,
    onUpdate: (CrosshairConfig) -> Unit,
    onClose: () -> Unit,
) {
    FloatingPanelCard(
        title = stringResource(R.string.label_crosshair),
        accent = accent,
        onClose = onClose,
        headerAction = {
            Switch(
                checked = config.enabled,
                onCheckedChange = { onUpdate(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = SpaceVoid, checkedTrackColor = accent),
            )
        },
    ) {
        // Style Selector
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            CrosshairStyle.entries.forEach { style ->
                val sel = config.style == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) accent.copy(alpha = 0.24f) else PanelElevated)
                        .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onUpdate(config.copy(style = style)) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) accent else Color.White,
                        maxLines = 1,
                    )
                }
            }
        }

        // Color Palette Swatches
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            CrosshairPalette.forEach { hex ->
                val selected = config.colorHex == hex
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onUpdate(config.copy(colorHex = hex)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (selected) 34.dp else 26.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) Color.White else Color.Black.copy(alpha = 0.4f),
                                shape = CircleShape,
                            )
                    )
                }
            }
        }

        LabeledSliderRow("Size", "${config.sizeDp.roundToInt()}dp", config.sizeDp, 12f..54f, accent) {
            onUpdate(config.copy(sizeDp = it))
        }
        LabeledSliderRow("Thickness", String.format(Locale.getDefault(), "%.1f", config.thicknessDp), config.thicknessDp, 1f..5f, accent) {
            onUpdate(config.copy(thicknessDp = it))
        }
        LabeledSliderRow("Gap", "${config.gapDp.roundToInt()}dp", config.gapDp, 0f..14f, accent) {
            onUpdate(config.copy(gapDp = it))
        }
        LabeledSliderRow("Opacity", "${(config.opacity * 100).roundToInt()}%", config.opacity, 0.25f..1f, accent) {
            onUpdate(config.copy(opacity = it))
        }
    }
}

@Composable
fun AudioEqOverlayPanel(
    config: AudioEqConfig,
    accent: Color,
    onUpdate: (AudioEqConfig) -> Unit,
    onClose: () -> Unit,
) {
    val freqLabels = listOf("60Hz", "230Hz", "910Hz", "3.6k", "14k")
    FloatingPanelCard(
        title = stringResource(R.string.label_audio_eq),
        accent = accent,
        onClose = onClose,
        headerAction = {
            Switch(
                checked = config.enabled,
                onCheckedChange = { onUpdate(config.copy(enabled = it)) },
                colors = SwitchDefaults.colors(checkedThumbColor = SpaceVoid, checkedTrackColor = accent),
            )
        },
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            EqPreset.entries.forEach { preset ->
                val sel = config.preset == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) accent.copy(alpha = 0.22f) else PanelElevated)
                        .border(1.dp, if (sel) accent else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onUpdate(config.copy(preset = preset, bands = preset.bands)) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = preset.label.split(" ").first(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (sel) accent else Color.White,
                    )
                }
            }
        }

        config.bands.forEachIndexed { idx, value ->
            LabeledSliderRow(
                label = freqLabels.getOrElse(idx) { "B$idx" },
                valueText = String.format(Locale.getDefault(), "%+d%%", (value * 100).roundToInt()),
                value = value,
                range = -1f..1f,
                accent = accent,
                onChange = { next ->
                    val updated = config.bands.toMutableList().apply { set(idx, next) }
                    onUpdate(config.copy(bands = updated))
                },
            )
        }

        LabeledSliderRow(
            label = "Bass Boost",
            valueText = "${(config.bassBoost * 100).roundToInt()}%",
            value = config.bassBoost,
            range = 0f..1f,
            accent = accent,
            onChange = { onUpdate(config.copy(bassBoost = it)) },
        )
    }
}

@Composable
fun SystemMonitorOverlayPanel(
    telemetry: DeviceTelemetry,
    accent: Color,
    onBoostMemory: () -> Unit,
    onClose: () -> Unit,
) {
    FloatingPanelCard(
        title = "System Monitor",
        accent = accent,
        onClose = onClose,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonitorMetricBox("FPS", "${telemetry.fps}", "Refresh ${telemetry.refreshRateHz}Hz", accent, Modifier.weight(1f))
            MonitorMetricBox("TEMP", String.format(Locale.getDefault(), "%.1f°C", telemetry.temperatureC), "Battery sensor", accent, Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MonitorMetricBox(
                "RAM",
                String.format(Locale.getDefault(), "%.1f GB", telemetry.usedRamGb),
                String.format(Locale.getDefault(), "of %.1f GB (%d%%)", telemetry.totalRamGb, telemetry.ramUsagePercent),
                accent,
                Modifier.weight(1f),
            )
            MonitorMetricBox("CPU", "${telemetry.cpuMhz}", "MHz clock", accent, Modifier.weight(1f))
        }
        Button(
            onClick = onBoostMemory,
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SpaceVoid),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp),
        ) {
            Icon(Icons.Rounded.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("CLEAR APP CACHE", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun MonitorMetricBox(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PanelElevated)
            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            .padding(14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
        Text(value, style = MaterialTheme.typography.headlineLarge, color = Color.White)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun LabeledSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onChange: (Float) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(
                valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = accent,
                inactiveTrackColor = Color.White.copy(alpha = 0.14f),
            ),
        )
    }
}
