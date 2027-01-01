package com.aamnnr.duitku.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.AppIcons
import com.aamnnr.duitku.ui.theme.LocalCheerful

// Keluarga karakter: benda sehari-hari dengan mata dan senyum yang sama. Digambar di kanvas 64×64 tanpa aset gambar.
// Kuncinya sama dengan AppIcons, jadi kategori, target, dan dompet yang sudah ada langsung punya karakter.

private const val VIEW = 64f
private val FaceInk = Color(0xFF1C1C1E)
internal val CheekCoral = Color(0xFFEE9A86)

/** Satu bentuk: isi pejal, atau garis bila [stroke] > 0. */
private class Shape64(argb: Long, data: String, val stroke: Float = 0f) {
    val color = Color(argb)
    val path: Path by lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(data).toPath() }
}

/** [x],[y] = titik tengah mata; [s] = ukuran wajah. */
private class Character64(val x: Float, val y: Float, val s: Float, vararg val shapes: Shape64)

private fun rr(x: Number, y: Number, w: Number, h: Number, r: Number): String {
    val iw = w.toFloat() - 2 * r.toFloat()
    val ih = h.toFloat() - 2 * r.toFloat()
    return "M${x.toFloat() + r.toFloat()} $y h$iw a$r $r 0 0 1 $r $r v$ih a$r $r 0 0 1 -$r $r h-$iw a$r $r 0 0 1 -$r -$r v-$ih a$r $r 0 0 1 $r -$r z"
}

private fun ov(cx: Number, cy: Number, rx: Number, ry: Number = rx): String {
    val d = 2 * rx.toFloat()
    return "M${cx.toFloat() - rx.toFloat()} $cy a$rx $ry 0 1 0 $d 0 a$rx $ry 0 1 0 -$d 0 z"
}

private fun f(c: Long, d: String) = Shape64(0xFF000000 or c, d)
private fun l(c: Long, w: Float, d: String) = Shape64(0xFF000000 or c, d, w)

