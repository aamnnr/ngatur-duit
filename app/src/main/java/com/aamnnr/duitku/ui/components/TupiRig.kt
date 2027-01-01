package com.aamnnr.duitku.ui.components

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** Yang sedang dilakukan Tupi. [seconds] = lamanya, 0 = bertahan sampai diganti. */
enum class TupiAct(val seconds: Float) {
    IDLE(0f),
    /** Melambai. */
    GREET(2.3f),
    /** Menangkap koin lalu memeluknya. */
    CATCH(1.5f),
    /** Menutup mata dengan ekor. */
    HIDE(0f),
    /** Tangan di dekat telinga, mengikuti keras-pelannya suara. */
    LISTEN(0f),
    /** Membaca struk baris demi baris. */
    READ(3.9f),
    /** Memeluk ekornya dengan gelisah. */
    WORRY(0f),
    /** Melompat sambil melempar koin. */
    CHEER(3.5f),
    /** Menguap lalu tidur berselimut ekor. */
    SLEEP(0f),
    /** Tertawa di tempat. */
    HAPPY(0f),
}

internal enum class TupiEye { OPEN, JOY, SHUT }
internal enum class TailLayer { BACK, FRONT, BLANKET }

/** Kurva ekor yang dirancang tangan: titik tengah dan tebalnya dari pangkal ke ujung, dibagi rata menjadi [TAIL_N]+1 titik. */
internal class TailPath(points: List<Pair<Float, Float>>, widths: List<Float>) {
    val x = FloatArray(TAIL_N + 1)
    val y = FloatArray(TAIL_N + 1)
    val w = FloatArray(TAIL_N + 1)

    init {
        val q = points.mapIndexed { i, p -> floatArrayOf(p.first, p.second, widths[i]) }
        val dense = ArrayList<FloatArray>()
        for (i in 0 until q.lastIndex) {
            val a = q[max(0, i - 1)]; val b = q[i]; val c = q[i + 1]; val e = q[min(q.lastIndex, i + 2)]
            repeat(25) { step ->
                val u = step / 25f
                // Catmull-Rom
                dense += FloatArray(3) { k ->
                    0.5f * (2 * b[k] + (c[k] - a[k]) * u + (2 * a[k] - 5 * b[k] + 4 * c[k] - e[k]) * u * u + (3 * b[k] - a[k] - 3 * c[k] + e[k]) * u * u * u)
                }
            }
        }
        dense += q.last()
        val length = FloatArray(dense.size)
        for (i in 1 until dense.size) {
            val dx = dense[i][0] - dense[i - 1][0]; val dy = dense[i][1] - dense[i - 1][1]
            length[i] = length[i - 1] + sqrt(dx * dx + dy * dy)
        }
        var k = 0
        for (i in 0..TAIL_N) {
            val goal = length.last() * i / TAIL_N
            while (k < length.size - 2 && length[k + 1] < goal) k++
            val u = ((goal - length[k]) / (length[k + 1] - length[k]).coerceAtLeast(1e-4f)).coerceIn(0f, 1f)
            x[i] = mix(dense[k][0], dense[k + 1][0], u)
            y[i] = mix(dense[k][1], dense[k + 1][1], u)
            w[i] = mix(dense[k][2], dense[k + 1][2], u)
        }
    }

    companion object {
        /** Dirangkul di depan perut. */
        val HUG = TailPath(
            listOf(78f to 100f, 95f to 95f, 106f to 103f, 97f to 112f, 76f to 112f, 59f to 107f, 54f to 96f, 56f to 86f, 61f to 79f),
            listOf(7f, 10f, 12f, 13f, 14.5f, 16.5f, 17f, 14.5f, 8f),
        )
        /** Melingkari badan saat tidur. */
        val BLANKET = TailPath(
            listOf(78f to 98f, 98f to 91f, 111f to 98f, 104f to 110f, 80f to 113.5f, 52f to 114f, 27f to 110f, 13f to 99f, 13f to 87f),
            listOf(7f, 11f, 14.5f, 16f, 17f, 16.5f, 14f, 10f, 4f),
        )
    }
}

