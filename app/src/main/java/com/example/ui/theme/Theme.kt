package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val IshaDarkColorScheme = darkColorScheme(
    primary = IshaCyan,
    onPrimary = IshaVoid,
    primaryContainer = IshaNavyMid,
    onPrimaryContainer = IshaCyan,
    secondary = IshaPurple,
    onSecondary = IshaTextPrimary,
    secondaryContainer = ColorTokens.PurpleContainer,
    onSecondaryContainer = IshaVioletBright,
    tertiary = IshaBlue,
    onTertiary = IshaTextPrimary,
    background = IshaVoid,
    onBackground = IshaTextPrimary,
    surface = IshaNavyDeep,
    onSurface = IshaTextPrimary,
    surfaceVariant = IshaNavyMid,
    onSurfaceVariant = IshaTextSecondary,
    outline = IshaGlassBorder,
    outlineVariant = IshaSubtleDivider,
    error = IshaError,
    onError = IshaVoid
)

private object ColorTokens {
    val PurpleContainer = androidx.compose.ui.graphics.Color(0xFF1D1538)
}

private val IshaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = IshaDarkColorScheme,
        typography = IshaTypography,
        shapes = IshaShapes,
        content = content
    )
}
