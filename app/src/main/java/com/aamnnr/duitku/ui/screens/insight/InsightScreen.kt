package com.aamnnr.duitku.ui.screens.insight

import androidx.compose.foundation.background
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.theme.HeroBg
import com.aamnnr.duitku.ui.theme.OnHeroMuted
import com.aamnnr.duitku.ui.theme.OnHero
import com.aamnnr.duitku.ui.components.cardSurface
import com.aamnnr.duitku.ui.components.TupiAct
import com.aamnnr.duitku.ui.components.LinkRow
import com.aamnnr.duitku.ui.components.ToneBadge
import com.aamnnr.duitku.ui.components.SkyTitle
import com.aamnnr.duitku.ui.components.SkyHeader
import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.staggerItem
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.SwapContent
import com.aamnnr.duitku.ui.components.RollingNumber
import com.aamnnr.duitku.ui.components.ProgressTrack
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.domain.PayCycle
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import com.aamnnr.duitku.ui.components.SlidingTabs
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.aamnnr.duitku.ui.bottomBarSpace
import com.aamnnr.duitku.ui.components.ListSkeleton
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.CategoryTotal
import com.aamnnr.duitku.domain.PeriodStats
import com.aamnnr.duitku.domain.TransactionItem
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.computeStats
import com.aamnnr.duitku.domain.dailyExpenses
import com.aamnnr.duitku.domain.isCashflow
import com.aamnnr.duitku.domain.monthlyExpenses
import com.aamnnr.duitku.ui.LocaleID
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.AnimatedRupiah
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.PeriodPill
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.TrendChart
import com.aamnnr.duitku.ui.components.toColor
import com.aamnnr.duitku.ui.dayMonth
import com.aamnnr.duitku.ui.endMillis
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.label
import com.aamnnr.duitku.ui.startMillis
import com.aamnnr.duitku.ui.theme.ExpenseRed
import com.aamnnr.duitku.ui.theme.IncomeGreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import com.aamnnr.duitku.domain.isRoutineIncome
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.aamnnr.duitku.data.export.ExportService
import com.aamnnr.duitku.domain.projectSpending
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle

enum class PeriodType(val label: String) { MONTH("Bulan"), QUARTER("Kuartal"), YEAR("Tahun") }

/** Satu periode laporan, ditandai dengan tanggal awalnya. "Bulan" mengikuti periode gaji ([cycle]). */
data class Period(val type: PeriodType, val start: LocalDate, val cycle: PayCycle = PayCycle()) {
    val end: LocalDate
        get() = when (type) {
            PeriodType.MONTH -> cycle.rangeOf(cycle.monthOf(start)).endInclusive
            PeriodType.QUARTER -> start.plusMonths(3).minusDays(1)
            PeriodType.YEAR -> start.plusYears(1).minusDays(1)
        }

    fun shift(delta: Long) = copy(
        start = when (type) {
            PeriodType.MONTH -> cycle.startOf(cycle.monthOf(start).plusMonths(delta))
            PeriodType.QUARTER -> start.plusMonths(3 * delta)
            PeriodType.YEAR -> start.plusYears(delta)
        },
    )

    val label: String
        get() = when (type) {
            PeriodType.MONTH -> cycle.label(cycle.monthOf(start))
            PeriodType.QUARTER -> "Kuartal ${(start.monthValue - 1) / 3 + 1} ${start.year}"
            PeriodType.YEAR -> start.year.toString()
        }

    val isCurrent: Boolean get() = LocalDate.now() in start..end

    companion object {
        fun current(type: PeriodType, today: LocalDate = LocalDate.now(), cycle: PayCycle = PayCycle()): Period = when (type) {
            PeriodType.MONTH -> Period(type, cycle.periodOf(today).start, cycle)
            PeriodType.QUARTER -> Period(type, LocalDate.of(today.year, ((today.monthValue - 1) / 3) * 3 + 1, 1))
            PeriodType.YEAR -> Period(type, LocalDate.of(today.year, 1, 1))
        }
    }
}

data class InsightNote(val icon: String, val text: String)

