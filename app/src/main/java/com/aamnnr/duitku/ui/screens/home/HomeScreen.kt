package com.aamnnr.duitku.ui.screens.home

import com.aamnnr.duitku.ui.dayMonth
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import com.aamnnr.duitku.ui.components.softSpring
import com.aamnnr.duitku.ui.components.Shortcut
import com.aamnnr.duitku.data.local.GoalWithSaved
import com.aamnnr.duitku.domain.SafeToSpend
import com.aamnnr.duitku.ui.screens.menu.MenuItem
import com.aamnnr.duitku.ui.appContainer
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
import com.aamnnr.duitku.ui.components.TupiGreeting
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
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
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
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.BackupStatus
import com.aamnnr.duitku.ui.components.TransactionRow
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

    /** Target tabungan yang paling dekat tercapai. */
    val nearestGoal = c.profiles.activeProfileId.flatMapLatest { c.plans.observeGoals(it) }
        .map { list -> list.filter { !it.goal.isSinkingFund && it.goal.status != "DONE" && it.goal.targetAmount > 0 }.maxByOrNull { it.saved.toDouble() / it.goal.targetAmount } }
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
    onOpenProfile: () -> Unit,
    onOpenInbox: () -> Unit,
    onTransfer: () -> Unit,
    onScan: () -> Unit,
    onVoice: () -> Unit,
    onAllMenu: () -> Unit,
    onPlan: () -> Unit,
) {
    val vm = appViewModel { HomeViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    val backup by vm.backup.collectAsStateWithLifecycle()
    val localDrafts by vm.localDrafts.collectAsStateWithLifecycle()
    val hidden = LocalHideBalance.current
    val safe by vm.safe.collectAsStateWithLifecycle()
    val streak by vm.streak.collectAsStateWithLifecycle()
    val goal by vm.nearestGoal.collectAsStateWithLifecycle()
    val pager = rememberPagerState { 3 }
    val scope = rememberCoroutineScope()
    val gaze = remember { mutableStateOf<Offset?>(null) }
    var editLimit by remember { mutableStateOf(false) }
    var safeSheet by remember { mutableStateOf(false) }
    StatusBarIcons(lightIcons = false)
    val menuFocus = appContainer().menuFocus
    LaunchedEffect(Unit) {
        when (menuFocus.value) {
            MenuItem.SAFE.name -> pager.scrollToPage(1)
            MenuItem.CAN_BUY.name -> { pager.scrollToPage(1); safeSheet = true }
            else -> return@LaunchedEffect
        }
        menuFocus.value = null
    }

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
            // Kepala yang digeser: saldo, sisa aman, lalu target terdekat. Tupi tetap berdiri dan ikut menanggapi.
            HorizontalPager(pager, beyondViewportPageCount = 2, verticalAlignment = Alignment.Top) { page ->
                when (page) {
                    0 -> BalanceBlock(
                        total = s.totalBalance,
                        hidden = hidden,
                        status = backupStatus,
                        caption = backupCaption(backup),
                        onToggleHide = { vm.toggleHide(hidden) },
                    )
                    1 -> SafeBlock(safe) { safeSheet = true }
                    else -> GoalBlock(goal, onPlan)
                }
            }
            PagerDots(pager.currentPage) { scope.launch { pager.animateScrollToPage(it) } }
            val (mood, message) = when {
                hidden -> Mood.HIDDEN to "Aku tidak lihat, kok."
                pager.currentPage == 1 -> safeSays(safe)
                pager.currentPage == 2 -> goalSays(goal)
                else -> tupiSays(s.monthExpense, s.monthlyLimit)
            }
            TupiGreeting(mood, message, hold = goal?.goal?.icon.takeIf { pager.currentPage == 2 && !hidden }, modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 8.dp).offset(y = if (LocalCheerful.current) 8.dp else 0.dp))
            }
        }
        staggerItem(stagger) {
            Row(Modifier.padding(horizontal = 12.dp).padding(top = 4.dp)) {
                Shortcut("mic", "Suara", onVoice, Modifier.weight(1f))
                Shortcut("receipt", "Scan struk", onScan, Modifier.weight(1f))
                Shortcut("payments", "Transfer", onTransfer, Modifier.weight(1f))
                Shortcut("menu", "Semua menu", onAllMenu, Modifier.weight(1f))
            }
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

/** Kepala Beranda: langit dengan lembar isi melengkung di Ceria, menyatu dengan latar di Tenang. */
@Composable
private fun Hero(content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth().background(HeroBg)) {
        Column(Modifier.statusBarsPadding().padding(bottom = 12.dp), content = content)
        // Digambar setelah Tupi, jadi Tupi tampak berdiri di balik lembar isi.
        if (LocalCheerful.current) {
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(24.dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(MaterialTheme.colorScheme.background),
            )
        }
    }
}

