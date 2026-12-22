package com.clipbridge.imemigrator.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class CbColorPalette(
    val primary: Color,
    val primaryDark: Color,
    val primarySoft: Color,
    val primaryBorder: Color,
    val canvas: Color,
    val card: Color,
    val subtleSurface: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color
)

val LightCbPalette = CbColorPalette(
    primary = Color(0xFFFF6900),
    primaryDark = Color(0xFFD65400),
    primarySoft = Color(0xFFFFF2E8),
    primaryBorder = Color(0xFFFFD4B5),
    canvas = Color(0xFFF5F6FA),
    card = Color(0xFFFFFFFF),
    subtleSurface = Color(0xFFECEFF4),
    border = Color(0xFFE5E9F0),
    textPrimary = Color(0xFF141821),
    textSecondary = Color(0xFF5A6373),
    textMuted = Color(0xFF8C95A6),
    success = Color(0xFF117E4B),
    successSoft = Color(0xFFE7F7EF),
    warning = Color(0xFFC46300),
    warningSoft = Color(0xFFFFF5E5),
    danger = Color(0xFFD93025),
    dangerSoft = Color(0xFFFDEEEC)
)

val DarkCbPalette = CbColorPalette(
    primary = Color(0xFFFF7A1A),
    primaryDark = Color(0xFFFF9A4D),
    primarySoft = Color(0xFF2E2017),
    primaryBorder = Color(0xFF5A371F),
    canvas = Color(0xFF0E1117),
    card = Color(0xFF171C26),
    subtleSurface = Color(0xFF212836),
    border = Color(0xFF2B3445),
    textPrimary = Color(0xFFEDF1F7),
    textSecondary = Color(0xFFA6B0C3),
    textMuted = Color(0xFF778296),
    success = Color(0xFF34D399),
    successSoft = Color(0xFF122C24),
    warning = Color(0xFFFFB257),
    warningSoft = Color(0xFF312414),
    danger = Color(0xFFFF6B63),
    dangerSoft = Color(0xFF33181A)
)

private val LocalCbColors = staticCompositionLocalOf { LightCbPalette }

object CbColors {
    val Primary: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.primary
    val PrimaryDark: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.primaryDark
    val PrimarySoft: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.primarySoft
    val PrimaryBorder: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.primaryBorder

    val Canvas: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.canvas
    val Card: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.card
    val SubtleSurface: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.subtleSurface
    val Border: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.border

    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.textSecondary
    val TextMuted: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.textMuted

    val Success: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.success
    val SuccessSoft: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.successSoft
    val Warning: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.warning
    val WarningSoft: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.warningSoft
    val Danger: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.danger
    val DangerSoft: Color @Composable @ReadOnlyComposable get() = LocalCbColors.current.dangerSoft
}

private fun buildTypography(palette: CbColorPalette) = Typography(
    titleLarge = TextStyle(
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp,
        color = palette.textPrimary
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.textPrimary
    ),
    bodyMedium = TextStyle(
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        color = palette.textPrimary
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        color = palette.textSecondary
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium
    )
)

@Composable
fun ClipBridgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkCbPalette else LightCbPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryDark,
            secondary = palette.primary,
            onSecondary = Color.White,
            secondaryContainer = palette.primarySoft,
            onSecondaryContainer = palette.primaryDark,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.subtleSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primarySoft,
            onPrimaryContainer = palette.primaryDark,
            secondary = palette.primary,
            onSecondary = Color.White,
            secondaryContainer = palette.primarySoft,
            onSecondaryContainer = palette.primaryDark,
            background = palette.canvas,
            onBackground = palette.textPrimary,
            surface = palette.card,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.subtleSurface,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White
        )
    }

    CompositionLocalProvider(LocalCbColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildTypography(palette),
            content = content
        )
    }
}
