package io.github.hwx_xuan.cham.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.compose.foundation.shape.RoundedCornerShape

// Material 3 Expressive Chameleon palette:
// Vivid emerald primary, luminous aqua secondary, warm amber tertiary, and a
// full 5-level tonal Surface Container ramp for crisp depth without heavy shadows.
val ChamEmerald = Color(0xFF006C51)
val ChamAqua = Color(0xFF006874)
val ChamAmber = Color(0xFF825500)

private val LightColors = lightColorScheme(
    primary = Color(0xFF006C51),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF8EF7D2),
    onPrimaryContainer = Color(0xFF002117),
    secondary = Color(0xFF006874),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF9EEFFD),
    onSecondaryContainer = Color(0xFF001F24),
    tertiary = Color(0xFF825500),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDDB3),
    onTertiaryContainer = Color(0xFF291800),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFF3FBF7),
    onBackground = Color(0xFF141D1A),
    surface = Color(0xFFF3FBF7),
    onSurface = Color(0xFF141D1A),
    surfaceVariant = Color(0xFFD7E6DF),
    onSurfaceVariant = Color(0xFF3E4A44),
    surfaceDim = Color(0xFFD3DDD8),
    surfaceBright = Color(0xFFF3FBF7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFECF6F1),
    surfaceContainer = Color(0xFFE5F0EB),
    surfaceContainerHigh = Color(0xFFDEEBE5),
    surfaceContainerHighest = Color(0xFFD7E5DF),
    outline = Color(0xFF6E7A74),
    outlineVariant = Color(0xFFBECAC3),
    inverseSurface = Color(0xFF29332E),
    inverseOnSurface = Color(0xFFEAF3EE),
    inversePrimary = Color(0xFF6EDAB7),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6EDAB7),
    onPrimary = Color(0xFF003829),
    primaryContainer = Color(0xFF00513D),
    onPrimaryContainer = Color(0xFF8EF7D2),
    secondary = Color(0xFF7FD5E3),
    onSecondary = Color(0xFF00363D),
    secondaryContainer = Color(0xFF004F58),
    onSecondaryContainer = Color(0xFF9EEFFD),
    tertiary = Color(0xFFFFCA6B),
    onTertiary = Color(0xFF452B00),
    tertiaryContainer = Color(0xFF633F00),
    onTertiaryContainer = Color(0xFFFFDDB3),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF0B120F),
    onBackground = Color(0xFFE0EAE5),
    surface = Color(0xFF0B120F),
    onSurface = Color(0xFFE0EAE5),
    surfaceVariant = Color(0xFF28342F),
    onSurfaceVariant = Color(0xFFB9C7C0),
    surfaceDim = Color(0xFF0B120F),
    surfaceBright = Color(0xFF313B36),
    surfaceContainerLowest = Color(0xFF060C09),
    surfaceContainerLow = Color(0xFF121B17),
    surfaceContainer = Color(0xFF17221D),
    surfaceContainerHigh = Color(0xFF212C27),
    surfaceContainerHighest = Color(0xFF2B3732),
    outline = Color(0xFF84938B),
    outlineVariant = Color(0xFF3E4A44),
    inverseSurface = Color(0xFFE0EAE5),
    inverseOnSurface = Color(0xFF29332E),
    inversePrimary = Color(0xFF006C51),
)

/**
 * Material 3 Expressive emphasized type scale: bold editorial headlines paired
 * with clean, generous body copy and tabular-ready numeric labels.
 */
private val ChamTypography = Typography(
    displaySmall = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineLarge = TextStyle(
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.3).sp,
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum",
    ),
)

private val ChamShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun ChamTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val colors = if (dark) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = ChamTypography,
        shapes = ChamShapes,
        content = content,
    )
}
