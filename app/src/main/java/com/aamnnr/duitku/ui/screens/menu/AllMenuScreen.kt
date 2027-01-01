package com.aamnnr.duitku.ui.screens.menu

import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.HeroScaffold
import com.aamnnr.duitku.ui.components.SoftField
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.cardClickable
import com.aamnnr.duitku.ui.theme.Tone

/** Semua fitur Duitku. [hints] = kata lain yang mungkin diketik di pencarian. */
enum class MenuItem(val label: String, val icon: String, val hints: String = "") {
    RECORD("Catat manual", "shopping_cart", "pengeluaran pemasukan tambah"),
    VOICE("Catat suara", "mic", "bicara mikrofon"),
    SCAN("Scan struk", "receipt", "foto nota kamera"),
    ASSISTANT("Asisten AI", "chat", "tanya chat analisa"),
    TRANSFER("Transfer", "transfer", "pindah antar dompet"),
    INBOX("Inbox", "bell", "notifikasi draf"),

    ALLOCATION("Alokasi gaji", "work", "50/30/20 kebutuhan keinginan tabungan gajian"),
    BUDGETS("Batas kategori", "gauge", "anggaran budget jatah limit"),
    GOALS("Target tabungan", "savings", "nabung impian dana darurat"),
    SINKING("Dana cadangan", "star", "tahunan pajak asuransi"),
    BILLS("Tagihan", "clock", "listrik air pulsa langganan rutin"),
    DEBTS("Utang dan cicilan", "card", "pinjaman kredit paylater hutang"),
    CLAIMS("Piutang dan titipan", "handshake", "dipinjam orang"),

    SAFE("Sisa aman", "shield", "bebas dipakai"),
    CAN_BUY("Boleh beli?", "gift", "cek belanja"),
    NET_WORTH("Kekayaan bersih", "trending_up", "aset"),
    INSIGHT("Insight", "pie", "grafik laporan tren"),
    HISTORY("Riwayat", "calendar", "transaksi catatan cari"),
    REALITY("Kalkulator realita", "calculator", "gaji per detik rokok langganan"),
    EXPORT("Ekspor laporan", "file", "pdf excel unduh"),

    WALLETS("Dompet", "wallet", "rekening bank e-wallet saldo bunga admin"),
    CATEGORIES("Kategori", "tag", "ikon warna"),
    PROFILES("Profil keuangan", "groups", "usaha pribadi bisnis"),
    BACKUP("Backup", "cloud", "cadangan pulihkan restore"),
    SECURITY("Keamanan", "lock", "pin sidik jari kunci wajah"),
    AUTOMATION("Otomatisasi", "bolt", "pengingat notifikasi impor"),
    MOOD("Suasana aplikasi", "moon", "tema ceria tenang warna animasi"),
}

private val groups = listOf(
    Triple("Mencatat", Tone.BLUE, MenuItem.entries.subList(0, 6)),
    Triple("Rencana", Tone.MINT, MenuItem.entries.subList(6, 13)),
    Triple("Melihat", Tone.LEMON, MenuItem.entries.subList(13, 20)),
    Triple("Mengatur", Tone.LAVENDER, MenuItem.entries.subList(20, 27)),
)

/** Seluruh fitur dalam satu halaman, bisa dicari dengan nama atau kata sehari-hari ("hutang", "pin"). */
@Composable
fun AllMenuScreen(onBack: () -> Unit, onOpen: (MenuItem) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val words = query.trim().lowercase().split(" ").filter(String::isNotBlank)
    val shown = groups.map { (title, tone, list) ->
        Triple(title, tone, list.filter { m -> words.all { it in "${m.label} ${m.hints}".lowercase() } })
    }.filter { it.third.isNotEmpty() }
    HeroScaffold(
        "Semua menu", onBack, if (shown.isEmpty()) TupiAct.WORRY else TupiAct.IDLE, "Mau ke mana?", "${MenuItem.entries.size} menu, semuanya ada di sini.",
        size = 92.dp, hold = "menu",
        controls = {
            SoftField(
                query, { query = it.take(40) }, Modifier.fillMaxWidth(),
                placeholder = { Text("Cari, misalnya utang") }, singleLine = true, shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = if (query.isEmpty()) null else ({ IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Hapus pencarian") } }),
                fill = MaterialTheme.colorScheme.surfaceContainerLowest,
            )
        },
    ) {
            if (shown.isEmpty()) EmptyState("Menu tidak ditemukan", "Coba kata lain, misalnya tagihan atau backup.", Modifier.padding(top = 24.dp))
            else LazyVerticalGrid(
                GridCells.Adaptive(96.dp),
                contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                shown.forEach { (title, tone, list) ->
                    item(key = title, span = { GridItemSpan(maxLineSpan) }) {
                        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(start = 4.dp, top = 8.dp).animateItem())
                    }
                    items(list, key = { it.name }) { m ->
                        Column(
                            Modifier.animateItem().fillMaxWidth().heightIn(min = 104.dp)
                                .cardClickable({ onOpen(m) }, RoundedCornerShape(16.dp), tone = tone).padding(horizontal = 6.dp, vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            KeyBadge(m.icon, MaterialTheme.colorScheme.onSurface, 44.dp)
                            Text(m.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
}
