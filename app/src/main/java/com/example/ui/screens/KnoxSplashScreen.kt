package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.KnoxPrismLogo
import com.example.ui.theme.IceBlueAccent
import com.example.ui.theme.NeonCustomAzure
import com.example.ui.theme.SpaceVoid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun KnoxSplashScreen(
    onFinished: () -> Unit,
) {
    val shardProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.55f) }
    val textAlpha = remember { Animatable(0f) }
    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            shardProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 780, easing = FastOutSlowInEasing),
            )
        }
        delay(260)
        launch {
            flashAlpha.animateTo(0.85f, tween(90))
            flashAlpha.animateTo(0f, tween(280))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        delay(240)
        textAlpha.animateTo(1f, tween(380))
        delay(680)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SpaceVoid)
            .testTag("splash_screen"),
        contentAlignment = Alignment.Center,
    ) {
        // Converging energy shards & lightning pulse
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val p = shardProgress.value
            val maxDist = minOf(size.width, size.height) * 0.56f

            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCustomAzure.copy(alpha = 0.24f * p),
                        SpaceVoid,
                    ),
                    center = Offset(cx, cy),
                    radius = maxDist * 1.15f,
                )
            )

            // 16 converging glowing prism shards
            val shardCount = 16
            for (i in 0 until shardCount) {
                val angle = (i * (360.0 / shardCount)) + (p * 18.0)
                val rad = Math.toRadians(angle)
                val dist = maxDist * (1f - p) * (0.7f + (i % 3) * 0.16f)
                val sx = cx + (dist * cos(rad)).toFloat()
                val sy = cy + (dist * sin(rad)).toFloat()
                val len = (18.dp.toPx()) * (1f - p * 0.5f)
                val tx = sx - (len * cos(rad)).toFloat()
                val ty = sy - (len * sin(rad)).toFloat()
                val perpX = (-sin(rad) * 3.5.dp.toPx()).toFloat()
                val perpY = (cos(rad) * 3.5.dp.toPx()).toFloat()

                val shard = Path().apply {
                    moveTo(sx, sy)
                    lineTo(tx + perpX, ty + perpY)
                    lineTo(tx - perpX, ty - perpY)
                    close()
                }
                drawPath(
                    path = shard,
                    color = if (i % 2 == 0) IceBlueAccent.copy(alpha = (1f - p * 0.65f))
                    else NeonCustomAzure.copy(alpha = (1f - p * 0.55f)),
                )
            }

            if (flashAlpha.value > 0.01f) {
                // Electric lightning flash bolt behind emblem
                val bolt = Path().apply {
                    moveTo(cx + 18.dp.toPx(), cy - 110.dp.toPx())
                    lineTo(cx - 20.dp.toPx(), cy - 12.dp.toPx())
                    lineTo(cx + 10.dp.toPx(), cy - 12.dp.toPx())
                    lineTo(cx - 22.dp.toPx(), cy + 110.dp.toPx())
                    lineTo(cx + 24.dp.toPx(), cy + 4.dp.toPx())
                    lineTo(cx - 8.dp.toPx(), cy + 4.dp.toPx())
                    close()
                }
                drawPath(
                    path = bolt,
                    color = IceBlueAccent.copy(alpha = flashAlpha.value),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale.value
                scaleY = logoScale.value
            },
        ) {
            KnoxPrismLogo(
                modifier = Modifier.size(132.dp),
                accent = NeonCustomAzure,
                progress = shardProgress.value.coerceIn(0.1f, 1f),
            )
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.brand_wordmark),
                style = MaterialTheme.typography.displayMedium.copy(letterSpacing = 5.sp),
                color = Color.White.copy(alpha = textAlpha.value),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.tagline_subtitle),
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 3.5.sp),
                color = IceBlueAccent.copy(alpha = 0.85f * textAlpha.value),
            )
        }
    }
}
