package com.aamnnr.duitku.ui.components

import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import kotlin.math.cos
import kotlin.math.sin

// Sistem "Liquid Glass" netral: latar ambient berkabut + kartu kaca tembus pandang + gerak pegas.

/** Kurva gerak utama (cepat di awal, mendarat halus) — dipakai transisi layar. */
val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Kuning redup untuk status "waspada". */
val WarnAmber: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFFF5C26B) else Color(0xFFB7791F)

/**
 * Latar seluruh aplikasi: abu netral dengan gumpalan cahaya lembut yang bergerak pelan,
 * sehingga kartu kaca di atasnya punya kedalaman. Animasi hanya dibaca saat menggambar (murah).
 */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = LocalDarkTheme.current
    val base = MaterialTheme.colorScheme.background
    val blobA = if (dark) Color(0xFF2C2C30) else Color.White
    val blobB = if (dark) Color(0xFF1A1A1D) else Color(0xFFD9D9DF)
    val blobC = if (dark) Color(0xFF232326) else Color(0xFFE9E9EE)
    // Diam di tempat bila animasi dikurangi.
    val drift = if (LocalReduceMotion.current) null else rememberInfiniteTransition(label = "ambient").animateFloat(
        0f, (2 * Math.PI).toFloat(),
        infiniteRepeatable(tween(28_000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift",
    )
    Box(
        modifier
            .fillMaxSize()
            .background(base)
            .drawBehind {
                val t = drift?.value ?: 0f
                val w = size.width
                val h = size.height
                fun blob(color: Color, cx: Float, cy: Float, r: Float) = drawCircle(
                    Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), Offset(cx, cy), r),
                    radius = r, center = Offset(cx, cy),
                )
                blob(blobA, w * (0.15f + 0.08f * cos(t)), h * (0.12f + 0.04f * sin(t)), w * 0.9f)
                blob(blobB, w * (0.95f + 0.06f * sin(t)), h * (0.45f + 0.05f * cos(t)), w * 0.8f)
                blob(blobC, w * (0.3f + 0.1f * sin(t + 1f)), h * (0.9f + 0.03f * cos(t)), w * 0.85f)
            },
    ) {
        // Tanpa Scaffold/Surface, teks tanpa warna eksplisit akan hitam; berikan warna konten tema.
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/**
 * Permukaan kaca: isi tembus pandang, kilau di bagian atas, garis tepi bercahaya dan bayangan lembut.
 * [strong] = lebih pekat (untuk elemen yang menimpa konten, mis. bilah navigasi tanpa blur).
 */
@Composable
fun Modifier.glassSurface(
    shape: Shape = MaterialTheme.shapes.medium,
    elevation: Dp = 6.dp,
    strong: Boolean = false,
): Modifier {
    val dark = LocalDarkTheme.current
    val fill = when {
        dark && strong -> Color(0xFF1C1C1E).copy(alpha = 0.88f)
        dark -> Color.White.copy(alpha = 0.10f)
        strong -> Color.White.copy(alpha = 0.86f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val sheen = Brush.verticalGradient(
        listOf(Color.White.copy(alpha = if (dark) 0.05f else 0.45f), Color.White.copy(alpha = 0f)),
    )
    val rim = if (dark) {
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.18f)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color.White.copy(alpha = 0.4f), Color(0x1A000000)))
    }
    return this
        .shadow(elevation, shape, clip = false,
            ambientColor = Color.Black.copy(alpha = if (dark) 0.5f else 0.05f),
            spotColor = Color.Black.copy(alpha = if (dark) 0.6f else 0.09f))
        .clip(shape)
        .background(fill)
        .background(sheen)
        .border(1.dp, rim, shape)
}

/** Mengecil sedikit saat ditekan lalu memantul kembali (pegas), seperti tombol iOS. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.96f): Modifier {
    if (LocalReduceMotion.current) return this
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, softSpring(), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Kartu kaca yang bisa diketuk, lengkap dengan efek tekan memantul. */
@Composable
fun Modifier.glassClickable(
    onClick: () -> Unit,
    shape: Shape = MaterialTheme.shapes.medium,
    elevation: Dp = 6.dp,
    pressedScale: Float = 0.97f,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return this
        .pressScale(source, pressedScale)
        .glassSurface(shape, elevation)
        .clickable(source, LocalIndication.current, onClick = onClick)
}

/** Kilau berjalan untuk placeholder skeleton. */
@Composable
fun Modifier.shimmer(): Modifier {
    val dark = LocalDarkTheme.current
    val base = if (dark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    val highlight = if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)
    if (LocalReduceMotion.current) return background(base)
    val x by rememberInfiniteTransition(label = "shimmer").animateFloat(
        -1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "x",
    )
    return drawBehind {
        drawRect(base)
        val w = size.width
        drawRect(
            Brush.linearGradient(
                listOf(highlight.copy(alpha = 0f), highlight, highlight.copy(alpha = 0f)),
                start = Offset(w * x - w * 0.4f, 0f),
                end = Offset(w * x + w * 0.4f, size.height),
            ),
        )
    }
}

/** Kotak abu berkilau pengganti konten yang sedang dimuat. */
@Composable
fun SkeletonBox(modifier: Modifier, shape: Shape = MaterialTheme.shapes.small) {
    Box(modifier.clip(shape).shimmer())
}
