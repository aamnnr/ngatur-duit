package com.aamnnr.duitku.ui.components

import com.aamnnr.duitku.ui.theme.Tone
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.geometry.Rect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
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

/** Suasana hati Tupi. */
enum class Mood {
    HAPPY, CALM, WORRIED, SAD, SLEEPY,
    /** Tertawa: baru dipilih, tersimpan, atau target tercapai. */
    WOW,
    /** Menutup mata saat saldo disembunyikan. */
    HIDDEN,
}

/** Momen Tupi yang cocok untuk sebuah suasana hati. */
private fun Mood.act() = when (this) {
    Mood.HAPPY, Mood.CALM -> TupiAct.IDLE
    Mood.WORRIED, Mood.SAD -> TupiAct.WORRY
    Mood.SLEEPY -> TupiAct.SLEEP
    Mood.WOW -> TupiAct.HAPPY
    Mood.HIDDEN -> TupiAct.HIDE
}

@Composable
fun Tupi(mood: Mood, modifier: Modifier = Modifier, size: Dp = 64.dp, hold: String? = null, onTap: (() -> Unit)? = null) =
    Tupi(mood.act(), modifier, size, hold, onTap = onTap)

/**
 * Tupi, tupai maskot Duitku. Digambar dengan Canvas ([TupiPainter]) dari kerangka berpegas ([TupiRig]).
 * Di Tenang atau saat animasi dikurangi badannya diam dan hanya ekspresinya yang berganti.
 * [hold] = karakter yang dipegang, [voice] = keras suara 0..1 untuk [TupiAct.LISTEN], [loop] = ulangi momen yang berdurasi.
 */
@Composable
fun Tupi(
    act: TupiAct,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    hold: String? = null,
    loop: Boolean = false,
    voice: (() -> Float)? = null,
    onTap: (() -> Unit)? = null,
) {
    val cheerful = LocalCheerful.current
    val dark = LocalDarkTheme.current
    val still = LocalReduceMotion.current || !cheerful
    val item = hold.takeIf { cheerful }
    val gaze = LocalGaze.current
    val center = remember { mutableStateOf(Offset.Zero) }
    val haptic = LocalHapticFeedback.current
    val rig = remember { TupiRig().also { it.start(act) } }
    val painter = remember { TupiPainter() }
    val frame = remember { mutableIntStateOf(0) }
    val holding = rememberUpdatedState(item != null)
    val level = rememberUpdatedState(voice)
    // Benda terakhir tetap digambar selama menyusut setelah dilepas.
    val lastItem = remember { arrayOf(item) }
    if (item != null) lastItem[0] = item

    if (still) {
        remember(act, item) { rig.start(act); rig.settle(item != null); frame.intValue++ }
    } else {
        LaunchedEffect(act) {
            if (rig.act != act) rig.start(act)
            var last = withFrameNanos { it }
            while (true) withFrameNanos { now ->
                val finger = gaze?.value
                var gx = 0f
                var gy = 0f
                if (finger != null) {
                    val d = finger - center.value
                    val far = d.getDistance().coerceAtLeast(1f)
                    val reach = (far / 120f).coerceAtMost(3f)
                    gx = d.x / far * reach
                    gy = d.y / far * reach
                }
                rig.tick((now - last) / 1e9f, gx, gy, holding.value, level.value?.invoke(), loop)
                last = now
                frame.intValue++
            }
        }
    }
    val quiet = remember { Paint().apply { colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.35f) }) } }
    val tap = if (onTap == null && still) Modifier else Modifier.clickable(
        remember { MutableInteractionSource() }, indication = null, onClickLabel = if (onTap != null) "Tips lain" else null,
    ) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (!still) rig.poke()
        onTap?.invoke()
    }
    Canvas(modifier.size(size).onGloballyPositioned { center.value = it.boundsInRoot().center }.then(tap)) {
        frame.intValue // dibaca di tahap gambar saja, jadi tidak ada komposisi ulang tiap bingkai
        val shadow = if (dark) Color.Black.copy(alpha = 0.3f) else Color(0xFF12355B).copy(alpha = 0.16f)
        if (cheerful) with(painter) { draw(rig, item ?: lastItem[0], shadow) }
        else drawIntoCanvas { canvas ->
            // Tenang: warna Tupi diredam supaya menyatu dengan palet netral.
            canvas.saveLayer(Rect(Offset.Zero, this.size).inflate(this.size.width * 0.2f), quiet)
            with(painter) { draw(rig, null, shadow) }
            canvas.restore()
        }
    }
}

/** Posisi jari di layar (koordinat akar), null saat tidak menyentuh. Dibaca Tupi untuk melirik. */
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
 * Tupi berdiri di kepala layar dengan gelembung bicara. Pesan pertama = [message] sesuai kondisi;
 * tiap ketukan memutar tips berikutnya dengan animasi.
 */
@Composable
fun TupiGreeting(mood: Mood, message: String, modifier: Modifier = Modifier, size: Dp = 136.dp, hold: String? = null,
    /** Kendali di bawah gelembung, misalnya penanda halaman. */
    below: @Composable () -> Unit = {}) {
    var index by rememberSaveable(message) { mutableIntStateOf(0) }
    val lines = remember(message) { listOf(message) + TupiTips }
    val reduce = LocalReduceMotion.current
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f).padding(bottom = 20.dp)) {
        Column(
            Modifier.fillMaxWidth().cardSurface(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp))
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
        below()
        }
        Spacer(Modifier.width(8.dp))
        Tupi(if (index == 0 || mood == Mood.HIDDEN) mood else Mood.HAPPY, size = size, hold = hold, onTap = { index = (index + 1) % lines.size })
    }
}

/** Kartu Tupi di dalam isi layar (mis. Rencana): satu pesan, tanpa tips berputar. */
@Composable
fun TupiCard(mood: Mood, message: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().cardSurface(RoundedCornerShape(16.dp), Tone.SOFT).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Tupi(mood, size = 60.dp)
        Spacer(Modifier.width(12.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}

private val TupiTips = listOf(
    "Catat sekecil apa pun. Lama-lama polanya kelihatan.",
    "Tahan tombol + untuk langsung catat pengeluaran.",
    "Malas ketik? Scan struk saja, biar AI yang baca.",
    "Sisihkan tabungan di awal bulan, baru belanja.",
    "Cek Insight tiap minggu, 2 menit cukup.",
    "Ketuk aku lagi kalau butuh tips lain.",
)
