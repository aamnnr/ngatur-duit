package com.aamnnr.duitku.ui.screens.plan

import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import com.aamnnr.duitku.ui.theme.OnHeroMuted
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.components.ExpandArrow
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.SkyStatusBar
import com.aamnnr.duitku.ui.components.SkyHeader
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.revealExit
import com.aamnnr.duitku.ui.components.revealEnter
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.popIn
import com.aamnnr.duitku.ui.components.StaggerState
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.outlined.Close
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.cardSurface
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.formatThousands
import com.aamnnr.duitku.ui.parseAmount
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Lima kalkulator ringan untuk menyadarkan nilai uang dan waktu. Semua dihitung di HP. */
@Composable
fun RealityScreen(onBack: () -> Unit) {
    StatusBarIcons(lightIcons = false)
    var open by rememberSaveable { mutableStateOf("salary") }
    val stagger = rememberStagger()
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState())) {
            SkyHeader("Kalkulator realita", onBack = onBack, hold = "calculator") {
                Text("Hitung, lalu renungkan", style = MaterialTheme.typography.titleMedium, color = OnHero)
                Text("Hasilnya bisa dibagikan ke teman.", style = MaterialTheme.typography.bodySmall, color = OnHeroMuted)
            }
            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp).navigationBarsPadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Tool(stagger, "salary", open, { open = it }, "payments", "Realita gaji", "Berapa nilai satu detikmu?", Tone.MINT) { SalaryTool() }
                Tool(stagger, "age", open, { open = it }, "calendar", "Realita umur", "Berapa persen hidup sudah terpakai?", Tone.PEACH) { AgeTool() }
                Tool(stagger, "sleep", open, { open = it }, "moon", "Hutang tidur", "Kurang tidur juga ada bunganya", Tone.LAVENDER) { SleepTool() }
                Tool(stagger, "smoke", open, { open = it }, "health", "Biaya rokok", "Yang terbakar bukan cuma tembakau", Tone.LEMON) { SmokeTool() }
                Tool(stagger, "subs", open, { open = it }, "phone", "Jebakan langganan", "Kecil per bulan, besar per tahun", Tone.AQUA) { SubsTool() }
            }
        }
        SkyStatusBar()
    }
}

@Composable
private fun Tool(
    stagger: StaggerState,
    id: String,
    open: String,
    onOpen: (String) -> Unit,
    icon: String,
    title: String,
    subtitle: String,
    tone: Tone,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().staggerIn(stagger).cardSurface(tone = tone)) {
        Row(Modifier.fillMaxWidth().clickable { onOpen(if (open == id) "" else id) }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            KeyBadge(icon, MaterialTheme.colorScheme.onSurface, 48.dp, open == id)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ExpandArrow(open == id, title.lowercase())
        }
        AnimatedVisibility(open == id, enter = revealEnter(), exit = revealExit()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit, money: Boolean = false, modifier: Modifier = Modifier) {
    SoftField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter(Char::isDigit).take(13)
            onChange(if (money && digits.isNotEmpty()) formatThousands(digits.toLong()) else digits)
        },
        label = { Text(label) },
        prefix = if (money) ({ Text("Rp ") }) else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth(),
        fill = MaterialTheme.colorScheme.surfaceContainerLowest,
    )
}

/** Kotak hasil + tombol bagikan. */
@Composable
private fun Result(lines: List<String>, shareText: String) {
    val context = LocalContext.current
    Column(
        Modifier.popIn().fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        lines.forEachIndexed { i, l ->
            Text(l, style = if (i == 0) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                fontWeight = if (i == 0) FontWeight.SemiBold else FontWeight.Normal)
        }
        ActionButton(onClick = {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "$shareText\n\nDihitung pakai Duitku.")
            }
            context.startActivity(Intent.createChooser(send, "Bagikan hasil"))
        }) {
            Icon(Icons.Outlined.Share, null)
            Text("  Bagikan")
        }
    }
}

private fun num(s: String) = parseAmount(s)

@Composable
private fun SalaryTool() {
    var salary by rememberSaveable { mutableStateOf("") }
    var hours by rememberSaveable { mutableStateOf("8") }
    var days by rememberSaveable { mutableStateOf("22") }
    var item by rememberSaveable { mutableStateOf("25.000") }
    NumberField("Gaji per bulan", salary, { salary = it }, money = true)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField("Jam kerja/hari", hours, { hours = it }, modifier = Modifier.weight(1f))
        NumberField("Hari kerja/bulan", days, { days = it }, modifier = Modifier.weight(1f))
    }
    NumberField("Harga barang yang diincar", item, { item = it }, money = true)
    val totalSeconds = num(hours) * num(days) * 3600
    if (num(salary) > 0 && totalSeconds > 0) {
        val perSecond = num(salary).toDouble() / totalSeconds
        val perHour = perSecond * 3600
        val itemMinutes = if (perSecond > 0) num(item) / perSecond / 60 else 0.0
        Result(
            listOf(
                "Rp ${"%,.2f".format(perSecond).replace(',', '#').replace('.', ',').replace('#', '.')} per detik",
                "${formatRupiah(perHour.toLong())} per jam · ${formatRupiah((perHour / 60).toLong())} per menit",
                "Barang ${formatRupiah(num(item))} = ${itemMinutes.toLong()} menit kerja kamu",
            ),
            "Gajiku setara ${formatRupiah(perHour.toLong())} per jam. Barang ${formatRupiah(num(item))} = ${itemMinutes.toLong()} menit kerja.",
        )
    }
}

