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

// Keluarga karakter: benda sehari-hari dengan warna dan lengkung yang sama, tanpa wajah. Hanya Tupi yang berwajah. Digambar di kanvas 64×64 tanpa aset gambar.
// Kuncinya sama dengan AppIcons, jadi kategori, target, dan dompet yang sudah ada langsung punya karakter.

private const val VIEW = 64f

/** Satu bentuk: isi pejal, atau garis bila [stroke] > 0. */
private class Shape64(argb: Long, data: String, val stroke: Float = 0f) {
    val color = Color(argb)
    val path: Path by lazy(LazyThreadSafetyMode.NONE) { PathParser().parsePathString(data).toPath() }
}

private class Character64(vararg val shapes: Shape64)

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
    "bell" to Character64(
        f(0xC98A2B, ov(32, 51, 8, 7)), f(0xF6C667, "M32 5a5 5 0 0 1 5 5c9 3 12 11 12 20c0 8 3 11 6 15a3 3 0 0 1 -2 4H11a3 3 0 0 1 -2 -4c3 -4 6 -7 6 -15c0 -9 3 -17 12 -20a5 5 0 0 1 5 -5z")),
    "clock" to Character64(
        f(0xC9604B, ov(13, 13, 8)), f(0xC9604B, ov(51, 13, 8)), l(0xC9604B, 5f, "M17 53l-5 6M47 53l5 6"), f(0xEE8D78, ov(32, 35, 25)), f(0xFFF7F2, ov(32, 35, 19)), l(0xC9604B, 2.4f, "M32 18v5"),
        l(0x4A4E57, 3f, "M32 25v11l8 5")),
    "calendar" to Character64(
        f(0xF7F7F9, rr(8, 11, 48, 46, 8)), l(0xC9CDD4, 1.6f, rr(8, 11, 48, 46, 8)), f(0xE0705F, "M8 25v-6a8 8 0 0 1 8 -8h32a8 8 0 0 1 8 8v6z"), l(0x4A4E57, 3.4f, "M20 6v10M44 6v10"),
        f(0x8D939B, "M17 32h6v6h-6zM29 32h6v6h-6zM17 43h6v6h-6zM29 43h6v6h-6z"), f(0xE0705F, "M41 32h6v6h-6z")),
    "moon" to Character64(
        f(0xF6C667, "M38 5A28 28 0 1 0 59 41A23 23 0 0 1 38 5z"), f(0xFBE3A8, ov(50, 15, 3.5f)), f(0xFBE3A8, ov(57, 27, 2.2f))),
    "eye" to Character64(
        l(0x3F79A6, 3f, "M13 13l5 7M32 7v8M51 13l-5 7"), f(0xF7F7F9, "M3 35q29 -36 58 0q-29 36 -58 0z"), l(0x3F79A6, 2.6f, "M3 35q29 -36 58 0q-29 36 -58 0z"),
        f(0x3F79A6, ov(32, 35, 11)), f(0x1C2B3A, ov(32, 35, 5.5f)), f(0xF7F7F9, ov(35.5f, 31.5f, 2.2f))),
    "calculator" to Character64(
        f(0x4F7F9F, rr(11, 4, 42, 56, 8)), f(0xDDF3E4, rr(16, 9, 32, 20, 4)), f(0xF7F7F9, "M17 34h8v7h-8zM28 34h8v7h-8zM17 46h8v7h-8zM28 46h8v7h-8z"), f(0xF6C667, "M39 34h8v19h-8z"),
        l(0x6FB98F, 3f, "M34 22h9")),
    "transfer" to Character64(
        f(0x5E9BC9, rr(5, 5, 54, 54, 16)), l(0xF7F7F9, 4f, "M15 17h32M41 11l6 6l-6 6M49 49H17M23 43l-6 6l6 6")),
    "chat" to Character64(
        f(0x9A86CF, "M13 7h38a8 8 0 0 1 8 8v25a8 8 0 0 1 -8 8H31L18 59V48h-5a8 8 0 0 1 -8 -8V15a8 8 0 0 1 8 -8z"),
        f(0xF7F7F9, ov(20, 28, 3.6f)), f(0xF7F7F9, ov(32, 28, 3.6f)), f(0xF7F7F9, ov(44, 28, 3.6f))),
    "tag" to Character64(
        f(0xE58B6B, "M33 6h19a6 6 0 0 1 6 6v19a6 6 0 0 1 -2 4L34 57a6 6 0 0 1 -8 0L7 38a6 6 0 0 1 0 -8L29 8a6 6 0 0 1 4 -2z"), f(0xFFF7F2, ov(47, 17, 4.5f)),
        l(0xFFF7F2, 3f, "M22 34l10 10M29 28l8 8")),
    "cloud" to Character64(
        f(0x8FC6E8, "M17 53a14 14 0 0 1 -2 -28a18 18 0 0 1 34 -3a15.5 15.5 0 0 1 -1 31z")),
    "shield" to Character64(
        f(0x3F8A5F, "M32 4l23 8v18c0 15 -10 25 -23 30c-13 -5 -23 -15 -23 -30V12z"), f(0x6FB98F, "M32 9l18 6.300v15c0 12 -8 20 -18 24.500c-10 -4.500 -18 -12.500 -18 -24.500v-15z"),
        l(0xF7F7F9, 4.4f, "M23 30l6.5 7L42 23")),
    "gauge" to Character64(
        f(0xF2B36B, "M5 42a27 27 0 0 1 54 0v6a6 6 0 0 1 -6 6H11a6 6 0 0 1 -6 -6z"), l(0xFFF7F2, 3f, "M13 38l-3 -1M19 26l-3 -3M32 21v-4M51 38l3 -1"), l(0xB0524A, 3.6f, "M34 31l12 -10")),
    "file" to Character64(
        f(0xF7F7F9, "M17 4h20l15 15v35a6 6 0 0 1 -6 6H17a6 6 0 0 1 -6 -6V10a6 6 0 0 1 6 -6z"), l(0xC9CDD4, 1.6f, "M17 4h20l15 15v35a6 6 0 0 1 -6 6H17a6 6 0 0 1 -6 -6V10a6 6 0 0 1 6 -6z"), f(0xE0705F, "M37 4l15 15H41a4 4 0 0 1 -4 -4z"), l(0xC9CDD4, 2.4f, "M19 53h24"),
        l(0xC9CDD4, 2.6f, "M19 28h12M19 36h24M19 44h24")),
    "toggle" to Character64(
        f(0x6FB98F, rr(3, 15, 58, 34, 17)), f(0xF7F7F9, ov(43, 32, 14))),
    "mic" to Character64(
        l(0x3F79A6, 3.4f, "M14 30q0 18 18 18t18 -18M32 48v10M22 59h20"), f(0x5E9BC9, "M20 16a12 12 0 0 1 24 0v14a12 12 0 0 1 -24 0z"),
        l(0x3F79A6, 2.4f, "M26 18h6M26 24h6M26 30h6")),
    "menu" to Character64(
        f(0x5E9BC9, rr(6, 6, 52, 52, 14)), f(0xF6C667, rr(11, 11, 9, 9, 3)), f(0xE8735A, rr(44, 11, 9, 9, 3)),
        f(0x79AE52, rr(11, 44, 9, 9, 3)), f(0xF3E3D3, rr(44, 44, 9, 9, 3)),
        f(0xF7F7F9, rr(27, 27, 10, 10, 3))),
    "pie" to Character64(
        f(0x5B7FC0, "M29 11v24h24a24 24 0 1 1 -24 -24z"), f(0xF6C667, "M35 5a24 24 0 0 1 24 24H35z")),
    "lock" to Character64(
        l(0x8D939B, 5f, "M20 28v-8a12 12 0 0 1 24 0v8"), f(0xE5A85B, "M16 26h32q6 0 6 6v20q0 6 -6 6H16q-6 0 -6 -6V32q0 -6 6 -6z"),
        f(0x7B5233, "M32 36a4.5 4.5 0 0 1 2.4 8.3V50h-4.8v-5.7A4.5 4.5 0 0 1 32 36z")),
    "restaurant" to Character64(
        l(0xC9B8A6, 2.6f, "M22 17q-4 -5 0 -9M32 15q-4 -5 0 -9M42 17q-4 -5 0 -9"),
        f(0xF6C667, "M10 28q4 -10 11 -6 5 -7 11 -1 7 -6 11 1 8 -3 11 6z"),
        f(0xE8735A, "M5 27h54q0 27 -20 30H25Q5 54 5 27z"), f(0xF29580, "M5 27h54q0 4 -0.7 7H5.7Q5 31 5 27z")),
    "cafe" to Character64(
        f(0xF1E4D4, "M15 18h34l-4 37q-0.5 4 -5 4H24q-4.5 0 -5 -4z"), f(0xC08A5F, "M16.6 32h30.8L45.4 50H18.6z"),
        l(0x6B4630, 3f, "M36 9l3 -6"), f(0x6B4630, "M12 12q0 -3 3 -3h34q3 0 3 3v7H12z"),
        f(0xF1E4D4, ov(32, 41, 5.5f, 6.5f)), l(0xC08A5F, 1.8f, "M33 35.5q-3 5.5 -1 11")),
    "grocery" to Character64(
        f(0x79AE52, "M15 26q-5 -13 6 -15 3 -7 9 -1 6 1 4 16z"), f(0xE8735A, ov(42, 21, 9)), l(0x6D9A48, 2.4f, "M42 13q1 -4 5 -5"),
        f(0xE5A85B, "M5 26h54l-5 27q-1 5 -6 5H16q-5 0 -6 -5z"), f(0xD18F3F, "M4 24h56v7H4z"),
        l(0xD18F3F, 2.4f, "M21 37v14M32 37v14M43 37v14")),
    "shopping_cart" to Character64(
        l(0x8A5B2B, 3.4f, "M22 22V16q0 -9 10 -9t10 9v6"),
        f(0xE5A85B, "M11 19h42l4 34q0.5 5 -5 5H12q-5.500 0 -5 -5z"), f(0xD18F3F, "M11 19h42l1 8H10z")),
    "clothes" to Character64(
        f(0x5E9BC9, "M22 8q10 8 20 0l17 11 -8 13 -6 -3v26q0 3 -3 3H22q-3 0 -3 -3V29l-6 3L5 19z"), l(0x3F79A6, 2.6f, "M22 8q10 11 20 0"),
        f(0x3F79A6, rr(35, 28, 8, 9, 2))),
    "car" to Character64(
        f(0x4C86C6, "M6 38Q6 9 33 9t26 28v9q0 5 -5 5H12q-6 0 -6 -6z"), f(0xF7F7F9, "M28 9.2h9L38 22h-10z"),
        f(0xF3E3D3, "M13 27q19 -7 39 0 3 1 3 5v7q0 5 -5 5H15q-5 0 -5 -5v-7q0 -4 3 -5z"), f(0x2F5F98, "M12 51h42q-3 6 -9 6H21q-7 0 -9 -6z"),
        f(0x2C4A6B, "M14 31q18 -6 36 0v6q0 4 -4 4H18q-4 0 -4 -4z"), l(0x8DB9DA, 2.4f, "M20 33q5 -1.5 9 -1.8")),
    "fuel" to Character64(
        l(0x8E3B2E, 3f, "M47 20l7 6v22q0 5 -4 5t-4 -5V38"), f(0xD9604C, rr(9, 6, 38, 52, 6)), f(0xF3E9E2, rr(15, 12, 26, 13, 3)), f(0x8E3B2E, rr(5, 54, 46, 5, 2.5)),
        f(0xF3E9E2, "M28 33q8 9 8 13a8 8 0 0 1 -16 0q0 -4 8 -13z")),
    "flight" to Character64(
        l(0x2C6A78, 3.6f, "M23 16v-6q0 -4 4 -4h10q4 0 4 4v6"), f(0x2C4A52, ov(16, 58.5, 3)), f(0x2C4A52, ov(48, 58.5, 3)),
        f(0x4FA3B3, rr(6, 15, 52, 41, 8)), f(0x3A8493, "M14 15h5v41h-5zM45 15h5v41h-5z")),
    "receipt" to Character64(
        f(0xE4DDC8, "M11 9q0 -5 5 -5h32q5 0 5 5v52l-7 -5 -7 5 -7 -5 -7 5 -7 -5 -7 5z"), f(0xFDFBF4, "M13 9q0 -3 3 -3h32q3 0 3 3v48l-5 -4 -7 5 -7 -5 -7 5 -7 -5 -5 4z"),
        l(0xE9A63A, 3f, "M21 15h22M21 22h13"), l(0xCFC8B4, 2f, "M21 48h22"),
        l(0xCFC8B4, 2f, "M21 30h22M21 36h22M21 42h14")),
    "home" to Character64(
        f(0x8A5B2B, "M43 9h7v13h-7z"), f(0xF4E2C6, "M10 28h44v26q0 4 -4 4H14q-4 0 -4 -4z"),
        f(0xC4563F, "M29.5 7.5q2.5 -2 5 0L60 27q3 4 -2 5H6q-5 -1 -2 -5z"),
        f(0x8A5B2B, rr(18, 38, 10, 20, 2)), f(0x8FC6E8, rr(35, 38, 11, 10, 2)), f(0xF6C667, ov(25, 49, 1.4f))),
    "wifi" to Character64(
        l(0x3F79A6, 3.4f, "M15 32V12M49 32V12"), l(0x8DB9DA, 3f, "M25 20q7 -6 14 0M21 13q11 -9 22 0"),
        f(0x5E9BC9, rr(5, 30, 54, 25, 8)), f(0x3F79A6, "M13 55h9v4h-9zM42 55h9v4h-9z"),
        f(0xB9E769, ov(15, 43, 2.8f)), f(0xF7F7F9, ov(24, 43, 2.8f)), l(0x3F79A6, 2.6f, "M37 43h12")),
    "bolt" to Character64(
        f(0xF6C667, "M32 4c13 0 21 9 21 20 0 8 -5 12 -9 18H20c-4 -6 -9 -10 -9 -18C11 13 19 4 32 4z"),
        f(0x8D939B, rr(21, 43, 22, 6, 3)), f(0x6F757D, rr(23, 49, 18, 6, 3)), f(0x565B62, "M27 55h10q-1 5 -5 5t-5 -5z"),
        l(0xB57A1E, 2.6f, "M26 25l4 5 2 -5 2 5 4 -5M30 30v11M34 30v11"), l(0xFBE9B8, 2.6f, "M19 20q2 -7 8 -9")),
    "health" to Character64(
        f(0xF4F4F6, "M20 16h12v32H20a16 16 0 0 1 0 -32z"), f(0xDE6C83, "M32 16h12a16 16 0 0 1 0 32H32z"),
        l(0xD6D7DC, 1.4f, "M32 17H20a15 15 0 0 0 0 30h12"),
        l(0xF3A5B5, 2.4f, "M37 21h8q6 1 8 7")),
    "fitness" to Character64(
        l(0x3E434C, 6f, "M21 27q-5 -19 11 -19t11 19"), f(0x5C6470, "M32 21c14 0 23 9 23 20 0 9 -5 17 -9 17H18c-4 0 -9 -8 -9 -17 0 -11 9 -20 23 -20z"),
        l(0x9AA3AF, 3.4f, "M20 38q1 -6 6 -8"), f(0x3E434C, rr(24, 46, 16, 5, 2))),
    "spa" to Character64(
        f(0x9A6BA8, "M27 5h13q5 0 5 5h-10v7h-8z"), f(0xB78BC4, rr(20, 15, 24, 8, 3)), f(0xD9B7E2, rr(12, 21, 40, 38, 10)), f(0xF5EAF8, rr(17, 29, 30, 23, 6)),
        f(0xB78BC4, "M32 34q8 9 0 15q-8 -6 0 -15z")),
    "movie" to Character64(
        f(0x8C79C4, "M5 18q0 -4 4 -4h46q4 0 4 4v8a6 6 0 0 0 0 12v8q0 4 -4 4H9q-4 0 -4 -4v-8a6 6 0 0 0 0 -12z"),
        l(0x6D5AA6, 2.4f, "M47 18v3M47 26v3M47 34v3M47 42v3"),
        f(0xF6C667, "M25 21l3.3 6.7 7.400 1 -5.400 5.200 1.300 7.300 -6.600 -3.500 -6.600 3.500 1.300 -7.300 -5.400 -5.200 7.400 -1z")),
    "game" to Character64(
        f(0x5C62B5, "M19 15h26c10 0 16 14 16 27 0 11 -9 11 -14 3l-2 -3H19l-2 3C12 53 3 53 3 42 3 29 9 15 19 15z"),
        l(0xDDE0F7, 3f, "M14 24v8M10 28h8"), f(0xF6C667, ov(48, 24.500, 2.6)), f(0xF29580, ov(52.5, 31, 2.6)),
        f(0xDDE0F7, rr(27, 26, 10, 3.5f, 1.7f))),
    "school" to Character64(
        f(0xF4EFE2, rr(12, 48, 43, 9, 3)), f(0x3F8F7B, "M17 5h33q5 0 5 5v40H17q-5 0 -5 5V10q0 -5 5 -5z"), f(0x2F7262, "M17 5h3v45h-3q-5 0 -5 5V10q0 -5 5 -5z"),
        f(0x2F7262, "M12 55q0 -5 5 -5h38v3H18q-3 0 -3 2.500t3 2.500h37v2H17q-5 0 -5 -5z"),
        f(0xF4EFE2, rr(25, 14, 22, 14, 2)), l(0x2F7262, 2.2f, "M30 19h12M30 23.500h8")),
    "child" to Character64(
        f(0xF2B7A8, "M27 12q0 -9 5 -9t5 9z"), f(0xE08E7C, rr(18, 12, 28, 9, 4)), f(0xF5F7FA, rr(15, 20, 34, 40, 10)), f(0xCFE3F2, "M15 32h34v18a10 10 0 0 1 -10 10H25a10 10 0 0 1 -10 -10z"),
        l(0xB4C3D1, 2f, "M43 27h6"),
        l(0x8DB9DA, 2f, "M21 38h7M21 44h5M21 50h7")),
    "pets" to Character64(
        f(0xE59A54, "M32 31c9 0 18 9 18 18 0 7 -5 9 -10 7.500 -5 -1.500 -11 -1.500 -16 0C19 58 14 56 14 49c0 -9 9 -18 18 -18z"),
        f(0xC97F3B, ov(12, 29, 5.5f, 7.5f)), f(0xC97F3B, ov(24, 16, 6, 8.5f)), f(0xC97F3B, ov(40, 16, 6, 8.5f)), f(0xC97F3B, ov(52, 29, 5.5f, 7.5f))),
    "gift" to Character64(
        l(0xF6C667, 3.4f, "M32 18q-14 1 -14 -7 1 -8 14 7 13 -15 14 -7 0 8 -14 7z"), f(0xD65F73, rr(9, 28, 46, 31, 5)), f(0xE67C8D, rr(5, 18, 54, 13, 4)), f(0xF6C667, "M28.500 18h7v13h-7z"),
        f(0xF6C667, "M28.500 31h7v28h-7z")),
    "charity" to Character64(
        f(0xE0667A, "M32 57C10 42 4 32 4 22 4 9 22 3 32 17 42 3 60 9 60 22c0 10 -6 20 -28 35z"),
        l(0xF3A5B5, 3.4f, "M13 24q0 -9 8 -11")),
    "payments" to Character64(
        f(0xCFE6B8, "M14 7h36v26H14z"), f(0x8DB865, ov(32, 17, 5.500)),
        f(0x79AE52, "M5 23q0 -3 3 -2l24 13 24 -13q3 -1 3 2v30q0 4 -4 4H9q-4 0 -4 -4z")),
    "work" to Character64(
        l(0x5E3F28, 3.6f, "M22 19v-5q0 -5 5 -5h10q5 0 5 5v5"), f(0x9A6A43, rr(5, 17, 54, 40, 7)), f(0x7B5233, "M5 24q0 -7 7 -7h40q7 0 7 7v3H5z"), f(0xF6C667, rr(28, 22, 8, 8, 2))),
    "star" to Character64(
        f(0xF5BE4B, "M28.500 5.500q3.500 -5 7 0l6.500 14 15 2q5.500 1 2 5.500L48.500 38l2.500 15q0.500 6 -5 3.500L32 49.500 18 56.500q-5.500 2.500 -5 -3.500l2.500 -15L5 27q-3.500 -4.500 2 -5.500l15 -2z")),
    "store" to Character64(
        f(0xF4E2C6, "M10 28h44v26q0 4 -4 4H14q-4 0 -4 -4z"), f(0xF7F7F9, "M10 8h44l6 18q0 7 -7 7t-7 -5q-1 5 -7 5t-7 -5q-1 5 -7 5t-7 -5q-1 5 -7 5t-7 -7z"),
        f(0xDB5F4C, "M10 8h9l-1 20q-1 5 -7 5t-7 -7zM28 8h8l3 20q-1 5 -7 5t-7 -5zM45 8h9l6 18q0 7 -7 7t-7 -5z"),
        f(0x8FC6E8, rr(15, 39, 15, 11, 2)), f(0x8A5B2B, rr(37, 38, 11, 20, 2))),
    "trending_up" to Character64(
        l(0x5B8F3C, 3.4f, "M32 36V20"), f(0x79AE52, "M32 24Q12 24 12 7q20 -1 20 17z"), f(0x96C46C, "M32 20Q33 4 52 5q0 17 -20 15z"),
        f(0xD6765A, "M14 38h36l-4 18q-1 3 -4 3H22q-3 0 -4 -3z"), f(0xB95C42, rr(10, 33, 44, 8, 3))),
    "inventory" to Character64(
        f(0xC99A62, "M8 24h48v29q0 4 -4 4H12q-4 0 -4 -4z"), f(0xDDB47F, "M14 9h36l8 15H6z"), f(0xF3E3C6, "M28 9h8l1 15v7H27v-7z"),
        l(0xA87B45, 2.6f, "M14 51h9M14 45h6")),
    "groups" to Character64(
        f(0xF5BE4B, ov(20, 22, 15)), l(0xD69A27, 2f, ov(20, 22, 11)), f(0xD7DADF, ov(38, 39, 21)), l(0x8D939B, 1.8f, ov(38, 39, 17.500))),
    "build" to Character64(
        l(0x4B5058, 4f, "M21 22v-6q0 -5 5 -5h12q5 0 5 5v6"), f(0xDB5F4C, rr(4, 21, 56, 36, 6)), f(0xB94636, "M4 27q0 -6 6 -6h44q6 0 6 6v3H4z"), f(0xF7F7F9, rr(27, 25, 10, 8, 2)),
        l(0xB94636, 2.6f, "M12 45h12M40 45h12")),
    "campaign" to Character64(
        l(0x3F79A6, 5f, "M18 40l5 15"), f(0xF7F7F9, "M8 24q0 -4 4 -4h8v22h-8q-4 0 -4 -4z"), f(0xEE8A5E, "M18 20L50 7q4 -1 4 3v42q0 4 -4 3L18 42z"), f(0xD26C40, ov(53, 31, 5, 24)),
        l(0xF9C3A5, 3f, "M27 25l14 -5")),
    "handyman" to Character64(
        f(0xB98452, rr(27, 26, 10, 34, 4)), f(0x7E8792, "M9 9q0 -3 3 -3h33q11 0 14 13 -8 -4 -14 -3v13q0 2 -3 2H12q-3 0 -3 -3z")),
    "handshake" to Character64(
        f(0xF4F1E6, rr(10, 4, 44, 56, 6)), l(0xD5CEB8, 2.4f, "M18 13h28M18 45h14M18 51h10"), f(0xDB5F4C, ov(43, 49, 6)), f(0xF29580, ov(43, 49, 3)),
        l(0xD5CEB8, 2.4f, "M18 21h28M18 29h28M18 37h16")),
    "savings" to Character64(
        f(0xB5573E, "M17 51l-4 8h10zM47 51l4 8H41z"), f(0xD6765A, "M32 11C49 11 60 21 60 36S49 57 32 57 4 51 4 36 15 11 32 11z"),
        l(0xF2C9A6, 3f, "M13 47q19 8 38 0"), f(0x7E3625, rr(23, 15, 18, 4, 2))),
    "bank" to Character64(
        f(0xE9EBEF, "M9 25h46v27H9z"), f(0xC4C9D1, "M11 25h6v27h-6zM47 25h6v27h-6z"), f(0x5E7FA6, "M29.500 5q2.500 -1.500 5 0L58 19q3 2 1 6H5q-2 -4 1 -6z"), f(0x47658A, rr(5, 51, 54, 7, 2.5)),
        f(0xC4C9D1, "M23 25h5v27h-5zM36 25h5v27h-5z"), f(0xF6C667, ov(32, 16, 3.5f))),
    "wallet" to Character64(
        f(0x8DB865, "M14 8h32v16H14z"), f(0x8A5B3B, rr(5, 16, 52, 41, 8)), f(0x6E4529, "M42 30h18q2 0 2 2v9q0 2 -2 2H42a6.500 6.500 0 0 1 0 -13z"), f(0xF6C667, ov(44, 36.500, 2.4))),
    "card" to Character64(
        f(0x4F7F9F, rr(4, 13, 56, 40, 7)), f(0x35607D, "M4 19h56v8H4z"), f(0xF6C667, rr(10, 43, 10, 5, 2)),
        l(0xC7DCEA, 2.6f, "M10 35h20"), f(0xE0705F, ov(45, 42, 5)), f(0xF6C667, ov(51, 42, 5))),
    "phone" to Character64(
        f(0x4A4E57, rr(14, 3, 36, 58, 8)), f(0xDDEBF5, rr(18, 9, 28, 42, 3)), f(0x8D939B, rr(27, 54, 10, 3, 1.5)),
        f(0x5E9BC9, rr(22, 14, 8, 8, 2)), f(0x79AE52, rr(34, 14, 8, 8, 2)), f(0xF6C667, rr(22, 26, 8, 8, 2)), f(0xE8735A, rr(34, 26, 8, 8, 2))),
    "qr" to Character64(
        f(0xF7F7F9, rr(7, 6, 50, 53, 7)), l(0xC9CDD4, 1.6f, rr(7, 6, 50, 53, 7)), f(0x4A4E57, "M14 13h11v11H14zM39 13h11v11H39zM29 13h4v4h-4zM30 20h5v4h-5z"), f(0xF7F7F9, "M17 16h5v5h-5zM42 16h5v5h-5z"),
        f(0x4A4E57, "M14 41h11v11H14zM29 29h5v5h-5zM39 30h5v5h-5zM30 40h5v5h-5zM38 41h5v5h-5zM46 47h4v5h-4zM31 48h4v4h-4z"), f(0xF7F7F9, "M17 44h5v5h-5z")),
    // Bawaan: koin perak, dipakai "Lainnya" dan kunci yang tidak dikenal.
    "more" to Character64(
        f(0x8D939B, ov(32, 32, 28)), f(0xE4E7EB, ov(32, 32, 26)), l(0xA9AFB7, 1.4f, ov(32, 32, 21.5)),
        l(0x7E858E, 3.6f, "M21 42V21h6.500a5.700 5.700 0 0 1 0 11.400H21M27.500 32.400L33.500 42M37.500 47V31.500M37.500 36.700a4.700 4.700 0 1 1 9.400 0a4.700 4.700 0 1 1 -9.400 0")),
)

