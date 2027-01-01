package com.aamnnr.duitku.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.OnHeroMuted

/** Kerangka layar dengan kepala langit: judul, kalimat Tupi, lalu lembar isi yang melengkung di atasnya. */
@Composable
fun HeroScaffold(
    title: String,
    onBack: () -> Unit,
    act: TupiAct,
    headline: String,
    message: String,
    loop: Boolean = false,
    bottomBar: @Composable () -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    StatusBarIcons(lightIcons = false)
    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding().imePadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
            Text(title, style = MaterialTheme.typography.headlineSmall, color = OnHero)
        }
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(bottom = 16.dp)) {
                Text(headline, style = MaterialTheme.typography.titleMedium, color = OnHero)
                Text(message, style = MaterialTheme.typography.bodySmall, color = OnHeroMuted)
            }
            Spacer(Modifier.width(8.dp))
            Tupi(act, size = 124.dp, loop = loop)
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(MaterialTheme.colorScheme.background),
            content = content,
        )
        Box(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) { bottomBar() }
    }
}
