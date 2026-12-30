package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DeviceTelemetry
import com.example.model.HudMode
import com.example.model.InstalledGameInfo
import com.example.model.KnoxSettingsState
import com.example.model.PermissionStatus
import com.example.ui.components.AppIconThumb
import com.example.ui.components.KnoxTelemetryChip
import com.example.ui.theme.IceBlueAccent
import com.example.ui.theme.PanelGlass
import com.example.ui.theme.SignalGood
import com.example.ui.theme.SignalWarning
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextSecondary
import java.util.Locale

@Composable
fun LauncherScreen(
    settings: KnoxSettingsState,
    telemetry: DeviceTelemetry,
    permissions: PermissionStatus,
    games: List<InstalledGameInfo>,
    overlayRunning: Boolean,
    onSelectGame: (String) -> Unit,
    onTogglePinGame: (String) -> Unit,
    onLaunchGame: (String) -> Unit,
    onOpenHudArena: () -> Unit,
    onOpenTextureConfig: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleOverlay: () -> Unit,
    onSelectMode: (HudMode) -> Unit,
) {
    val accent = settings.hudMode.accent
    val selectedGame = games.firstOrNull { it.packageName == settings.selectedGamePackage }
        ?: games.firstOrNull()
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_space_lobby_bg)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .testTag("launcher_screen"),
    ) {
        // Full-bleed orbital ringed planet backdrop
        AsyncImage(
            model = R.drawable.img_space_lobby_bg,
            contentDescription = "Knox Core cosmic launcher backdrop",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Contrast scrims for sharp legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to SpaceVoid.copy(alpha = 0.88f),
                        0.45f to SpaceVoid.copy(alpha = 0.35f),
                        1f to SpaceVoid.copy(alpha = 0.45f),
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to SpaceVoid.copy(alpha = 0.65f),
                        0.22f to Color.Transparent,
                        0.72f to Color.Transparent,
                        1f to SpaceVoid.copy(alpha = 0.92f),
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            val isWide = maxWidth >= 600.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Top Telemetry Header Bar
                TopLauncherBar(
                    accent = accent,
                    telemetry = telemetry,
                    overlayRunning = overlayRunning,
                    permissionsGrantedCount = listOf(
                        permissions.overlayGranted,
                        permissions.dndGranted,
                        permissions.writeSettingsGranted,
                        permissions.micGranted,
                    ).count { it },
                    onToggleOverlay = onToggleOverlay,
                    onOpenSettings = onOpenSettings,
                )

                if (isWide) {
                    // Landscape Game Space Launcher (matches Video 3)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        // Left vertical game library
                        LazyColumn(
                            modifier = Modifier
                                .width(250.dp)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 8.dp),
                        ) {
                            items(games.take(24), key = { it.packageName }) { game ->
                                GameListRowItem(
                                    game = game,
                                    selected = selectedGame?.packageName == game.packageName,
                                    accent = accent,
                                    onSelect = { onSelectGame(game.packageName) },
                                    onTogglePin = { onTogglePinGame(game.packageName) },
                                )
                            }
                            if (games.isEmpty()) {
                                item {
                                    EmptyGamesPlaceholder(accent = accent)
                                }
                            }
                        }

                        // Right bottom hero launch deck
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(bottom = 16.dp),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.End,
                        ) {
                            QuickFeatureRow(
                                accent = accent,
                                currentMode = settings.hudMode,
                                onSelectMode = onSelectMode,
                                onOpenHudArena = onOpenHudArena,
                                onOpenTextureConfig = onOpenTextureConfig,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            HeroLaunchCard(
                                selectedGame = selectedGame,
                                accent = accent,
                                modeLabel = settings.hudMode.dockLabel,
                                onLaunchGame = {
                                    if (selectedGame != null) onLaunchGame(selectedGame.packageName)
                                    else onOpenHudArena()
                                },
                                onOpenHudArena = onOpenHudArena,
                                onOpenTextureConfig = onOpenTextureConfig,
                            )
                        }
                    }
                } else {
                    // Portrait Adaptive Layout
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.screen_launcher_title).uppercase(Locale.ROOT),
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color.White,
                            )
                            Text(
                                text = "${games.size} launchable apps • ${telemetry.refreshRateHz}Hz display ready",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )

                            // Mode selector strip
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(HudMode.ECO, HudMode.BALANCE, HudMode.RISE, HudMode.CUSTOM).forEach { mode ->
                                    val selected = mode == settings.hudMode
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (selected) mode.accent.copy(alpha = 0.24f) else PanelGlass)
                                            .border(
                                                1.dp,
                                                if (selected) mode.accent else Color.White.copy(alpha = 0.1f),
                                                RoundedCornerShape(10.dp),
                                            )
                                            .clickable { onSelectMode(mode) }
                                            .padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (selected) mode.accent else TextSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            // Horizontal Game Cards
                            if (games.isNotEmpty()) {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    items(games.take(20), key = { it.packageName }) { game ->
                                        GamePortraitCard(
                                            game = game,
                                            selected = selectedGame?.packageName == game.packageName,
                                            accent = accent,
                                            onSelect = { onSelectGame(game.packageName) },
                                        )
                                    }
                                }
                            } else {
                                EmptyGamesPlaceholder(accent = accent)
                            }

                            // Quick studio tiles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                StudioShortcutTile(
                                    icon = Icons.Rounded.Tune,
                                    title = "HUD Arena",
                                    subtitle = settings.hudLayoutStyle.label,
                                    accent = accent,
                                    modifier = Modifier.weight(1f).testTag("open_hud_arena_button"),
                                    onClick = onOpenHudArena,
                                )
                                StudioShortcutTile(
                                    icon = Icons.Rounded.Texture,
                                    title = "Light Texture",
                                    subtitle = settings.textureProfile.appliedLabel,
                                    accent = IceBlueAccent,
                                    modifier = Modifier.weight(1f).testTag("open_texture_button"),
                                    onClick = onOpenTextureConfig,
                                )
                            }

                            HeroLaunchCard(
                                selectedGame = selectedGame,
                                accent = accent,
                                modeLabel = settings.hudMode.dockLabel,
                                onLaunchGame = {
                                    if (selectedGame != null) onLaunchGame(selectedGame.packageName)
                                    else onOpenHudArena()
                                },
                                onOpenHudArena = onOpenHudArena,
                                onOpenTextureConfig = onOpenTextureConfig,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopLauncherBar(
    accent: Color,
    telemetry: DeviceTelemetry,
    overlayRunning: Boolean,
    permissionsGrantedCount: Int,
    onToggleOverlay: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(R.string.brand_wordmark),
            style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 2.sp),
            color = Color.White,
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KnoxTelemetryChip(
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Thermostat,
                        contentDescription = null,
                        tint = if (telemetry.temperatureC > 41f) SignalWarning else accent,
                        modifier = Modifier.size(14.dp),
                    )
                },
                value = String.format(Locale.getDefault(), "%.0f°C", telemetry.temperatureC),
            )
            KnoxTelemetryChip(
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (telemetry.batteryPercent > 25) SignalGood else SignalWarning,
                        modifier = Modifier.size(14.dp),
                    )
                },
                value = "${telemetry.batteryPercent}%",
            )
            IconButton(
                onClick = onToggleOverlay,
                modifier = Modifier.testTag("toggle_overlay_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Layers,
                    contentDescription = "Toggle floating HUD overlay",
                    tint = if (overlayRunning) accent else Color.White,
                )
            }
            Box {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings and permissions",
                        tint = Color.White,
                    )
                }
                if (permissionsGrantedCount < 4) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .align(Alignment.TopEnd)
                            .padding(top = 8.dp, end = 8.dp)
                            .clip(CircleShape)
                            .background(SignalWarning)
                    )
                }
            }
        }
    }
}