/** Ikon [key] berukuran [side]×[side] mulai dari titik nol; dipakai Tupi untuk memegang benda. */
internal fun DrawScope.drawKey(key: String, side: Float = size.minDimension) {
    val shapes = (characters[key] ?: characters.getValue("more")).shapes
    scale(side / VIEW, Offset.Zero) {
        shapes.forEach { s ->
            if (s.stroke > 0f) drawPath(s.path, s.color, style = Stroke(s.stroke, cap = StrokeCap.Round, join = StrokeJoin.Round))
            else drawPath(s.path, s.color)
        }
    }
}

/** Kunci ikon yang punya karakter sendiri. */
internal val characterKeys: Set<String> get() = characters.keys

/**
 * Ikon sebuah kategori, target, atau dompet. Ceria: benda berwarna. Tenang: ikon garis dalam kotak lembut.
 * Ikonnya memantul sekali saat [selected] menjadi benar.
 */
@Composable
fun KeyBadge(key: String?, color: Color, size: Dp = 40.dp, selected: Boolean = false, modifier: Modifier = Modifier) {
    if (!LocalCheerful.current) {
        IconBadge(AppIcons.get(key), color, size)
        return
    }
    val reduce = LocalReduceMotion.current
    val hop = remember { Animatable(0f) }
    val last = remember { booleanArrayOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !last[0] && !reduce) {
            hop.snapTo(1f)
            hop.animateTo(0f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow))
        }
        last[0] = selected
    }
    Canvas(
        modifier.size(size).graphicsLayer {
            val k = 1f + 0.16f * hop.value
            scaleX = k
            scaleY = k
            translationY = -hop.value * this.size.height * 0.10f
        },
    ) { drawKey(key ?: "more") }
}
