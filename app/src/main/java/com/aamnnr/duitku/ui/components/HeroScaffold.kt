package com.aamnnr.duitku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.OnHeroMuted

private val SheetCurve = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/** Langit dengan tepi lembar melengkung di bawahnya. Isinya digambar di depan tepi itu, jadi Tupi berdiri di atasnya. */
@Composable
fun Sky(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier.fillMaxWidth().background(HeroBg)) {
        if (LocalCheerful.current) {
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp).clip(SheetCurve).background(MaterialTheme.colorScheme.background))
        }
        Column(Modifier.fillMaxWidth(), content = content)
    }
}

/** Isi yang digulir lewat di belakang bilah status, bukan di bawah jam dan ikonnya. */
@Composable
fun SkyStatusBar() = Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(HeroBg))

/** Melebarkan satu baris daftar melewati jarak tepi [edge], supaya langit memenuhi lebar layar. */
fun Modifier.bleed(edge: Dp): Modifier = layout { m, c ->
    val extra = edge.roundToPx() * 2
    val p = m.measure(c.copy(minWidth = c.maxWidth + extra, maxWidth = c.maxWidth + extra))
    layout(c.maxWidth, p.height) { p.place(-extra / 2, 0) }
}

@Composable
fun SkyTitle(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = if (onBack == null) 20.dp else 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineSmall, color = OnHero, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Kepala langit untuk layar yang seluruh isinya ikut digulir: judul, angka utama, dan Tupi di tepi lembar. */
@Composable
fun SkyHeader(
    title: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    act: TupiAct = TupiAct.IDLE,
    hold: String? = null,
    size: Dp = 124.dp,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Sky(modifier) {
        if (title != null) {
            Spacer(Modifier.statusBarsPadding())
            SkyTitle(title, onBack, actions)
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f).align(Alignment.CenterVertically).padding(bottom = 20.dp), content = content)
            Tupi(act, size = size, hold = hold)
        }
    }
}

/** Kerangka layar dengan kepala langit yang diam: judul, kalimat Tupi, lalu lembar isi yang melengkung di atasnya. */
@Composable
fun HeroScaffold(
    title: String,
    onBack: () -> Unit,
    act: TupiAct,
    headline: String,
    message: String?,
    loop: Boolean = false,
    size: Dp = 124.dp,
    hold: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
    /** Kendali di bawah kalimat Tupi, misalnya pencarian. */
    controls: (@Composable ColumnScope.() -> Unit)? = null,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    StatusBarIcons(lightIcons = false)
    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding().imePadding()) {
        SkyTitle(title, onBack, actions)
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(bottom = 16.dp)) {
                Text(headline, style = MaterialTheme.typography.titleMedium, color = OnHero)
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = OnHeroMuted) }
            }
            Spacer(Modifier.width(8.dp))
            Tupi(act, size = size, loop = loop, hold = hold)
        }
        controls?.let { Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp), content = it) }
        Box(Modifier.weight(1f).fillMaxWidth().clip(SheetCurve).background(MaterialTheme.colorScheme.background), content = content)
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) { bottomBar() }
    }
}
