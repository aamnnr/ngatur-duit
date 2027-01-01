package com.aamnnr.duitku.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import com.aamnnr.duitku.ui.components.TupiRig.Companion.BLUSH
import com.aamnnr.duitku.ui.components.TupiRig.Companion.BROW
import com.aamnnr.duitku.ui.components.TupiRig.Companion.COIN
import com.aamnnr.duitku.ui.components.TupiRig.Companion.CX
import com.aamnnr.duitku.ui.components.TupiRig.Companion.CY
import com.aamnnr.duitku.ui.components.TupiRig.Companion.EL
import com.aamnnr.duitku.ui.components.TupiRig.Companion.ER
import com.aamnnr.duitku.ui.components.TupiRig.Companion.ES
import com.aamnnr.duitku.ui.components.TupiRig.Companion.GX
import com.aamnnr.duitku.ui.components.TupiRig.Companion.GY
import com.aamnnr.duitku.ui.components.TupiRig.Companion.HOLD
import com.aamnnr.duitku.ui.components.TupiRig.Companion.HR
import com.aamnnr.duitku.ui.components.TupiRig.Companion.HX
import com.aamnnr.duitku.ui.components.TupiRig.Companion.HY
import com.aamnnr.duitku.ui.components.TupiRig.Companion.LEAN
import com.aamnnr.duitku.ui.components.TupiRig.Companion.LX
import com.aamnnr.duitku.ui.components.TupiRig.Companion.LY
import com.aamnnr.duitku.ui.components.TupiRig.Companion.M
import com.aamnnr.duitku.ui.components.TupiRig.Companion.NOTE
import com.aamnnr.duitku.ui.components.TupiRig.Companion.OPEN
import com.aamnnr.duitku.ui.components.TupiRig.Companion.RX
import com.aamnnr.duitku.ui.components.TupiRig.Companion.RY
import com.aamnnr.duitku.ui.components.TupiRig.Companion.SMILE
import com.aamnnr.duitku.ui.components.TupiRig.Companion.SQ
import com.aamnnr.duitku.ui.components.TupiRig.Companion.T0
import com.aamnnr.duitku.ui.components.TupiRig.Companion.TL
import com.aamnnr.duitku.ui.components.TupiRig.Companion.TW
import com.aamnnr.duitku.ui.components.TupiRig.Companion.Y
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

// Gambar Tupi dari [TupiRig]. Satuannya sama dengan sketsa di branding/concepts/tupi.html: badan di x 23–89, lantai di y 122.

/** Bagian kanvas yang dipakai: kotak 152×152 mulai dari titik ini, cukup untuk ekor dan tangan yang melambai. */
internal const val TUPI_VIEW = 152f
private const val VIEW_X = -12f
private const val VIEW_Y = -18f

private val Ink = Color(0xFF1E2A38)
private val Fur = Color(0xFFBC7442)
private val FurDark = Color(0xFF8C502D)
private val Cream = Color(0xFFFCEBD5)
private val TailEdge = Color(0xFF6B3A20)
private val Navy = Color(0xFF12355B)

private fun svg(d: String): Path = PathParser().parsePathString(d).toPath()

