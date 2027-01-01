package com.aamnnr.duitku.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.HeaderBg
import com.aamnnr.duitku.ui.theme.HeaderIsLight
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.OnHeader
import com.aamnnr.duitku.ui.theme.OnHeaderMuted
import kotlinx.coroutines.delay

/** Momen besar yang layak satu layar penuh: target tercapai atau utang lunas. */
data class BigMoment(val title: String, val subtitle: String, val rows: List<Pair<String, String>>, /** Kunci karakter. */ val icon: String)

internal data class SavedToast(val title: String, val subtitle: String, val id: Int)

/** Perayaan hidup di tingkat aplikasi, jadi tetap tampil saat form atau lembar yang memicunya menutup. */
class CelebrationController {
    private var count = 0
    internal var toast by mutableStateOf<SavedToast?>(null)
    internal var moment by mutableStateOf<BigMoment?>(null)

    /** Transaksi tersimpan: pemberitahuan kecil, Tupi menangkap koinnya. */
    fun saved(title: String, subtitle: String) { toast = SavedToast(title, subtitle, ++count) }

    /** Satu layar penuh. Hanya untuk hal yang jarang terjadi. */
    fun big(moment: BigMoment) { this.moment = moment }
}

val LocalCelebration = staticCompositionLocalOf { CelebrationController() }

private const val TOAST_MS = 1900L

/** Pemberitahuan kecil di atas layar. Tidak menghalangi sentuhan, dan tidak ada di Tenang. */
@Composable
fun CelebrationOverlay(controller: CelebrationController, modifier: Modifier = Modifier) {
    BigMomentScreen(controller)
    if (!LocalCheerful.current) return
    val reduce = LocalReduceMotion.current
    val now = controller.toast
    LaunchedEffect(now) { if (now != null) { delay(TOAST_MS); controller.toast = null } }
    val last = remember { arrayOfNulls<SavedToast>(1) }
    if (now != null) last[0] = now
    AnimatedVisibility(
        now != null,
        modifier = modifier,
        enter = if (reduce) fadeIn(tween(REDUCED_FADE_MS)) else slideInVertically(softSpring()) { -it } + fadeIn(tween(120)),
        exit = if (reduce) fadeOut(tween(REDUCED_FADE_MS)) else slideOutVertically(tween(220)) { -it } + fadeOut(tween(200)),
    ) {
        val t = last[0] ?: return@AnimatedVisibility
        val shape = RoundedCornerShape(20.dp)
        Row(
            Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 28.dp).fillMaxWidth()
                .shadow(10.dp, shape).background(MaterialTheme.colorScheme.surfaceContainerLowest, shape)
                .padding(start = 8.dp, end = 16.dp).semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.runtime.key(t.id) { Tupi(TupiAct.CATCH, size = 80.dp) }
            Spacer(Modifier.width(8.dp))
            Column {
                Text(t.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(t.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** posisi x (0..1), jeda, dan putaran tiap koin yang jatuh. */
private val coinRain = listOf(0.06f, 0.20f, 0.36f, 0.52f, 0.66f, 0.80f, 0.92f).mapIndexed { i, x -> Triple(x, (i % 4) * 0.1f, if (i % 2 == 0) -340f else 400f) }

@Composable
private fun BigMomentScreen(controller: CelebrationController) {
    val reduce = LocalReduceMotion.current
    val cheerful = LocalCheerful.current
    val now = controller.moment
    val last = remember { arrayOfNulls<BigMoment>(1) }
    if (now != null) last[0] = now
    AnimatedVisibility(
        now != null,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(220)),
    ) {
        val m = last[0] ?: return@AnimatedVisibility
        val close = { controller.moment = null }
        BackHandler(now != null, close)
        StatusBarIcons(lightIcons = !HeaderIsLight)
        Box(
            Modifier.fillMaxSize().background(HeaderBg)
                // Layar di belakangnya tidak boleh ikut tersentuh.
                .clickable(remember { MutableInteractionSource() }, null) {},
        ) {
            if (cheerful && !reduce) CoinRain()
            Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.height(40.dp))
                    Tupi(TupiAct.CHEER, size = 220.dp)
                    Spacer(Modifier.height(24.dp))
                    Text(m.title, style = MaterialTheme.typography.headlineSmall, color = OnHeader, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(m.subtitle, style = MaterialTheme.typography.bodyLarge, color = OnHeaderMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(24.dp))
                    Row(
                        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(20.dp)).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KeyBadge(m.icon, MaterialTheme.colorScheme.primary, 56.dp, Mood.WOW)
                        Spacer(Modifier.width(16.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            m.rows.forEach { (label, value) ->
                                Row {
                                    Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                                    Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Button(close, Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(14.dp)) { Text("Selesai") }
            }
        }
    }
}

/** Hujan koin sekali jalan, lalu berhenti. */
@Composable
private fun CoinRain() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2600, easing = LinearEasing)) }
    if (t.value >= 1f) return
    Canvas(Modifier.fillMaxSize()) {
        val side = 40.dp.toPx()
        coinRain.forEach { (x, wait, spin) ->
            val p = ((t.value - wait) / 0.6f).coerceIn(0f, 1f)
            if (p <= 0f || p >= 1f) return@forEach
            translate(x * size.width - side / 2, -side + (size.height + side * 2) * p * p) {
                rotate(spin * p, androidx.compose.ui.geometry.Offset(side / 2, side / 2)) { drawKey("more", side, Mood.HAPPY) }
            }
        }
    }
}
