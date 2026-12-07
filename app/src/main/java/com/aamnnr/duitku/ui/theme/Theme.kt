package com.aamnnr.duitku.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aamnnr.duitku.R

// Sistem desain v3 "Liquid Glass" netral — nilai dan aturannya ada di DESIGN.md.
/** Hitam lembut untuk aksi utama dan kartu dompet. */
val Ink = Color(0xFF1C1C1E)
/** Abu grafit untuk aksen sekunder. */
val Graphite = Color(0xFF48484A)

/** True bila tema gelap aktif (mengikuti pilihan tema di Pengaturan, bukan hanya sistem). */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** Latar elemen gelap (kartu dompet, header form): hitam lembut di kedua mode. */
val HeaderBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFF2C2C2E) else Ink

val OnHeader: Color
    @Composable @ReadOnlyComposable
    get() = Color(0xFFF5F5F7)

val OnHeaderMuted: Color
    @Composable @ReadOnlyComposable
    get() = OnHeader.copy(alpha = 0.66f)

/** Warna bayangan lembut kartu. */
val CardShadow: Color
    @Composable @ReadOnlyComposable
    get() = Color.Black

// Warna status tetap ada (hijau/merah/biru keabuan) tapi diredam agar menyatu dengan palet netral.
val IncomeGreen: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFF7ED3A0) else Color(0xFF2F7D57)

val ExpenseRed: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFFFF8A80) else Color(0xFFC2453A)

val TransferBlue: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFFA7B6C8) else Color(0xFF5A6B7D)

private val LightColors = lightColorScheme(
    primary = Ink,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5E5EA),
    onPrimaryContainer = Ink,
    secondary = Graphite,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE5E5EA),
    onSecondaryContainer = Ink,
    tertiary = Color(0xFF2F7D57),
    error = Color(0xFFC2453A),
    background = Color(0xFFF2F2F5),
    onBackground = Ink,
    surface = Color(0xFFF7F7F9),
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDEDF0),
    onSurfaceVariant = Color(0xFF8E8E93),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFC),
    surfaceContainer = Color(0xFFF0F0F3),
    surfaceContainerHigh = Color(0xFFF5F5F7),
    surfaceContainerHighest = Color(0xFFE5E5EA),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
)

private val DarkColors = darkColorScheme(
    // Di mode gelap, aksi utama memakai putih agar kontras.
    primary = Color(0xFFF5F5F7),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF2C2C2E),
    onPrimaryContainer = Color(0xFFF5F5F7),
    secondary = Color(0xFFD1D1D6),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF2C2C2E),
    onSecondaryContainer = Color(0xFFF5F5F7),
    tertiary = Color(0xFF7ED3A0),
    error = Color(0xFFFF8A80),
    background = Color(0xFF0A0A0B),
    onBackground = Color(0xFFF5F5F7),
    surface = Color(0xFF121214),
    onSurface = Color(0xFFF5F5F7),
    surfaceVariant = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFFB4B4B9),
    surfaceContainerLowest = Color(0xFF1C1C1E),
    surfaceContainerLow = Color(0xFF1C1C1E),
    surfaceContainer = Color(0xFF2A2A2D),
    surfaceContainerHigh = Color(0xFF2E2E31),
    surfaceContainerHighest = Color(0xFF3A3A3C),
    outline = Color(0xFF6E6E73),
    outlineVariant = Color(0xFF3A3A3C),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    R.font.plus_jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val JakartaSans = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700), jakarta(800))

private fun style(size: Int, weight: FontWeight, line: Int, spacing: Float = 0f) = TextStyle(
    fontFamily = JakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = spacing.sp,
)

private val AppTypography = Typography(
    displayLarge = style(40, FontWeight.Bold, 48),
    displayMedium = style(34, FontWeight.Bold, 42),
    displaySmall = style(30, FontWeight.Bold, 38, -0.5f),
    headlineLarge = style(28, FontWeight.Bold, 36),
    headlineMedium = style(26, FontWeight.Bold, 34, -0.3f),
    headlineSmall = style(22, FontWeight.SemiBold, 30),
    titleLarge = style(20, FontWeight.SemiBold, 28),
    titleMedium = style(17, FontWeight.SemiBold, 24),
    titleSmall = style(15, FontWeight.SemiBold, 22),
    bodyLarge = style(16, FontWeight.Medium, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(14, FontWeight.SemiBold, 20),
    labelMedium = style(12, FontWeight.SemiBold, 16, 0.2f),
    labelSmall = style(11, FontWeight.Medium, 14, 0.2f),
)

@Composable
fun DuitkuTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