/** Bentuk tetap, diurai sekali. */
private object Shapes {
    val body = svg("M56 62C76 62 89 84 89 102C89 116 76 121 56 121C36 121 23 116 23 102C23 84 36 62 56 62Z")
    val belly = svg("M56 78C68 78 75 90 75 102C75 114 67 118 56 118C45 118 37 114 37 102C37 90 44 78 56 78Z")
    val feet = svg("M28 120Q27 112 38 112Q49 112 50 120Q49 124 39 124T28 120ZM62 120Q63 112 74 112Q85 112 84 120Q83 124 73 124T62 120Z")
    val scarfEnd = svg("M70 84Q80 92 77 104Q73 106 69 103Q69 94 63 88Z")
    val scarf = svg("M33 74Q56 92 79 74Q83 79 80 84Q56 103 32 84Q29 79 33 74Z")
    val scarfLine = svg("M36 83Q56 97 76 83")
    val ear = svg("M-11 15C-17 -2 -10 -15 1 -19C12 -17 17 -2 11 17Q0 24 -11 15Z")
    val earIn = svg("M-6 7C-7 -3 -3 -10 2 -12.5C8 -9 9 -1 8.5 9Z")
    val earTuft = svg("M-4 -17.5Q-1 -24 0 -29Q3 -26 3.5 -22Q5 -24 7 -25Q7 -19 7 -15.5Q1 -20 -4 -17.5Z")
    val head = svg("M56 17C79 17 91 30 92 47C101 57 97 74 81 78.5C73 81 65 81.5 56 81.5C47 81.5 39 81 31 78.5C15 74 11 57 20 47C21 30 33 17 56 17Z")
    val hair = svg("M50 19Q53 12 58 9Q57 13 60 15Q63 12 66 12Q63 16 63 20Z")
    val muzzle = svg("M56 53C52 50 47 51 43 55C31 51 20 57 21 66C23 75 40 79.5 56 79.5C72 79.5 89 75 91 66C92 57 81 51 69 55C65 51 60 50 56 53Z")
    val stripe = svg("M56 20Q59 31 56 41Q53 31 56 20Z")
    val stripes = svg("M46 22Q50 29 49 36Q44 30 46 22ZM66 22Q62 29 63 36Q68 30 66 22Z")
    val paw = svg("M-3.5 -5.2Q3 -6.6 6.2 -3.2Q8 0 6.2 3.2Q3 6.6 -3.5 5.2Q-1.8 0 -3.5 -5.2Z")
    val fingers = svg("M4.3 -1.9h2.3M4.3 1.7h2.3")
    val note = svg("M35 79Q56 82 77 79V117l-5.2 -3.6l-5.3 3.6l-5.2 -3.6l-5.3 3.6l-5.2 -3.6l-5.3 3.6l-5.2 -3.6l-5.3 3.6Z")
}

private fun round(width: Float) = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)

private val HeadFur = Brush.verticalGradient(listOf(Color(0xFFCB8550), Fur), 14f, 82f)
private val BodyFur = Brush.verticalGradient(listOf(Fur, Color(0xFFAB6537)), 70f, 122f)
private val TailFur = Brush.verticalGradient(listOf(Color(0xFFA9633A), FurDark), 10f, 120f)

/** Menggambar Tupi memenuhi kanvas persegi. [hold] = kunci karakter yang dipegang. */
internal class TupiPainter {
    private val x = FloatArray(TAIL_N + 1)
    private val y = FloatArray(TAIL_N + 1)
    private val a = FloatArray(TAIL_N + 1)
    private val w = FloatArray(TAIL_N + 1)
    private val mid = FloatArray(TAIL_N + 1)
    private val narrow = FloatArray(TAIL_N + 1)
    private val shape = Path()

    fun DrawScope.draw(rig: TupiRig, hold: String?, shadow: Color?) {
        val s = rig.s
        val k = size.minDimension / TUPI_VIEW
        withTransform({
            scale(k, k, Offset.Zero)
            translate(-VIEW_X, -VIEW_Y)
        }) {
            if (shadow != null) {
                val far = 1f + s[Y] / 70f
                drawOval(shadow, Offset(62f - 44f * far, 124f - 5f * far), Size(88f * far, 10f * far))
            }
            solveTail(s, rig.tailPath)
            val sx = 1f + (1f - s[SQ]) * 0.75f
            withTransform({
                translate(0f, s[Y])
                rotate(s[LEAN], Offset(56f, 122f))
                scale(sx, s[SQ], Offset(56f, 122f))
            }) {
                tail(s, 0f)
                drawPath(Shapes.body, BodyFur)
                drawPath(Shapes.belly, Cream)
                drawPath(Shapes.feet, FurDark)
                val blanket = rig.layer == TailLayer.BLANKET
                if (blanket && s[M] < 0.6f) arms(s)
                drawPath(Shapes.scarfEnd, Color(0xFF0E2A49))
                drawPath(Shapes.scarf, Color(0xFF17406D))
                drawPath(Shapes.scarfLine, Color(0xBFA6DCFA), style = round(1.8f))
                if (blanket) {
                    tail(s, 0.3f)
                    if (s[M] >= 0.6f) {
                        arm(45f, 92f, 42f, 104.5f, -0.2f)
                        arm(63f, 91f, 66f, 104.5f, 0.2f)
                    }
                }
                if (s[COIN] > 0.03f && s[CY] > 40f) coin(s)
                head(rig)
                note(s, rig.lines)
                if (hold != null && s[HOLD] > 0.03f) item(hold, 56f, 96f, 36f * s[HOLD])
                if (rig.layer == TailLayer.FRONT) tail(s, 0.27f)
                if (!blanket) arms(s)
            }
            if (s[COIN] > 0.03f && s[CY] <= 40f) coin(s)
            if (rig.asleep > 0f) sleepLetters(rig.asleep)
        }
    }