@Composable
private fun GameListRowItem(
    game: InstalledGameInfo,
    selected: Boolean,
    accent: Color,
    onSelect: () -> Unit,
    onTogglePin: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else PanelGlass.copy(alpha = 0.72f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onSelect)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        AppIconThumb(packageName = game.packageName, accent = if (selected) accent else IceBlueAccent)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = game.label,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (game.isCategoryGame) "Game • ${game.playedMinutes}m" else "App • ${game.playedMinutes}m",
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) accent else TextSecondary,
                maxLines = 1,
            )
        }
        IconButton(onClick = onTogglePin) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = if (game.isPinned) "Unpin game" else "Pin game",
                tint = if (game.isPinned) accent else TextSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun GamePortraitCard(
    game: InstalledGameInfo,
    selected: Boolean,
    accent: Color,
    onSelect: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else PanelGlass)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(16.dp),
            )
            .clickable(onClick = onSelect)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AppIconThumb(
            packageName = game.packageName,
            accent = if (selected) accent else IceBlueAccent,
            size = 46.dp,
        )
        Text(
            text = game.label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickFeatureRow(
    accent: Color,
    currentMode: HudMode,
    onSelectMode: (HudMode) -> Unit,
    onOpenHudArena: () -> Unit,
    onOpenTextureConfig: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        listOf(HudMode.ECO, HudMode.BALANCE, HudMode.RISE).forEach { mode ->
            val selected = currentMode == mode
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) mode.accent.copy(alpha = 0.26f) else PanelGlass)
                    .border(
                        1.dp,
                        if (selected) mode.accent else Color.White.copy(alpha = 0.14f),
                        RoundedCornerShape(10.dp),
                    )
                    .clickable { onSelectMode(mode) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (selected) mode.accent else TextSecondary,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(PanelGlass)
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenTextureConfig)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = "Texture",
                style = MaterialTheme.typography.titleSmall,
                color = IceBlueAccent,
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(PanelGlass)
                .border(1.dp, accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                .clickable(onClick = onOpenHudArena)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = "HUD Arena",
                style = MaterialTheme.typography.titleSmall,
                color = accent,
            )
        }
    }
}