/** Ekspresi dan kalimat Tupi sesuai kondisi pengeluaran bulan ini dan jam. */
private fun tupiSays(spent: Long, limit: Long): Pair<Mood, String> {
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
    val failed = ExpenseRed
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

/** Kartu kepala kedua: uang yang benar-benar bebas dipakai sampai akhir periode. */
@Composable
private fun SafeBlock(s: SafeToSpend?, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 24.dp)) {
        Text(if (s == null) "Sisa aman" else "Sisa aman sampai ${s.until.dayMonth()}", style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted)
        AnimatedRupiah(s?.free ?: 0, MaterialTheme.typography.displaySmall, if ((s?.free ?: 0) < 0) ExpenseRed else OnHero, hideable = true)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if ((s?.free ?: 0) >= 0) "Sekitar ${money(s?.perDay ?: 0, hideable = true)} per hari" else "Kebutuhan melebihi uang yang ada",
                style = MaterialTheme.typography.bodySmall, color = OnHeroMuted, modifier = Modifier.weight(1f),
            )
            HeroButton("Boleh beli nggak?", onOpen)
        }
    }
}

/** Kartu kepala ketiga: target tabungan terdekat. */
@Composable
private fun GoalBlock(g: GoalWithSaved?, onPlan: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 24.dp)) {
        Text("Target terdekat", style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted)
        Text(
            if (g == null) "Belum ada" else "${g.goal.name} ${(g.saved * 100 / g.goal.targetAmount).coerceIn(0, 100)}%",
            style = MaterialTheme.typography.displaySmall, color = OnHero, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (g == null) "Liburan, dana darurat, atau gadget" else "Tinggal ${money((g.goal.targetAmount - g.saved).coerceAtLeast(0), hideable = true)} lagi",
                style = MaterialTheme.typography.bodySmall, color = OnHeroMuted, modifier = Modifier.weight(1f),
            )
            HeroButton(if (g == null) "Buat target" else "Lihat rencana", onPlan)
        }
    }
}

@Composable
private fun HeroButton(label: String, onClick: () -> Unit) {
    Text(
        label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp),
    )
}

/** Penanda halaman; yang aktif memanjang. */
@Composable
private fun PagerDots(current: Int, onPick: (Int) -> Unit) {
    val names = listOf("Saldo", "Sisa aman", "Target")
    Row(Modifier.padding(start = 12.dp)) {
        names.forEachIndexed { i, name ->
            val width by animateDpAsState(if (i == current) 20.dp else 8.dp, softSpring(), label = "dot")
            Box(
                Modifier.height(32.dp).clip(RoundedCornerShape(8.dp)).selectable(i == current, role = Role.Tab) { onPick(i) }
                    .semantics { contentDescription = name }.padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.width(width).height(8.dp).clip(CircleShape).background(OnHero.copy(alpha = if (i == current) 1f else 0.35f))) }
        }
    }
}

private fun safeSays(s: SafeToSpend?): Pair<Mood, String> = when {
    s == null -> Mood.CALM to "Sebentar, aku hitung dulu."
    s.free < 0 -> Mood.WORRIED to "Uangmu sudah punya tujuan semua. Tahan dulu belanja yang bisa ditunda."
    else -> Mood.HAPPY to "Mau beli sesuatu? Tanya aku dulu."
}

private fun goalSays(g: GoalWithSaved?): Pair<Mood, String> = when {
    g == null -> Mood.HAPPY to "Punya rencana besar? Buat targetnya, nanti aku bantu jaga."
    g.saved * 5 >= g.goal.targetAmount * 4 -> Mood.WOW to "Sedikit lagi sampai."
    else -> Mood.HAPPY to "Pelan-pelan saja, yang penting rutin."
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