internal const val TAIL_N = 60
internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * Kerangka Tupi: tiap bagian tubuh punya angka sasaran yang dikejar pegas, jadi gerak selalu bersambung walau
 * momennya berganti di tengah jalan. Pegas ekor makin lemah ke ujung, sehingga ujungnya menyusul.
 * Tidak bergantung pada Compose, supaya bisa dites.
 */
internal class TupiRig(private val random: Random = Random.Default) {
    val s = DEFAULT.copyOf()
    private val v = FloatArray(SIZE)
    private val p = DEFAULT.copyOf()

    var act = TupiAct.IDLE
        private set
    /** Sudah berapa lama momen ini berjalan (detik). */
    var t = 0f
        private set
    private var clock = 0f
    private var nextBlink = 2.4f
    private var nextFlick = 3.5f
    var blink = 0f
        private set
    var eye = TupiEye.OPEN
        private set
    var layer = TailLayer.BACK
        private set
    var tailPath = TailPath.HUG
        private set
    /** Baris struk yang sudah dibaca, 0..4. */
    var lines = 0f
        private set
    /** Lama tidur, untuk huruf z; 0 = tidak tidur. */
    var asleep = 0f
        private set

    fun start(next: TupiAct) {
        act = next
        t = 0f
    }

    /** Badan memantul dan telinga mengibas saat diketuk. */
    fun poke() {
        v[SQ] = -3.2f; v[EL] = -260f; v[ER] = 260f; v[T4] = 500f; v[T3] = 260f
        nextBlink = clock
    }

    fun tick(seconds: Float, gazeX: Float = 0f, gazeY: Float = 0f, holding: Boolean = false, voice: Float? = null, loop: Boolean = false) {
        val dt = seconds.coerceIn(0f, 0.05f)
        clock += dt
        t += dt
        if (act.seconds > 0f && t > act.seconds) if (loop) t = 0f else start(TupiAct.IDLE)
        aim(gazeX, gazeY, holding, voice)

        val n = max(1, ceil(dt / 0.006f).toInt())
        val h = dt / n
        repeat(n) {
            for (k in 0 until SIZE) {
                var acc = STIFF[k] * (p[k] - s[k]) - 2 * DAMP[k] * ROOT[k] * v[k]
                // Gerak naik-turun badan ikut menarik ekor dan telinga.
                when (k) {
                    T4 -> acc += v[Y] * 9f
                    T3 -> acc += v[Y] * 5f
                    EL -> acc += v[Y] * 3f
                    ER -> acc -= v[Y] * 3f
                }
                v[k] += acc * h
                s[k] += v[k] * h
            }
        }
        if (act == TupiAct.CATCH && t < FALL) {
            val u = t / FALL
            pin(CX, 56f); pin(CY, mix(-34f, 92f, u * u)); pin(COIN, 1f)
        }
        if (act == TupiAct.CHEER && t < HOP * 4) {
            val u = (t % HOP) / HOP
            pin(CX, 56f); pin(CY, -8f - 128f * u * (1 - u)); pin(COIN, 1f)
        }
        if (clock > nextBlink) {
            val u = (clock - nextBlink) / 0.17f
            blink = if (u < 1f) sin(u * PI.toFloat()) else 0f
            if (u >= 1f) nextBlink = clock + 2f + random.nextFloat() * 3.5f
        }
    }

    /** Tanpa gerak: badan diam, hanya ekspresi dan benda di tangan yang mengikuti momennya. */
    fun settle(holding: Boolean) {
        t = 2f
        if (act == TupiAct.CATCH || act == TupiAct.GREET || act == TupiAct.CHEER) { start(TupiAct.HAPPY); t = 2f }
        aim(0f, 0f, holding, null)
        for (k in 0 until SIZE) {
            s[k] = if (k == BROW || k == SMILE || k == OPEN || k == BLUSH || k == HOLD) p[k] else DEFAULT[k]
            v[k] = 0f
        }
        if (act == TupiAct.READ) { s[NOTE] = 1f; s[GY] = 3f; lines = 4f; hands(35f, 96f, 77f, 96f, s) } else if (holding) hands(41f, 100f, 71f, 100f, s)
        layer = TailLayer.BACK
        blink = 0f
        asleep = 0f
    }