@Composable
private fun HeroLaunchCard(
    selectedGame: InstalledGameInfo?,
    accent: Color,
    modeLabel: String,
    onLaunchGame: () -> Unit,
    onOpenHudArena: () -> Unit,
    onOpenTextureConfig: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(PanelGlass.copy(alpha = 0.86f))
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = selectedGame?.label ?: "Knox HUD Arena",
                style = MaterialTheme.typography.headlineLarge,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val playedHours = (selectedGame?.playedMinutes ?: 0) / 60f
            Text(
                text = String.format(
                    Locale.getDefault(),
                    "%s profile • Played %.1fh",
                    modeLabel,
                    playedHours,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = IceBlueAccent,
                maxLines = 1,
            )
        }

        IconButton(
            onClick = onOpenTextureConfig,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            Icon(
                imageVector = Icons.Rounded.Texture,
                contentDescription = "Light Texture & Downscale",
                tint = Color.White,
            )
        }

        Button(
            onClick = if (selectedGame != null) onLaunchGame else onOpenHudArena,
            colors = ButtonDefaults.buttonColors(
                containerColor = accent,
                contentColor = SpaceVoid,
            ),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
            modifier = Modifier
                .height(48.dp)
                .testTag("play_launch_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (selectedGame != null) stringResource(R.string.action_play) else "OPEN",
                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
            )
        }
    }
}

@Composable
private fun StudioShortcutTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(PanelGlass.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = TextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyGamesPlaceholder(accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(PanelGlass)
            .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(imageVector = Icons.Rounded.Shield, contentDescription = null, tint = accent)
        Column {
            Text(
                text = "No extra apps detected yet",
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
            )
            Text(
                text = "Tap HUD Arena to preview every gaming panel now.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
        }
    }
}
