package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CrosshairConfig
import com.example.model.CrosshairStyle
import com.example.ui.theme.IceBlueAccent
import com.example.ui.theme.NeonCustomAzure
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.PanelGlass
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KnoxPrismLogo(
    modifier: Modifier = Modifier,
    accent: Color = NeonCustomAzure,
    progress: Float = 1f,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        val r = (minOf(w, h) * 0.42f) * (0.65f + 0.35f * progress)

        // Outer neon halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(accent.copy(alpha = 0.42f * progress), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.45f,
            ),
            radius = r * 1.45f,
            center = Offset(cx, cy),
        )

        // Interlocking outer triangle
        val top = Offset(cx, cy - r)
        val bl = Offset(cx - r * 0.88f, cy + r * 0.62f)
        val br = Offset(cx + r * 0.88f, cy + r * 0.62f)

        val outerPath = Path().apply {
            moveTo(top.x, top.y)
            lineTo(br.x, br.y)
            lineTo(bl.x, bl.y)
            close()
        }
        drawPath(
            path = outerPath,
            brush = Brush.linearGradient(
                colors = listOf(IceBlueAccent.copy(alpha = progress), accent.copy(alpha = progress)),
                start = top,
                end = br,
            ),
            style = Stroke(width = minOf(w, h) * 0.055f, cap = StrokeCap.Round),
        )

        // Faceted inner triangle
        val ir = r * 0.56f
        val itop = Offset(cx, cy - ir * 0.85f)
        val ibl = Offset(cx - ir * 0.88f, cy + ir * 0.68f)
        val ibr = Offset(cx + ir * 0.88f, cy + ir * 0.68f)

        val innerPath = Path().apply {
            moveTo(itop.x, itop.y)
            lineTo(ibr.x, ibr.y)
            lineTo(ibl.x, ibl.y)
            close()
        }
        drawPath(
            path = innerPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accent.copy(alpha = 0.72f * progress),
                    IceBlueAccent.copy(alpha = 0.16f * progress),
                ),
            ),
        )
        drawPath(
            path = innerPath,
            color = IceBlueAccent.copy(alpha = 0.9f * progress),
            style = Stroke(width = minOf(w, h) * 0.025f),
        )

        // Connecting prism ridges
        val ridgeColor = Color.White.copy(alpha = 0.65f * progress)
        drawLine(ridgeColor, top, itop, strokeWidth = minOf(w, h) * 0.015f)
        drawLine(ridgeColor, bl, ibl, strokeWidth = minOf(w, h) * 0.015f)
        drawLine(ridgeColor, br, ibr, strokeWidth = minOf(w, h) * 0.015f)
    }
}

@Composable
fun KnoxCrosshairCanvas(
    config: CrosshairConfig,
    modifier: Modifier = Modifier,
) {
    if (!config.enabled) return
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val half = config.sizeDp.dp.toPx() / 2f
        val stroke = config.thicknessDp.dp.toPx().coerceAtLeast(1.5f)
        val gap = config.gapDp.dp.toPx()
        val color = Color(config.colorHex).copy(alpha = config.opacity.coerceIn(0.2f, 1f))

        when (config.style) {
            CrosshairStyle.DOT -> {
                drawCircle(color = color, radius = stroke * 1.9f, center = Offset(cx, cy))
            }
            CrosshairStyle.CROSS -> {
                drawLine(color, Offset(cx - half, cy), Offset(cx - gap, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx + gap, cy), Offset(cx + half, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx, cy - half), Offset(cx, cy - gap), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + half), stroke, StrokeCap.Round)
            }
            CrosshairStyle.CIRCLE_DOT -> {
                drawCircle(
                    color = color,
                    radius = half * 0.72f,
                    center = Offset(cx, cy),
                    style = Stroke(width = stroke),
                )
                drawLine(color, Offset(cx - half, cy), Offset(cx - gap, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx + gap, cy), Offset(cx + half, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx, cy - half), Offset(cx, cy - gap), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + half), stroke, StrokeCap.Round)
                drawCircle(color = color, radius = stroke * 1.1f, center = Offset(cx, cy))
            }
            CrosshairStyle.BRACKET -> {
                val r = half * 0.85f
                drawArc(
                    color = color,
                    startAngle = 140f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = color,
                    startAngle = -40f,
                    sweepAngle = 80f,
                    useCenter = false,
                    topLeft = Offset(cx - r, cy - r),
                    size = Size(r * 2f, r * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round),
                )
                drawCircle(color = color, radius = stroke * 1.15f, center = Offset(cx, cy))
            }
            CrosshairStyle.T_SHAPE -> {
                drawLine(color, Offset(cx - half, cy), Offset(cx - gap, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx + gap, cy), Offset(cx + half, cy), stroke, StrokeCap.Round)
                drawLine(color, Offset(cx, cy + gap), Offset(cx, cy + half), stroke, StrokeCap.Round)
                drawCircle(color = color, radius = stroke, center = Offset(cx, cy))
            }
        }
    }
}

@Composable
fun ArcGauge(
    valueRatio: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = 4.dp.toPx()
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        drawArc(
            color = Color.White.copy(alpha = 0.14f),
            startAngle = 140f,
            sweepAngle = 260f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.65f), accent)),
            startAngle = 140f,
            sweepAngle = 260f * valueRatio.coerceIn(0.05f, 1f),
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Endpoint glow dot
        val angleRad = Math.toRadians((140f + 260f * valueRatio.coerceIn(0.05f, 1f)).toDouble())
        val rad = (arcSize.width / 2f)
        val dx = center.x + (rad * cos(angleRad)).toFloat()
        val dy = center.y + (rad * sin(angleRad)).toFloat()
        drawCircle(Color.White, radius = stroke * 0.65f, center = Offset(dx, dy))
    }
}

@Composable
fun KnoxChipPill(
    label: String,
    accent: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.22f) else PanelGlass)
            .border(
                width = 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
fun AppIconThumb(
    packageName: String,
    accent: Color,
    size: Dp = 42.dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val bitmap: Bitmap? = remember(packageName) {
        runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val px = 96
            val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(bmp)
            drawable.setBounds(0, 0, px, px)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(PanelElevated)
            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(size - 4.dp).clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.SportsEsports,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(size * 0.56f),
            )
        }
    }
}

@Composable
fun KnoxTelemetryChip(
    icon: @Composable () -> Unit,
    value: String,
    accent: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(999.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        icon()
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            maxLines = 1,
        )
    }
}

object PermissionIntents {
    fun openOverlaySettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openWriteSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun openDndSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
