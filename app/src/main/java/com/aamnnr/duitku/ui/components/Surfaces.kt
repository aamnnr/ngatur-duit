package com.aamnnr.duitku.ui.components

import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.pastel
import com.aamnnr.duitku.ui.theme.Tone
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.Hairline
import com.aamnnr.duitku.ui.theme.LocalDarkTheme

// Permukaan dasar: latar polos, kartu pejal bergaris tipis, dan respons tekan.

/** Kurva gerak utama (cepat di awal, mendarat halus) — dipakai transisi layar. */
val EmphasizedEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

/** Kuning redup untuk status "waspada". */
val WarnAmber: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalDarkTheme.current) Color(0xFFF5C26B) else Color(0xFF8A5A0C)

/** Latar seluruh aplikasi: satu warna dari tema, tanpa hiasan. */
@Composable
fun AppBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Tanpa Scaffold/Surface, teks tanpa warna eksplisit akan hitam; berikan warna konten tema.
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) { content() }
    }
}

/** Permukaan kartu. Ceria: [tone] pastel, atau putih tanpa garis bila kosong. Tenang: putih dengan garis tepi tipis. */
@Composable
fun Modifier.cardSurface(shape: Shape = MaterialTheme.shapes.medium, tone: Tone? = null): Modifier =
    if (LocalCheerful.current) clip(shape).background(if (tone != null) pastel(tone) else MaterialTheme.colorScheme.surfaceContainerLowest)
    else clip(shape)
        .background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .border(1.dp, Hairline, shape)

/** Mengecil sedikit saat ditekan. */
@Composable
fun Modifier.pressScale(source: MutableInteractionSource, pressedScale: Float = 0.98f): Modifier {
    if (LocalReduceMotion.current) return this
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, softSpring(), label = "press")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Kartu yang bisa diketuk, lengkap dengan efek tekan. */
@Composable
fun Modifier.cardClickable(
    onClick: () -> Unit,
    shape: Shape = MaterialTheme.shapes.medium,
    pressedScale: Float = 0.98f,
    tone: Tone? = null,
): Modifier {
    val source = remember { MutableInteractionSource() }
    return this
        .pressScale(source, pressedScale)
        .cardSurface(shape, tone)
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