    private fun DrawScope.item(key: String, cx: Float, cy: Float, side: Float) =
        translate(cx - side / 2, cy - side / 2) { drawKey(key, side, Mood.WOW) }

    private fun DrawScope.coin(s: FloatArray) = item("more", s[CX], s[CY], 27f * max(0f, s[COIN]))

    /** Menghitung garis tengah, arah, dan tebal ekor untuk pose sekarang. */
    private fun solveTail(s: FloatArray, path: TailPath) {
        val length = 124f * s[TL]
        var px = 76f
        var py = 109f
        for (i in 0..TAIL_N) {
            val f = min(3.999f, i * 4f / TAIL_N)
            val j = f.toInt()
            val u = f - j
            val e = u * 0.65f + u * u * (3 - 2 * u) * 0.35f
            val angle = mix(s[T0 + j], s[T0 + j + 1], e) * PI.toFloat() / 180f
            x[i] = px
            y[i] = py
            px += cos(angle) * length / TAIL_N
            py += sin(angle) * length / TAIL_N
        }
        val held = s[M] > 0.005f
        for (i in 0..TAIL_N) {
            val t = i.toFloat() / TAIL_N
            val free = s[TW] * (8f + 15f * sin(PI.toFloat() * min(1f, t * 0.66f + 0.02f))) * sqrt(max(0.02f, 1 - t.pow(6)))
            // Tiap titik bergeser dari ayunan bebas ke kurva rancangan, ujungnya sedikit menyusul.
            val m = (s[M] * 1.25f - 0.25f * t).coerceIn(0f, 1.04f)
            if (held) {
                x[i] = mix(x[i], path.x[i], m)
                y[i] = mix(y[i], path.y[i], m)
            }
            w[i] = if (held) mix(free, path.w[i] * s[TW], min(1f, m)) else free
        }
        for (i in 0..TAIL_N) {
            val p = max(0, i - 1)
            val n = min(TAIL_N, i + 1)
            a[i] = atan2(y[n] - y[p], x[n] - x[p])
        }
        // Warna tengah: di tikungan tajam dibatasi jari-jari lengkungan, lalu diratakan agar menyempit perlahan.
        val from = stripeFrom(s)
        for (i in 0..TAIL_N) {
            val t = i.toFloat() / TAIL_N
            mid[i] = w[i] * 0.5f * max(0f, sin(PI.toFloat() * ((t - from) / (0.95f - from)).coerceIn(0f, 1f))).pow(0.6f)
        }
        for (i in 0..TAIL_N) {
            val p = max(0, i - 1)
            val n = min(TAIL_N, i + 1)
            val turn = a[n] - a[p]
            val radius = (n - p) * length / TAIL_N / max(0.001f, abs(atan2(sin(turn), cos(turn))))
            narrow[i] = min(1f, radius * 0.4f / max(0.1f, mid[i]))
        }
        for (i in 0..TAIL_N) {
            var sum = 0f
            var weight = 0f
            for (d in -9..9) if (i + d in 0..TAIL_N) { val b = 10f - abs(d); sum += narrow[i + d] * b; weight += b }
            mid[i] *= sum / weight
        }
    }