private val characters: Map<String, Character64> = mapOf(
    "mic" to Character64(32f, 22f, 13f,
        l(0x3F79A6, 3.4f, "M14 30q0 18 18 18t18 -18M32 48v10M22 59h20"), f(0x5E9BC9, "M20 16a12 12 0 0 1 24 0v14a12 12 0 0 1 -24 0z")),
    "menu" to Character64(32f, 33f, 14f,
        f(0x5E9BC9, rr(6, 6, 52, 52, 14)), f(0xF6C667, rr(11, 11, 9, 9, 3)), f(0xE8735A, rr(44, 11, 9, 9, 3)),
        f(0x79AE52, rr(11, 44, 9, 9, 3)), f(0xF3E3D3, rr(44, 44, 9, 9, 3))),
    "pie" to Character64(28f, 37f, 16f,
        f(0x5B7FC0, "M29 11v24h24a24 24 0 1 1 -24 -24z"), f(0xF6C667, "M35 5a24 24 0 0 1 24 24H35z")),
    "lock" to Character64(32f, 40f, 15f,
        l(0x8D939B, 5f, "M20 28v-8a12 12 0 0 1 24 0v8"), f(0xE5A85B, "M16 26h32q6 0 6 6v20q0 6 -6 6H16q-6 0 -6 -6V32q0 -6 6 -6z")),
    "restaurant" to Character64(32f, 41f, 15f,
        l(0xC9B8A6, 2.6f, "M22 17q-4 -5 0 -9M32 15q-4 -5 0 -9M42 17q-4 -5 0 -9"),
        f(0xF6C667, "M10 28q4 -10 11 -6 5 -7 11 -1 7 -6 11 1 8 -3 11 6z"),
        f(0xE8735A, "M5 27h54q0 27 -20 30H25Q5 54 5 27z"), f(0xF29580, "M5 27h54q0 4 -0.7 7H5.7Q5 31 5 27z")),
    "cafe" to Character64(32f, 39f, 13f,
        f(0xF1E4D4, "M15 18h34l-4 37q-0.5 4 -5 4H24q-4.5 0 -5 -4z"), f(0xC08A5F, "M16.6 32h30.8L45.4 50H18.6z"),
        l(0x6B4630, 3f, "M36 9l3 -6"), f(0x6B4630, "M12 12q0 -3 3 -3h34q3 0 3 3v7H12z")),
    "grocery" to Character64(32f, 43f, 15f,
        f(0x79AE52, "M15 26q-5 -13 6 -15 3 -7 9 -1 6 1 4 16z"), f(0xE8735A, ov(42, 21, 9)), l(0x6D9A48, 2.4f, "M42 13q1 -4 5 -5"),
        f(0xE5A85B, "M5 26h54l-5 27q-1 5 -6 5H16q-5 0 -6 -5z"), f(0xD18F3F, "M4 24h56v7H4z")),
    "shopping_cart" to Character64(32f, 39f, 16f,
        l(0x8A5B2B, 3.4f, "M22 22V16q0 -9 10 -9t10 9v6"),
        f(0xE5A85B, "M11 19h42l4 34q0.5 5 -5 5H12q-5.500 0 -5 -5z"), f(0xD18F3F, "M11 19h42l1 8H10z")),
    "clothes" to Character64(32f, 34f, 15f,
        f(0x5E9BC9, "M22 8q10 8 20 0l17 11 -8 13 -6 -3v26q0 3 -3 3H22q-3 0 -3 -3V29l-6 3L5 19z"), l(0x3F79A6, 2.6f, "M22 8q10 11 20 0")),
    "car" to Character64(32f, 33f, 14f,
        f(0x4C86C6, "M6 38Q6 9 33 9t26 28v9q0 5 -5 5H12q-6 0 -6 -6z"), f(0xF7F7F9, "M28 9.2h9L38 22h-10z"),
        f(0xF3E3D3, "M13 27q19 -7 39 0 3 1 3 5v7q0 5 -5 5H15q-5 0 -5 -5v-7q0 -4 3 -5z"), f(0x2F5F98, "M12 51h42q-3 6 -9 6H21q-7 0 -9 -6z")),
    "fuel" to Character64(28f, 39f, 14f,
        l(0x8E3B2E, 3f, "M47 20l7 6v22q0 5 -4 5t-4 -5V38"), f(0xD9604C, rr(9, 6, 38, 52, 6)), f(0xF3E9E2, rr(15, 12, 26, 13, 3)), f(0x8E3B2E, rr(5, 54, 46, 5, 2.5))),
    "flight" to Character64(32f, 33f, 15f,
        l(0x2C6A78, 3.6f, "M23 16v-6q0 -4 4 -4h10q4 0 4 4v6"), f(0x2C4A52, ov(16, 58.5, 3)), f(0x2C4A52, ov(48, 58.5, 3)),
        f(0x4FA3B3, rr(6, 15, 52, 41, 8)), f(0x3A8493, "M14 15h5v41h-5zM45 15h5v41h-5z")),
    "receipt" to Character64(32f, 35f, 14f,
        f(0xE4DDC8, "M11 9q0 -5 5 -5h32q5 0 5 5v52l-7 -5 -7 5 -7 -5 -7 5 -7 -5 -7 5z"), f(0xFDFBF4, "M13 9q0 -3 3 -3h32q3 0 3 3v48l-5 -4 -7 5 -7 -5 -7 5 -7 -5 -5 4z"),
        l(0xE9A63A, 3f, "M21 15h22M21 22h13"), l(0xCFC8B4, 2f, "M21 48h22")),
    "home" to Character64(32f, 41f, 17f,
        f(0x8A5B2B, "M43 9h7v13h-7z"), f(0xF4E2C6, "M10 28h44v26q0 4 -4 4H14q-4 0 -4 -4z"),
        f(0xC4563F, "M29.5 7.5q2.5 -2 5 0L60 27q3 4 -2 5H6q-5 -1 -2 -5z")),
    "wifi" to Character64(32f, 42f, 15f,
        l(0x3F79A6, 3.4f, "M15 32V12M49 32V12"), l(0x8DB9DA, 3f, "M25 20q7 -6 14 0M21 13q11 -9 22 0"),
        f(0x5E9BC9, rr(5, 30, 54, 25, 8)), f(0x3F79A6, "M13 55h9v4h-9zM42 55h9v4h-9z")),
    "bolt" to Character64(32f, 25f, 17f,
        f(0xF6C667, "M32 4c13 0 21 9 21 20 0 8 -5 12 -9 18H20c-4 -6 -9 -10 -9 -18C11 13 19 4 32 4z"),
        f(0x8D939B, rr(21, 43, 22, 6, 3)), f(0x6F757D, rr(23, 49, 18, 6, 3)), f(0x565B62, "M27 55h10q-1 5 -5 5t-5 -5z")),
    "health" to Character64(32f, 31f, 15f,
        f(0xF4F4F6, "M20 16h12v32H20a16 16 0 0 1 0 -32z"), f(0xDE6C83, "M32 16h12a16 16 0 0 1 0 32H32z"),
        l(0xD6D7DC, 1.4f, "M32 17H20a15 15 0 0 0 0 30h12")),
    "fitness" to Character64(32f, 41f, 17f,
        l(0x3E434C, 6f, "M21 27q-5 -19 11 -19t11 19"), f(0x5C6470, "M32 21c14 0 23 9 23 20 0 9 -5 17 -9 17H18c-4 0 -9 -8 -9 -17 0 -11 9 -20 23 -20z")),
    "spa" to Character64(32f, 40f, 15f,
        f(0x9A6BA8, "M27 5h13q5 0 5 5h-10v7h-8z"), f(0xB78BC4, rr(20, 15, 24, 8, 3)), f(0xD9B7E2, rr(12, 21, 40, 38, 10)), f(0xF5EAF8, rr(17, 29, 30, 23, 6))),
    "movie" to Character64(28f, 30f, 15f,
        f(0x8C79C4, "M5 18q0 -4 4 -4h46q4 0 4 4v8a6 6 0 0 0 0 12v8q0 4 -4 4H9q-4 0 -4 -4v-8a6 6 0 0 0 0 -12z"),
        l(0x6D5AA6, 2.4f, "M47 18v3M47 26v3M47 34v3M47 42v3")),
    "game" to Character64(32f, 33f, 13f,
        f(0x5C62B5, "M19 15h26c10 0 16 14 16 27 0 11 -9 11 -14 3l-2 -3H19l-2 3C12 53 3 53 3 42 3 29 9 15 19 15z"),
        l(0xDDE0F7, 3f, "M14 24v8M10 28h8"), f(0xF6C667, ov(48, 24.500, 2.6)), f(0xF29580, ov(52.5, 31, 2.6))),
    "school" to Character64(34f, 32f, 16f,
        f(0xF4EFE2, rr(12, 48, 43, 9, 3)), f(0x3F8F7B, "M17 5h33q5 0 5 5v40H17q-5 0 -5 5V10q0 -5 5 -5z"), f(0x2F7262, "M17 5h3v45h-3q-5 0 -5 5V10q0 -5 5 -5z"),
        f(0x2F7262, "M12 55q0 -5 5 -5h38v3H18q-3 0 -3 2.500t3 2.500h37v2H17q-5 0 -5 -5z")),
    "child" to Character64(32f, 41f, 14f,
        f(0xF2B7A8, "M27 12q0 -9 5 -9t5 9z"), f(0xE08E7C, rr(18, 12, 28, 9, 4)), f(0xF5F7FA, rr(15, 20, 34, 40, 10)), f(0xCFE3F2, "M15 32h34v18a10 10 0 0 1 -10 10H25a10 10 0 0 1 -10 -10z"),
        l(0xB4C3D1, 2f, "M43 27h6")),
    "pets" to Character64(32f, 36f, 18f,
        f(0xE59A54, "M8 8q8 1 14 8 10 -3 20 0 6 -7 14 -8 3 9 1 19 4 27 -25 30Q3 54 7 27 5 17 8 8z"), f(0xF7DCC0, ov(32, 45, 12, 8.500)), l(0xB9712F, 2.4f, "M28 18v5M36 18v5")),
    "gift" to Character64(32f, 43f, 14f,
        l(0xF6C667, 3.4f, "M32 18q-14 1 -14 -7 1 -8 14 7 13 -15 14 -7 0 8 -14 7z"), f(0xD65F73, rr(9, 28, 46, 31, 5)), f(0xE67C8D, rr(5, 18, 54, 13, 4)), f(0xF6C667, "M28.500 18h7v13h-7z")),
    "charity" to Character64(32f, 28f, 18f,
        f(0xE0667A, "M32 57C10 42 4 32 4 22 4 9 22 3 32 17 42 3 60 9 60 22c0 10 -6 20 -28 35z")),
    "payments" to Character64(32f, 41f, 13f,
        f(0xCFE6B8, "M14 7h36v26H14z"), f(0x8DB865, ov(32, 17, 5.500)),
        f(0x79AE52, "M5 23q0 -3 3 -2l24 13 24 -13q3 -1 3 2v30q0 4 -4 4H9q-4 0 -4 -4z")),
    "work" to Character64(32f, 38f, 15f,
        l(0x5E3F28, 3.6f, "M22 19v-5q0 -5 5 -5h10q5 0 5 5v5"), f(0x9A6A43, rr(5, 17, 54, 40, 7)), f(0x7B5233, "M5 24q0 -7 7 -7h40q7 0 7 7v3H5z"), f(0xF6C667, rr(28, 22, 8, 8, 2))),
    "star" to Character64(32f, 33f, 15f,
        f(0xF5BE4B, "M28.500 5.500q3.500 -5 7 0l6.500 14 15 2q5.500 1 2 5.500L48.500 38l2.500 15q0.500 6 -5 3.500L32 49.500 18 56.500q-5.500 2.500 -5 -3.500l2.500 -15L5 27q-3.500 -4.500 2 -5.500l15 -2z")),
    "store" to Character64(32f, 43f, 14f,
        f(0xF4E2C6, "M10 28h44v26q0 4 -4 4H14q-4 0 -4 -4z"), f(0xF7F7F9, "M10 8h44l6 18q0 7 -7 7t-7 -5q-1 5 -7 5t-7 -5q-1 5 -7 5t-7 -5q-1 5 -7 5t-7 -7z"),
        f(0xDB5F4C, "M10 8h9l-1 20q-1 5 -7 5t-7 -7zM28 8h8l3 20q-1 5 -7 5t-7 -5zM45 8h9l6 18q0 7 -7 7t-7 -5z")),
    "trending_up" to Character64(32f, 45f, 13f,
        l(0x5B8F3C, 3.4f, "M32 36V20"), f(0x79AE52, "M32 24Q12 24 12 7q20 -1 20 17z"), f(0x96C46C, "M32 20Q33 4 52 5q0 17 -20 15z"),
        f(0xD6765A, "M14 38h36l-4 18q-1 3 -4 3H22q-3 0 -4 -3z"), f(0xB95C42, rr(10, 33, 44, 8, 3))),
    "inventory" to Character64(32f, 41f, 15f,
        f(0xC99A62, "M8 24h48v29q0 4 -4 4H12q-4 0 -4 -4z"), f(0xDDB47F, "M14 9h36l8 15H6z"), f(0xF3E3C6, "M28 9h8l1 15v7H27v-7z")),
    "groups" to Character64(37f, 38f, 14f,
        f(0xF5BE4B, ov(20, 22, 15)), l(0xD69A27, 2f, ov(20, 22, 11)), f(0xD7DADF, ov(38, 39, 21)), l(0x8D939B, 1.8f, ov(38, 39, 17.500))),
    "build" to Character64(32f, 41f, 15f,
        l(0x4B5058, 4f, "M21 22v-6q0 -5 5 -5h12q5 0 5 5v6"), f(0xDB5F4C, rr(4, 21, 56, 36, 6)), f(0xB94636, "M4 27q0 -6 6 -6h44q6 0 6 6v3H4z"), f(0xF7F7F9, rr(27, 25, 10, 8, 2))),
    "campaign" to Character64(34f, 31f, 13f,
        l(0x3F79A6, 5f, "M18 40l5 15"), f(0xF7F7F9, "M8 24q0 -4 4 -4h8v22h-8q-4 0 -4 -4z"), f(0xEE8A5E, "M18 20L50 7q4 -1 4 3v42q0 4 -4 3L18 42z"), f(0xD26C40, ov(53, 31, 5, 24))),
    "handyman" to Character64(32f, 18f, 12f,
        f(0xB98452, rr(27, 26, 10, 34, 4)), f(0x7E8792, "M9 9q0 -3 3 -3h33q11 0 14 13 -8 -4 -14 -3v13q0 2 -3 2H12q-3 0 -3 -3z")),
    "handshake" to Character64(32f, 29f, 15f,
        f(0xF4F1E6, rr(10, 4, 44, 56, 6)), l(0xD5CEB8, 2.4f, "M18 13h28M18 45h14M18 51h10"), f(0xDB5F4C, ov(43, 49, 6)), f(0xF29580, ov(43, 49, 3))),
    "savings" to Character64(32f, 33f, 19f,
        f(0xB5573E, "M17 51l-4 8h10zM47 51l4 8H41z"), f(0xD6765A, "M32 11C49 11 60 21 60 36S49 57 32 57 4 51 4 36 15 11 32 11z"),
        l(0xF2C9A6, 3f, "M13 47q19 8 38 0"), f(0x7E3625, rr(23, 15, 18, 4, 2))),
    "bank" to Character64(32f, 38f, 14f,
        f(0xE9EBEF, "M9 25h46v27H9z"), f(0xC4C9D1, "M11 25h6v27h-6zM47 25h6v27h-6z"), f(0x5E7FA6, "M29.500 5q2.500 -1.500 5 0L58 19q3 2 1 6H5q-2 -4 1 -6z"), f(0x47658A, rr(5, 51, 54, 7, 2.5))),
    "wallet" to Character64(26f, 35f, 14f,
        f(0x8DB865, "M14 8h32v16H14z"), f(0x8A5B3B, rr(5, 16, 52, 41, 8)), f(0x6E4529, "M42 30h18q2 0 2 2v9q0 2 -2 2H42a6.500 6.500 0 0 1 0 -13z"), f(0xF6C667, ov(44, 36.500, 2.4))),
    "card" to Character64(32f, 36f, 13f,
        f(0x4F7F9F, rr(4, 13, 56, 40, 7)), f(0x35607D, "M4 19h56v8H4z"), f(0xF6C667, rr(10, 43, 10, 5, 2))),
    "phone" to Character64(32f, 28f, 14f,
        f(0x4A4E57, rr(14, 3, 36, 58, 8)), f(0xDDEBF5, rr(18, 9, 28, 42, 3)), f(0x8D939B, rr(27, 54, 10, 3, 1.5))),
    "qr" to Character64(32f, 40f, 14f,
        f(0xF7F7F9, rr(7, 6, 50, 53, 7)), l(0xC9CDD4, 1.6f, rr(7, 6, 50, 53, 7)), f(0x4A4E57, "M14 13h11v11H14zM39 13h11v11H39zM29 13h4v4h-4zM30 20h5v4h-5z"), f(0xF7F7F9, "M17 16h5v5h-5zM42 16h5v5h-5z")),
    // Bawaan: koin perak, dipakai "Lainnya" dan kunci yang tidak dikenal.
    "more" to Character64(32f, 29f, 19f,
        f(0x8D939B, ov(32, 32, 28)), f(0xE4E7EB, ov(32, 32, 26)), l(0xA9AFB7, 1.4f, ov(32, 32, 21.5))),
)

