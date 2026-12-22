package app.clera.launcher.core.design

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import app.clera.launcher.core.model.ThemeMode
import app.clera.launcher.core.model.VisualStyle

/**
 * CLERA core monochromatic palette with restrained Signal Red accents.
 */
object CleraPalette {
    val DeepBlack = Color(0xFF111111)
    val ElevatedBlack = Color(0xFF1A1A1A)
    val DarkHairline = Color(0xFF2B2B29)

    val OffWhite = Color(0xFFF4F4F0)
    val PureWhite = Color(0xFFFCFCFA)
    val NeutralGrey = Color(0xFFD8D8D2)
    val MutedDark = Color(0xFF9E9E96)
    val MutedLight = Color(0xFF65655E)

    val SignalRed = Color(0xFFE53935)
    val SignalRedSoft = Color(0x24E53935)
}

@Immutable
data class CleraColors(
    val isDark: Boolean,
    val style: VisualStyle,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val overlayScrim: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val dotInactive: Color,
)

private fun buildCleraColors(
    isDark: Boolean,
    style: VisualStyle,
    glassScrimAlpha: Float,
): CleraColors {
    val isGlass = style == VisualStyle.GLASS
    return if (isDark) {
        CleraColors(
            isDark = true,
            style = style,
            background = if (isGlass) {
                CleraPalette.DeepBlack.copy(alpha = glassScrimAlpha)
            } else {
                CleraPalette.DeepBlack
            },
            surface = if (isGlass) {
                Color(0xFF141414).copy(alpha = 0.56f)
            } else {
                CleraPalette.ElevatedBlack
            },
            surfaceElevated = if (isGlass) {
                Color(0xFF1F1F1D).copy(alpha = 0.72f)
            } else {
                Color(0xFF222220)
            },
            overlayScrim = if (isGlass) {
                CleraPalette.DeepBlack.copy(alpha = 0.68f)
            } else {
                CleraPalette.DeepBlack.copy(alpha = 0.96f)
            },
            border = if (isGlass) {
                Color.White.copy(alpha = 0.16f)
            } else {
                CleraPalette.DarkHairline
            },
            borderStrong = if (isGlass) {
                Color.White.copy(alpha = 0.28f)
            } else {
                Color(0xFF3E3E3A)
            },
            textPrimary = CleraPalette.OffWhite,
            textSecondary = Color(0xFFC4C4BC),
            textMuted = CleraPalette.MutedDark,
            accent = CleraPalette.SignalRed,
            accentSoft = CleraPalette.SignalRedSoft,
            onAccent = CleraPalette.OffWhite,
            dotInactive = Color.White.copy(alpha = if (isGlass) 0.24f else 0.18f),
        )
    } else {
        CleraColors(
            isDark = false,
            style = style,
            background = if (isGlass) {
                CleraPalette.OffWhite.copy(alpha = glassScrimAlpha)
            } else {
                CleraPalette.OffWhite
            },
            surface = if (isGlass) {
                CleraPalette.PureWhite.copy(alpha = 0.62f)
            } else {
                CleraPalette.PureWhite
            },
            surfaceElevated = if (isGlass) {
                CleraPalette.PureWhite.copy(alpha = 0.80f)
            } else {
                Color(0xFFEBEBE5)
            },
            overlayScrim = if (isGlass) {
                CleraPalette.OffWhite.copy(alpha = 0.76f)
            } else {
                CleraPalette.OffWhite.copy(alpha = 0.97f)
            },
            border = if (isGlass) {
                Color.White.copy(alpha = 0.58f)
            } else {
                CleraPalette.NeutralGrey
            },
            borderStrong = if (isGlass) {
                CleraPalette.DeepBlack.copy(alpha = 0.18f)
            } else {
                Color(0xFFBDBDB5)
            },
            textPrimary = CleraPalette.DeepBlack,
            textSecondary = Color(0xFF42423D),
            textMuted = CleraPalette.MutedLight,
            accent = CleraPalette.SignalRed,
            accentSoft = CleraPalette.SignalRedSoft,
            onAccent = CleraPalette.OffWhite,
            dotInactive = CleraPalette.DeepBlack.copy(alpha = if (isGlass) 0.20f else 0.14f),
        )
    }
}

val CleraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 72.sp,
        lineHeight = 74.sp,
        letterSpacing = (-3.0).sp,
        fontFeatureSettings = "tnum",
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.0.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.6.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 12.sp,
        letterSpacing = 1.1.sp,
    ),
)

val LocalCleraColors = staticCompositionLocalOf {
    buildCleraColors(isDark = true, style = VisualStyle.SOLID, glassScrimAlpha = 0.28f)
}

object CleraTheme {
    val colors: CleraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCleraColors.current
}

@Composable
fun CleraTheme(
    visualStyle: VisualStyle = VisualStyle.SOLID,
    themeMode: ThemeMode = ThemeMode.DARK,
    glassScrimAlpha: Float = 0.28f,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val cleraColors = buildCleraColors(
        isDark = isDark,
        style = visualStyle,
        glassScrimAlpha = glassScrimAlpha,
    )

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = CleraPalette.SignalRed,
            onPrimary = CleraPalette.OffWhite,
            background = CleraPalette.DeepBlack,
            onBackground = CleraPalette.OffWhite,
            surface = CleraPalette.ElevatedBlack,
            onSurface = CleraPalette.OffWhite,
            surfaceVariant = Color(0xFF222220),
            onSurfaceVariant = Color(0xFFC4C4BC),
            outline = CleraPalette.DarkHairline,
        )
    } else {
        lightColorScheme(
            primary = CleraPalette.SignalRed,
            onPrimary = CleraPalette.OffWhite,
            background = CleraPalette.OffWhite,
            onBackground = CleraPalette.DeepBlack,
            surface = CleraPalette.PureWhite,
            onSurface = CleraPalette.DeepBlack,
            surfaceVariant = Color(0xFFEBEBE5),
            onSurfaceVariant = Color(0xFF42423D),
            outline = CleraPalette.NeutralGrey,
        )
    }

    CompositionLocalProvider(LocalCleraColors provides cleraColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = CleraTypography,
            content = content,
        )
    }
}
