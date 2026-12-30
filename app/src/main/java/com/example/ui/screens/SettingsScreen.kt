package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.HudLayoutStyle
import com.example.model.KnoxSettingsState
import com.example.model.PermissionStatus
import com.example.ui.components.KnoxPrismLogo
import com.example.ui.components.PermissionIntents
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SignalWarning
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: KnoxSettingsState,
    permissions: PermissionStatus,
    overlayRunning: Boolean,
    onSetLayoutStyle: (HudLayoutStyle) -> Unit,
    onToggleOverlay: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val accent = settings.hudMode.accent

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("settings_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = stringResource(R.string.screen_settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
        }

        // Floating HUD Overlay Launch Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(PanelSurface)
                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                KnoxPrismLogo(modifier = Modifier.size(44.dp), accent = accent)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Floating System HUD", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text(
                        text = if (overlayRunning) "Active over games & apps" else "Floats FPS, Temp, RAM & Crosshair over games",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
            }
            Button(
                onClick = onToggleOverlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (overlayRunning) SignalWarning else accent,
                    contentColor = SpaceVoid,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_overlay_toggle"),
            ) {
                Text(
                    text = if (overlayRunning) stringResource(R.string.action_stop_overlay)
                    else stringResource(R.string.action_launch_overlay),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Default HUD Style Picker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PanelSurface)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(stringResource(R.string.label_hud_style), style = MaterialTheme.typography.titleMedium, color = Color.White)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HudLayoutStyle.entries.forEach { style ->
                    val selected = settings.hudLayoutStyle == style
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) accent.copy(alpha = 0.24f) else PanelElevated)
                            .border(1.dp, if (selected) accent else Color.Transparent, RoundedCornerShape(12.dp))
                            .clickable { onSetLayoutStyle(style) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (selected) accent else Color.White,
                        )
                    }
                }
            }
        }

        // System Permissions Hub
        Text(
            text = stringResource(R.string.label_permissions),
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
        )

        PermissionCard(
            icon = Icons.Rounded.Layers,
            title = "Display Over Other Apps",
            description = "Required to show the floating Knox Core HUD & crosshair over running games.",
            granted = permissions.overlayGranted,
            accent = accent,
            onAction = { PermissionIntents.openOverlaySettings(context) },
        )

        PermissionCard(
            icon = Icons.Rounded.DoNotDisturbOn,
            title = "Do Not Disturb Access",
            description = "Allows one-tap DND silence mode from the gaming HUD.",
            granted = permissions.dndGranted,
            accent = accent,
            onAction = { PermissionIntents.openDndSettings(context) },
        )

        PermissionCard(
            icon = Icons.Rounded.BrightnessHigh,
            title = "Modify System Settings",
            description = "Allows the HUD brightness slider to adjust system display brightness.",
            granted = permissions.writeSettingsGranted,
            accent = accent,
            onAction = { PermissionIntents.openWriteSettings(context) },
        )

        PermissionCard(
            icon = Icons.Rounded.Mic,
            title = "Microphone",
            description = "Needed to record & preview local voice changer presets.",
            granted = permissions.micGranted,
            accent = accent,
            onAction = onRequestMicPermission,
        )

        PermissionCard(
            icon = Icons.Rounded.NotificationsActive,
            title = "Notifications",
            description = "Shows quick stop control while the floating HUD service runs.",
            granted = permissions.notificationsGranted,
            accent = accent,
            onAction = onRequestNotificationPermission,
        )

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Knox Core v1.0 • Original game space & HUD utility",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
    }
}

@Composable
private fun PermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    granted: Boolean,
    accent: Color,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(PanelSurface)
            .border(
                width = 1.dp,
                color = if (granted) SignalGood.copy(alpha = 0.4f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
            )
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (granted) SignalGood.copy(alpha = 0.16f) else accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (granted) SignalGood else accent,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        }
        Spacer(modifier = Modifier.width(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (granted) SignalGood.copy(alpha = 0.18f) else accent)
                .clickable(enabled = !granted, onClick = onAction)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (granted) stringResource(R.string.status_granted) else stringResource(R.string.action_grant),
                style = MaterialTheme.typography.labelLarge,
                color = if (granted) SignalGood else SpaceVoid,
            )
        }
    }
}
