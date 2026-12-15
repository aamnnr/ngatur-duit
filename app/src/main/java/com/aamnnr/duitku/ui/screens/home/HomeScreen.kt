package com.aamnnr.duitku.ui.screens.home

import com.aamnnr.duitku.ui.components.staggerItem
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.AVATAR_KEY
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.data.backup.AutoBackup
import com.aamnnr.duitku.domain.mergeTransfers
import com.aamnnr.duitku.domain.salaryIn
import com.aamnnr.duitku.domain.salaryWindow
import com.aamnnr.duitku.domain.effectiveSpendingLimit
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.ui.startMillis
import com.aamnnr.duitku.ui.endMillis
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.aamnnr.duitku.ui.bottomBarSpace
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.components.HomeSkeleton
import com.aamnnr.duitku.ui.components.KokoCard
import com.aamnnr.duitku.ui.components.Mood
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.TransactionItem
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.domain.computeStats
import com.aamnnr.duitku.domain.isCashflow
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.ui.LocaleID
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.LocalHideBalance
import com.aamnnr.duitku.ui.components.MonthlyProgressCard
import com.aamnnr.duitku.ui.components.GlassCircleButton
import com.aamnnr.duitku.ui.components.OverlineText
import com.aamnnr.duitku.ui.components.QuickActionCard
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.SyncChip
import com.aamnnr.duitku.ui.components.SyncStatus
import com.aamnnr.duitku.ui.components.TransactionRow
import com.aamnnr.duitku.ui.components.WalletDeck
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.money
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.endDate
import com.aamnnr.duitku.ui.millisRange
import com.aamnnr.duitku.ui.startDate
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import com.aamnnr.duitku.ui.theme.TransferBlue
import com.aamnnr.duitku.ui.toLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

