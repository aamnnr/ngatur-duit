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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.LocalDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** Suasana hati Koko, si koin maskot Duitku. */
enum class Mood {
    HAPPY, CALM, WORRIED, SAD, SLEEPY,
    /** Tertawa: baru dipilih, tersimpan, atau target tercapai. */
    WOW,
    /** Menutup mata saat saldo disembunyikan. */
    HIDDEN,
}

/**
 * Koko: koin kecil berwajah yang hidup — bernapas, berkedip, melirik, dan melompat saat diketuk.
 * Digambar dengan Canvas (tanpa aset). Di suasana Ceria matanya mengikuti jari ([LocalGaze]) dan pipinya berwarna.
 */
@Composable
fun Koko(mood: Mood, modifier: Modifier = Modifier, size: Dp = 64.dp, onTap: (() -> Unit)? = null) {
    val cheerful = LocalCheerful.current
    // Di Ceria koin selalu perak terang, karena sering berdiri di atas dongker.
    val dark = LocalDarkTheme.current && !cheerful
    val gaze = LocalGaze.current
    val center = remember { mutableStateOf(Offset.Zero) }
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
        if (mood == Mood.SLEEPY || mood == Mood.HIDDEN || mood == Mood.WOW || reduce) return@LaunchedEffect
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
            .onGloballyPositioned { center.value = it.boundsInRoot().center }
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
            val finger = gaze?.value?.takeIf { cheerful && !reduce }
            val eyes = if (finger != null) {
                val d = finger - center.value
                val far = d.getDistance().coerceAtLeast(1f)
                d / far * (far / (s * 1.5f)).coerceAtMost(1f)
            } else Offset(look.value, 0f)
            drawFamilyFace(mood, cx, cy - r * 0.1f, r * 0.74f, face, if (cheerful) CheekCoral else face.copy(alpha = 0.12f), eyeOpen.value, eyes)
        }
        if (mood == Mood.SLEEPY) drawZzz(cx + r * 0.9f, cy - r * 0.8f, s, zzz, face)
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

/** Posisi jari di layar (koordinat akar), null saat tidak menyentuh. Dibaca Koko untuk melirik. */
val LocalGaze = compositionLocalOf<MutableState<Offset?>?> { null }

/** Mengamati jari tanpa mengambil sentuhannya, supaya gulir dan ketuk tetap berjalan biasa. */
fun Modifier.trackGaze(gaze: MutableState<Offset?>): Modifier {
    var origin = Offset.Zero
    return onGloballyPositioned { origin = it.positionInRoot() }.pointerInput(gaze) {
        awaitPointerEventScope {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull()
                gaze.value = change?.takeIf { it.pressed }?.let { origin + it.position }
            }
        }
    }
}

/**
 * Koko berdiri di kepala layar dengan gelembung bicara. Pesan pertama = [message] sesuai kondisi;
 * tiap ketukan memutar tips berikutnya dengan animasi.
 */
@Composable
fun KokoGreeting(mood: Mood, message: String, modifier: Modifier = Modifier, size: Dp = 112.dp) {
    var index by rememberSaveable { mutableIntStateOf(0) }
    val lines = remember(message) { listOf(message) + KokoTips }
    val reduce = LocalReduceMotion.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(
            Modifier.weight(1f).cardSurface(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            AnimatedContent(
                targetState = lines[index % lines.size],
                transitionSpec = {
                    if (reduce) fadeIn(tween(REDUCED_FADE_MS)) togetherWith fadeOut(tween(REDUCED_FADE_MS))
                    else (fadeIn(tween(220)) + slideInVertically(tween(260, easing = EmphasizedEasing)) { it / 2 })
                        .togetherWith(fadeOut(tween(120)) + slideOutVertically(tween(180)) { -it / 2 })
                },
                label = "tip",
            ) { text -> Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface) }
        }
        Spacer(Modifier.width(8.dp))
        Koko(if (index == 0 || mood == Mood.HIDDEN) mood else Mood.HAPPY, size = size, onTap = { index = (index + 1) % lines.size })
    }
}

/** Kartu Koko di dalam isi layar (mis. Rencana): satu pesan, tanpa tips berputar. */
@Composable
fun KokoCard(mood: Mood, message: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().cardSurface(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Koko(mood, size = 60.dp)
        Spacer(Modifier.width(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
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
