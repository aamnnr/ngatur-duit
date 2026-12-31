package com.aamnnr.duitku.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.domain.SafeToSpend
import com.aamnnr.duitku.domain.Verdict
import com.aamnnr.duitku.domain.checkPurchase
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.RevealValue
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.money
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.dayMonth
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen

/** Kartu Beranda: uang yang benar-benar bebas dipakai sampai akhir periode. */
@Composable
internal fun SafeSpendCard(s: SafeToSpend, onClick: () -> Unit, modifier: Modifier = Modifier) {
    KopiCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Sisa aman sampai ${s.until.dayMonth()}", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                AnimatedRupiah(s.free, MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                    if (s.free < 0) ExpenseRed else MaterialTheme.colorScheme.onSurface, hideable = true)
                Text(
                    if (s.free >= 0) "Sekitar ${money(s.perDay, hideable = true)} per hari" else "Kebutuhan sampai akhir periode melebihi uang yang ada",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text("Boleh beli?", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Rincian Sisa Aman dan cek "Boleh beli nggak?". Hanya menghitung, tidak mencatat apa pun. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun SafeSpendSheet(s: SafeToSpend, onDismiss: () -> Unit) {
    var price by remember { mutableStateOf(amountFieldValue(0)) }
    var budget by remember { mutableStateOf<String?>(null) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Boleh beli nggak?", style = MaterialTheme.typography.titleLarge)
            AmountField(price, { price = it }, label = "Harga barang", modifier = Modifier.fillMaxWidth())
            if (s.budgets.isNotEmpty()) {
                Text("Pakai jatah kategori (opsional)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    s.budgets.forEach { b ->
                        MorphChip(budget == b.budgetId, { budget = if (budget == b.budgetId) null else b.budgetId }, label = { Text(b.name) })
                    }
                }
            }
            RevealValue(price.signedAmount().takeIf { it > 0 }?.let { checkPurchase(s, it, budget) }) { r ->
                KopiCard(Modifier.fillMaxWidth()) {
                    Text(r.verdict.title, style = MaterialTheme.typography.titleMedium, color = when (r.verdict) {
                        Verdict.YES -> IncomeGreen
                        Verdict.THINK -> MaterialTheme.colorScheme.onSurface
                        Verdict.WAIT, Verdict.SHORT -> ExpenseRed
                    })
                    Text(r.reason, style = MaterialTheme.typography.bodyMedium)
                    if (r.verdict == Verdict.YES || r.verdict == Verdict.THINK) {
                        Text("Setelah beli, Sisa Aman sekitar ${money(r.perDayAfter, hideable = true)} per hari selama ${s.daysLeft} hari.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            Text("Asal angka Sisa Aman", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 4.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SafeLine("Saldo dompet harian", s.balance)
                if (s.held > 0) SafeLine("Titipan orang lain", -s.held)
                s.reserves.forEach { SafeLine(it.label, -it.amount) }
                HorizontalDivider()
                SafeLine("Sisa aman", s.free, bold = true)
            }
            Text(
                "Dompet tabungan dan investasi tidak dihitung. Tagihan dikenali dari catatan rutinmu, jadi tagihan baru belum terbaca.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SafeLine(label: String, value: Long, bold: Boolean = false) {
    val weight = if (bold) FontWeight.SemiBold else FontWeight.Normal
    Row(Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = weight, modifier = Modifier.weight(1f))
        Text(money(value, hideable = true), style = MaterialTheme.typography.bodyMedium, fontWeight = weight)
    }
}
