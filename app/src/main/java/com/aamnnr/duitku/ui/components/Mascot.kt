package com.aamnnr.duitku.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Suasana hati Koko, si koin maskot Duitku. */
enum class Mood { HAPPY, CALM, WORRIED, SAD, SLEEPY }

/**
 * Koko: koin kecil berwajah yang hidup — bernapas, berkedip, melirik, dan melompat saat diketuk.
 * Digambar dengan Canvas (tanpa aset), mengikuti palet netral terang/gelap.
 */
@Composable
fun Koko(mood: Mood, modifier: Modifier = Modifier, size: Dp = 64.dp, onTap: (() -> Unit)? = null) {
    val dark = LocalDarkTheme.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    // Koko tetap berekspresi, tetapi diam, bila animasi dikurangi.
    val reduce = LocalReduceMotion.current
    val idle = if (reduce) null else rememberInfiniteTransition(label = "koko")
    val breathing = idle?.animateFloat(0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "breath")
    val sleeping = idle?.animateFloat(0f, 1f, infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart), label = "zzz")
    val eyeOpen = remember { Animatable(1f) }
    val look = remember { Animatable(0f) }
    val jump = remember { Animatable(0f) }
    val tilt = remember { Animatable(0f) }

    // Kedip acak 2–5 detik; sesekali melirik ke kiri/kanan.
    LaunchedEffect(mood, reduce) {
        eyeOpen.snapTo(1f)
        look.snapTo(0f)
        if (mood == Mood.SLEEPY || reduce) return@LaunchedEffect
        while (true) {
            delay(Random.nextLong(2200, 5000))
            eyeOpen.animateTo(0.08f, tween(70))
            eyeOpen.animateTo(1f, tween(110))
            if (Random.nextFloat() < 0.4f) {
                look.animateTo(listOf(-1f, 1f).random(), tween(260))
                delay(Random.nextLong(500, 1200))
                look.animateTo(0f, tween(300))
            }
        }
    }

    fun react() {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (!reduce) scope.launch {
            jump.animateTo(1f, tween(150))
            jump.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
        }
        if (!reduce) scope.launch {
            tilt.animateTo(0f, keyframes { durationMillis = 520; -10f at 120; 8f at 260; -4f at 380 })
        }
        onTap?.invoke()
    }

    val face = if (dark) Color(0xFFF5F5F7) else Color(0xFF1C1C1E)
    val bodyTop = if (dark) Color(0xFF6E6E73) else Color.White
    val bodyBottom = if (dark) Color(0xFF2C2C2E) else Color(0xFFC7C7CC)
    val rim = if (dark) Color(0xFF8E8E93) else Color(0xFF9A9AA0)

    Canvas(
        modifier
            .size(size)
            .clickable(remember { MutableInteractionSource() }, indication = null) { react() },
    ) {
        val breath = breathing?.value ?: 0f
        val zzz = sleeping?.value ?: 0.3f
        val s = this.size.width
        val bob = sin(breath) * s * 0.015f
        val lift = jump.value * s * 0.16f
        val cx = s * 0.5f
        val cy = s * 0.47f + bob - lift
        val r = s * 0.36f
        // Bayangan di lantai mengecil saat melompat.
        val shadowW = s * (0.5f - 0.18f * jump.value)
        drawOval(Color.Black.copy(alpha = if (dark) 0.35f else 0.10f), Offset(cx - shadowW / 2, s * 0.88f), Size(shadowW, s * 0.06f))

        rotate(tilt.value, Offset(cx, cy)) {
            // Badan koin: gradasi perak + tepi + cincin dalam + kilau.
            val squash = 1f + sin(breath) * 0.015f
            translate(0f, 0f) {
                drawOval(
                    Brush.linearGradient(listOf(bodyTop, bodyBottom), Offset(cx - r, cy - r), Offset(cx + r, cy + r)),
                    Offset(cx - r / squash, cy - r * squash), Size(2 * r / squash, 2 * r * squash),
                )
                drawOval(rim, Offset(cx - r / squash, cy - r * squash), Size(2 * r / squash, 2 * r * squash), style = Stroke(s * 0.025f))
                drawCircle(rim.copy(alpha = 0.35f), r * 0.8f, Offset(cx, cy), style = Stroke(s * 0.012f))
                drawOval(Color.White.copy(alpha = if (dark) 0.25f else 0.85f), Offset(cx - r * 0.62f, cy - r * 0.72f), Size(r * 0.42f, r * 0.24f))
            }
            drawFace(mood, cx, cy, r, face, eyeOpen.value, look.value)
        }
        if (mood == Mood.SLEEPY) drawZzz(cx + r * 0.9f, cy - r * 0.8f, s, zzz, face)
    }
}

