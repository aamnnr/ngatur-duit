package com.aamnnr.duitku.ui.screens.plan

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.SoftField
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.theme.Tone
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.ClaimKind
import com.aamnnr.duitku.domain.ClaimProgress
import com.aamnnr.duitku.domain.ClaimSummary
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.shortLabel
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import com.aamnnr.duitku.ui.toLocalDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

data class ClaimForm(val kind: ClaimKind, val person: String, val note: String, val due: LocalDate?, val amount: Long, val walletId: String?)

/** Kartu "Piutang & titipan" di Rencana. */
@Composable
internal fun ClaimCard(s: ClaimSummary, onAdd: () -> Unit, onOpen: (ClaimProgress) -> Unit) {
    KopiCard(Modifier.fillMaxWidth(), tone = Tone.AQUA) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KeyBadge("handshake", MaterialTheme.colorScheme.onSurface, 44.dp)
            Spacer(Modifier.width(12.dp))
            Text("Piutang & titipan", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            ActionButton(onClick = onAdd) { Text("Catat") }
        }
        if (s.items.isEmpty()) {
            Text("Uang yang dipinjam teman, atau uang orang lain yang kamu pegang. Keduanya tidak dihitung sebagai pemasukan maupun pengeluaran.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@KopiCard
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            listOf("Uangmu di orang lain" to s.receivable, "Titipan yang kamu pegang" to s.held).forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AnimatedRupiah(value, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
        s.items.forEach { c ->
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onOpen(c) }.padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(c.claim.person, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    Text(listOfNotNull(c.claim.kind.label, c.claim.note, c.claim.dueDate?.takeIf { !c.settled }?.let { "tempo ${it.shortLabel()}" }).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (c.overdue) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (c.settled) "Selesai" else formatRupiah(c.remaining), style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold, color = if (c.settled) IncomeGreen else MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WalletChips(wallets: List<WalletWithBalance>, selected: String?, onSelect: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        wallets.forEach { w -> MorphChip(selected == w.id, { onSelect(w.id) }, label = { Text("${w.name} · ${formatCompact(w.balance)}") }) }
    }
}

/** Form catatan baru, atau ubah nama/keterangan/tempo bila [claim] diisi. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
internal fun ClaimDialog(claim: ClaimProgress?, wallets: List<WalletWithBalance>, onDismiss: () -> Unit, onDelete: () -> Unit, onSave: (ClaimForm) -> Unit) {
    val old = claim?.claim
    var kind by remember { mutableStateOf(old?.kind ?: ClaimKind.RECEIVABLE) }
    var person by remember { mutableStateOf(old?.person.orEmpty()) }
    var note by remember { mutableStateOf(old?.note.orEmpty()) }
    var due by remember { mutableStateOf(old?.dueDate) }
    var amount by remember { mutableStateOf(amountFieldValue(0)) }
    var wallet by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    var already by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    AppDialog(
        onDismissRequest = onDismiss,
        icon = "handshake",
        title = { Text(if (old == null) "Catat piutang atau titipan" else "Ubah ${old.kind.label.lowercase()}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (old == null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MorphChip(kind == ClaimKind.RECEIVABLE, { kind = ClaimKind.RECEIVABLE }, label = { Text("Dipinjam orang") })
                        MorphChip(kind == ClaimKind.HELD, { kind = ClaimKind.HELD }, label = { Text("Titipan orang") })
                    }
                }
                SoftField(person, { person = it.take(40) }, label = { Text("Nama orang") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                SoftField(note, { note = it.take(60) }, label = { Text("Keterangan (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                if (old == null) {
                    AmountField(amount, { amount = it }, label = "Nominal")
                    Text(if (kind == ClaimKind.RECEIVABLE) "Uang keluar dari" else "Uang masuk ke", style = MaterialTheme.typography.labelLarge)
                    WalletChips(wallets, wallet.takeIf { !already }) { wallet = it; already = false }
                    MorphChip(already, { already = !already }, label = { Text("Sudah terjadi, jangan ubah saldo") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ActionButton(onClick = { pickDate = true }) { Text(due?.let { "Tempo ${it.shortLabel()}" } ?: "Atur tanggal tempo") }
                    if (due != null) ActionButton(onClick = { due = null }) { Text("Hapus tempo") }
                }
                if (old != null) ActionButton(onClick = { confirmDelete = true }) { Text("Hapus catatan", color = ExpenseRed) }
            }
        },
        confirmButton = {
            ActionButton(
                onClick = { onSave(ClaimForm(kind, person.trim(), note, due, amount.signedAmount(), wallet.takeIf { !already })) },
                enabled = person.isNotBlank() && (old != null || amount.signedAmount() > 0 && (already || wallet != null)),
            ) { Text("Simpan") }
        },
        dismissButton = { ActionButton(onClick = onDismiss) { Text("Batal") } },
    )
    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = (due ?: LocalDate.now()).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                ActionButton(onClick = {
                    state.selectedDateMillis?.let { due = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                    pickDate = false
                }) { Text("Pilih") }
            },
            dismissButton = { ActionButton(onClick = { pickDate = false }) { Text("Batal") } },
        ) { DatePicker(state) }
    }
    if (confirmDelete) {
        AppDialog(
            onDismissRequest = { confirmDelete = false },
            danger = true,
            title = { Text("Hapus catatan ini?") },
            text = { Text("Saldo dompet tidak berubah dan transaksinya tetap ada di riwayat. Bila uangnya memang tidak pernah berpindah, hapus transaksinya dari riwayat.") },
            confirmButton = { ActionButton(onClick = { confirmDelete = false; onDelete() }) { Text("Hapus") } },
            dismissButton = { ActionButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}

/** Detail: catat pengembalian, tambah nominal, ubah. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ClaimDetailDialog(c: ClaimProgress, wallets: List<WalletWithBalance>, onDismiss: () -> Unit, onEdit: () -> Unit, onMove: (walletId: String, amount: Long, adds: Boolean) -> Unit) {
    val lent = c.claim.kind == ClaimKind.RECEIVABLE
    var adds by remember { mutableStateOf<Boolean?>(null) } // null = ringkasan
    var amount by remember { mutableStateOf(amountFieldValue(0)) }
    var wallet by remember { mutableStateOf(wallets.firstOrNull { it.isDefault }?.id ?: wallets.firstOrNull()?.id) }
    val value = amount.signedAmount()
    val tooMuch = adds == false && value > c.remaining
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(c.claim.person) },
        icon = "handshake",
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val mode = adds
                if (mode == null) {
                    ClaimLine(c.claim.kind.label, formatRupiah(c.total))
                    ClaimLine(if (lent) "Sudah dibayar" else "Sudah dikembalikan", formatRupiah(c.returned))
                    ClaimLine("Sisa", formatRupiah(c.remaining), bold = true)
                    c.claim.dueDate?.let { ClaimLine("Tempo", it.shortLabel()) }
                    c.moves.take(12).forEach { m ->
                        ClaimLine(m.date.toLocalDate().shortLabel() + (m.walletName?.let { " · $it" } ?: ""),
                            (if (m.type == c.claim.kind.adds) "+" else "-") + formatRupiah(m.amount))
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!c.settled) ActionButton(onClick = { adds = false; amount = amountFieldValue(c.remaining) }) { Text(if (lent) "Catat dibayar" else "Kembalikan") }
                        ActionButton(onClick = { adds = true; amount = amountFieldValue(0) }) { Text(if (lent) "Pinjam lagi" else "Tambah titipan") }
                        ActionButton(onClick = onEdit) { Text("Ubah") }
                    }
                } else {
                    AmountField(amount, { amount = it }, label = "Nominal")
                    if (tooMuch) Text("Melebihi sisa ${formatRupiah(c.remaining)}", style = MaterialTheme.typography.bodySmall, color = ExpenseRed)
                    Text(if (lent == mode) "Uang keluar dari" else "Uang masuk ke", style = MaterialTheme.typography.labelLarge)
                    WalletChips(wallets, wallet) { wallet = it }
                }
            }
        },
        confirmButton = {
            val mode = adds
            if (mode == null) ActionButton(onClick = onDismiss) { Text("Tutup") }
            else ActionButton(onClick = { wallet?.let { onMove(it, value, mode) } }, enabled = wallet != null && value > 0 && !tooMuch) { Text("Catat") }
        },
        dismissButton = if (adds != null) ({ ActionButton(onClick = { adds = null }, stay = true) { Text("Kembali") } }) else null,
    )
}

@Composable
private fun ClaimLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal)
    }
}
