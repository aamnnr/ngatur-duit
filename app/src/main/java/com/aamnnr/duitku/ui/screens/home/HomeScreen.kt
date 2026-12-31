package com.aamnnr.duitku.ui.screens.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.flow.map
import com.aamnnr.duitku.domain.streakStatus
import com.aamnnr.duitku.ui.theme.OnHeroMuted
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.components.STREAK_CAP
import com.aamnnr.duitku.ui.components.StreakCard
import com.aamnnr.duitku.ui.components.trackGaze
import com.aamnnr.duitku.ui.components.LocalGaze
import com.aamnnr.duitku.ui.components.KokoGreeting
import com.aamnnr.duitku.ui.components.staggerItem
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.AVATAR_KEY
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.data.backup.AutoBackup
import com.aamnnr.duitku.domain.mergeTransfers
import com.aamnnr.duitku.domain.salaryWindow
import com.aamnnr.duitku.domain.effectiveSpendingLimit
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.ui.startMillis
import com.aamnnr.duitku.ui.endMillis
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.aamnnr.duitku.ui.bottomBarSpace
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.components.HomeSkeleton
import com.aamnnr.duitku.ui.components.Mood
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
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.cardClickable
import com.aamnnr.duitku.ui.components.QuickActionCard
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.BackupStatus
import com.aamnnr.duitku.ui.components.TransactionRow
import com.aamnnr.duitku.ui.components.WalletDeck
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.money
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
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

    /** Uang yang bebas dipakai sampai akhir periode. */
    val safe = com.aamnnr.duitku.data.repository.SafeSpends.observe(c)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Kebiasaan mencatat tujuh hari terakhir. */
    val streak = c.profiles.activeProfileId.flatMapLatest { pid ->
        val today = LocalDate.now()
        c.transactions.observeItems(pid, today.minusDays(STREAK_CAP.toLong()).startMillis(), today.endMillis()).map { streakStatus(it, today) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
    val safe by vm.safe.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val gaze = remember { mutableStateOf<Offset?>(null) }
    var editLimit by remember { mutableStateOf(false) }
    var safeSheet by remember { mutableStateOf(false) }
    StatusBarIcons(lightIcons = LocalCheerful.current)

    // Data hanya di HP: status menunjukkan apakah backup otomatis berjalan.
    val backupStatus = when {
        !backup.enabled -> BackupStatus.LOCAL
        backup.error != null -> BackupStatus.FAILED
        else -> BackupStatus.SAVED
    }
    // Transfer tampil sebagai satu baris "Asal → Tujuan".
    val days = mergeTransfers(s.recent).groupBy { it.first.date.toLocalDate() }

    CompositionLocalProvider(LocalGaze provides gaze) {
    Box(Modifier.fillMaxSize().trackGaze(gaze)) {
    // Skeleton saat data pertama dimuat, lalu memudar ke konten asli.
    Crossfade(targetState = s.loading, animationSpec = tween(320), label = "home") { loading ->
    if (loading) {
        HomeSkeleton()
        return@Crossfade
    }
    val stagger = rememberStagger()
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomBarSpace()),
    ) {
        item(key = "hero") {
            Hero {
            Header(
                name = s.userName,
                period = s.cycle.label(s.cycle.monthOf(LocalDate.now())),
                hasDrafts = localDrafts > 0,
                onOpenProfile = onOpenProfile,
                onOpenInbox = onOpenInbox,
            )
            BalanceBlock(
                total = s.totalBalance,
                hidden = hidden,
                status = backupStatus,
                caption = backupCaption(backup),
                onToggleHide = { vm.toggleHide(hidden) },
            )
            val (mood, message) = if (hidden) Mood.HIDDEN to "Aku tidak lihat, kok." else kokoSays(s.monthExpense, s.monthlyLimit)
            KokoGreeting(mood, message, Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp).offset(y = if (LocalCheerful.current) 8.dp else 0.dp))
            }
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
        safe?.let { sf ->
            staggerItem(stagger) { SafeSpendCard(sf, { safeSheet = true }, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }
        }
        staggerItem(stagger) {
            MonthlyProgressCard(
                title = when {
                    s.limitFromAllocation -> "Kebutuhan dan keinginan"
                    s.cycle.isCalendar -> "Pengeluaran bulan ini"
                    else -> "Pengeluaran periode ini"
                },
                spent = s.monthExpense,
                limit = s.monthlyLimit,
                onSetLimit = { if (s.limitFromAllocation) onPlan() else editLimit = true },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            )
        }
        streak?.let { st ->
            staggerItem(stagger) { StreakCard(st, Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp)) }
        }
        staggerItem(stagger) { SectionHeader("Aksi cepat", "Lainnya", onPlan) }
        staggerItem(stagger) {
            val neutral = MaterialTheme.colorScheme.onSurface
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(Icons.AutoMirrored.Outlined.Send, "Transfer", "Antar dompet", neutral, onTransfer, Modifier.weight(1f))
                    QuickActionCard(Icons.Outlined.DocumentScanner, "Scan struk", "Isi otomatis dari foto", neutral, onScan, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard(Icons.Outlined.Bolt, "Tagihan", "Listrik, air & pulsa", neutral, onBills, Modifier.weight(1f))
                    QuickActionCard(Icons.Outlined.BarChart, "Insight", "Tren pengeluaran", neutral, onInsight, Modifier.weight(1f))
                }
            }
        }
        staggerItem(stagger) { SectionHeader("Riwayat transaksi", "Lihat semua", onSeeAll) }
        if (days.isEmpty()) {
            staggerItem(stagger) { EmptyState("Belum ada catatan", "Tekan + di bawah untuk mulai mencatat.") }
        }
        days.forEach { (date, list) ->
            item(key = "day-$date") {
                val net = list.map { it.first }.filter { it.isCashflow }.sumOf { if (it.type == TransactionType.INCOME) it.amount else -it.amount }
                Row(motionItem().staggerIn(stagger).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp)) {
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
    // Isi yang digulir lewat di belakang bilah status, bukan di bawah jam dan ikonnya.
    Box(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(HeroBg))
    }
    }

    safe?.takeIf { safeSheet }?.let { SafeSpendSheet(it) { safeSheet = false } }
    if (editLimit) {
        LimitDialog(current = s.monthlyLimit, onDismiss = { editLimit = false }) {
            vm.setLimit(it)
            editLimit = false
        }
    }
}

/** Kepala Beranda: dongker dengan lembar isi melengkung di Ceria, menyatu dengan latar di Tenang. */
@Composable
private fun Hero(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().background(HeroBg)) {
        Column(Modifier.statusBarsPadding().padding(bottom = 12.dp), content = content)
        // Digambar setelah Koko, jadi Koko tampak berdiri di balik lembar isi.
        if (LocalCheerful.current) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(MaterialTheme.colorScheme.background),
            )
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
        else -> Mood.HAPPY to "Masih aman, sisa ${formatCompact(limit - spent)} bulan ini."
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
    !b.enabled -> "Hanya di HP ini · backup otomatis belum aktif"
    b.error != null -> "Backup otomatis gagal · cek Pengaturan"
    b.lastAt == null -> "Backup otomatis menunggu jadwal pertama"
    else -> "Backup terakhir ${com.aamnnr.duitku.ui.screens.more.backupAge(b.lastAt)}"
}

@Composable
private fun Header(name: String, period: String, hasDrafts: Boolean, onOpenProfile: () -> Unit, onOpenInbox: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .sharedContainer(AVATAR_KEY, CircleShape)
                .size(44.dp)
                .cardClickable(onOpenProfile, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(initials(name), style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name.ifBlank { "Duitku" }, style = MaterialTheme.typography.bodySmall, color = OnHeroMuted,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(period, style = MaterialTheme.typography.titleMedium, color = OnHero, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        CircleButton(Icons.Outlined.Notifications, "Inbox", onOpenInbox, badge = hasDrafts)
    }
}

private fun initials(name: String): String =
    name.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() }.ifEmpty { "D" }

@Composable
private fun BalanceBlock(total: Long, hidden: Boolean, status: BackupStatus, caption: String, onToggleHide: () -> Unit) {
    // Merah biasa tidak terbaca di atas dongker.
    val failed = if (LocalCheerful.current) Color(0xFFFFA79E) else ExpenseRed
    Column(Modifier.padding(start = 20.dp, end = 16.dp, top = 24.dp)) {
        Text("Total saldo aktif", style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted)
        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedRupiah(total, MaterialTheme.typography.displaySmall, OnHero, modifier = Modifier.weight(1f), hideable = true)
            CircleButton(
                if (hidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                if (hidden) "Tampilkan saldo" else "Sembunyikan saldo",
                onToggleHide,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                when (status) {
                    BackupStatus.LOCAL -> Icons.Outlined.PhoneAndroid
                    BackupStatus.FAILED -> Icons.Outlined.CloudOff
                    else -> Icons.Outlined.CloudDone
                },
                null,
                tint = if (status == BackupStatus.FAILED) failed else OnHeroMuted,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(caption, style = MaterialTheme.typography.bodySmall,
                color = if (status == BackupStatus.FAILED) failed else OnHeroMuted)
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
                Text("Dipakai untuk progres \"Pengeluaran bulan ini\". Isi 0 untuk menonaktifkan.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                AmountField(value, { value = it }, label = "Batas per bulan")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(value.signedAmount().coerceAtLeast(0)) }) { Text("Simpan") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}