data class InsightState(
    val period: Period = Period.current(PeriodType.MONTH),
    val stats: PeriodStats = PeriodStats(),
    val previousExpense: Long = 0,
    val series: List<Long> = emptyList(),
    val seriesLabels: List<String> = emptyList(),
    val categories: List<CategoryTotal> = emptyList(),
    /** Pemasukan per kategori di periode ini. */
    val incomeCategories: List<CategoryTotal> = emptyList(),
    val notes: List<InsightNote> = emptyList(),
    val items: List<TransactionItem> = emptyList(),
    val loading: Boolean = false,
) {
    /** Perubahan pengeluaran dibanding periode sebelumnya, dalam persen; null bila tidak bisa dibandingkan. */
    val changePercent: Int?
        get() = if (previousExpense <= 0) null else ((stats.expense - previousExpense) * 100 / previousExpense).toInt()
}

@OptIn(ExperimentalCoroutinesApi::class)
class InsightViewModel(c: AppContainer) : ViewModel() {
    private var cycle = PayCycle.current
    private val period = MutableStateFlow(Period.current(PeriodType.MONTH, cycle = cycle))

    init {
        // Tanggal gajian diubah → periode "Bulan" ikut menyesuaikan.
        viewModelScope.launch {
            c.settings.payCycle.collect { cy ->
                if (cy != cycle) {
                    cycle = cy
                    period.update { Period.current(it.type, cycle = cy) }
                }
            }
        }
    }

    val state = combine(c.profiles.activeProfileId, period, ::Pair).flatMapLatest { (pid, p) ->
        val prev = p.shift(-1)
        combine(
            c.transactions.observeItems(pid, p.start.startMillis(), p.end.endMillis()),
            c.transactions.observeSummary(pid, prev.start.startMillis(), prev.end.endMillis()),
            c.transactions.observeCategoryTotals(pid, TransactionType.EXPENSE, p.start.startMillis(), p.end.endMillis()),
            c.transactions.observeCategoryTotals(pid, TransactionType.INCOME, p.start.startMillis(), p.end.endMillis()),
        ) { items, prevSummary, categories, incomeCategories ->
            val stats = computeStats(items, p.start, p.end)
            val (series, labels) = if (p.type == PeriodType.MONTH) {
                dailyExpenses(items, p.start, p.end) to
                    (0..(p.end.toEpochDay() - p.start.toEpochDay()).toInt()).map { p.start.plusDays(it.toLong()).dayMonth() }
            } else {
                val values = monthlyExpenses(items, p.start, p.end)
                values to values.indices.map {
                    p.start.plusMonths(it.toLong()).month.getDisplayName(TextStyle.SHORT, LocaleID)
                }
            }
            InsightState(p, stats, prevSummary.expense, series, labels, categories, incomeCategories, buildNotes(items, stats, categories), items)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), InsightState(loading = true))

    fun setType(type: PeriodType) = period.update { Period.current(type, cycle = cycle) }
    fun shift(delta: Long) = period.update { it.shift(delta) }
}

/** Catatan otomatis sederhana dari pola transaksi. */
internal fun buildNotes(items: List<TransactionItem>, stats: PeriodStats, categories: List<CategoryTotal>): List<InsightNote> {
    val notes = mutableListOf<InsightNote>()
    if (stats.income > 0) {
        val rate = ((stats.income - stats.expense) * 100 / stats.income).toInt()
        notes += when {
            rate >= 20 -> InsightNote("savings", "Kamu menyisihkan $rate% dari pemasukan. Pertahankan, idealnya minimal 20%.")
            rate >= 0 -> InsightNote("savings", "Sisa pemasukanmu $rate%. Coba naikkan ke 20% agar ada ruang menabung.")
            else -> InsightNote("bolt", "Pengeluaran melebihi pemasukan sebesar ${formatRupiah(stats.expense - stats.income)}.")
        }
    }
    categories.firstOrNull()?.let { top ->
        if (stats.expense > 0) {
            val share = (top.total * 100 / stats.expense).toInt()
            if (share >= 30) notes += InsightNote(top.icon ?: "more", "${top.name} menyerap $share% pengeluaranmu. Cek apakah ada yang bisa dihemat.")
        }
    }
    val expenses = items.filter { it.isCashflow && it.type == TransactionType.EXPENSE }
    val small = expenses.filter { it.amount < 20_000 }
    if (small.size >= 5) {
        notes += InsightNote("receipt", "${small.size} transaksi kecil di bawah Rp 20rb, totalnya ${formatRupiah(small.sumOf { it.amount })}. Yang kecil-kecil ternyata lumayan.")
    }
    val zone = ZoneId.systemDefault()
    val night = expenses.filter { Instant.ofEpochMilli(it.date).atZone(zone).hour >= 21 }
    if (night.size >= 3) {
        notes += InsightNote("movie", "${night.size} pengeluaran terjadi di atas jam 9 malam (${formatRupiah(night.sumOf { it.amount })}).")
    }
    return notes
}