    private fun stripeFrom(s: FloatArray) = mix(0.14f, 0.3f, s[M].coerceIn(0f, 1f))

    /** Sapuan ruas bulat yang saling menumpuk, jadi tidak pernah terlipat di tikungan tajam. */
    private inline fun DrawScope.sweep(from: Float, to: Float, brush: Brush, width: (Int) -> Float) {
        for (i in 0 until TAIL_N) {
            if (i < from * TAIL_N || i + 1 > to * TAIL_N + 0.01f) continue
            val r = (width(i) + width(i + 1)) / 2
            if (r > 0.05f) drawLine(brush, Offset(x[i], y[i]), Offset(x[i + 1], y[i + 1]), 2 * r, StrokeCap.Round)
        }
    }

    /** [from] > 0 = bagian ekor yang lewat di depan badan, diberi garis tepi agar tidak menyatu dengan bulu. */
    private fun DrawScope.tail(s: FloatArray, from: Float) {
        if (from > 0f) sweep(from + 0.14f, 0.97f, EdgeBrush) { w[it] + 1.1f * ((it.toFloat() / TAIL_N - from - 0.16f) / 0.15f).coerceIn(0f, 1f) }
        val first = kotlin.math.ceil(from * TAIL_N).toInt()
        shape.rewind()
        // Kontur: sisi kiri dari pangkal ke ujung, lalu sisi kanan kembali, dihaluskan lewat titik tengah.
        val count = (TAIL_N - first + 1) * 2
        fun side(n: Int): Offset {
            val j = n.mod(count)
            val left = j <= TAIL_N - first
            val i = if (left) first + j else TAIL_N - (j - (TAIL_N - first + 1))
            val sign = if (left) 1f else -1f
            return Offset(x[i] - sin(a[i]) * w[i] * sign, y[i] + cos(a[i]) * w[i] * sign)
        }
        val start = (side(count - 1) + side(0)) / 2f
        shape.moveTo(start.x, start.y)
        for (n in 0 until count) {
            val p = side(n)
            val q = (p + side(n + 1)) / 2f
            shape.quadraticTo(p.x, p.y, q.x, q.y)
        }
        shape.close()
        drawPath(shape, TailFur)
        sweep(if (from > 0f) from + 0.14f else 0f, 0.97f, TailFur) { w[it] }
        sweep(stripeFrom(s), 0.95f, StripeBrush) { mid[it] }
    }

    private fun DrawScope.arms(s: FloatArray) {
        arm(32.5f, 90f, s[LX], s[LY], -1f)
        arm(79.5f, 90f, s[RX], s[RY], 1f)
    }

    /** Lengan meruncing dari bahu ke pergelangan dan menekuk di siku. [out] = arah siku (-1 kiri, 1 kanan). */
    private fun DrawScope.arm(sx: Float, sy: Float, hx: Float, hy: Float, out: Float) {
        val dx = hx - sx
        val dy = hy - sy
        val d = hypot(dx, dy).coerceAtLeast(1f)
        val bend = sqrt(max(0f, 34f * 34f - d * d)) * 0.55f
        val ex = (sx + hx) / 2 + out * abs(dy / d) * bend * 0.7f + out * 2
        val ey = (sy + hy) / 2 + abs(dx / d) * bend * 0.55f + 2
        fun at(t: Float): Offset {
            val u = 1 - t
            return Offset(u * u * sx + 2 * u * t * ex + t * t * hx, u * u * sy + 2 * u * t * ey + t * t * hy)
        }
        // Bayangan tepi baru muncul setelah bahu, supaya bahunya menyatu dengan badan.
        for (pass in 0..1) for (i in 0 until 12) {
            val t = i / 12f
            if (pass == 0 && t < 0.3f) continue
            val edge = if (pass == 0) 1.7f * min(1f, (t - 0.28f) / 0.25f) else 0f
            drawLine(if (pass == 0) Color(0xFF96592F) else Fur, at(t), at((i + 1) / 12f), 13f - 3 * t + edge, StrokeCap.Round)
        }
        withTransform({
            translate(hx, hy)
            rotate(atan2(hy - ey, hx - ex) * 180f / PI.toFloat(), Offset.Zero)
        }) {
            drawPath(Shapes.paw, Color(0xFFA4623A))
            drawPath(Shapes.paw, TailEdge.copy(alpha = 0.7f), style = round(1f))
            drawPath(Shapes.fingers, Color(0xFF5F341B), style = round(1.1f))
        }
    }

