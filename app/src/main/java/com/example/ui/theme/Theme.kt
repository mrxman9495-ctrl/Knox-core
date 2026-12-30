package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val KnoxShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun KnoxCoreTheme(
    accentColor: Color = NeonCustomAzure,
    accentDark: Color = NeonCustomAzureDark,
    content: @Composable () -> Unit,
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        onPrimary = SpaceVoid,
        primaryContainer = accentDark,
        onPrimaryContainer = TextPrimary,
        secondary = IceBlueAccent,
        onSecondary = SpaceVoid,
        secondaryContainer = PanelElevated,
        onSecondaryContainer = TextPrimary,
        tertiary = NeonEcoCyan,
        onTertiary = SpaceVoid,
        background = SpaceVoid,
        onBackground = TextPrimary,
        surface = PanelSurface,
        onSurface = TextPrimary,
        surfaceVariant = PanelElevated,
        onSurfaceVariant = TextSecondary,
        outline = HairlineSlate,
        outlineVariant = PanelHighlight,
        error = SignalDanger,
        onError = SpaceVoid,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KnoxTypography,
        shapes = KnoxShapes,
        content = content,
    )
}
