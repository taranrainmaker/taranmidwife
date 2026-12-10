package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TaranLightColorScheme = lightColorScheme(
    primary = TaranColors.RosePink,
    onPrimary = Color.White,
    primaryContainer = TaranColors.BlushPink,
    onPrimaryContainer = TaranColors.Navy,
    secondary = TaranColors.Navy,
    onSecondary = Color.White,
    secondaryContainer = TaranColors.BlueSoft,
    onSecondaryContainer = TaranColors.Navy,
    tertiary = TaranColors.Gold,
    onTertiary = TaranColors.Navy,
    tertiaryContainer = TaranColors.GoldSoft,
    onTertiaryContainer = TaranColors.Navy,
    background = TaranColors.IvoryWhite,
    onBackground = TaranColors.Navy,
    surface = TaranColors.SurfaceWhite,
    onSurface = TaranColors.Navy,
    surfaceVariant = Color(0xFFF3F5F8),
    onSurfaceVariant = TaranColors.TextSecondary,
    outline = TaranColors.OutlineSoft,
    error = TaranColors.ErrorRed,
    onError = Color.White,
    errorContainer = TaranColors.ErrorContainer,
    onErrorContainer = TaranColors.ErrorRed
)

val TaranShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TaranMidwifeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TaranLightColorScheme,
        typography = TaranTypography,
        shapes = TaranShapes,
        content = content
    )
}
