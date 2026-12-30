package app.veil.browser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val VeilEmerald = Color(0xFF10B981)
val VeilEmeraldDim = Color(0xFF064E3B)
val VeilEmeraldSoft = Color(0xFF34D399)
val VeilAmber = Color(0xFFF59E0B)
val VeilAmberDim = Color(0xFF451A03)
val VeilRose = Color(0xFFF43F5E)
val VeilRoseDim = Color(0xFF4C0519)
val VeilCyan = Color(0xFF22D3EE)

private val VeilDarkColors = darkColorScheme(
    primary = VeilEmerald,
    onPrimary = Color(0xFF031F16),
    primaryContainer = VeilEmeraldDim,
    onPrimaryContainer = VeilEmeraldSoft,
    secondary = VeilCyan,
    onSecondary = Color(0xFF042228),
    background = Color(0xFF090D12),
    onBackground = Color(0xFFE9EEF5),
    surface = Color(0xFF111720),
    onSurface = Color(0xFFE9EEF5),
    surfaceVariant = Color(0xFF18212E),
    onSurfaceVariant = Color(0xFF9AA8BA),
    outline = Color(0xFF263244),
    outlineVariant = Color(0xFF1C2634),
    error = VeilRose,
    onError = Color(0xFFFFFFFF),
    errorContainer = VeilRoseDim,
    onErrorContainer = Color(0xFFFECDD3),
)

private val VeilLightColors = lightColorScheme(
    primary = Color(0xFF059669),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD1FAE5),
    onPrimaryContainer = Color(0xFF064E3B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    background = Color(0xFFF5F7FA),
    onBackground = Color(0xFF0F172A),
    surface = Color.White,
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEBF0F5),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1),
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337),
)

private val VeilTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun VeilTheme(
    darkTheme: Boolean = true,
    useSystemTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val useDark = if (useSystemTheme) isSystemInDarkTheme() else darkTheme
    MaterialTheme(
        colorScheme = if (useDark) VeilDarkColors else VeilLightColors,
        typography = VeilTypography,
        content = content,
    )
}