    private fun DrawScope.note(s: FloatArray, read: Float) {
        if (s[NOTE] < 0.04f) return
        scale(s[NOTE], Offset(56f, 92f)) {
            drawPath(Shapes.note, Color(0xFFFFFBF2))
            drawPath(Shapes.note, Color(0xFFE3D6B8), style = Stroke(1f))
            for (i in 0..3) {
                val ly = 88f + 7f * i
                val full = if (i == 3) 16f else 26f
                drawLine(Color(0xFFDDD0AF), Offset(43f, ly), Offset(43f + full, ly), 3.2f, StrokeCap.Round)
                val u = (read - i).coerceIn(0f, 1f)
                if (u > 0f) drawLine(Navy, Offset(43f, ly), Offset(43f + full * u, ly), 3.2f, StrokeCap.Round)
            }
        }
    }

    private inline fun DrawScope.curve(width: Float, color: Color = Ink, build: Path.() -> Unit) {
        shape.rewind()
        shape.build()
        drawPath(shape, color, style = round(width))
    }

    private fun DrawScope.head(rig: TupiRig) {
        val s = rig.s
        withTransform({
            translate(s[HX], s[HY])
            rotate(s[HR], Offset(56f, 76f))
        }) {
            for (side in SIDES) withTransform({
                translate(56f + side * 23f, 30f)
                rotate(if (side < 0) s[EL] else s[ER], Offset.Zero)
                scale(side, s[ES], Offset.Zero)
            }) {
                drawPath(Shapes.ear, Fur)
                drawPath(Shapes.earIn, Color(0xFFE9A98A))
                drawPath(Shapes.earTuft, FurDark)
            }
            drawPath(Shapes.head, HeadFur)
            drawPath(Shapes.hair, HeadFur)
            for (side in SIDES) drawOval(Cream, Offset(56f + side * 16.5f - 10.2f, 36.1f), Size(20.4f, 22.8f))
            drawPath(Shapes.muzzle, Cream)
            drawPath(Shapes.stripe, FurDark.copy(alpha = 0.75f))
            drawPath(Shapes.stripes, FurDark.copy(alpha = 0.45f))
            val blush = Color(0xFFFF8F7A).copy(alpha = s[BLUSH].coerceIn(0f, 1f))
            for (side in SIDES) drawOval(blush, Offset(56f + side * 27f - 6f, 59.2f), Size(12f, 7.6f))
            for (side in SIDES) eye(rig, 56f + side * 16.5f)
            if (s[BROW] > 0.05f) for (side in SIDES) curve(2.8f, Ink.copy(alpha = min(1f, s[BROW]))) {
                moveTo(56f + side * 22f, 37.5f); quadraticTo(56f + side * 17f, 34f, 56f + side * 11f, 33.5f)
            }
            mouth(rig)
        }
    }

