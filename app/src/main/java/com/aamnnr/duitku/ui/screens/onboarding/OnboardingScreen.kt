package com.aamnnr.duitku.ui.screens.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.repository.AppMood
import com.aamnnr.duitku.data.repository.Flags
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.LocalReduceMotion
import com.aamnnr.duitku.ui.components.Reveal
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.Tupi
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.formatThousands
import com.aamnnr.duitku.ui.parseAmount
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.OnHero
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class Starter(val name: String, val icon: String, val color: Long)

private val starters = listOf(
    Starter("Rekening bank", "bank", 0xFF12355B), Starter("E-wallet", "phone", 0xFF4F7F7A), Starter("Tunai", "payments", 0xFF3F7D58),
)
private const val STEPS = 5

/** Perkenalan untuk pemasangan baru: suasana, dompet, dan tanggal gajian. Semuanya bisa dilewati. */
@Composable
fun OnboardingScreen(container: AppContainer, mood: AppMood) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    // Pilihan dompet dan saldo awal, disimpan sebagai teks: null = tidak dipilih.
    var bank by rememberSaveable { mutableStateOf<String?>(null) }
    var ewallet by rememberSaveable { mutableStateOf<String?>(null) }
    var cash by rememberSaveable { mutableStateOf<String?>(null) }
    var payday by rememberSaveable { mutableIntStateOf(1) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val reduce = LocalReduceMotion.current
    StatusBarIcons(lightIcons = false)
    BackHandler(step > 0) { step-- }

    // Selesai maupun Lewati tetap menyimpan yang sudah diisi.
    val finish: () -> Unit = {
        if (!busy) {
            busy = true
            scope.launch {
                saveWallets(container, listOf(bank, ewallet, cash))
                if (payday > 1) container.settings.setPayCycle(PayCycle(payday))
                container.settings.setText(Flags.ONBOARDED, "1")
            }
        }
    }

    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding().imePadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp).height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(STEPS) { i ->
                    val w by animateDpAsState(if (i == step) 24.dp else 8.dp, softSpring(), label = "step")
                    Box(Modifier.width(w).height(8.dp).clip(CircleShape).background(OnHero.copy(alpha = if (i <= step) 1f else 0.25f)))
                }
            }
            if (step < STEPS - 1) TextButton(finish, enabled = !busy) { Text("Lewati", color = OnHero) }
        }
        Tupi(
            when (step) { 0 -> TupiAct.GREET; 1 -> TupiAct.HAPPY; 4 -> TupiAct.CHEER; else -> TupiAct.IDLE },
            size = if (step == 0 || step == 4) 240.dp else 150.dp,
            hold = when (step) { 2 -> "wallet"; 3 -> "work"; else -> null },
        )
        AnimatedContent(
            step,
            modifier = Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(MaterialTheme.colorScheme.background),
            transitionSpec = {
                val d = if (targetState > initialState) 1 else -1
                if (reduce) fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                else (fadeIn(tween(220)) + slideInHorizontally(tween(300)) { d * it / 6 }) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(tween(220)) { -d * it / 8 })
            },
            label = "onboarding",
        ) { s ->
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (s) {
                    0 -> Head("Halo, aku Tupi", "Aku bantu mencatat uangmu. Semua data disimpan di HP ini, tanpa akun.")
                    1 -> {
                        Head("Mau suasana seperti apa?", "Bisa diganti kapan saja di Pengaturan.")
                        Choice("Ceria", "Berwarna, ada perayaan kecil", "star", mood == AppMood.CHEERFUL) { scope.launch { container.settings.setAppMood(AppMood.CHEERFUL) } }
                        Choice("Tenang", "Netral, tanpa perayaan", "spa", mood == AppMood.CALM) { scope.launch { container.settings.setAppMood(AppMood.CALM) } }
                    }
                    2 -> {
                        Head("Uangmu ada di mana?", "Pilih yang kamu pakai. Saldonya boleh dikosongkan dulu.")
                        WalletChoice(starters[0], bank) { bank = it }
                        WalletChoice(starters[1], ewallet) { ewallet = it }
                        WalletChoice(starters[2], cash) { cash = it }
                    }
                    3 -> {
                        Head("Gajian tanggal berapa?", "Periode bulananmu dimulai tanggal $payday. Bisa diubah nanti.")
                        (1..28).chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                week.forEach { d ->
                                    val sel = d == payday
                                    Box(
                                        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .selectable(sel, role = Role.RadioButton) { payday = d },
                                        contentAlignment = Alignment.Center,
                                    ) { Text("$d", color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface) }
                                }
                            }
                        }
                    }
                    else -> Head("Siap dipakai", "Coba catat satu pengeluaran hari ini. Cukup tiga ketukan.")
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).navigationBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            if (step > 0) TextButton({ step-- }, enabled = !busy) { Text("Kembali") }
            Button({ if (step < STEPS - 1) step++ else finish() }, Modifier.weight(1f).heightIn(min = 52.dp), enabled = !busy, shape = RoundedCornerShape(14.dp)) {
                Text(
                    when {
                        step == STEPS - 1 -> "Mulai"
                        step == 2 && listOf(bank, ewallet, cash).all { it == null } -> "Lanjut, isi nanti juga bisa"
                        else -> "Lanjut"
                    },
                )
            }
        }
    }
}

/** Dompet pertama yang dipilih menggantikan "Dompet Utama" bawaan; sisanya dibuat baru. */
internal suspend fun saveWallets(c: AppContainer, picked: List<String?>) {
    val pid = c.profiles.activeProfileId.first()
    var main = c.wallets.observeWithBalance(pid).first().firstOrNull()?.id
    picked.forEachIndexed { i, text ->
        if (text == null) return@forEachIndexed
        val s = starters[i]
        val balance = parseAmount(text)
        val id = main
        c.wallets.save(pid, id, s.name, s.icon, s.color, balance)
        if (id != null) c.wallets.adjustBalance(id, balance, "Saldo awal")
        main = null
    }
}

@Composable
private fun Head(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
        modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
private fun Modifier.choice(selected: Boolean): Modifier {
    val shape = RoundedCornerShape(16.dp)
    return fillMaxWidth().clip(shape)
        .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
        .border(1.5.dp, if (selected) MaterialTheme.colorScheme.primary else androidx.compose.ui.graphics.Color.Transparent, shape)
}

@Composable
private fun ChoiceRow(title: String, body: String?, icon: String, selected: Boolean) {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        KeyBadge(icon, MaterialTheme.colorScheme.primary, 44.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            body?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (selected) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun Choice(title: String, body: String, icon: String, selected: Boolean, onPick: () -> Unit) =
    Box(Modifier.choice(selected).selectable(selected, role = Role.RadioButton, onClick = onPick)) { ChoiceRow(title, body, icon, selected) }

@Composable
private fun WalletChoice(s: Starter, amount: String?, onChange: (String?) -> Unit) {
    Column(Modifier.choice(amount != null)) {
        Box(Modifier.toggleable(amount != null, role = Role.Checkbox) { onChange(if (it) "" else null) }) { ChoiceRow(s.name, null, s.icon, amount != null) }
        Reveal(amount != null) {
            OutlinedTextField(
                amount.orEmpty(), { v -> onChange(parseAmount(v).takeIf { it > 0 }?.let(::formatThousands).orEmpty()) },
                label = { Text("Saldo sekarang") }, prefix = { Text("Rp ") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            )
        }
    }
}
