package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.InstalledGameInfo
import com.example.model.TextureProfile
import com.example.ui.components.AppIconThumb
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelSurface
import com.example.ui.theme.SpaceVoid
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

/**
 * Mirrors Image 1: Light Texture & Downscale screen with pixel-aligned Before/After
 * draggable comparison slider ("Original" vs live blocky "Retro" shader preview).
 */
@Composable
fun TextureConfigScreen(
    profile: TextureProfile,
    selectedGame: InstalledGameInfo?,
    accent: Color,
    onUpdateProfile: (TextureProfile, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    var splitFraction by remember { mutableFloatStateOf(0.50f) }
    var tabIndex by remember(profile.tabIndex) { mutableStateOf(profile.tabIndex) }
    var quality by remember(profile.qualityLevel) { mutableFloatStateOf(profile.qualityLevel) }
    var downscale by remember(profile.downscalePercent) { mutableStateOf(profile.downscalePercent) }

    val originalBmp = remember(context) {
        BitmapFactory.decodeResource(context.resources, R.drawable.img_texture_original)
    }

    // Generate pixel-aligned low-poly/blocky "Retro" bitmap directly from the original frame
    val retroBmp = remember(originalBmp, quality, downscale, tabIndex) {
        if (originalBmp == null) null
        else {
            val scaleFactor = if (tabIndex == 0) {
                (1f - (quality * 0.94f)).coerceIn(0.05f, 1f)
            } else {
                (downscale / 100f * 0.35f).coerceIn(0.08f, 0.9f)
            }
            val tw = (originalBmp.width * scaleFactor).toInt().coerceAtLeast(18)
            val th = (originalBmp.height * scaleFactor).toInt().coerceAtLeast(14)
            val small = Bitmap.createScaledBitmap(originalBmp, tw, th, false)
            if (tabIndex == 0 && quality > 0.4f) {
                posterizeBitmap(small, levels = (10 - (quality * 6)).toInt().coerceIn(3, 8))
            } else {
                small
            }
        }
    }

    val tierLabel = when {
        quality < 0.25f -> "Original"
        quality < 0.55f -> "Smooth"
        quality < 0.80f -> "Lite"
        else -> "Retro"
    }
    val tierDesc = when (tierLabel) {
        "Original" -> "Full crisp brick & wood details preserved"
        "Smooth" -> "Balanced shading with light GPU load"
        "Lite" -> "Softened textures for cooler sessions"
        else -> "Blocky low-poly look for max visual clarity"
    }
    val estimatedGain = if (tabIndex == 0) {
        "+${(quality * 22).roundToInt()}% est. headroom"
    } else {
        "+${((100 - downscale) * 0.65f).roundToInt()}% est. headroom"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("texture_config_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Text(
                text = stringResource(R.string.screen_texture_title),
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
            )
        }

        // Segmented Tabs (Light Texture | Downscale)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(PanelSurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(
                stringResource(R.string.tab_light_texture),
                stringResource(R.string.tab_downscale),
            ).forEachIndexed { idx, label ->
                val selected = tabIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) PanelElevated else Color.Transparent)
                        .clickable { tabIndex = idx }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (selected) Color.White else TextSecondary,
                    )
                }
            }
        }

        // Interactive Split Before/After Comparison Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        splitFraction = (change.position.x / size.width.toFloat()).coerceIn(0.08f, 0.92f)
                    }
                },
        ) {
            val containerW = maxWidth

            if (originalBmp != null && retroBmp != null) {
                val origImg = remember(originalBmp) { originalBmp.asImageBitmap() }
                val retroImg = remember(retroBmp) { retroBmp.asImageBitmap() }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width.toInt()
                    val h = size.height.toInt()
                    val splitX = (size.width * splitFraction).toInt().coerceIn(1, w)

                    // Left: Original HD Frame
                    drawImage(
                        image = origImg,
                        dstOffset = IntOffset.Zero,
                        dstSize = IntSize(w, h),
                        filterQuality = FilterQuality.High,
                    )

                    // Right: Retro / Downscaled pixelated frame clipped strictly at splitX
                    drawImage(
                        image = retroImg,
                        srcOffset = IntOffset(
                            x = (retroImg.width * splitFraction).toInt().coerceIn(0, retroImg.width - 1),
                            y = 0,
                        ),
                        srcSize = IntSize(
                            width = (retroImg.width - (retroImg.width * splitFraction).toInt()).coerceAtLeast(1),
                            height = retroImg.height,
                        ),
                        dstOffset = IntOffset(splitX, 0),
                        dstSize = IntSize((w - splitX).coerceAtLeast(1), h),
                        filterQuality = FilterQuality.None,
                    )
                }
            } else {
                Image(
                    bitmap = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Vertical divider line & draggable || pill thumb
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .offset(x = containerW * splitFraction - 1.dp)
                    .background(Color.White)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = containerW * splitFraction - 18.dp)
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Pause,
                    contentDescription = "Drag comparison slider",
                    tint = SpaceVoid,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Original / Retro Badges
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(stringResource(R.string.label_original), style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.68f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text(
                    text = if (tabIndex == 0) tierLabel else "${downscale}%",
                    style = MaterialTheme.typography.titleSmall,
                    color = accent,
                )
            }
        }

        // Selected Game Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PanelSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (selectedGame != null) {
                AppIconThumb(packageName = selectedGame.packageName, accent = accent, size = 40.dp)
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = selectedGame?.label ?: "Global Game Profile",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = estimatedGain,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = TextSecondary)
        }

        // Slider Control Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(PanelSurface)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (tabIndex == 0) stringResource(R.string.tab_light_texture) else "Resolution Scale",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = if (tabIndex == 0) tierLabel else "${downscale}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
            if (tabIndex == 0) {
                Slider(
                    value = quality,
                    onValueChange = { quality = it },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                )
                Text(tierDesc, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            } else {
                Slider(
                    value = downscale.toFloat(),
                    onValueChange = { downscale = it.roundToInt() },
                    valueRange = 50f..100f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.14f),
                    ),
                )
                Text(
                    "Lower internal preview scale reduces pixel density for smoother frame pacing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                )
            }
        }

        Button(
            onClick = {
                onUpdateProfile(
                    TextureProfile(
                        tabIndex = tabIndex,
                        qualityLevel = quality,
                        downscalePercent = downscale,
                        appliedLabel = if (tabIndex == 0) tierLabel else "${downscale}%",
                    ),
                    true,
                )
            },
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = SpaceVoid),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("apply_texture_profile_button"),
        ) {
            Text(
                text = stringResource(R.string.action_apply_profile),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Text(
            text = stringResource(R.string.desc_texture_honest),
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary.copy(alpha = 0.8f),
        )
    }
}

private fun posterizeBitmap(source: Bitmap, levels: Int): Bitmap {
    val bmp = source.copy(Bitmap.Config.ARGB_8888, true)
    val step = (255f / levels.coerceAtLeast(2))
    val pixels = IntArray(bmp.width * bmp.height)
    bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    for (i in pixels.indices) {
        val c = pixels[i]
        val r = (((c shr 16) and 0xFF) / step).roundToInt() * step.toInt()
        val g = (((c shr 8) and 0xFF) / step).roundToInt() * step.toInt()
        val b = ((c and 0xFF) / step).roundToInt() * step.toInt()
        pixels[i] = (0xFF shl 24) or
            (r.coerceIn(0, 255) shl 16) or
            (g.coerceIn(0, 255) shl 8) or
            b.coerceIn(0, 255)
    }
    bmp.setPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)
    return bmp
}