    private fun DrawScope.eye(rig: TupiRig, ex: Float) {
        val ey = 48f
        when (rig.eye) {
            TupiEye.JOY -> curve(3.6f) { moveTo(ex - 6f, ey + 2.5f); quadraticTo(ex, ey - 7f, ex + 6f, ey + 2.5f) }
            TupiEye.SHUT -> curve(3.2f) { moveTo(ex - 5.5f, ey); quadraticTo(ex, ey + 6f, ex + 5.5f, ey) }
            TupiEye.OPEN -> {
                val gx = rig.s[GX]
                val gy = rig.s[GY]
                withTransform({
                    translate(ex + gx * 0.5f, ey + gy * 0.5f)
                    scale(1f, max(0.08f, 1 - rig.blink), Offset.Zero)
                }) {
                    drawOval(Ink, Offset(-5.8f, -7f), Size(11.6f, 14f))
                    drawCircle(Color.White, 2.1f, Offset(1.7f + gx * 0.45f, -2.4f + gy * 0.45f))
                    drawCircle(Color.White.copy(alpha = 0.8f), 1f, Offset(-1.8f + gx * 0.45f, 2.6f + gy * 0.3f))
                }
            }
        }
    }

    private fun DrawScope.mouth(rig: TupiRig) {
        val s = rig.s
        val open = max(0f, s[OPEN])
        val smile = s[SMILE]
        val my = 62f + s[GY] * 0.25f
        val mx = 56f + s[GX] * 0.35f
        if (open > 0.12f) {
            shape.rewind()
            shape.moveTo(mx - 7.5f, my)
            shape.quadraticTo(mx, my + 2.5f, mx + 7.5f, my)
            shape.quadraticTo(mx + 6.5f, my + 12f * open, mx, my + 12f * open)
            shape.quadraticTo(mx - 6.5f, my + 12f * open, mx - 7.5f, my)
            drawPath(shape, Color(0xFF5A2530))
            drawRect(Color.White, Offset(mx - 3f, my + 1f), Size(6f, 3.6f * min(1f, open)))
            drawLine(Color(0xFFD9DDE2), Offset(mx, my + 1f), Offset(mx, my + 1f + 3f * min(1f, open)), 0.8f)
        } else {
            if (smile > 0.3f && rig.eye != TupiEye.SHUT) {
                drawRect(Color.White, Offset(mx - 3.2f, my + 1.5f), Size(6.4f, 5f))
                drawRect(Color(0xFFD8C3A6), Offset(mx - 3.2f, my + 1.5f), Size(6.4f, 5f), style = round(0.7f))
                drawLine(Color(0xFFD8C3A6), Offset(mx, my + 2f), Offset(mx, my + 6f), 0.8f)
            }
            val end = my + if (smile < 0) 3f else 0f
            val dip = my + 5f * smile + if (smile < 0) 2f else 0f
            curve(2.7f) {
                moveTo(mx - 6.5f, end); quadraticTo(mx - 3f, dip, mx, my + 0.8f); quadraticTo(mx + 3f, dip, mx + 6.5f, end)
            }
        }
        // Hidung.
        shape.rewind()
        shape.moveTo(mx - 3.8f, my - 7f)
        shape.quadraticTo(mx, my - 9f, mx + 3.8f, my - 7f)
        shape.quadraticTo(mx + 3f, my - 2.8f, mx, my - 2.4f)
        shape.quadraticTo(mx - 3f, my - 2.8f, mx - 3.8f, my - 7f)
        drawPath(shape, Ink)
    }

    /** Huruf z kecil yang melayang naik. */
    private fun DrawScope.sleepLetters(time: Float) {
        for (i in 0..2) {
            val t = ((time + i * 0.9f) % 2.7f) / 2.7f
            val k = 0.6f + t * 0.8f
            val zx = 92f + t * 22f
            val zy = 34f - t * 40f
            curve(3.4f * k, Color.White.copy(alpha = sin(t * PI.toFloat()).coerceIn(0f, 1f))) {
                moveTo(zx, zy); lineTo(zx + 10f * k, zy); lineTo(zx, zy + 12f * k); lineTo(zx + 10f * k, zy + 12f * k)
            }
        }
    }

    private companion object {
        val SIDES = floatArrayOf(-1f, 1f)
        val EdgeBrush = SolidColor(TailEdge)
        val StripeBrush = SolidColor(Color(0xFFD9A06C))
    }
}
