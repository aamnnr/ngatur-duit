package com.aamnnr.duitku.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.LocalCheerful

/** Ikon tab, digambar di kanvas 28×28. [faceX],[faceY] = tengah mata; [cutout] = detail yang tetap terlihat saat terisi. */
enum class NavGlyph(data: String, internal val faceX: Float, internal val faceY: Float, detail: String? = null, internal val cutout: Boolean = false) {
    HOME("M4 12.5L14 4l10 8.5V22a2 2 0 0 1 -2 2H6a2 2 0 0 1 -2 -2z", 14f, 15f),
    WALLET(
        "M4 10.5a2.5 2.5 0 0 1 2 -2.45L18.5 4.5A2 2 0 0 1 21 6.4V8.5h1a2.5 2.5 0 0 1 2.5 2.5v10.5a2.5 2.5 0 0 1 -2.5 2.500H6.500A2.5 2.5 0 0 1 4 21.5z",
        11f, 15f, "M25.5 13.5H21a2.7 2.7 0 0 0 0 5.4h4.5z", cutout = true,
    ),
    INSIGHT("M12.5 5.5V15.5H22.5A10 10 0 1 1 12.5 5.5z", 10.5f, 17f, "M16.5 3.5A8.5 8.5 0 0 1 24.5 11.5H16.5z"),
    PLAN("M6 25V5h16.5l-3 6 3 6H8.5v8z", 13.5f, 9.6f),
    ;

    internal val body: Path = PathParser().parsePathString(data).toPath()
    internal val extra: Path? = detail?.let { PathParser().parsePathString(it).toPath() }
}

/** Garis saat tidak aktif, terisi saat aktif. Di Ceria tab aktif juga berwajah dan melompat kecil. */
@Composable
fun NavIcon(glyph: NavGlyph, selected: Boolean, color: Color, surface: Color, modifier: Modifier = Modifier) {
    val cheerful = LocalCheerful.current
    val fill by animateFloatAsState(if (selected) 1f else 0f, if (cheerful) softSpring(damping = 0.45f) else softSpring(), label = "navFill")
    Canvas(
        modifier.size(26.dp).graphicsLayer {
            if (cheerful) {
                val k = 1f + 0.10f * fill
                scaleX = k
                scaleY = k
            }
        },
    ) {
        val a = fill.coerceIn(0f, 1f)
        scale(size.width / 28f, Offset.Zero) {
            val line = Stroke(1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            drawPath(glyph.body, color.copy(alpha = a))
            drawPath(glyph.body, color, style = line)
            glyph.extra?.let {
                drawPath(it, if (glyph.cutout) surface else color.copy(alpha = a))
                drawPath(it, color, style = line)
            }
            if (cheerful && a > 0f) {
                val ink = surface.copy(alpha = a)
                listOf(-3f, 3f).forEach { dx -> drawOval(ink, Offset(glyph.faceX + dx - 1.2f, glyph.faceY - 1.6f), Size(2.4f, 3.2f)) }
                drawArc(ink, 20f, 140f, false, Offset(glyph.faceX - 2.1f, glyph.faceY + 0.9f), Size(4.2f, 3.2f), style = Stroke(1.3f, cap = StrokeCap.Round))
            }
        }
    }
}