@Composable
fun InsightScreen(onOpenCategory: (String?, YearMonth) -> Unit, onOpenHistory: (YearMonth) -> Unit) {
    val vm = appViewModel { InsightViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    StatusBarIcons(lightIcons = false)
    val month = YearMonth.from(s.period.start)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportDialog by remember { mutableStateOf(false) }
    val pager = rememberPagerState(initialPage = s.period.type.ordinal) { PeriodType.entries.size }
    // Halaman yang berhenti setelah diusap/diketuk menentukan jenis periode.
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { page ->
            val type = PeriodType.entries[page]
            if (type != vm.state.value.period.type) vm.setType(type)
        }
    }

    Crossfade(targetState = s.loading, animationSpec = tween(320), label = "insight") { loading ->
    if (loading) {
        ListSkeleton(listOf(56, 150, 220, 160))
        return@Crossfade
    }
    Column(Modifier.fillMaxSize().background(HeroBg).statusBarsPadding()) {
        SkyTitle("Insight")
        SlidingTabs(PeriodType.entries.map { it.label }, pager, Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
        HorizontalPager(pager, Modifier.weight(1f), verticalAlignment = Alignment.Top) { page ->
        // Halaman tetangga menampilkan kerangka sampai datanya dimuat setelah usapan berhenti.
        if (PeriodType.entries[page] != s.period.type) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { ListSkeleton(listOf(140, 190, 70, 220), title = false) }
            return@HorizontalPager
        }
    val stagger = rememberStagger()
    LazyColumn(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = bottomBarSpace()),
    ) {
        item(key = "sky") {
            SkyHeader(null, act = if (s.stats.expense > 0) TupiAct.READ else TupiAct.IDLE) {
                PeriodPill(
                    label = s.period.label,
                    onPrev = { vm.shift(-1) },
                    onNext = { vm.shift(1) },
                    canNext = !s.period.isCurrent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                )
                Spacer(Modifier.height(12.dp))
                Text("Pengeluaran", style = MaterialTheme.typography.bodyMedium, color = OnHeroMuted)
                AnimatedRupiah(s.stats.expense, MaterialTheme.typography.headlineMedium, OnHero)
                s.changePercent?.let { ChangeText(it, s.period) }
            }
        }
        staggerItem(stagger) {
            KopiCard(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp), tone = Tone.BLUE) {
                TrendChart(s.series, s.seriesLabels, MaterialTheme.colorScheme.primary, height = 160)
            }
        }
        staggerItem(stagger) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniStat("Masuk", s.stats.income, IncomeGreen, Tone.MINT, Modifier.weight(1f))
                MiniStat("Keluar", s.stats.expense, ExpenseRed, Tone.PEACH, Modifier.weight(1f))
                val net = s.stats.income - s.stats.expense
                MiniStat("Selisih", net, if (net >= 0) IncomeGreen else ExpenseRed, Tone.LAVENDER, Modifier.weight(1f))
            }
        }
        if (s.period.type == PeriodType.MONTH && s.period.isCurrent && s.stats.expense > 0) {
            staggerItem(stagger) {
                val proj = projectSpending(s.stats.expense)
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).cardSurface(tone = Tone.LEMON).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    KeyBadge("gauge", MaterialTheme.colorScheme.onSurface, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column {
                    Text("Kalau terus begini", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Dengan laju sekarang, pengeluaran bulan ini akan mencapai ${formatRupiah(proj.monthEnd)} " +
                            "dan sekitar ${formatCompact(proj.year)} dalam setahun.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    }
                }
            }
        }
        staggerItem(stagger) {
            var showIncome by rememberSaveable { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 24.dp, bottom = 16.dp)) {
                Row(Modifier.padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Rincian kategori", style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f))
                    MorphChip(selected = !showIncome, onClick = { showIncome = false }, label = { Text("Keluar") })
                    Spacer(Modifier.width(8.dp))
                    MorphChip(selected = showIncome, onClick = { showIncome = true }, label = { Text("Masuk") })
                }
                SwapContent(showIncome, forward = showIncome) { income ->
                    Column(Modifier.fillMaxWidth()) {
                        val list = if (income) s.incomeCategories else s.categories
                        if (list.isEmpty()) {
                            if (income) EmptyState("Belum ada pemasukan", "Rincian muncul setelah kamu mencatat pemasukan di periode ini.")
                            else EmptyState("Belum ada pengeluaran", "Rincian muncul setelah kamu mencatat pengeluaran di periode ini.")
                        }
                        if (income && list.isNotEmpty()) {
                            val side = list.filterNot { isRoutineIncome(it.name) }.sumOf { it.total }
                            val salary = list.sumOf { it.total } - side
                            Text("Gaji ${formatCompact(salary)} · sampingan ${formatCompact(side)}",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        val max = list.maxOfOrNull { it.total } ?: 1L
                        list.forEach { c -> BreakdownRow(c, max) { onOpenCategory(c.categoryId, month) } }
                    }
                }
            }
        }
        if (s.notes.isNotEmpty()) {
            staggerItem(stagger) {
                Text("Catatan untukmu", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 20.dp, end = 16.dp, bottom = 8.dp))
            }
            items(s.notes, key = { "note-${it.text}" }) { n ->
                Row(motionItem().staggerIn(stagger).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ToneBadge(n.icon, 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(n.text, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        staggerItem(stagger) {
            Column(Modifier.padding(16.dp)) {
                LinkRow("calendar", "Riwayat lengkap", "Cari dan filter semua transaksi", Tone.AQUA) {
                    onOpenHistory(month)
                }
                Spacer(Modifier.height(8.dp))
                LinkRow("file", "Ekspor PDF / Excel", "Laporan ${s.period.label} untuk dicetak atau dibagikan", Tone.PEACH) {
                    exportDialog = true
                }
            }
        }
    }
        }
    }
    }
    if (exportDialog) {
        AppDialog(
            onDismissRequest = { exportDialog = false },
            title = { Text("Ekspor ${s.period.label}") },
            icon = "file",
            text = { Text("${s.items.size} transaksi akan diekspor. CSV bisa dibuka di Excel atau Google Sheets; PDF siap dicetak.") },
            confirmButton = {
                ActionButton(onClick = {
                    exportDialog = false
                    val label = s.period.label.lowercase().replace(" ", "-")
                    scope.launch {
                        val service = ExportService(context)
                        val file = withContext(Dispatchers.IO) { service.pdf(s.items, "Periode ${s.period.label}", label) }
                        service.share(file, "application/pdf")
                    }
                }) { Text("PDF") }
            },
            dismissButton = {
                ActionButton(onClick = {
                    exportDialog = false
                    val label = s.period.label.lowercase().replace(" ", "-")
                    scope.launch {
                        val service = ExportService(context)
                        val file = withContext(Dispatchers.IO) { service.csv(s.items, label) }
                        service.share(file, "text/csv")
                    }
                }) { Text("CSV / Excel") }
            },
        )
    }
}

@Composable
private fun ChangeText(percent: Int, period: Period) {
    // Pengeluaran naik = kurang baik (merah), turun = baik (hijau).
    val reference = when (period.type) {
        PeriodType.MONTH -> if (period.cycle.isCalendar) "bulan sebelumnya" else "periode sebelumnya"
        PeriodType.QUARTER -> "kuartal sebelumnya"
        PeriodType.YEAR -> "tahun sebelumnya"
    }
    Text(
        "${if (percent > 0) "+" else ""}$percent% vs $reference",
        style = MaterialTheme.typography.bodySmall,
        fontWeight = FontWeight.Medium,
        color = if (percent > 0) ExpenseRed else if (percent < 0) IncomeGreen else OnHeroMuted,
    )
}

@Composable
private fun MiniStat(label: String, value: Long, color: androidx.compose.ui.graphics.Color, tone: Tone, modifier: Modifier) {
    KopiCard(modifier, tone = tone) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        RollingNumber(formatCompact(value), value, MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = color)
    }
}

@Composable
private fun BreakdownRow(c: CategoryTotal, max: Long, onClick: () -> Unit) {
    val color = c.color.toColor(MaterialTheme.colorScheme.primary)
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToneBadge(c.icon, 48.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row {
                Text(c.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(formatCompact(c.total), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }
            ProgressTrack(c.total.toFloat() / max, color, height = 8.dp, track = color.copy(alpha = 0.12f))
        }
    }
}
