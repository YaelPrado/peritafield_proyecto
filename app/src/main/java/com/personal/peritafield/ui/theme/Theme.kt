package com.personal.peritafield.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Identidad visual: crema con rojo oscuro como acento; títulos en serif. Login oscuro con fotografía.
 * Valores provisionales: reemplazar por los exactos del archivo de Figma.
 */
object PFColors {
    val Cream = Color(0xFFF6F0E6)
    val Ink = Color(0xFF1E1A17)
    val Crimson = Color(0xFF7A1F24)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceMuted = Color(0xFFEDE4D3)
    val InkMuted = Color(0xFF5A4F46)      // contraste > 4.5:1 sobre crema
    val Outline = Color(0xFF8A7D70)
    val LoginDark = Color(0xFF14110F)
    val Error = Color(0xFFB3261E)
}

private val LightColors = lightColorScheme(
    primary = PFColors.Crimson,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF3D9D6),
    onPrimaryContainer = Color(0xFF3F0E12),
    secondary = PFColors.InkMuted,
    onSecondary = Color.White,
    secondaryContainer = PFColors.SurfaceMuted,
    onSecondaryContainer = PFColors.Ink,
    background = PFColors.Cream,
    onBackground = PFColors.Ink,
    surface = PFColors.Surface,
    onSurface = PFColors.Ink,
    surfaceVariant = PFColors.SurfaceMuted,
    onSurfaceVariant = PFColors.InkMuted,
    outline = PFColors.Outline,
    error = PFColors.Error,
    onError = Color.White,
)

private val Serif = FontFamily.Serif

private val PFTypography = Typography(
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp),
    // El texto secundario nunca baja de 12 sp (legible bajo sol).
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun PeritaFieldTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LightColors, typography = PFTypography, content = content)
}
