package com.aamnnr.duitku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Posisi roda berikutnya supaya menampilkan [digit]. Roda berputar searah perubahan nilai:
 * naik = 8 → 9 → 0 → 1, turun = kebalikannya. Posisi boleh melewati 9 atau di bawah 0.
 */
internal fun rollTarget(from: Float, digit: Int, up: Boolean): Float {
    val base = from.roundToInt()
    val shown = base.mod(10)
    return (if (up) base + (digit - shown).mod(10) else base - (shown - digit).mod(10)).toFloat()
}

/** Digit dari kanan ke kiri, agar satuan tetap satuan walau jumlah digit berubah. */
internal fun digitsFromRight(text: String): List<Int> = text.filter { it in '0'..'9' }.reversed().map { it - '0' }

private class Glyph(val layout: TextLayoutResult, val advance: Float)

private class Glyphs(measurer: TextMeasurer, style: TextStyle) {
    private val measure: (String) -> TextLayoutResult = { measurer.measure(it, style, softWrap = false, maxLines = 1) }
    private val others = HashMap<Char, Glyph>()
    val digits = List(10) { d -> measure(d.toString()).let { Glyph(it, it.getHorizontalPosition(1, true)) } }
    val height = digits.maxOf { it.layout.size.height }

    fun of(c: Char): Glyph = others.getOrPut(c) {
        // Spasi di ujung baris bisa terukur nol, jadi diukur di antara dua huruf.
        val probe = measure("0${c}0")
        Glyph(measure(c.toString()), probe.getHorizontalPosition(2, true) - probe.getHorizontalPosition(1, true))
    }
}

private typealias Wheel = Animatable<Float, AnimationVector1D>

/**
 * Teks angka ala odometer: tiap digit berputar sendiri ke nilai baru. [value] hanya menentukan arah putaran,
 * yang tampil selalu tepat [text]. Teks mengecil bila tidak muat, tidak pernah terpotong.
 */
@Composable
fun RollingNumber(
    text: String,
    value: Long,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    if (LocalReduceMotion.current) {
        Text(text, modifier, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
        return
    }
    val merged = LocalTextStyle.current.merge(style)
    val ink = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
    val measurer = rememberTextMeasurer()
    val glyphs = remember(measurer, merged) { Glyphs(measurer, merged) }
    val digits = digitsFromRight(text)

    // Nilai terakhir disimpan agar putaran tidak diulang saat digulir keluar-masuk layar atau kembali dari layar lain.
    val last = rememberSaveable { longArrayOf(NEVER) }
    val settled = last[0] == value
    val wheels = remember { ArrayList<Wheel>() }
    while (wheels.size < digits.size) {
        wheels += Animatable(if (settled) digits[wheels.size].toFloat() else 0f)
    }

    LaunchedEffect(text) {
        val up = last[0] == NEVER || abs(value) >= abs(last[0])
        last[0] = value
        digits.forEachIndexed { i, digit ->
            val wheel = wheels[i]
            launch {
                delay((digits.size - 1 - i) * 26L)
                wheel.animateTo(rollTarget(wheel.value, digit, up), spring(1f, 180f))
                wheel.snapTo(digit.toFloat())
            }
        }
        // Digit yang sudah tidak dipakai kembali ke nol untuk pemakaian berikutnya.
        for (i in digits.size until wheels.size) wheels[i].snapTo(0f)
    }

    /** Memanggil [glyph] untuk tiap karakter; [Wheel] null berarti bukan digit. */
    fun walk(visit: (x: Float, width: Float, char: Char, wheel: Wheel?) -> Unit): Float {
        var x = 0f
        var order = digits.size
        for (c in text) {
            val wheel = if (c in '0'..'9') wheels[--order] else null
            val width = if (wheel == null) glyphs.of(c).advance else {
                val v = wheel.value
                val low = floor(v)
                val from = glyphs.digits[low.toInt().mod(10)].advance
                val to = glyphs.digits[(low.toInt() + 1).mod(10)].advance
                from + (to - from) * (v - low)
            }
            visit(x, width, c, wheel)
            x += width
        }
        return x
    }

    Layout(
        content = {},
        modifier = modifier
            .clearAndSetSemantics { this.text = AnnotatedString(text) }
            .clipToBounds()
            .drawBehind {
                val total = walk { _, _, _, _ -> }
                val fit = if (total > size.width) size.width / total else 1f
                val h = glyphs.height.toFloat()
                scale(fit, fit, Offset.Zero) {
                    walk { x, width, c, wheel ->
                        if (wheel == null) {
                            drawText(glyphs.of(c).layout, ink, Offset(x, 0f))
                        } else {
                            val low = floor(wheel.value)
                            val part = wheel.value - low
                            val a = glyphs.digits[low.toInt().mod(10)]
                            drawText(a.layout, ink, Offset(x + (width - a.advance) / 2, -part * h), alpha = 1f - part * 0.7f)
                            if (part > 0.001f) {
                                val b = glyphs.digits[(low.toInt() + 1).mod(10)]
                                drawText(b.layout, ink, Offset(x + (width - b.advance) / 2, (1f - part) * h), alpha = 0.3f + part * 0.7f)
                            }
                        }
                    }
                }
            },
    ) { _, constraints ->
        val total = walk { _, _, _, _ -> }
        val fit = if (total > constraints.maxWidth) constraints.maxWidth / total else 1f
        layout(
            ceil(total * fit).toInt().coerceIn(constraints.minWidth, constraints.maxWidth),
            ceil(glyphs.height * fit).toInt().coerceIn(constraints.minHeight, constraints.maxHeight),
            // Garis dasar teks, supaya angka bisa disejajarkan dengan teks di sebelahnya.
            mapOf(FirstBaseline to (glyphs.digits[0].layout.firstBaseline * fit).toInt()),
        ) {}
    }
}

private const val NEVER = Long.MIN_VALUE