private fun DrawScope.drawFace(mood: Mood, cx: Float, cy: Float, r: Float, ink: Color, open: Float, look: Float) {
    val eyeDx = r * 0.36f
    val eyeY = cy - r * 0.08f
    val stroke = r * 0.09f
    val lookX = look * r * 0.06f
    // Mata
    for (side in listOf(-1f, 1f)) {
        val ex = cx + side * eyeDx + lookX
        if (mood == Mood.SLEEPY) {
            drawArc(ink, 10f, 160f, false, Offset(ex - r * 0.12f, eyeY - r * 0.1f), Size(r * 0.24f, r * 0.16f),
                style = Stroke(stroke * 0.8f, cap = StrokeCap.Round))
        } else {
            val h = r * 0.24f * open.coerceAtLeast(0.08f)
            drawOval(ink, Offset(ex - r * 0.085f, eyeY - h / 2), Size(r * 0.17f, h))
            if (open > 0.5f) drawCircle(Color.White, r * 0.035f, Offset(ex + r * 0.03f, eyeY - h * 0.22f))
        }
        // Alis untuk ekspresi cemas/sedih.
        if (mood == Mood.WORRIED || mood == Mood.SAD) {
            val inner = if (mood == Mood.SAD) -r * 0.06f else -r * 0.02f
            drawLine(ink, Offset(ex - side * r * 0.12f, eyeY - r * 0.26f + inner), Offset(ex + side * r * 0.1f, eyeY - r * 0.3f - inner),
                stroke * 0.7f, StrokeCap.Round)
        }
    }
    // Pipi merona tipis saat senang.
    if (mood == Mood.HAPPY) {
        for (side in listOf(-1f, 1f)) drawOval(ink.copy(alpha = 0.12f), Offset(cx + side * r * 0.55f - r * 0.1f, cy + r * 0.12f), Size(r * 0.2f, r * 0.1f))
    }
    // Mulut
    val my = cy + r * 0.28f
    val mouth = Stroke(stroke, cap = StrokeCap.Round)
    when (mood) {
        Mood.HAPPY -> drawArc(ink, 15f, 150f, false, Offset(cx - r * 0.24f, my - r * 0.2f), Size(r * 0.48f, r * 0.3f), style = mouth)
        Mood.CALM -> drawArc(ink, 30f, 120f, false, Offset(cx - r * 0.16f, my - r * 0.12f), Size(r * 0.32f, r * 0.16f), style = mouth)
        Mood.WORRIED -> {
            val p = Path().apply {
                moveTo(cx - r * 0.2f, my)
                quadraticTo(cx - r * 0.1f, my - r * 0.07f, cx, my)
                quadraticTo(cx + r * 0.1f, my + r * 0.07f, cx + r * 0.2f, my)
            }
            drawPath(p, ink, style = mouth)
        }
        Mood.SAD -> drawArc(ink, 200f, 140f, false, Offset(cx - r * 0.2f, my - r * 0.02f), Size(r * 0.4f, r * 0.24f), style = mouth)
        Mood.SLEEPY -> drawCircle(ink, r * 0.07f, Offset(cx, my), style = Stroke(stroke * 0.8f))
    }
}

/** Huruf "z" kecil yang melayang naik saat Koko tidur. */
private fun DrawScope.drawZzz(x: Float, y: Float, s: Float, t: Float, ink: Color) {
    for (i in 0..1) {
        val p = (t + i * 0.5f) % 1f
        val size = s * (0.06f + 0.04f * p)
        val zx = x + p * s * 0.08f
        val zy = y - p * s * 0.25f
        val alpha = (1f - p).coerceIn(0f, 1f) * 0.8f
        val path = Path().apply {
            moveTo(zx, zy); lineTo(zx + size, zy); lineTo(zx, zy + size); lineTo(zx + size, zy + size)
        }
        drawPath(path, ink.copy(alpha = alpha), style = Stroke(s * 0.018f, cap = StrokeCap.Round))
    }
}

/**
 * Kartu Koko + gelembung bicara. Pesan pertama = [message] sesuai kondisi;
 * tiap ketukan memutar tips berikutnya dengan animasi.
 */
@Composable
fun KokoCard(mood: Mood, message: String, modifier: Modifier = Modifier) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val lines = remember(message) { listOf(message) + KokoTips }
    val reduce = LocalReduceMotion.current
    Row(
        modifier.fillMaxWidth().cardSurface(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Koko(if (index == 0) mood else Mood.HAPPY, size = 60.dp, onTap = { index = (index + 1) % lines.size })
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("Koko", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            AnimatedContent(
                targetState = lines[index % lines.size],
                transitionSpec = {
                    if (reduce) fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
                    else (fadeIn(tween(220)) + slideInVertically(tween(260, easing = EmphasizedEasing)) { it / 2 })
                        .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(180)) { -it / 2 })
                },
                label = "tip",
            ) { text -> Text(text, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}

private val KokoTips = listOf(
    "Catat sekecil apa pun. Lama-lama polanya kelihatan.",
    "Tahan tombol + untuk langsung catat pengeluaran.",
    "Malas ketik? Scan struk saja, biar AI yang baca.",
    "Sisihkan tabungan di awal bulan, baru belanja.",
    "Cek Insight tiap minggu, 2 menit cukup.",
    "Ketuk aku lagi kalau butuh tips lain.",
)