@Composable
private fun AgeTool() {
    var birthYear by rememberSaveable { mutableStateOf("") }
    var expectancy by rememberSaveable { mutableStateOf("72") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField("Tahun lahir", birthYear, { birthYear = it.take(4) }, modifier = Modifier.weight(1f))
        NumberField("Harapan hidup (tahun)", expectancy, { expectancy = it.take(3) }, modifier = Modifier.weight(1f))
    }
    val year = num(birthYear).toInt()
    val exp = num(expectancy).toInt()
    if (year in 1900..LocalDate.now().year && exp > 0) {
        val birth = LocalDate.of(year, 1, 1)
        val end = birth.plusYears(exp.toLong())
        val lived = ChronoUnit.DAYS.between(birth, LocalDate.now())
        val total = ChronoUnit.DAYS.between(birth, end).coerceAtLeast(1)
        val pct = (lived * 100.0 / total).coerceIn(0.0, 100.0)
        val weekendsLeft = (ChronoUnit.WEEKS.between(LocalDate.now(), end)).coerceAtLeast(0)
        Result(
            listOf(
                "${"%.1f".format(pct).replace('.', ',')}% hidup sudah terpakai",
                "Sekitar ${formatThousands((total - lived).coerceAtLeast(0))} hari lagi",
                "Kira-kira $weekendsLeft akhir pekan tersisa. Pakai yang baik.",
            ),
            "Hidupku sudah terpakai ${"%.1f".format(pct).replace('.', ',')}%. Tersisa sekitar $weekendsLeft akhir pekan.",
        )
    }
}

@Composable
private fun SleepTool() {
    var need by rememberSaveable { mutableStateOf("8") }
    var actual by rememberSaveable { mutableStateOf("6") }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField("Butuh (jam/malam)", need, { need = it.take(2) }, modifier = Modifier.weight(1f))
        NumberField("Rata-rata tidur (jam)", actual, { actual = it.take(2) }, modifier = Modifier.weight(1f))
    }
    val debt = num(need) - num(actual)
    if (num(need) > 0) {
        if (debt <= 0) {
            Result(listOf("Tidak ada hutang tidur", "Pertahankan, tubuhmu berterima kasih."), "Tidurku cukup, tanpa hutang.")
        } else {
            Result(
                listOf(
                    "${debt * 7} jam hutang tidur per minggu",
                    "${debt * 30} jam per bulan, setara ${(debt * 30) / 24} hari penuh begadang",
                ),
                "Hutang tidurku ${debt * 30} jam per bulan. Waktunya bayar dengan tidur.",
            )
        }
    }
}

@Composable
private fun SmokeTool() {
    var perDay by rememberSaveable { mutableStateOf("12") }
    var price by rememberSaveable { mutableStateOf("35.000") }
    var perPack by rememberSaveable { mutableStateOf("16") }
    NumberField("Batang per hari", perDay, { perDay = it.take(3) })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField("Harga per bungkus", price, { price = it }, money = true, modifier = Modifier.weight(1f))
        NumberField("Isi per bungkus", perPack, { perPack = it.take(3) }, modifier = Modifier.weight(1f))
    }
    if (num(perPack) > 0 && num(perDay) > 0) {
        val perDayCost = num(price) * num(perDay) / num(perPack)
        Result(
            listOf(
                "${formatRupiah(perDayCost * 30)} per bulan",
                "${formatRupiah(perDayCost * 365)} per tahun",
                "${formatRupiah(perDayCost * 3650)} dalam 10 tahun",
            ),
            "Rokokku menghabiskan ${formatRupiah(perDayCost * 365)} per tahun.",
        )
    }
}

@Composable
private fun SubsTool() {
    // Mulai dari satu baris kosong dengan contoh sebagai petunjuk; pengguna menambah sendiri bila perlu.
    val subs = remember { mutableStateOf(listOf("" to "")) }
    subs.value.forEachIndexed { i, (name, price) ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SoftField(name, { v -> subs.value = subs.value.toMutableList().also { it[i] = v to price } },
                label = { Text("Langganan") }, placeholder = { Text(if (i == 0) "mis. Streaming film" else "Nama langganan") },
                singleLine = true, modifier = Modifier.weight(1.2f), fill = MaterialTheme.colorScheme.surfaceContainerLowest)
            SoftField(
                value = price,
                onValueChange = { raw ->
                    val digits = raw.filter(Char::isDigit).take(13)
                    val v = if (digits.isNotEmpty()) formatThousands(digits.toLong()) else digits
                    subs.value = subs.value.toMutableList().also { it[i] = name to v }
                },
                label = { Text("Per bulan") },
                placeholder = { Text(if (i == 0) "54.990" else "0") },
                prefix = { Text("Rp ") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                fill = MaterialTheme.colorScheme.surfaceContainerLowest,
            )
            if (subs.value.size > 1) {
                IconButton(onClick = { subs.value = subs.value.toMutableList().also { it.removeAt(i) } }) {
                    Icon(Icons.Outlined.Close, "Hapus baris")
                }
            }
        }
    }
    ActionButton(onClick = { subs.value = subs.value + ("" to "") }) { Text("Tambah langganan") }
    val monthly = subs.value.sumOf { num(it.second) }
    if (monthly > 0) {
        Result(
            listOf(
                "${formatRupiah(monthly * 12)} per tahun",
                "${formatRupiah(monthly)} per bulan dari ${subs.value.count { num(it.second) > 0 }} langganan",
                "Berapa yang benar-benar kamu pakai tiap minggu?",
            ),
            "Langgananku ${formatRupiah(monthly * 12)} per tahun. Saatnya bersih-bersih.",
        )
    }
}
