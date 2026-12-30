package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = BrandIndigo,
    onPrimary = Color.White,
    primaryContainer = BrandIndigoLight,
    onPrimaryContainer = AdminDeep,
    secondary = SubAdminPrimary,
    onSecondary = Color.White,
    secondaryContainer = SubAdminSoft,
    onSecondaryContainer = SubAdminDeep,
    tertiary = TeacherPrimary,
    onTertiary = Color.White,
    tertiaryContainer = TeacherSoft,
    onTertiaryContainer = TeacherDeep,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceTinted,
    onSurfaceVariant = InkSecondary,
    outline = HairlineSoft,
    outlineVariant = Color(0xFFE7ECFA),
    error = ErrorCoral,
    onError = Color.White,
    errorContainer = ErrorSoft,
    onErrorContainer = Color(0xFF9F1239)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MastersEducationTheme(
    content: @Composable () -> Unit
) {
    // User explicitly requested a light, colorful, attractive 3D theme
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
