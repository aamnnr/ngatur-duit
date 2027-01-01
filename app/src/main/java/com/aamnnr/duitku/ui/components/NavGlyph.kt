package com.aamnnr.duitku.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** Ikon tab dwiwarna di kanvas 24×24: [fill] terisi saat aktif, [line] selalu tampak. */
enum class NavGlyph(fill: String, line: String) {
    HOME(
        "M5 10.5L12 4.5l7 6V19a1.5 1.5 0 0 1 -1.5 1.5h-11A1.5 1.5 0 0 1 5 19z",
        "M3.5 11.5L12 4.5l8.5 7M5.5 10v9a1.5 1.5 0 0 0 1.5 1.5h10a1.5 1.5 0 0 0 1.5 -1.5v-9M10 20.5v-5h4v5",
    ),
    WALLET(
        "M3.5 8h17v10a2 2 0 0 1 -2 2h-13a2 2 0 0 1 -2 -2z",
        "M17 8V5.8a1.5 1.5 0 0 0 -1.9 -1.45L5 7.1A2 2 0 0 0 3.5 9v9a2 2 0 0 0 2 2h13a2 2 0 0 0 2 -2v-8a2 2 0 0 0 -2 -2H5M20.5 12H16a2 2 0 0 0 0 4h4.5",
    ),
    INSIGHT("M4.5 14h3v6h-3zM10.5 9h3v11h-3zM16.5 4h3v16h-3z", "M4.5 14h3v6h-3zM10.5 9h3v11h-3zM16.5 4h3v16h-3z"),
    PLAN("M6 4.5h12l-2.5 4.25L18 13H6z", "M6 21V4.5h12l-2.5 4.25L18 13H6"),
    ;

    internal val fill: Path = PathParser().parsePathString(fill).toPath()
    internal val line: Path = PathParser().parsePathString(line).toPath()
}

/** Garis berwarna [color]; isinya berwarna [fill] setebal [amount] (0 = tab tidak aktif). */
@Composable
fun NavIcon(glyph: NavGlyph, color: Color, fill: Color, amount: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(26.dp)) {
        scale(size.width / 24f, Offset.Zero) {
            drawPath(glyph.fill, fill.copy(alpha = fill.alpha * amount.coerceIn(0f, 1f)))
            drawPath(glyph.line, color, style = Stroke(1.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