    private fun pin(k: Int, value: Float) { s[k] = value; v[k] = 0f }

    private fun hands(lx: Float, ly: Float, rx: Float, ry: Float, to: FloatArray = p) { to[LX] = lx; to[LY] = ly; to[RX] = rx; to[RY] = ry }

    private fun wag(time: Float, amount: Float, speed: Float) {
        val w = sin(time * speed) * amount
        p[T0] = -6f + w * 0.4f; p[T1] = -54f + w * 0.8f; p[T2] = -104f + w; p[T3] = -88f + w * 1.2f; p[T4] = -34f + w * 1.3f
    }

    private fun tail(a: Float, b: Float, c: Float, d: Float, e: Float) { p[T0] = a; p[T1] = b; p[T2] = c; p[T3] = d; p[T4] = e }

    /** Menentukan pose sasaran pada detik ke-[t]. */
    private fun aim(gazeX: Float, gazeY: Float, holding: Boolean, voice: Float?) {
        DEFAULT.copyInto(p)
        eye = TupiEye.OPEN
        asleep = 0f
        var wanted: TailLayer? = null
        when (act) {
            TupiAct.IDLE, TupiAct.HAPPY -> {
                wag(clock, 3f, 1.5f)
                p[SQ] = 1f + sin(clock * 2f) * 0.008f
                p[GX] = gazeX; p[GY] = gazeY; p[HR] = gazeX * 1.1f
                if (act == TupiAct.HAPPY) { eye = TupiEye.JOY; p[OPEN] = 0.8f; p[BLUSH] = 0.9f }
                if (clock > nextFlick) {
                    val u = clock - nextFlick
                    when {
                        u < 0.1f -> p[ER] = 16f
                        u < 0.22f -> p[T4] = -80f
                        u > 0.3f -> nextFlick = clock + 3f + random.nextFloat() * 4f
                    }
                }
            }
            TupiAct.GREET -> if (t < 0.13f) {
                p[SQ] = 0.9f; p[HY] = 3f; p[LX] = 42f; p[LY] = 104f
            } else {
                val on = t < 1.75f
                val w = sin((t - 0.13f) * 17f)
                wag(t, if (on) 15f else 0f, 8.5f)
                p[SQ] = 1.015f; p[BLUSH] = 0.8f
                if (on) { p[LEAN] = 3f; p[HR] = -6f + w * 1.5f; p[OPEN] = 1f; p[LX] = 8f + w * 6f; p[LY] = 66f - abs(w) * 2f; p[EL] = w * 5f }
                if (on && t > 0.3f) eye = TupiEye.JOY
            }
            TupiAct.CATCH -> if (t < FALL) {
                p[GY] = -3.2f; p[HY] = -2f; p[SQ] = 1.03f; hands(42f, 82f, 70f, 82f); p[OPEN] = 0.5f; p[ES] = 1.1f
            } else {
                val hug = t < 1.12f
                eye = TupiEye.JOY
                p[SQ] = if (t < 0.54f) 0.88f else 1.01f
                p[OPEN] = if (hug) 0.35f else 0.9f
                p[TW] = if (t < 0.8f) 1.22f else 1.05f
                p[T3] = -96f; p[T4] = -40f; p[BLUSH] = 1f; p[CY] = 94f
                if (hug) { p[HY] = 3f; p[HR] = -6f; p[LEAN] = 2f; hands(50f, 97f, 63f, 99f); p[COIN] = 1f }
            }
            TupiAct.HIDE -> {
                wanted = TailLayer.FRONT
                eye = TupiEye.SHUT
                tail(-18f, -72f, -155f, -191f, -198f + sin(t * 2.1f) * 5f)
                p[TL] = 1.17f; p[TW] = 1.1f; p[HY] = 5f; p[HR] = 3f; p[SMILE] = 0.8f; p[EL] = -8f; p[ER] = 8f
                if (t < 0.12f) p[SQ] = 0.94f
                hands(46f, 97f, 67f, 96f)
            }
            TupiAct.LISTEN -> {
                val loud = voice ?: 0f
                wag(t, 4f, 2.2f)
                p[LEAN] = -5f; p[HR] = -9f + loud * 2f; p[HX] = -3f; p[EL] = -5f - loud * 6f; p[ER] = 3f + loud * 5f
                p[ES] = 1.1f + loud * 0.16f; hands(17f, 58f, 62f, 101f); p[GX] = -2.4f; p[GY] = -0.4f; p[SMILE] = 0.8f
            }
            TupiAct.READ -> {
                val r = t - 0.45f
                val i = floor(r / ROW).coerceIn(0f, 3f)
                val u = ((r / ROW).mod(1f) * 1.25f).coerceIn(0f, 1f)
                val done = r > ROW * 4
                wag(t, 3f, 2f)
                hands(35f, 96f, 77f, 96f)
                p[NOTE] = if (t < 3.55f) 1f else 0f
                lines = if (r < 0f) 0f else if (done) 4f else i + u
                if (done) { p[HY] = if (t < 3.3f) 6f else 1f; p[OPEN] = 0.7f; eye = TupiEye.JOY }
                else { p[HY] = 2f + i * 1.1f; p[HR] = mix(-3f, 3f, u); p[GY] = 3.2f; if (r > 0f) p[GX] = mix(-2.8f, 2.8f, u) }
            }
            TupiAct.WORRY -> {
                wanted = TailLayer.FRONT
                tailPath = TailPath.HUG
                // Meraih ekornya dulu, baru menariknya ke depan.
                if (t < 0.2f) hands(50f, 98f, 91f, 86f) else { p[M] = 1f; hands(49f, 103f, 64f, 103f) }
                p[EL] = -38f; p[ER] = 38f; p[ES] = 0.94f; p[HY] = 2f; p[HR] = sin(t * 1.3f) * 2f; p[BROW] = 1f; p[SMILE] = -0.75f
                p[BLUSH] = 0.2f; p[SQ] = 0.97f; p[GX] = if (t % 3.2f < 1.5f) -2.2f else 2.2f; p[GY] = 0.6f
                if (t > 0.35f && t < 1.15f) p[LEAN] = sin(t * 58f) * 1.1f
            }
            TupiAct.CHEER -> {
                eye = TupiEye.JOY
                p[BLUSH] = 1f; p[OPEN] = 1f
                if (t < HOP * 4) {
                    val u = (t % HOP) / HOP
                    val air = u > 0.2f && u < 0.78f
                    val a = (u - 0.2f) / 0.58f
                    p[HR] = sin(t * 4f) * 4f; p[TW] = 1.12f
                    if (air) {
                        p[Y] = -120f * a * (1 - a); p[SQ] = 1.07f; hands(17f, 62f, 95f, 62f); p[EL] = -12f; p[ER] = 12f
                        tail(-6f, -40f, -70f, -48f, 0f)
                    } else {
                        p[SQ] = if (u < 0.2f) 0.86f else 0.9f; hands(30f, 82f, 82f, 82f); p[EL] = 6f; p[ER] = -6f
                        tail(-6f, -72f, -112f, -88f, -34f)
                    }
                }
            }
            TupiAct.SLEEP -> {
                eye = TupiEye.SHUT
                if (t < 1.1f) {
                    if (t > 0.15f && t < 0.85f) p[OPEN] = 1.25f
                    p[HY] = -3f; p[HR] = -5f; p[RX] = 66f; p[RY] = 84f; p[SQ] = 1.03f; p[EL] = -10f; p[ER] = 10f
                } else {
                    val n = sin((t - 1.1f) * 1.7f)
                    wanted = TailLayer.BLANKET
                    tailPath = TailPath.BLANKET
                    asleep = t - 1.1f
                    p[M] = 1f; p[TW] = 1f + n * 0.025f; p[HY] = 19f + n * 1.2f; p[HX] = -1f; p[HR] = -6f; p[EL] = -24f; p[ER] = 20f
                    p[ES] = 0.95f; p[SQ] = 0.93f + n * 0.012f; p[SMILE] = 0.5f; hands(46f, 104f, 66f, 104f)
                }
            }
        }
        if (holding && (act == TupiAct.IDLE || act == TupiAct.HAPPY)) { p[HOLD] = 1f; hands(41f, 100f, 71f, 100f); p[HY] = -2f }
        // Ekor baru pindah ke depan setelah cukup dekat, dan kembali ke belakang setelah menjauh.
        if (wanted != null) {
            if (act == TupiAct.HIDE || s[M] >= 0.3f || layer != TailLayer.BACK) layer = wanted
        } else if (abs(s[T2] - p[T2]) < 45f && s[M] < 0.22f) layer = TailLayer.BACK
    }