/** Karakter [key] berukuran [side]×[side] mulai dari titik nol; dipakai Tupi untuk memegang benda. */
internal fun DrawScope.drawKey(key: String, side: Float, mood: Mood) =
    drawCharacter(characters[key] ?: characters.getValue("more"), mood, side)

/** Kunci ikon yang punya karakter sendiri. */
internal val characterKeys: Set<String> get() = characters.keys

/** Menggambar karakter [key] memenuhi kanvas persegi. */
private fun DrawScope.drawCharacter(c: Character64, mood: Mood, side: Float = size.minDimension) {
    scale(side / VIEW, Offset.Zero) {
        c.shapes.forEach { s ->
            if (s.stroke > 0f) drawPath(s.path, s.color, style = Stroke(s.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            else drawPath(s.path, s.color)
        }
        drawFamilyFace(mood, c.x, c.y, c.s, FaceInk, CheekCoral)
    }
}

/** Wajah bersama seluruh keluarga. [open] 0..1 = kelopak mata, [look] = arah lirikan (-1..1). */
internal fun DrawScope.drawFamilyFace(
    mood: Mood,
    x: Float,
    y: Float,
    s: Float,
    ink: Color,
    cheek: Color,
    open: Float = 1f,
    look: Offset = Offset.Zero,
) {
    if (mood == Mood.HAPPY || mood == Mood.WOW) {
        listOf(-1f, 1f).forEach { k -> drawOval(cheek, Offset(x + k * 0.66f * s - 0.13f * s, y + 0.145f * s), Size(0.26f * s, 0.15f * s)) }
    }
    val line = Stroke(0.1f * s, cap = StrokeCap.Round)
    listOf(-1f, 1f).forEach { k ->
        val ex = x + k * 0.4f * s
        when (mood) {
            Mood.SLEEPY, Mood.HIDDEN -> drawArc(ink, 20f, 140f, false, Offset(ex - 0.16f * s, y - 0.12f * s), Size(0.32f * s, 0.24f * s), style = line)
            Mood.WOW -> drawArc(ink, 200f, 140f, false, Offset(ex - 0.16f * s, y - 0.1f * s), Size(0.32f * s, 0.28f * s), style = line)
            else -> {
                val h = 0.32f * s * open.coerceAtLeast(0.08f)
                val cx = ex + look.x * 0.07f * s
                val cy = y + look.y * 0.06f * s
                drawOval(ink, Offset(cx - 0.11f * s, cy - h / 2), Size(0.22f * s, h))
                if (open > 0.5f) drawCircle(Color.White, 0.045f * s, Offset(cx + 0.035f * s, cy - h * 0.19f))
                if (mood == Mood.WORRIED || mood == Mood.SAD) {
                    val tilt = if (mood == Mood.SAD) 0.08f else 0.03f
                    drawLine(ink, Offset(ex - k * 0.14f * s, y - (0.3f + tilt) * s), Offset(ex + k * 0.12f * s, y - (0.3f - tilt) * s), 0.07f * s, StrokeCap.Round)
                }
            }
        }
    }
    when (mood) {
        Mood.HAPPY -> drawArc(ink, 15f, 150f, false, Offset(x - 0.21f * s, y + 0.1f * s), Size(0.42f * s, 0.3f * s), style = line)
        Mood.CALM, Mood.HIDDEN -> drawArc(ink, 30f, 120f, false, Offset(x - 0.16f * s, y + 0.2f * s), Size(0.32f * s, 0.18f * s), style = line)
        Mood.SLEEPY -> drawCircle(ink, 0.07f * s, Offset(x, y + 0.36f * s), style = Stroke(0.07f * s))
        Mood.WORRIED, Mood.SAD -> drawArc(ink, 205f, 130f, false, Offset(x - 0.2f * s, y + 0.3f * s), Size(0.4f * s, 0.26f * s), style = line)
        Mood.WOW -> drawArc(ink, 0f, 180f, true, Offset(x - 0.22f * s, y - 0.06f * s), Size(0.44f * s, 0.6f * s))
    }
}

/**
 * Ikon sebuah kategori, target, atau dompet. Ceria: karakter berwarna. Tenang: ikon garis dalam kotak lembut.
 * Karakter memantul sekali saat [mood] berubah menjadi WOW (baru dipilih atau target tercapai).
 */
@Composable
fun KeyBadge(key: String?, color: Color, size: Dp = 40.dp, mood: Mood = Mood.HAPPY, modifier: Modifier = Modifier) {
    if (!LocalCheerful.current) {
        IconBadge(AppIcons.get(key), color, size)
        return
    }
    val character = characters[key] ?: characters.getValue("more")
    val reduce = LocalReduceMotion.current
    val hop = remember { Animatable(0f) }
    val last = remember { arrayOf(mood) }
    LaunchedEffect(mood) {
        if (mood == Mood.WOW && last[0] != Mood.WOW && !reduce) {
            hop.snapTo(1f)
            hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
        last[0] = mood
    }
    Canvas(
        modifier.size(size).graphicsLayer {
            val k = 1f + 0.16f * hop.value
            scaleX = k
            scaleY = k
            translationY = -hop.value * this.size.height * 0.10f
        },
    ) { drawCharacter(character, mood) }
}

/** Ekspresi target tabungan: masih tidur saat baru mulai, makin senang saat mendekati tujuan. */
fun goalMood(ratio: Float): Mood = when {
    ratio < 0.05f -> Mood.SLEEPY
    ratio < 0.4f -> Mood.CALM
    ratio < 0.8f -> Mood.HAPPY
    else -> Mood.WOW
}
