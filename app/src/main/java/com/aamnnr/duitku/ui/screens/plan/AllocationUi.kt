package com.aamnnr.duitku.ui.screens.plan

import androidx.compose.material3.Button
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.components.revealExit
import com.aamnnr.duitku.ui.components.revealEnter
import com.aamnnr.duitku.ui.components.RollingNumber
import com.aamnnr.duitku.ui.components.ProgressTrack
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.data.local.GoalWithSaved
import com.aamnnr.duitku.domain.AllocationPlan
import com.aamnnr.duitku.domain.AllocationResult
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketProgress
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.domain.allocationPresets
import com.aamnnr.duitku.domain.emergencyTarget
import com.aamnnr.duitku.ui.components.WarnAmber
import com.aamnnr.duitku.ui.components.cardSurface
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import java.time.LocalDate

/** Data yang dibutuhkan bagian alokasi di halaman Rencana. */
data class AllocationState(
    val cycle: PayCycle = PayCycle(),
    val plan: AllocationPlan? = null,
    val result: AllocationResult? = null,
    /** Kelompok efektif tiap kategori pengeluaran (pilihan di layar Kategori, sisanya tebakan). */
    val mapping: Map<String, Bucket> = emptyMap(),
    val savingsWallets: Set<String> = emptySet(),
    val wallets: List<WalletWithBalance> = emptyList(),
    /** Dompet tempat gaji masuk (mis. OctoSav). */
    val salaryWallet: String? = null,
)