data class HomeState(
    val userName: String = "",
    val wallets: List<WalletWithBalance> = emptyList(),
    val monthExpense: Long = 0,
    val monthlyLimit: Long = 0,
    val recent: List<TransactionItem> = emptyList(),
    val loading: Boolean = false,
    val cycle: PayCycle = PayCycle(),
    /** True bila batas berasal dari alokasi gaji (jatah kebutuhan + keinginan). */
    val limitFromAllocation: Boolean = false,
) {
    val totalBalance: Long get() = wallets.sumOf { it.balance }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(private val c: AppContainer) : ViewModel() {
    val state = combine(c.profiles.activeProfileId, c.settings.payCycle, ::Pair).flatMapLatest { (pid, cycle) ->
        // "Bulan ini" = periode gaji berjalan (sama dengan bulan kalender bila tanggal gajian = 1).
        val range = cycle.periodOf(LocalDate.now())
        val from = salaryWindow(range).start.startMillis()
        val to = range.endInclusive.endMillis()
        val name = combine(c.profiles.activeProfile, c.settings.displayName) { p, n -> n.ifBlank { p?.name.orEmpty() } }
        combine(
            name,
            c.wallets.observeWithBalance(pid),
            c.transactions.observeItems(pid, from, to),
            combine(c.settings.monthlyLimit(pid), c.settings.allocationPlan(pid), ::Pair),
            c.transactions.observeRecent(pid, 8),
        ) { n, wallets, items, (manualLimit, plan), recent ->
            val base = com.aamnnr.duitku.domain.allocationBase(items, range)
            val limit = effectiveSpendingLimit(plan, base, manualLimit)
            HomeState(n, wallets, computeStats(items.filter { it.date.toLocalDate() in range }, range.start, range.endInclusive).expense, limit, recent, cycle = cycle, limitFromAllocation = plan != null && base > 0)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState(loading = true))

    /** Waktu backup otomatis terakhir (null = backup otomatis belum diatur) dan galatnya. */
    val backup = combine(
        c.settings.observeText(AutoBackup.KEY_FOLDER),
        c.settings.observeText(AutoBackup.KEY_LAST),
        c.settings.observeText(AutoBackup.KEY_ERROR),
    ) { folder, last, error -> BackupInfo(!folder.isNullOrBlank(), last?.toLongOrNull(), error?.takeIf { it.isNotBlank() }) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupInfo(false, null, null))
    val localDrafts = c.notificationDrafts.pendingCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun toggleHide(current: Boolean) = viewModelScope.launch { c.settings.setHideBalance(!current) }

    fun setLimit(amount: Long) = viewModelScope.launch {
        c.settings.setMonthlyLimit(c.profiles.activeProfileId.first(), amount)
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("d MMM yyyy", LocaleID)

private fun greeting(): String = when (LocalTime.now().hour) {
    in 4..10 -> "Selamat Pagi,"
    in 11..14 -> "Selamat Siang,"
    in 15..17 -> "Selamat Sore,"
    else -> "Selamat Malam,"
}

@Composable
fun HomeScreen(
    onOpenTransaction: (TransactionItem) -> Unit,
    onSeeAll: () -> Unit,
    onOpenWallet: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenInbox: () -> Unit,
    onTransfer: () -> Unit,
    onScan: () -> Unit,
    onBills: () -> Unit,
    onInsight: () -> Unit,
    onPlan: () -> Unit,
) {
    val vm = appViewModel { HomeViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val backup by vm.backup.collectAsStateWithLifecycle()
    val localDrafts by vm.localDrafts.collectAsStateWithLifecycle()
    val hidden = LocalHideBalance.current
    var editLimit by remember { mutableStateOf(false) }
    StatusBarIcons(lightIcons = false)

    // Data hanya di HP: status menunjukkan apakah backup otomatis berjalan.
    val syncStatus = when {
        !backup.enabled -> SyncStatus.LOCAL
        backup.error != null -> SyncStatus.OFFLINE
        else -> SyncStatus.SYNCED
    }
    // Transfer tampil sebagai satu baris "Asal → Tujuan".
    val days = mergeTransfers(s.recent).groupBy { it.first.date.toLocalDate() }

    // Skeleton saat data pertama dimuat, lalu memudar ke konten asli.
    Crossfade(targetState = s.loading, animationSpec = tween(320), label = "home") { loading ->
    if (loading) {
        HomeSkeleton()
        return@Crossfade
    }
    val stagger = rememberStagger()
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = bottomBarSpace()),
    ) {
        staggerItem(stagger) {
            Header(
                name = s.userName,
                synced = syncStatus == SyncStatus.SYNCED,
                hasDrafts = localDrafts > 0,
                onOpenProfile = onOpenProfile,
                onOpenInbox = onOpenInbox,
            )
        }
        staggerItem(stagger) {
            BalanceBlock(
                total = s.totalBalance,
                hidden = hidden,
                status = syncStatus,
                caption = backupCaption(backup),
                onToggleHide = { vm.toggleHide(hidden) },
            )
        }
        if (s.wallets.isNotEmpty()) {
            staggerItem(stagger) {
                WalletDeck(
                    s.wallets, s.userName,
                    onOpen = { onOpenWallet(it.id) },
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
        staggerItem(stagger) {
            MonthlyProgressCard(
                title = when {
                    s.limitFromAllocation -> "Kebutuhan + Keinginan"
                    s.cycle.isCalendar -> "Pengeluaran Bulan Ini"
                    else -> "Pengeluaran Periode Ini"
                },
                spent = s.monthExpense,
                limit = s.monthlyLimit,
                onSetLimit = { if (s.limitFromAllocation) onPlan() else editLimit = true },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
            )
        }
        staggerItem(stagger) {
            val (mood, message) = kokoSays(s.monthExpense, s.monthlyLimit)
            KokoCard(mood, message, Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp))
        }
        staggerItem(stagger) { SectionHeader("Aksi Cepat", "Lainnya", onPlan) }
        staggerItem(stagger) {
            val neutral = MaterialTheme.colorScheme.onSurface
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(Icons.AutoMirrored.Outlined.Send, "Transfer", "Pindah saldo antar dompet", neutral, onTransfer, Modifier.weight(1f))
                    QuickActionCard(Icons.Outlined.DocumentScanner, "Scan Struk", "Otomatis dibaca AI", neutral, onScan,
                        Modifier.weight(1f), badge = "AI")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(Icons.Outlined.Bolt, "Tagihan", "Listrik, air & pulsa", neutral, onBills, Modifier.weight(1f))
                    QuickActionCard(Icons.Outlined.BarChart, "Insight", "Tren pengeluaran", neutral, onInsight, Modifier.weight(1f))
                }
            }
        }
        staggerItem(stagger) { SectionHeader("Riwayat Transaksi", "Lihat Semua", onSeeAll) }
        if (days.isEmpty()) {
            staggerItem(stagger) { EmptyState("Belum ada catatan", "Tekan + di bawah untuk mulai mencatat.") }
        }
        days.forEach { (date, list) ->
            item(key = "day-$date") {
                val net = list.map { it.first }.filter { it.isCashflow }.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
                Row(motionItem().staggerIn(stagger).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 6.dp)) {
                    Text(dayLabel(date), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    if (net != 0L) {
                        Text(money(kotlin.math.abs(net), if (net > 0) "+" else "-") + if (net > 0) " net" else "",
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                            color = if (net > 0) IncomeGreen else ExpenseRed)
                    }
                }
            }
            items(list, key = { "tx-${it.first.id}" }) { (tx, peer) ->
                TransactionRow(tx, onClick = { onOpenTransaction(tx) }, modifier = motionItem().staggerIn(stagger), peer = peer, merged = true)
            }
        }
    }
    }

    if (editLimit) {
        LimitDialog(current = s.monthlyLimit, onDismiss = { editLimit = false }) {
            vm.setLimit(it)
            editLimit = false
        }
    }
}

/** Ekspresi dan kalimat Koko sesuai kondisi pengeluaran bulan ini dan jam. */
private fun kokoSays(spent: Long, limit: Long): Pair<Mood, String> {
    val hour = LocalTime.now().hour
    val ratio = if (limit > 0) spent.toDouble() / limit else -1.0
    return when {
        hour >= 23 || hour < 5 -> Mood.SLEEPY to "Sudah larut. Catat yang tadi, lalu istirahat ya."
        ratio < 0 -> Mood.CALM to "Atur batas bulanan, nanti aku bantu jaga pengeluaranmu."
        ratio >= 1.0 -> Mood.SAD to "Batas bulan ini sudah lewat ${formatCompact(spent - limit)}. Yuk rem dulu."
        ratio >= 0.75 -> Mood.WORRIED to "Sudah ${(ratio * 100).toInt()}% dari batas. Pelan-pelan ya."
        else -> Mood.HAPPY to "Masih aman! Sisa ${formatCompact(limit - spent)} untuk bulan ini."
    }
}

private fun dayLabel(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Hari ini, ${date.format(dayFormat)}"
        today.minusDays(1) -> "Kemarin, ${date.format(dayFormat)}"
        else -> date.format(dayFormat)
    }
}

/** Status backup otomatis untuk Beranda. */
data class BackupInfo(val enabled: Boolean, val lastAt: Long?, val error: String?)

private fun backupCaption(b: BackupInfo): String = when {
    !b.enabled -> "Data tersimpan di HP ini · atur backup otomatis di Pengaturan"
    b.error != null -> "Backup otomatis gagal · cek Pengaturan"
    b.lastAt == null -> "Backup otomatis menunggu jadwal pertama"
    else -> "Backup terakhir ${com.aamnnr.duitku.ui.screens.more.backupAge(b.lastAt)}"
}

@Composable
private fun Header(name: String, synced: Boolean, hasDrafts: Boolean, onOpenProfile: () -> Unit, onOpenInbox: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        // Hanya lingkaran avatar yang dipotong; titik status berada di luar potongan agar utuh.
        Box(Modifier.size(50.dp)) {
            Box(
                Modifier
                    .sharedContainer(AVATAR_KEY, CircleShape)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(2.dp, MaterialTheme.colorScheme.surfaceContainerLowest, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(initials(name), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 1.dp, y = 1.dp)
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(if (synced) IncomeGreen else MaterialTheme.colorScheme.outline),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(greeting(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(name.ifBlank { "Duitku" }, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        GlassCircleButton(Icons.Outlined.Notifications, "Inbox", onOpenInbox, badge = hasDrafts)
    }
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "D" }

@Composable
private fun BalanceBlock(total: Long, hidden: Boolean, status: SyncStatus, caption: String, onToggleHide: () -> Unit) {
    Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OverlineText("Total saldo aktif")
            Spacer(Modifier.width(8.dp))
            SyncChip(status)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedRupiah(total, MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f), hideable = true)
            GlassCircleButton(
                if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                onToggleHide,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (status) {
                    SyncStatus.LOCAL -> Icons.Outlined.PhoneAndroid
                    SyncStatus.OFFLINE -> Icons.Outlined.CloudOff
                    else -> Icons.Outlined.CloudDone
                },
                null,
                tint = if (status == SyncStatus.SYNCED) IncomeGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(" $caption", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String, onAction: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 24.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onAction) {
            Text(action, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LimitDialog(current: Long, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var value by remember { mutableStateOf(amountFieldValue(current)) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text("Batas pengeluaran bulanan") },
        text = {
            Column {
                Text("Dipakai untuk progres \"Pengeluaran Bulan Ini\". Isi 0 untuk menonaktifkan.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                AmountField(value, { value = it }, label = "Batas per bulan")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value.signedAmount().coerceAtLeast(0)) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
