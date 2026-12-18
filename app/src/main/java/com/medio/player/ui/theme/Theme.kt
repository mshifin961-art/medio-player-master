package com.medio.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.medio.player.core.model.AccentColorOption
import com.medio.player.core.model.ThemeMode

data class MedioColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val glassBorder: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val isDark: Boolean
)

val LocalMedioColors = staticCompositionLocalOf {
    MedioColors(
        background = Color(0xFF0A0D14),
        surface = Color(0xFF141926),
        surfaceElevated = Color(0xFF1D2333),
        glassBorder = Color(0x14FFFFFF),
        primaryAccent = Color(0xFF00E5FF),
        secondaryAccent = Color(0xFFFF7A59),
        textPrimary = Color(0xFFF5F7FA),
        textSecondary = Color(0xFFBAC9CC),
        textTertiary = Color(0xFF8E99AD),
        isDark = true
    )
}

private val MedioTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    )
)

@Composable
fun MedioTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentColor: AccentColorOption = AccentColorOption.CYAN,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK, ThemeMode.AMOLED -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }
    val primary = Color(accentColor.hex)
    val secondary = if (accentColor == AccentColorOption.CORAL) Color(0xFF00E5FF) else Color(0xFFFF7A59)

    val medioColors = when {
        themeMode == ThemeMode.AMOLED || (themeMode == ThemeMode.SYSTEM && false) -> MedioColors(
            background = Color(0xFF000000),
            surface = Color(0xFF0D1119),
            surfaceElevated = Color(0xFF161C28),
            glassBorder = Color(0x18FFFFFF),
            primaryAccent = primary,
            secondaryAccent = secondary,
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFBAC9CC),
            textTertiary = Color(0xFF8E99AD),
            isDark = true
        )
        useDark -> MedioColors(
            background = Color(0xFF0A0D14),
            surface = Color(0xFF141926),
            surfaceElevated = Color(0xFF1D2333),
            glassBorder = Color(0x14FFFFFF),
            primaryAccent = primary,
            secondaryAccent = secondary,
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFBAC9CC),
            textTertiary = Color(0xFF8E99AD),
            isDark = true
        )
        else -> MedioColors(
            background = Color(0xFFF4F6FB),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFE9EEF7),
            glassBorder = Color(0x140A0D14),
            primaryAccent = primary,
            secondaryAccent = secondary,
            textPrimary = Color(0xFF0A0D14),
            textSecondary = Color(0xFF3E4A5E),
            textTertiary = Color(0xFF64748B),
            isDark = false
        )
    }

    val colorScheme = if (medioColors.isDark) {
        darkColorScheme(
            primary = medioColors.primaryAccent,
            onPrimary = Color(0xFF001F24),
            secondary = medioColors.secondaryAccent,
            onSecondary = Color(0xFF2B0800),
            background = medioColors.background,
            onBackground = medioColors.textPrimary,
            surface = medioColors.surface,
            onSurface = medioColors.textPrimary,
            surfaceVariant = medioColors.surfaceElevated,
            onSurfaceVariant = medioColors.textSecondary,
            outline = medioColors.glassBorder,
            error = Color(0xFFFF6B6B)
        )
    } else {
        lightColorScheme(
            primary = medioColors.primaryAccent,
            onPrimary = Color(0xFF001F24),
            secondary = medioColors.secondaryAccent,
            onSecondary = Color.White,
            background = medioColors.background,
            onBackground = medioColors.textPrimary,
            surface = medioColors.surface,
            onSurface = medioColors.textPrimary,
            surfaceVariant = medioColors.surfaceElevated,
            onSurfaceVariant = medioColors.textSecondary,
            outline = medioColors.glassBorder,
            error = Color(0xFFD32F2F)
        )
    }

    CompositionLocalProvider(LocalMedioColors provides medioColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MedioTypography,
            content = content
        )
    }
}