    companion object {
        const val Y = 0; const val SQ = 1; const val LEAN = 2; const val HX = 3; const val HY = 4; const val HR = 5
        const val EL = 6; const val ER = 7; const val ES = 8; const val LX = 9; const val LY = 10; const val RX = 11; const val RY = 12
        const val T0 = 13; const val T1 = 14; const val T2 = 15; const val T3 = 16; const val T4 = 17; const val TL = 18; const val TW = 19
        /** 0 = ekor berayun bebas, 1 = mengikuti [TailPath]. */
        const val M = 20
        const val GX = 21; const val GY = 22; const val BROW = 23; const val SMILE = 24; const val OPEN = 25
        const val COIN = 26; const val CX = 27; const val CY = 28; const val NOTE = 29; const val BLUSH = 30; const val HOLD = 31
        const val SIZE = 32

        private const val FALL = 0.42f
        private const val HOP = 0.78f
        private const val ROW = 0.68f

        val DEFAULT = FloatArray(SIZE).also {
            it[SQ] = 1f; it[ES] = 1f; it[LX] = 48f; it[LY] = 100f; it[RX] = 64f; it[RY] = 100f
            it[T0] = -6f; it[T1] = -54f; it[T2] = -104f; it[T3] = -88f; it[T4] = -34f; it[TL] = 1f; it[TW] = 1f
            it[SMILE] = 1f; it[CX] = 56f; it[CY] = 96f; it[BLUSH] = 0.5f
        }
        private val STIFF = FloatArray(SIZE) { 210f }.also {
            it[M] = 125f; it[T0] = 170f; it[T1] = 125f; it[T2] = 95f; it[T3] = 72f; it[T4] = 56f
            it[LX] = 250f; it[LY] = 250f; it[RX] = 250f; it[RY] = 250f; it[Y] = 330f; it[SQ] = 330f; it[GX] = 380f; it[GY] = 380f
            it[ES] = 300f; it[EL] = 200f; it[ER] = 170f; it[NOTE] = 220f; it[COIN] = 420f; it[BLUSH] = 90f
            it[BROW] = 260f; it[SMILE] = 260f; it[OPEN] = 320f; it[HOLD] = 260f
        }
        private val ROOT = FloatArray(SIZE) { sqrt(STIFF[it]) }
        private val DAMP = FloatArray(SIZE) { 0.58f }.also {
            it[M] = 0.78f; it[T0] = 0.62f; it[T1] = 0.52f; it[T2] = 0.48f; it[T3] = 0.42f; it[T4] = 0.36f; it[GX] = 1f; it[GY] = 1f
            it[NOTE] = 0.75f; it[COIN] = 0.8f; it[Y] = 0.5f; it[SQ] = 0.42f; it[LX] = 0.66f; it[LY] = 0.66f; it[RX] = 0.62f; it[RY] = 0.62f
            it[EL] = 0.38f; it[ER] = 0.34f; it[BLUSH] = 1f; it[SMILE] = 0.8f; it[OPEN] = 0.75f; it[HOLD] = 0.5f
        }
    }
}
