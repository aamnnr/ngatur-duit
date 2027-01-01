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

// Sistem desain v6: satu tata letak, dua suasana. Ceria = Langit pagi dengan kartu pastel dan Tupi; Tenang = netral v4.
// Nilai dan aturannya ada di DESIGN.md.
/** Langit: latar kepala layar di suasana Ceria. */
val Langit = Color(0xFFA6DCFA)
/** Dongker: teks kepala layar, aksi utama, dan tab aktif di suasana Ceria. */
val Dongker = Color(0xFF12355B)
/** Limau: hanya untuk tombol +, supaya tidak tertukar dengan hijau pemasukan. */
val Limau = Color(0xFFB9E769)

/** Hitam lembut untuk aksi utama dan kartu dompet. */
val Ink = Color(0xFF1C1C1E)
/** Abu grafit untuk aksen sekunder. */
val Graphite = Color(0xFF48484A)

/** True bila tema gelap aktif (mengikuti pilihan tema di Pengaturan, bukan hanya sistem). */
val LocalDarkTheme = staticCompositionLocalOf { false }

/** True di suasana Ceria (bawaan): warna Langit pagi, ikon berkarakter, dan perayaan. */
val LocalCheerful = staticCompositionLocalOf { true }

/** True bila kepala layar terang, jadi teks dan ikon status bar di atasnya harus gelap. */
val HeaderIsLight: Boolean
    @Composable @ReadOnlyComposable
    get() = LocalCheerful.current && !LocalDarkTheme.current

/** Latar kepala form: langit di Ceria, hitam lembut di Tenang. */
val HeaderBg: Color
    @Composable @ReadOnlyComposable
    get() = when {
        LocalCheerful.current -> if (LocalDarkTheme.current) Color(0xFF17395E) else Langit
        LocalDarkTheme.current -> Color(0xFF2C2C2E)
        else -> Ink
    }

/** Latar kepala layar utama: langit di Ceria, menyatu dengan latar di Tenang. */
val HeroBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalCheerful.current) HeaderBg else MaterialTheme.colorScheme.background

val OnHero: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalCheerful.current) OnHeader else MaterialTheme.colorScheme.onBackground

val OnHeroMuted: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalCheerful.current) OnHeaderMuted else MaterialTheme.colorScheme.onSurfaceVariant

/** Tombol + di bilah navigasi. */
val AddButtonBg: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalCheerful.current) Limau else MaterialTheme.colorScheme.primary

val OnAddButton: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalCheerful.current) Ink else MaterialTheme.colorScheme.onPrimary

val OnHeader: Color
    @Composable @ReadOnlyComposable
    get() = if (HeaderIsLight) Color(0xFF12304F) else Color(0xFFF5F5F7)

val OnHeaderMuted: Color
    @Composable @ReadOnlyComposable
    get() = if (HeaderIsLight) Color(0xFF2C4A66) else OnHeader.copy(alpha = 0.74f)

private val PastelLight = listOf(0xFFDCE8FB, 0xFFFBE1DB, 0xFFDDF3E4, 0xFFFDEFCB, 0xFFE8DFF8, 0xFFD2EEF1, 0xFFF0F5FA).map(::Color)
private val PastelDark = listOf(0xFF1C2F4A, 0xFF3D2A28, 0xFF1E3829, 0xFF3A321C, 0xFF2E2944, 0xFF1A373B, 0xFF1A2735).map(::Color)

/** Nada pastel kartu di Ceria. [SOFT] = kebiruan netral untuk kartu dan isian tanpa makna warna. */
enum class Tone { BLUE, PEACH, MINT, LEMON, LAVENDER, AQUA, SOFT }

/** Latar kartu bernada [tone]; di Tenang semua kartu kembali ke permukaan biasa. */
@Composable @ReadOnlyComposable
fun pastel(tone: Tone): Color = when {
    !LocalCheerful.current -> MaterialTheme.colorScheme.surfaceContainerLowest
    LocalDarkTheme.current -> PastelDark[tone.ordinal]
    else -> PastelLight[tone.ordinal]
}

/** Garis tepi tipis semua permukaan. */
val Hairline: Color
    @Composable @ReadOnlyComposable
    get() = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)

/** Warna bayangan elemen yang melayang (bilah navigasi, tombol +). */
val CardShadow: Color
    @Composable @ReadOnlyComposable
    get() = Color.Black

