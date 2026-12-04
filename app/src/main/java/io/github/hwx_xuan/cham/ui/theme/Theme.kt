package io.github.hwx_xuan.cham.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// The chameleon mark: deep green body, aqua tail, amber accents.
val ChamGreen = Color(0xFF0F9D74)
val ChamGreenDark = Color(0xFF0B7D5D)
val ChamAqua = Color(0xFF19A7B8)
val ChamAmber = Color(0xFFFFB547)
val ChamInk = Color(0xFF0B1F1A)

private val LightColors = lightColorScheme(
    primary = ChamGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB8F2DF),
    onPrimaryContainer = Color(0xFF002115),
    secondary = ChamAqua,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFC7F0F5),
    onSecondaryContainer = Color(0xFF002025),
    tertiary = Color(0xFF8A6A00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE08C),
    onTertiaryContainer = Color(0xFF2A1D00),
    background = Color(0xFFF6FBF8),
    onBackground = Color(0xFF101C18),
    surface = Color(0xFFF6FBF8),
    onSurface = Color(0xFF101C18),
    surfaceVariant = Color(0xFFDCE5E0),
    onSurfaceVariant = Color(0xFF404944),
    outline = Color(0xFF707975),
    outlineVariant = Color(0xFFC0C9C4),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF5FD8B4),
    onPrimary = Color(0xFF003828),
    primaryContainer = Color(0xFF00513C),
    onPrimaryContainer = Color(0xFFB8F2DF),
    secondary = Color(0xFF8BD3DE),
    onSecondary = Color(0xFF00363D),
    secondaryContainer = Color(0xFF004F58),
    onSecondaryContainer = Color(0xFFC7F0F5),
    tertiary = Color(0xFFFFCF5C),
    onTertiary = Color(0xFF3D2E00),
    tertiaryContainer = Color(0xFF594400),
    onTertiaryContainer = Color(0xFFFFE08C),
    background = Color(0xFF0C1210),
    onBackground = Color(0xFFE1E9E4),
    surface = Color(0xFF0C1210),
    onSurface = Color(0xFFE1E9E4),
    surfaceVariant = Color(0xFF2A322E),
    onSurfaceVariant = Color(0xFFBFC9C3),
    outline = Color(0xFF8A938E),
    outlineVariant = Color(0xFF404944),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val ChamTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun ChamTheme(mode: String = "system", content: @Composable () -> Unit) {
    val dark = when (mode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    // The brand palette is deliberately not replaced by wallpaper colours: the
    // chameleon mark is what makes Cham recognisable.
    val colors = if (dark) DarkColors else LightColors
    MaterialTheme(colorScheme = colors, typography = ChamTypography, content = content)
}
