package com.aamnnr.duitku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalCheerful
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Perayaan singkat saat transaksi baru tersimpan. Hidup di tingkat aplikasi, jadi tetap tampil saat form menutup. */
class CelebrationController {
    internal var count by mutableIntStateOf(0)
    fun play() { count++ }
}

val LocalCelebration = staticCompositionLocalOf { CelebrationController() }

private const val HOP_MS = 850

/** Koin Koko melompat dari tombol Simpan, berputar sekali, lalu memudar. Tidak ada di Tenang atau saat animasi dikurangi. */
@Composable
fun CelebrationOverlay(controller: CelebrationController) {
    if (!LocalCheerful.current || LocalReduceMotion.current) return
    val t = remember { Animatable(1f) }
    val seen = remember { intArrayOf(controller.count) }
    LaunchedEffect(controller.count) {
        if (seen[0] == controller.count) return@LaunchedEffect
        seen[0] = controller.count
        t.snapTo(0f)
        t.animateTo(1f, tween(HOP_MS, easing = LinearEasing))
    }
    if (t.value >= 1f) return
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        val rise = maxHeight * 0.42f
        KeyBadge(
            "more", MaterialTheme.colorScheme.primary, 76.dp, Mood.WOW,
            Modifier.graphicsLayer {
                val p = t.value
                translationY = -(24.dp + rise * sin(p * PI.toFloat() * 0.62f)).toPx()
                // Sisi koin menipis dua kali, seperti koin yang dilempar.
                scaleX = 0.12f + 0.88f * kotlin.math.abs(cos(p * 2f * PI.toFloat()))
                alpha = if (p > 0.75f) (1f - p) / 0.25f else 1f
            },
        )
    }
}
