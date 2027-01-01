package com.aamnnr.duitku.ui.screens.plan

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.components.SlideToConfirm
import com.aamnnr.duitku.ui.components.ProgressTrack
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.DebtKind
import com.aamnnr.duitku.domain.DebtProgress
import com.aamnnr.duitku.domain.DebtSummary
import com.aamnnr.duitku.domain.TransactionItem
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.ui.LocaleID
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dueFmt = DateTimeFormatter.ofPattern("d MMM", LocaleID)

/** Data yang diisi di form utang. */
data class DebtForm(
    val name: String,
    val kind: DebtKind,
    val total: Long,
    val paidBefore: Long,
    val monthly: Long,
    val dueDay: Int,
    val rateBp: Int,
)

/** Kartu "Utang & cicilan": ringkasan rasio cicilan dan daftar utang. */
@Composable
internal fun DebtCard(summary: DebtSummary, onAdd: () -> Unit, onOpen: (DebtProgress) -> Unit) {
    KopiCard(Modifier.fillMaxWidth(), tone = Tone.PEACH) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KeyBadge("card", MaterialTheme.colorScheme.onSurface, 44.dp)
            Spacer(Modifier.width(12.dp))
            Text("Utang & cicilan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            ActionButton(onClick = onAdd) { Text("Catat") }
        }
        if (summary.active.isEmpty() && summary.items.isEmpty()) {
            Text(
                "Catat KPR, cicilan motor, kartu kredit, paylater, atau pinjaman agar sisa utang dan rasio cicilanmu terpantau. " +
                    "Cicilan yang dulu dicatat di kategori Tagihan bisa ditautkan.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return@KopiCard
        }
        val levelColor = when {
            summary.overLimit -> ExpenseRed
            (summary.dsrPercent ?: 0) > DebtSummary.DSR_SAFE -> MaterialTheme.colorScheme.tertiary
            else -> IncomeGreen
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Column(Modifier.weight(1f)) {
                Text("Sisa utang", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedRupiah(summary.totalRemaining, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }
            Column(Modifier.weight(1f)) {
                Text("Cicilan / bulan", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedRupiah(summary.monthlyObligation, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
            }
        }
        Text(
            summary.dsrPercent?.let { "Rasio cicilan $it% dari pemasukan · ${summary.level} (aman ≤ ${DebtSummary.DSR_SAFE}%, maks ${DebtSummary.DSR_MAX}%)" }
                ?: "Rasio cicilan muncul setelah ada pemasukan tercatat.",
            style = MaterialTheme.typography.bodySmall, color = if (summary.dsrPercent != null) levelColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
        )
        summary.items.forEach { d -> DebtRow(d) { onOpen(d) } }
    }
}

@Composable
private fun DebtRow(d: DebtProgress, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 8.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(d.debt.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(d.debt.kind.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(if (d.settled) "Lunas" else formatRupiah(d.remaining), style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = if (d.settled) IncomeGreen else MaterialTheme.colorScheme.onSurface)
        }
        ProgressTrack(d.progress, IncomeGreen, height = 6.dp, track = IncomeGreen.copy(alpha = 0.12f))
        if (!d.settled) {
            val parts = listOfNotNull(
                d.debt.monthly.takeIf { it > 0 }?.let { "Cicilan ${formatCompact(it)}" },
                d.nextDue?.let { "jatuh tempo ${it.format(dueFmt)}" },
                d.monthsLeft?.let { "± $it bulan lagi" },
            )
            if (parts.isNotEmpty()) {
                Text(parts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (d.dueUnpaid) {
                Text("Belum dibayar periode ini", style = MaterialTheme.typography.labelSmall, color = ExpenseRed, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Form tambah/ubah utang. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DebtDialog(
    debt: DebtProgress?,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (DebtForm) -> Unit,
) {
    val d = debt?.debt
    var name by remember { mutableStateOf(d?.name.orEmpty()) }
    var kind by remember { mutableStateOf(d?.kind ?: DebtKind.INSTALLMENT) }
    var total by remember { mutableStateOf(amountFieldValue(d?.total ?: 0)) }
    var paidBefore by remember { mutableStateOf(amountFieldValue(d?.paidBefore ?: 0)) }
    var monthly by remember { mutableStateOf(amountFieldValue(d?.monthly ?: 0)) }
    var dueDay by remember { mutableStateOf(d?.dueDay?.takeIf { it > 0 }?.toString().orEmpty()) }
    var rate by remember { mutableStateOf(d?.rateBp?.takeIf { it > 0 }?.let { formatRate(it) }.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (d == null) "Utang baru" else "Ubah utang") },
        icon = "card",
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SoftField(name, { name = it.take(40) }, label = { Text("Nama (mis. Cicilan motor)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DebtKind.entries.forEach { k -> MorphChip(kind == k, { kind = k }, label = { Text(k.label) }) }
                }
                AmountField(total, { total = it }, label = if (kind == DebtKind.CREDIT_CARD || kind == DebtKind.PAYLATER) "Tagihan saat ini" else "Total utang (pokok + bunga)")
                AmountField(paidBefore, { paidBefore = it }, label = "Sudah dibayar sebelum dicatat")
                AmountField(monthly, { monthly = it }, label = "Cicilan per bulan (kosongkan bila tidak tetap)")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftField(dueDay, { v -> dueDay = v.filter(Char::isDigit).take(2) }, label = { Text("Tgl jatuh tempo") },
                        singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    SoftField(rate, { v -> rate = v.filter { it.isDigit() || it == ',' || it == '.' }.take(6) },
                        label = { Text("Bunga %/thn") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(1f))
                }
                Text(
                    "Pembayaran dicatat sebagai pengeluaran (kategori Tagihan) lalu ditautkan ke utang ini. " +
                        "Uang pinjaman yang masuk ke dompet sebaiknya dicatat lewat koreksi saldo, bukan pemasukan.",
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onDelete != null) {
                    ActionButton(onClick = { confirmDelete = true }) { Text("Hapus utang", color = ExpenseRed) }
                }
            }
        },
        confirmButton = {
            val t = total.signedAmount()
            val day = dueDay.toIntOrNull()?.takeIf { it in 1..31 } ?: 0
            ActionButton(
                onClick = {
                    onSave(DebtForm(name.trim().ifEmpty { kind.label }, kind, t, paidBefore.signedAmount().coerceIn(0, t),
                        monthly.signedAmount().coerceAtLeast(0), day, parseRateBp(rate)))
                },
                enabled = t > 0,
            ) { Text("Simpan") }
        },
        dismissButton = { ActionButton(onClick = onDismiss) { Text("Batal") } },
    )
    if (confirmDelete && onDelete != null) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            danger = true,
            title = { Text("Hapus utang ini?") },
            text = { Text("Transaksi pembayarannya tetap ada di riwayat, hanya tautannya yang hilang.") },
            confirmButton = { ActionButton(onClick = { confirmDelete = false; onDelete() }) { Text("Hapus") } },
            dismissButton = { ActionButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}

/** Detail utang: bayar cicilan, tautkan pembayaran lama, ubah. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DebtDetailDialog(
    d: DebtProgress,
    wallets: List<WalletWithBalance>,
    candidates: List<TransactionItem>,
    linked: List<TransactionItem>,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onPay: (walletId: String, amount: Long) -> Unit,
    onLink: (Set<String>) -> Unit,
    onUnlink: (String) -> Unit,
) {
    var mode by remember { mutableStateOf(0) } // 0 = ringkasan, 1 = bayar, 2 = tautkan
    var amount by remember { mutableStateOf(amountFieldValue(if (d.debt.monthly > 0) minOf(d.debt.monthly, d.remaining) else d.remaining)) }
    var wallet by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    val paysOff = d.remaining > 0 && amount.signedAmount() >= d.remaining
    // Yang catatannya memuat nama utang dicentang otomatis.
    var picked by remember { mutableStateOf(candidates.filter { it.note?.contains(d.debt.name, true) == true }.map { it.id }.toSet()) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(d.debt.name) },
        icon = "card",
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (mode) {
                    1 -> {
                        AmountField(amount, { amount = it }, label = "Nominal pembayaran")
                        Text("Dari dompet", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            wallets.forEach { w -> MorphChip(wallet == w.id, { wallet = w.id }, label = { Text("${w.name} · ${formatCompact(w.balance)}") }) }
                        }
                        if (paysOff) {
                            Text("Duitku hanya mencatat. Uangnya tetap kamu transfer sendiri.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            SlideToConfirm("Geser untuk melunasi", { wallet?.let { onPay(it, amount.signedAmount()) } }, enabled = wallet != null)
                        }
                    }
                    2 -> {
                        if (candidates.isEmpty()) {
                            Text("Tidak ada pengeluaran 4 bulan terakhir yang cocok (kategori sama, catatan memuat nama utang, atau nominal sama dengan cicilan).",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        candidates.forEach { t ->
                            Row(Modifier.fillMaxWidth().clickable { picked = if (t.id in picked) picked - t.id else picked + t.id },
                                verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(t.id in picked, { picked = if (it) picked + t.id else picked - t.id })
                                Column(Modifier.weight(1f)) {
                                    Text(t.note?.takeIf { it.isNotBlank() } ?: t.categoryName ?: "Pengeluaran", style = MaterialTheme.typography.bodySmall)
                                    Text(Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault()).toLocalDate().format(dueFmt) +
                                        (t.walletName?.let { " · $it" } ?: ""),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(formatRupiah(t.amount), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    else -> {
                        Line("Total utang", formatRupiah(d.debt.total))
                        Line("Sudah dibayar", formatRupiah(d.paid))
                        Line("Sisa", formatRupiah(d.remaining), bold = true)
                        if (d.debt.monthly > 0) Line("Cicilan per bulan", formatRupiah(d.debt.monthly))
                        if (d.debt.rateBp > 0) Line("Bunga", "${formatRate(d.debt.rateBp)}% per tahun")
                        d.nextDue?.let { Line("Jatuh tempo berikutnya", it.format(dueFmt)) }
                        d.monthsLeft?.let { Line("Perkiraan lunas", "± $it bulan lagi") }
                        if (linked.isNotEmpty()) {
                            Text("Pembayaran tercatat", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                            linked.take(12).forEach { t ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(Instant.ofEpochMilli(t.date).atZone(ZoneId.systemDefault()).toLocalDate().format(dueFmt),
                                        style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(formatRupiah(t.amount), style = MaterialTheme.typography.bodySmall)
                                    ActionButton(onClick = { onUnlink(t.id) }) { Text("Lepas") }
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            if (!d.settled) ActionButton(onClick = { mode = 1 }) { Text("Bayar cicilan") }
                            ActionButton(onClick = { mode = 2 }) { Text("Tautkan pembayaran lama") }
                            ActionButton(onClick = onEdit) { Text("Ubah") }
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (mode) {
                1 -> if (!paysOff) ActionButton(onClick = { wallet?.let { onPay(it, amount.signedAmount()) } },
                    enabled = wallet != null && amount.signedAmount() > 0) { Text("Catat pembayaran") }
                2 -> ActionButton(onClick = { onLink(picked) }, enabled = picked.isNotEmpty()) { Text("Tautkan ${picked.size}") }
                else -> ActionButton(onClick = onDismiss) { Text("Tutup") }
            }
        },
        dismissButton = if (mode != 0) ({ ActionButton(onClick = { mode = 0 }, stay = true) { Text("Kembali") } }) else null,
    )
}

@Composable
private fun Line(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
    }
}

private fun formatRate(bp: Int): String = if (bp % 100 == 0) "${bp / 100}" else "%d,%02d".format(bp / 100, bp % 100).trimEnd('0')

private fun parseRateBp(text: String): Int =
    text.replace(',', '.').toDoubleOrNull()?.let { Math.round(it * 100).toInt().coerceIn(0, 100_00) } ?: 0