/** Kartu ajakan saat alokasi belum diatur. */
@Composable
internal fun AllocationSetupCard(onSetup: () -> Unit) {
    Column(Modifier.fillMaxWidth().cardSurface(tone = Tone.BLUE).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            KeyBadge("work", MaterialTheme.colorScheme.primary, 56.dp)
            Column(Modifier.weight(1f)) {
                Text("Alokasi gaji", style = MaterialTheme.typography.titleMedium)
                Text("Gaji dibagi, misalnya 50/30/20, lalu tiap kelompok dipantau sampai gajian berikutnya.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Button(onSetup, Modifier.fillMaxWidth().height(48.dp), shape = MaterialTheme.shapes.medium) { Text("Atur alokasi") }
    }
}

/** Kartu gaji periode: sudah dicatat → nominal & komposisi; belum → ajakan mencatat. */
@Composable
internal fun SalaryCard(a: AllocationState, onEdit: () -> Unit, onRecordSalary: () -> Unit) {
    val plan = a.plan ?: return
    val result = a.result ?: return
    val today = LocalDate.now()
    val range = a.cycle.periodOf(today)
    val daysLeft = (range.endInclusive.toEpochDay() - today.toEpochDay() + 1).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().cardSurface(tone = Tone.BLUE).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dasar pembagian ${a.cycle.label(a.cycle.monthOf(today))}", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (result.hasBase) {
                    AnimatedRupiah(result.base, MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold))
                } else {
                    Text("Belum ada gaji", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, "Ubah alokasi", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (result.hasBase) {
            Spacer(Modifier.height(8.dp))
            SourceRow("Gaji", if (result.salaryRecorded) formatRupiah(result.salary) else "belum dicatat")
            SideIncomeRows(result.extraIncome, result.sideSources)
            Spacer(Modifier.height(4.dp))
        }
        if (result.salaryRecorded) {
            Text("Sisa $daysLeft hari sampai gajian berikutnya", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val walletName = a.wallets.firstOrNull { it.id == a.salaryWallet }?.name
            Text("Catat gaji bersih yang masuk${walletName?.let { " ke $it" }.orEmpty()} agar jatah tiap kelompok bisa dihitung.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ActionButton(onClick = onRecordSalary, modifier = Modifier.align(Alignment.End)) { Text("Catat gaji") }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50))) {
            Bucket.entries.forEach { b ->
                val share by animateFloatAsState(plan.percent(b).coerceAtLeast(1).toFloat(), softSpring(), label = "share")
                Box(Modifier.weight(share.coerceAtLeast(0.5f)).height(8.dp).background(bucketColor(b)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(Bucket.entries.joinToString("  ·  ") { "${it.short} ${plan.percent(it)}%" },
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text(
            "Pemasukan selain gaji (usaha, jasa, bonus, bunga) ikut dibagi setelah masuk. Untuk jual beli, catat keuntungannya saja.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Baris "Pemasukan sampingan" yang bisa diketuk untuk melihat rincian sumbernya. */
@Composable
private fun SideIncomeRows(total: Long, sources: List<com.aamnnr.duitku.domain.IncomeSource>) {
    var open by rememberSaveable { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (open) 180f else 0f, softSpring(), label = "side")
    val canOpen = sources.isNotEmpty()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
            .then(if (canOpen) Modifier.clickable { open = !open } else Modifier)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("• Pemasukan sampingan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        Text(formatRupiah(total), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        if (canOpen) {
            Icon(Icons.Outlined.KeyboardArrowDown, if (open) "Tutup rincian sampingan" else "Lihat rincian sampingan",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp).size(18.dp).graphicsLayer { rotationZ = rotation })
        }
    }
    AnimatedVisibility(open && canOpen, enter = revealEnter(), exit = revealExit()) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, top = 2.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            sources.forEach { src ->
                Row(Modifier.fillMaxWidth()) {
                    Text(src.label + if (src.count > 1) " (${src.count}×)" else "",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    Text(formatRupiah(src.total), style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
private fun SourceRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text("• $label", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

private fun bucketTone(b: Bucket): Tone = when (b) {
    Bucket.NEEDS -> Tone.PEACH
    Bucket.WANTS -> Tone.LAVENDER
    Bucket.SAVINGS -> Tone.MINT
}

private fun bucketIcon(b: Bucket) = when (b) {
    Bucket.NEEDS -> "grocery"
    Bucket.WANTS -> "gift"
    Bucket.SAVINGS -> "savings"
}

@Composable
private fun bucketColor(b: Bucket): Color = when (b) {
    Bucket.NEEDS -> MaterialTheme.colorScheme.onSurface
    Bucket.WANTS -> MaterialTheme.colorScheme.onSurfaceVariant
    Bucket.SAVINGS -> IncomeGreen
}

/**
 * Kartu satu kelompok: progres jatah, lalu bagian yang bisa dibuka berisi rincian per kategori
 * dan [extra] (tagihan mendatang, batas per kategori, target tabungan).
 */
@Composable
internal fun GroupCard(
    progress: BucketProgress,
    breakdown: List<Pair<String, Long>>,
    salaryRecorded: Boolean,
    daysLeft: Long,
    summary: String?,
    initiallyOpen: Boolean = false,
    extra: @Composable ColumnScope.() -> Unit = {},
) {
    var open by rememberSaveable(progress.bucket) { mutableStateOf(initiallyOpen) }
    val rotation by animateFloatAsState(if (open) 180f else 0f, softSpring(), label = "chevron")
    val b = progress
    val over = salaryRecorded && b.used > b.allocated
    val status: Pair<String, Color> = when {
        !salaryRecorded -> "Terpakai ${formatRupiah(b.used)} · jatah muncul setelah gaji atau pemasukan dicatat" to MaterialTheme.colorScheme.onSurfaceVariant
        b.bucket == Bucket.SAVINGS -> when {
            b.used >= b.allocated -> "Target periode ini tercapai" to IncomeGreen
            else -> "Kurang ${formatRupiah(b.remaining)} · sisihkan di awal periode" to WarnAmber
        }
        over -> "Lebih ${formatRupiah(-b.remaining)} dari jatah · mengurangi ruang tabungan" to ExpenseRed
        b.ratio >= 0.85f -> "Sisa ${formatRupiah(b.remaining)} · aman ${formatCompact(b.remaining / daysLeft)}/hari" to WarnAmber
        else -> "Sisa ${formatRupiah(b.remaining)} · aman ${formatCompact(b.remaining / daysLeft)}/hari" to IncomeGreen
    }
    val barColor = when {
        b.bucket == Bucket.SAVINGS -> IncomeGreen
        over -> ExpenseRed
        b.ratio >= 0.85f -> WarnAmber
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column(Modifier.fillMaxWidth().cardSurface(tone = bucketTone(progress.bucket))) {
        Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                KeyBadge(bucketIcon(b.bucket), MaterialTheme.colorScheme.onSurface, 44.dp)
                Spacer(Modifier.width(12.dp))
                Text(b.bucket.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                RollingNumber(
                    if (salaryRecorded) "${formatCompact(b.used)} / ${formatCompact(b.allocated)}" else formatCompact(b.used),
                    b.used, MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            if (salaryRecorded) {
                Spacer(Modifier.height(12.dp))
                ProgressTrack(b.ratio, barColor)
            }
            if (salaryRecorded && b.fromSide > 0) {
                Spacer(Modifier.height(8.dp))
                Text("Jatah: gaji ${formatCompact(b.fromSalary)} + sampingan ${formatCompact(b.fromSide)}",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text(status.first, style = MaterialTheme.typography.labelMedium, color = status.second)
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(summary ?: "Rincian", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                Icon(Icons.Outlined.KeyboardArrowDown, if (open) "Tutup rincian" else "Buka rincian",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.graphicsLayer { rotationZ = rotation })
            }
        }
        AnimatedVisibility(open, enter = revealEnter(), exit = revealExit()) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (breakdown.isEmpty()) {
                    Text(
                        if (b.bucket == Bucket.SAVINGS) "Diisi dari setoran ke target tabungan dan transfer ke dompet tabungan."
                        else "Belum ada pengeluaran di kelompok ini.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    breakdown.forEach { (name, amount) ->
                        Row {
                            Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                            Text(formatRupiah(amount), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                extra()
            }
        }
    }
}

/** Ringkas dana darurat di kartu Tabungan. */
@Composable
internal fun EmergencyLine(plan: AllocationPlan, salary: Long, goal: GoalWithSaved?, sideIncome: Long = 0, onSetup: () -> Unit) {
    val (min, ideal) = emergencyTarget(plan, salary, sideIncome)
    val (mMin, mIdeal) = com.aamnnr.duitku.domain.emergencyMultipliers(salary, sideIncome)
    val irregular = mMin > 3
    val hasIncome = salary > 0 || sideIncome > 0
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest)
        .clickable(onClick = onSetup).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dana darurat dulu, baru investasi", style = MaterialTheme.typography.labelLarge)
        if (goal == null) {
            Text(
                (if (hasIncome) "Disarankan ${formatCompact(min)}–${formatCompact(ideal)} ($mMin–$mIdeal× jatah kebutuhan" +
                    (if (irregular) ", lebih besar karena porsi pemasukan tidak tetap ≥ 25%). " else "). ") else "") +
                    "Ketuk untuk memilih target tabungan yang menjadi dana daruratmu.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val target = if (min > 0) min else goal.goal.targetAmount
            val ratio = if (target > 0) goal.saved.toFloat() / target else 0f
            Text("${goal.goal.name}: ${formatRupiah(goal.saved)}" + (if (target > 0) " dari ${formatCompact(target)}" else ""),
                style = MaterialTheme.typography.bodyMedium)
            ProgressTrack(ratio, IncomeGreen, height = 6.dp)
            if (hasIncome) {
                Text(
                    when {
                        goal.saved >= ideal -> "Sudah ideal ($mIdeal×). Jatah tabungan bisa diarahkan ke investasi."
                        goal.saved >= min -> "Minimal $mMin× tercapai. Lanjutkan sambil mulai investasi sebagian."
                        else -> "Arahkan jatah tabungan ke sini dulu sampai minimal $mMin× jatah kebutuhan" +
                            if (irregular) " (penghasilanmu sebagian tidak tetap)." else "."
                    },
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Mengatur pembagian, tanggal gajian, dompet gaji, dompet tabungan, dan target dana darurat. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AllocationDialog(
    state: AllocationState,
    goals: List<GoalWithSaved>,
    onDismiss: () -> Unit,
    onDisable: (() -> Unit)?,
    onSave: (AllocationPlan, PayCycle, Set<String>, String?) -> Unit,
) {
    val current = state.plan ?: AllocationPlan()
    var needs by remember { mutableIntStateOf(current.needs) }
    var wants by remember { mutableIntStateOf(current.wants) }
    var savings by remember { mutableIntStateOf(current.savings) }
    var day by remember { mutableIntStateOf(if (state.plan == null && state.cycle.isCalendar) 5 else state.cycle.day) }
    var shift by remember { mutableStateOf(state.cycle.shiftWeekend) }
    var nextDay by remember { mutableStateOf(state.cycle.startNextDay) }
    var goalId by remember { mutableStateOf(current.emergencyGoalId) }
    var wallets by remember { mutableStateOf(state.savingsWallets) }
    var salaryWallet by remember { mutableStateOf(state.salaryWallet) }
    val total = needs + wants + savings

    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alokasi gaji") },
        icon = "work",
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Pembagian gaji bersih", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allocationPresets.forEach { (name, _, p) ->
                        MorphChip(
                            selected = needs == p.first && wants == p.second && savings == p.third,
                            onClick = { needs = p.first; wants = p.second; savings = p.third },
                            label = { Text(name) },
                        )
                    }
                }
                Text(allocationPresets.firstOrNull { it.third == Triple(needs, wants, savings) }?.second ?: "Pembagian sendiri",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PercentField("Butuh", needs, { needs = it }, Modifier.weight(1f))
                    PercentField("Ingin", wants, { wants = it }, Modifier.weight(1f))
                    PercentField("Tabung", savings, { savings = it }, Modifier.weight(1f))
                }
                if (total != 100) {
                    Text("Total $total%, harus 100%.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                PaydayFields(day, { day = it }, shift, { shift = it }, nextDay, { nextDay = it })
                if (state.wallets.isNotEmpty()) {
                    Text("Dompet gaji", style = MaterialTheme.typography.labelLarge)
                    Text("Rekening tempat gaji masuk. Dipakai form \"Catat gaji\" dan notifikasi bank.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.wallets.forEach { w ->
                            MorphChip(selected = salaryWallet == w.id, onClick = { salaryWallet = if (salaryWallet == w.id) null else w.id },
                                label = { Text(w.name) })
                        }
                    }
                }
                if (state.wallets.size > 1) {
                    Text("Dompet tabungan (opsional)", style = MaterialTheme.typography.labelLarge)
                    Text("Transfer ke dompet ini dihitung sebagai menabung.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.wallets.forEach { w ->
                            MorphChip(selected = w.id in wallets, onClick = { wallets = if (w.id in wallets) wallets - w.id else wallets + w.id },
                                label = { Text(w.name) })
                        }
                    }
                }
                if (goals.isNotEmpty()) {
                    Text("Target dana darurat (opsional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MorphChip(selected = goalId == null, onClick = { goalId = null }, label = { Text("Belum ada") })
                        goals.forEach { g ->
                            MorphChip(selected = goalId == g.goal.id, onClick = { goalId = g.goal.id }, label = { Text(g.goal.name) })
                        }
                    }
                }
                onDisable?.let { ActionButton(onClick = it) { Text("Matikan alokasi", color = MaterialTheme.colorScheme.error) } }
            }
        },
        confirmButton = {
            ActionButton(enabled = total == 100, onClick = {
                onSave(AllocationPlan(needs, wants, savings, goalId), PayCycle(day, shift, nextDay), wallets, salaryWallet)
            }) { Text("Simpan") }
        },
        dismissButton = { ActionButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@Composable
private fun PercentField(label: String, value: Int, onChange: (Int) -> Unit, modifier: Modifier) {
    SoftField(
        value = value.toString(),
        onValueChange = { raw -> onChange(raw.filter(Char::isDigit).take(3).toIntOrNull()?.coerceIn(0, 100) ?: 0) },
        label = { Text(label) },
        suffix = { Text("%") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

/**
 * Pemilih tanggal gajian (1–28), geser ke Jumat bila akhir pekan, dan apakah periode dimulai
 * sehari setelah gajian (gajian 5 → periode 6–5), dengan pratinjau periodenya.
 */
@Composable
fun PaydayFields(
    day: Int,
    onDay: (Int) -> Unit,
    shift: Boolean,
    onShift: (Boolean) -> Unit,
    nextDay: Boolean,
    onNextDay: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Tanggal gajian", style = MaterialTheme.typography.labelLarge)
                Text(if (day <= 1 && !nextDay) "Periode kalender biasa" else "Gaji cair tiap tanggal $day",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onDay((day - 1).coerceAtLeast(1)) }) { Icon(Icons.Outlined.Remove, "Kurangi") }
            Text("$day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(28.dp),
                textAlign = TextAlign.Center)
            IconButton(onClick = { onDay((day + 1).coerceAtMost(28)) }) { Icon(Icons.Outlined.Add, "Tambah") }
        }
        if (day > 2) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Maju ke Jumat bila jatuh akhir pekan", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(checked = shift, onCheckedChange = onShift)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Periode mulai sehari setelah gajian", style = MaterialTheme.typography.bodyMedium)
                Text(if (nextDay) "Periode ${day + 1} – $day" else "Periode $day – ${(day - 1).coerceAtLeast(1)}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = nextDay, onCheckedChange = onNextDay)
        }
        val c = PayCycle(day, shift, nextDay)
        Text("Periode sekarang: ${c.label(c.monthOf(LocalDate.now()))}", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Kenyataan di kartu Tabungan: sisa uang periode ini (masuk − keluar) dibanding yang sudah disisihkan,
 * dan dampak belanja yang melebihi jatah terhadap ruang tabungan.
 */
@Composable
internal fun SavingsReality(result: com.aamnnr.duitku.domain.AllocationResult) {
    val saved = result.buckets.first { it.bucket == Bucket.SAVINGS }.used
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceContainerLowest).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row {
            Text("Sisa uang periode ini", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(formatRupiah(result.leftover), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                color = if (result.leftover >= 0) IncomeGreen else ExpenseRed)
        }
        Row {
            Text("Sudah disisihkan", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Text(formatRupiah(saved), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }
        val note = when {
            result.leftover < 0 -> "Pengeluaran sudah melebihi pemasukan periode ini; selisihnya terambil dari saldo/tabungan lama."
            result.leftover > saved -> "${formatRupiah(result.leftover - saved)} masih mengendap di dompet harian. Pindahkan ke dompet tabungan agar tidak terpakai."
            else -> "Sisa uang sudah disisihkan semua."
        }
        Text(note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (result.overspend > 0) {
            Text(
                "Belanja kebutuhan/keinginan lebih ${formatRupiah(result.overspend)} dari jatah, jadi ruang tabungan periode ini tinggal " +
                    "${formatRupiah(result.savingsRoom.coerceAtLeast(0))}" + if (result.savingsRoom < 0) " (sudah habis)." else ".",
                style = MaterialTheme.typography.labelSmall, color = ExpenseRed,
            )
        }
    }
}