// Warna status tetap ada (hijau/merah/biru keabuan) tapi diredam agar menyatu dengan palet netral.
val IncomeGreen: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFF7ED3A0) else if (LocalCheerful.current) Color(0xFF24663F) else Color(0xFF2B7450)

val ExpenseRed: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFFFF8A80) else if (LocalCheerful.current) Color(0xFFA8352B) else Color(0xFFB83E34)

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
    tertiary = Color(0xFF2B7450),
    error = Color(0xFFB83E34),
    background = Color(0xFFF2F2F5),
    onBackground = Ink,
    surface = Color(0xFFF7F7F9),
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDEDF0),
    onSurfaceVariant = Color(0xFF66666B),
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

// Ceria: dasar putih supaya kartu pastel menonjol; hijau dan merah sedikit lebih gelap agar terbaca di atas pastel.
private val CheerLightColors = LightColors.copy(
    primary = Dongker,
    primaryContainer = Color(0xFFD3ECFB),
    onPrimaryContainer = Dongker,
    secondary = Color(0xFF3F5873),
    secondaryContainer = Color(0xFFD3ECFB),
    onSecondaryContainer = Dongker,
    tertiary = Color(0xFF24663F),
    error = Color(0xFFA8352B),
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFE6ECF2),
    onSurfaceVariant = Color(0xFF4A5A6B),
    surfaceContainerLow = Color(0xFFFAFCFE),
    surfaceContainer = Color(0xFFEAEFF5),
    surfaceContainerHigh = Color(0xFFF4F7FA),
    surfaceContainerHighest = Color(0xFFDDE5EE),
    outline = Color(0xFFB9C4D0),
    outlineVariant = Color(0xFFDCE4EC),
)

private val CheerDarkColors = DarkColors.copy(
    // Dongker terlalu gelap untuk aksi di atas latar gelap; dipakai versi terangnya.
    primary = Color(0xFFA9CBF0),
    onPrimary = Color(0xFF0B2440),
    primaryContainer = Color(0xFF1F3F63),
    onPrimaryContainer = Color(0xFFDCEAF9),
    secondary = Color(0xFFBBCBDD),
    secondaryContainer = Color(0xFF22364C),
    onSecondaryContainer = Color(0xFFDCEAF9),
    background = Color(0xFF0B131D),
    surface = Color(0xFF101A26),
    surfaceVariant = Color(0xFF172433),
    onSurfaceVariant = Color(0xFFAEBAC8),
    surfaceContainerLowest = Color(0xFF16212E),
    surfaceContainerLow = Color(0xFF16212E),
    surfaceContainer = Color(0xFF1E2C3C),
    surfaceContainerHigh = Color(0xFF223142),
    surfaceContainerHighest = Color(0xFF2C3D50),
    outline = Color(0xFF66788C),
    outlineVariant = Color(0xFF2C3D50),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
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
    // Angka selebar sama supaya nominal rata di satu kolom.
    fontFeatureSettings = "tnum",
)

private val AppTypography = Typography(
    displayLarge = style(40, FontWeight.SemiBold, 48),
    displayMedium = style(34, FontWeight.SemiBold, 42),
    displaySmall = style(30, FontWeight.SemiBold, 38),
    headlineLarge = style(28, FontWeight.SemiBold, 36),
    headlineMedium = style(26, FontWeight.SemiBold, 34),
    headlineSmall = style(22, FontWeight.Medium, 30),
    titleLarge = style(20, FontWeight.Medium, 28),
    titleMedium = style(17, FontWeight.Medium, 24),
    titleSmall = style(15, FontWeight.Medium, 22),
    bodyLarge = style(16, FontWeight.Normal, 24),
    bodyMedium = style(14, FontWeight.Normal, 20),
    bodySmall = style(12, FontWeight.Normal, 16),
    labelLarge = style(14, FontWeight.Medium, 20),
    labelMedium = style(12, FontWeight.Medium, 16, 0.2f),
    labelSmall = style(11, FontWeight.Medium, 14, 0.2f),
)

@Composable
fun DuitkuTheme(darkTheme: Boolean = isSystemInDarkTheme(), cheerful: Boolean = true, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDarkTheme provides darkTheme, LocalCheerful provides cheerful) {
        MaterialTheme(
            colorScheme = when {
                cheerful && darkTheme -> CheerDarkColors
                cheerful -> CheerLightColors
                darkTheme -> DarkColors
                else -> LightColors
            },
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
