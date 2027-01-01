package com.aamnnr.duitku.ui.screens.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.cardClickable
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.Tone

/** Semua fitur Duitku. [hints] = kata lain yang mungkin diketik di pencarian. */
enum class MenuItem(val label: String, val icon: String, val hints: String = "") {
    RECORD("Catat manual", "restaurant", "pengeluaran pemasukan tambah"),
    VOICE("Catat suara", "mic", "bicara mikrofon"),
    SCAN("Scan struk", "receipt", "foto nota kamera"),
    ASSISTANT("Asisten AI", "more", "tanya chat analisa"),
    TRANSFER("Transfer", "payments", "pindah antar dompet"),
    INBOX("Inbox", "phone", "notifikasi draf"),

    ALLOCATION("Alokasi gaji", "work", "50/30/20 kebutuhan keinginan tabungan gajian"),
    BUDGETS("Batas kategori", "shopping_cart", "anggaran budget jatah limit"),
    GOALS("Target tabungan", "savings", "nabung impian dana darurat"),
    SINKING("Dana cadangan", "car", "tahunan pajak asuransi"),
    BILLS("Tagihan", "wifi", "listrik air pulsa langganan rutin"),
    DEBTS("Utang dan cicilan", "card", "pinjaman kredit paylater hutang"),
    CLAIMS("Piutang dan titipan", "handshake", "dipinjam orang"),

    SAFE("Sisa aman", "star", "bebas dipakai"),
    CAN_BUY("Boleh beli?", "cafe", "cek belanja"),
    NET_WORTH("Kekayaan bersih", "trending_up", "aset"),
    INSIGHT("Insight", "pie", "grafik laporan tren"),
    HISTORY("Riwayat", "school", "transaksi catatan cari"),
    REALITY("Kalkulator realita", "fitness", "gaji per detik rokok langganan"),
    EXPORT("Ekspor laporan", "campaign", "pdf excel unduh"),

    WALLETS("Dompet", "wallet", "rekening bank e-wallet saldo bunga admin"),
    CATEGORIES("Kategori", "grocery", "ikon warna"),
    PROFILES("Profil keuangan", "groups", "usaha pribadi bisnis"),
    BACKUP("Backup", "inventory", "cadangan pulihkan restore"),
    SECURITY("Keamanan", "lock", "pin sidik jari kunci wajah"),
    AUTOMATION("Otomatisasi", "bolt", "pengingat notifikasi impor"),
    MOOD("Suasana aplikasi", "spa", "tema ceria tenang warna animasi"),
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
    StatusBarIcons(lightIcons = false)
    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding().imePadding()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "Kembali", onBack)
            Spacer(Modifier.width(12.dp))
            Text("Semua menu", style = MaterialTheme.typography.headlineSmall, color = OnHero)
        }
        OutlinedTextField(
            query, { query = it.take(40) },
            placeholder = { Text("Cari, misalnya utang") }, singleLine = true, shape = RoundedCornerShape(16.dp),
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = if (query.isEmpty()) null else ({ IconButton({ query = "" }) { Icon(Icons.Filled.Close, "Hapus pencarian") } }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        Spacer(Modifier.height(16.dp))
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(MaterialTheme.colorScheme.background),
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
}
