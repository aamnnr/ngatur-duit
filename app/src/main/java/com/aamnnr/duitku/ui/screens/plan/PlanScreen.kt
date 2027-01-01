package com.aamnnr.duitku.ui.screens.plan

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.lazy.rememberLazyListState
import com.aamnnr.duitku.ui.appContainer
import com.aamnnr.duitku.ui.screens.menu.MenuItem
import com.aamnnr.duitku.ui.theme.Tone
import com.aamnnr.duitku.ui.theme.LocalCheerful
import com.aamnnr.duitku.ui.LocalUndo
import com.aamnnr.duitku.ui.components.LocalCelebration
import com.aamnnr.duitku.ui.components.BigMoment
import com.aamnnr.duitku.ui.components.SlideToConfirm
import com.aamnnr.duitku.ui.components.goalMood
import com.aamnnr.duitku.ui.components.Mood
import com.aamnnr.duitku.ui.components.KeyBadge
import com.aamnnr.duitku.ui.components.staggerItem
import com.aamnnr.duitku.ui.components.staggerIn
import com.aamnnr.duitku.ui.components.sharedContainer
import com.aamnnr.duitku.ui.components.rememberStagger
import com.aamnnr.duitku.ui.components.motionItem
import com.aamnnr.duitku.ui.components.RollingNumber
import com.aamnnr.duitku.ui.components.REALITY_KEY
import com.aamnnr.duitku.ui.components.ProgressTrack
import androidx.compose.runtime.rememberCoroutineScope
import com.aamnnr.duitku.ui.components.MorphChip
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.domain.AllocationPlan
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketMap
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.computeAllocation
import com.aamnnr.duitku.domain.savingsTransfers
import com.aamnnr.duitku.ui.startMillis
import com.aamnnr.duitku.ui.endMillis
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import com.aamnnr.duitku.ui.bottomBarSpace
import com.aamnnr.duitku.ui.components.ListSkeleton
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.local.BudgetEntity
import com.aamnnr.duitku.data.local.CategoryEntity
import com.aamnnr.duitku.data.local.GoalWithSaved
import com.aamnnr.duitku.domain.BudgetProgress
import com.aamnnr.duitku.domain.RecurringBill
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.budgetProgress
import com.aamnnr.duitku.domain.computeStats
import com.aamnnr.duitku.domain.isCashflow
import com.aamnnr.duitku.domain.detectRecurring
import com.aamnnr.duitku.ui.AppIcons
import com.aamnnr.duitku.ui.LocaleID
import com.aamnnr.duitku.ui.appViewModel
import com.aamnnr.duitku.ui.components.AmountField
import com.aamnnr.duitku.ui.components.ColorPicker
import com.aamnnr.duitku.ui.components.EmptyState
import com.aamnnr.duitku.ui.components.IconBadge
import com.aamnnr.duitku.ui.components.IconPicker
import com.aamnnr.duitku.ui.components.KopiCard
import com.aamnnr.duitku.ui.components.MonthlyProgressCard
import com.aamnnr.duitku.ui.components.CircleButton
import com.aamnnr.duitku.ui.components.StatusBarIcons
import com.aamnnr.duitku.ui.components.amountFieldValue
import com.aamnnr.duitku.ui.components.money
import com.aamnnr.duitku.ui.components.signedAmount
import com.aamnnr.duitku.ui.components.toColor
import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import com.aamnnr.duitku.ui.screens.home.LimitDialog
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
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

data class PlanState(
    val budgets: List<BudgetProgress> = emptyList(),
    val expenseCategories: List<CategoryEntity> = emptyList(),
    val monthSpent: Long = 0,
    val monthlyLimit: Long = 0,
    val goals: List<GoalWithSaved> = emptyList(),
    val bills: List<RecurringBill> = emptyList(),
    val allocation: AllocationState = AllocationState(),
    val debts: com.aamnnr.duitku.domain.DebtSummary = com.aamnnr.duitku.domain.debtSummary(emptyList(), 0),
    /** Pembayaran tertaut per utang (id transaksi). */
    val debtLinks: Map<String, Set<String>> = emptyMap(),
    /** Pengeluaran ±4 bulan (untuk menautkan pembayaran lama). */
    val recentExpenses: List<com.aamnnr.duitku.domain.TransactionItem> = emptyList(),
    val claims: com.aamnnr.duitku.domain.ClaimSummary = com.aamnnr.duitku.domain.ClaimSummary(),
    val loading: Boolean = false,
)

private data class AllocInputs(
    val plan: AllocationPlan?,
    val map: Map<String, Bucket>,
    val savingWallets: Set<String>,
    val deposits: List<com.aamnnr.duitku.data.local.GoalDeposit>,
    val wallets: List<com.aamnnr.duitku.domain.WalletWithBalance>,
    val salaryWallet: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlanViewModel(private val c: AppContainer) : ViewModel() {
    val state = combine(c.profiles.activeProfileId, c.settings.payCycle, ::Pair).flatMapLatest { (pid, cycle) ->
        val today = LocalDate.now()
        val range = cycle.periodOf(today)
        val start = minOf(today.minusMonths(4).withDayOfMonth(1), range.start)
        val from = start.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val to = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() - 1
        val base = combine(
            c.plans.observeBudgets(pid),
            c.categories.observeAll(pid),
            c.transactions.observeItems(pid, from, to),
        ) { budgets, cats, items -> Triple(budgets, cats, items) }
        val alloc = combine(
            combine(
                c.settings.allocationPlan(pid),
                c.settings.bucketMap(pid),
                c.settings.savingsWallets(pid),
                c.plans.observeGoalDeposits(pid, range.start.startMillis(), range.endInclusive.endMillis()),
                c.wallets.observeWithBalance(pid),
            ) { plan, map, savingWallets, deposits, wallets -> AllocInputs(plan, map, savingWallets, deposits, wallets) },
            c.settings.salaryWallet(pid),
        ) { a, salaryWallet -> a.copy(salaryWallet = salaryWallet) }
        val debtFlow = combine(c.debts.observeDebts(pid), c.debts.observePayments(pid), ::Pair)
        combine(base, c.settings.monthlyLimit(pid), c.plans.observeGoals(pid), alloc, debtFlow) { (budgets, cats, items), limit, goals, a, (debts, payments) ->
            val expenseCats = cats.filter { it.type == TransactionType.EXPENSE }
            val mapping = BucketMap.effective(expenseCats.map { it.id to it.name }, a.map)
            val debtProgress = debts.map { com.aamnnr.duitku.domain.debtProgress(it, payments, range, today) }
            val sinkingIds = goals.filter { it.goal.isSinkingFund }.map { it.goal.id }.toSet()
            val sinkingDeposits = a.deposits.filter { it.goalId in sinkingIds }.sumOf { it.net }
            val goalDeposits = a.deposits.filter { it.goalId !in sinkingIds }.sumOf { it.net }
            PlanState(
                debts = com.aamnnr.duitku.domain.debtSummary(debtProgress, monthlyIncomeFor(items, cycle, today)),
                debtLinks = payments.groupBy { it.debtId }.mapValues { (_, l) -> l.map { it.transactionId }.toSet() },
                recentExpenses = items.filter { it.type == TransactionType.EXPENSE && !it.isTransfer && !it.isAdjustment },
                budgets = budgets.map { budgetProgress(it, items, today, cycle) },
                expenseCategories = expenseCats,
                monthSpent = computeStats(items.filter { it.date.toLocalDate() in range }, range.start, range.endInclusive).expense,
                monthlyLimit = limit,
                goals = goals,
                // Cicilan yang sudah dicatat sebagai utang tampil di kartu utang, bukan di tagihan.
                bills = detectRecurring(items, today).filter { b -> debts.none { it.name.equals(b.name, true) } },
                allocation = AllocationState(
                    cycle = cycle,
                    plan = a.plan,
                    result = a.plan?.let {
                        computeAllocation(items, range, it, mapping, goalDeposits, savingsTransfers(items, range, a.savingWallets),
                            sinkingDeposits = sinkingDeposits)
                    },
                    mapping = mapping,
                    savingsWallets = a.savingWallets,
                    wallets = a.wallets,
                    salaryWallet = a.salaryWallet,
                ),
            )
        }.combine(c.claims.observeSummary(pid)) { state, claims -> state.copy(claims = claims) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlanState(loading = true))

    private suspend fun pid() = c.profiles.activeProfileId.first()

    fun saveDebt(id: String?, f: DebtForm) = viewModelScope.launch {
        c.debts.save(pid(), id, f.name, f.kind, f.total, f.paidBefore, f.monthly, f.dueDay, f.rateBp, null)
    }
    fun deleteDebt(id: String) = viewModelScope.launch { c.debts.delete(id) }
    fun payDebt(id: String, walletId: String, amount: Long) =
        viewModelScope.launch { c.debts.pay(id, walletId, amount, System.currentTimeMillis(), null) }
    fun linkDebt(id: String, txIds: Set<String>) = viewModelScope.launch { c.debts.linkExisting(id, txIds) }
    fun unlinkDebt(id: String, txId: String) = viewModelScope.launch { c.debts.unlink(id, txId) }

    fun saveClaim(id: String?, f: ClaimForm) = viewModelScope.launch {
        if (id == null) c.claims.create(pid(), f.kind, f.person, f.note, f.due, f.amount, f.walletId)
        else c.claims.edit(id, f.person, f.note, f.due)
    }
    fun moveClaim(id: String, walletId: String, amount: Long, adds: Boolean) = viewModelScope.launch { c.claims.move(id, walletId, amount, adds) }
    fun deleteClaim(id: String) = viewModelScope.launch { c.claims.delete(id) }

    fun saveAllocation(plan: AllocationPlan?, cycle: PayCycle?, savingWallets: Set<String>?, salaryWallet: String?) = viewModelScope.launch {
        val p = pid()
        c.settings.setAllocationPlan(p, plan)
        cycle?.let { c.settings.setPayCycle(it) }
        savingWallets?.let { c.settings.setSavingsWallets(p, it) }
        if (plan != null) c.settings.setSalaryWallet(p, salaryWallet)
    }

    fun saveBudget(id: String?, name: String, cats: List<String>, amount: Long, period: String) =
        viewModelScope.launch { c.plans.saveBudget(pid(), id, name, cats, amount, period) }

    fun deleteBudget(id: String) = viewModelScope.launch { c.plans.deleteBudget(id) }
    fun setLimit(amount: Long) = viewModelScope.launch { c.settings.setMonthlyLimit(pid(), amount) }

    fun saveGoal(id: String?, name: String, target: Long, date: Long?, icon: String, color: Long, recurrence: String? = null) =
        viewModelScope.launch { c.plans.saveGoal(pid(), id, name, target, date, icon, color, recurrence) }

    fun useSinkingFund(g: GoalWithSaved, amount: Long) =
        viewModelScope.launch { c.plans.useSinkingFund(g.goal, amount, System.currentTimeMillis()) }

    fun deleteGoal(id: String) = viewModelScope.launch { c.plans.deleteGoal(id) }
    fun setGoalStatus(id: String, status: String) = viewModelScope.launch { c.plans.setGoalStatus(id, status) }
    fun addLog(g: GoalWithSaved, amount: Long, note: String?) =
        viewModelScope.launch { c.plans.addLog(g.goal, amount, note, System.currentTimeMillis()) }

    fun logs(goalId: String) = c.plans.observeLogs(goalId)
}

private val dateFmt = DateTimeFormatter.ofPattern("d MMM yyyy", LocaleID)

/**
 * Rencana dalam satu halaman. Dengan alokasi aktif: kartu gaji lalu tiga kelompok
 * (Kebutuhan berisi tagihan & batas kategori, Keinginan berisi batas kategori, Tabungan berisi dana darurat & target).
 * Tanpa alokasi: batas bulanan, batas per kategori, target tabungan, tagihan mendatang.
 */
@Composable
fun PlanScreen(
    onRecordBill: (RecurringBill) -> Unit,
    onOpenCalculator: () -> Unit,
    onRecordSalary: () -> Unit = {},
    /** Buka form pengeluaran terisi (dipakai setelah dana cadangan dipakai). */
    onRecordExpense: (amount: Long, note: String) -> Unit = { _, _ -> },
    onOpenCategories: () -> Unit = {},
) {
    val vm = appViewModel { PlanViewModel(it) }
    val s by vm.state.collectAsStateWithLifecycle()
    var budgetDialog by remember { mutableStateOf<BudgetEntity?>(null) }
    var newBudget by remember { mutableStateOf(false) }
    var limitDialog by remember { mutableStateOf(false) }
    var goalDialog by remember { mutableStateOf<GoalWithSaved?>(null) }
    var newGoal by remember { mutableStateOf(false) }
    var openGoal by remember { mutableStateOf<String?>(null) }
    var newSinking by remember { mutableStateOf(false) }
    var allocDialog by remember { mutableStateOf(false) }
    var debtEdit by remember { mutableStateOf<com.aamnnr.duitku.domain.DebtProgress?>(null) }
    var newDebt by remember { mutableStateOf(false) }
    var openDebt by remember { mutableStateOf<String?>(null) }
    var newClaim by remember { mutableStateOf(false) }
    var claimEdit by remember { mutableStateOf<com.aamnnr.duitku.domain.ClaimProgress?>(null) }
    var openClaim by remember { mutableStateOf<String?>(null) }
    val celebration = LocalCelebration.current
    val undo = LocalUndo.current
    val cheerful = LocalCheerful.current
    // Di Tenang cukup pemberitahuan biasa, tanpa layar perayaan.
    val celebrate: (BigMoment) -> Unit = { if (cheerful) celebration.big(it) else undo.run(it.title) {} }
    StatusBarIcons(lightIcons = false)

    Crossfade(targetState = s.loading, animationSpec = tween(320), label = "plan") { loading ->
    if (loading) {
        ListSkeleton(listOf(130, 160, 140, 90))
        return@Crossfade
    }
    val stagger = rememberStagger()
    // Dibuka dari Semua menu: gulir ke bagiannya dan buka kelompoknya.
    val menuFocus = appContainer().menuFocus
    val focus = remember { MenuItem.entries.firstOrNull { it.name == menuFocus.value } }
    val listState = rememberLazyListState()
    LaunchedEffect(Unit) {
        menuFocus.value = null
        val index = focus?.let { planIndex(it, s) } ?: return@LaunchedEffect
        listState.scrollToItem(index)
        if (focus == MenuItem.ALLOCATION && s.allocation.plan == null) allocDialog = true
    }
    val a = s.allocation
    val plan = a.plan
    val result = a.result
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = bottomBarSpace()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        staggerItem(stagger) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text("Rencana", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                if (!a.cycle.isCalendar) {
                    Text("Periode ${a.cycle.label(a.cycle.monthOf(LocalDate.now()))}", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        if (plan == null || result == null) {
            staggerItem(stagger) { AllocationSetupCard { allocDialog = true } }
            staggerItem(stagger) { MonthlyProgressCard("Batas bulanan", s.monthSpent, s.monthlyLimit, onSetLimit = { limitDialog = true }) }
            staggerItem(stagger) { PlanSection("Batas per kategori", "Tambah") { newBudget = true } }
            if (s.budgets.isEmpty()) {
                staggerItem(stagger) { PlanHint("Contoh: makan Rp 1,9 jt per bulan. Duitku memberi peringatan di 90%.") }
            }
            items(s.budgets, key = { it.budget.id }) { b -> Box(motionItem().staggerIn(stagger)) { BudgetCard(b, s.expenseCategories) { budgetDialog = b.budget } } }
            staggerItem(stagger) { PlanSection("Target tabungan", "Tambah") { newGoal = true } }
            val regular = s.goals.filterNot { it.goal.isSinkingFund }
            if (regular.isEmpty()) staggerItem(stagger) { PlanHint("Misalnya dana darurat atau liburan.") }
            items(regular, key = { it.goal.id }) { g -> Box(motionItem().staggerIn(stagger)) { GoalCard(g) { openGoal = g.goal.id } } }
            staggerItem(stagger) { PlanSection("Dana cadangan tahunan", "Tambah") { newSinking = true } }
            val sinking = s.goals.filter { it.goal.isSinkingFund }
            if (sinking.isEmpty()) staggerItem(stagger) { PlanHint("Biaya tahunan seperti pajak kendaraan atau premi asuransi, dicicil tiap bulan.") }
            items(sinking, key = { it.goal.id }) { g -> Box(motionItem().staggerIn(stagger)) { GoalCard(g) { openGoal = g.goal.id } } }
            staggerItem(stagger) { PlanSection("Tagihan mendatang") }
            if (s.bills.isEmpty()) {
                staggerItem(stagger) { PlanHint(NO_BILLS) }
            } else {
                items(s.bills, key = { it.name + it.categoryId }) { bill -> Box(motionItem().staggerIn(stagger)) { BillCard(bill) { onRecordBill(bill) } } }
            }
        } else {
            val today = LocalDate.now()
            val range = a.cycle.periodOf(today)
            val daysLeft = (range.endInclusive.toEpochDay() - today.toEpochDay() + 1).coerceAtLeast(1)
            // Batas kategori ikut kelompok kategori pertamanya; batas tanpa kategori ditaruh di Kebutuhan.
            val budgetsByGroup = s.budgets.groupBy { b -> b.budget.categoryIdList.firstOrNull()?.let { a.mapping[it] } ?: Bucket.NEEDS }
            val needsBudgets = budgetsByGroup[Bucket.NEEDS].orEmpty()
            val wantsBudgets = budgetsByGroup[Bucket.WANTS].orEmpty() + budgetsByGroup[Bucket.SAVINGS].orEmpty()
            staggerItem(stagger) { SalaryCard(a, onEdit = { allocDialog = true }, onRecordSalary = onRecordSalary) }
            staggerItem(stagger) {
                GroupCard(
                    result.buckets[0], result.breakdown[Bucket.NEEDS].orEmpty(), result.hasBase, daysLeft,
                    summary = listOfNotNull("Rincian", s.bills.size.takeIf { it > 0 }?.let { "$it tagihan" },
                        needsBudgets.size.takeIf { it > 0 }?.let { "$it batas" }).joinToString(" · "),
                    initiallyOpen = focus == MenuItem.BUDGETS || focus == MenuItem.SINKING || focus == MenuItem.BILLS,
                ) {
                    if (s.bills.isNotEmpty()) {
                        Text("Tagihan mendatang", style = MaterialTheme.typography.labelLarge)
                        s.bills.forEach { bill -> BillCard(bill) { onRecordBill(bill) } }
                    } else if (focus == MenuItem.BILLS) PlanHint(NO_BILLS)
                    GroupBudgets(needsBudgets, s.expenseCategories, onOpen = { budgetDialog = it }, onAdd = { newBudget = true })
                    SinkingFunds(s.goals.filter { it.goal.isSinkingFund }, onOpen = { openGoal = it }, onAdd = { newSinking = true })
                }
            }
            staggerItem(stagger) {
                GroupCard(
                    result.buckets[1], result.breakdown[Bucket.WANTS].orEmpty(), result.hasBase, daysLeft,
                    summary = listOfNotNull("Rincian", wantsBudgets.size.takeIf { it > 0 }?.let { "$it batas" }).joinToString(" · "),
                ) {
                    if (result.refunds > 0) {
                        Text("Refund/cashback ${formatRupiah(result.refunds)} mengurangi angka terpakai, tidak ikut dasar pembagian.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (result.unmapped > 0) {
                        Text("${formatRupiah(result.unmapped)} tanpa kategori ikut dihitung di sini.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    GroupBudgets(wantsBudgets, s.expenseCategories, onOpen = { budgetDialog = it }, onAdd = { newBudget = true })
                }
            }
            staggerItem(stagger) {
                GroupCard(
                    result.buckets[2], result.breakdown[Bucket.SAVINGS].orEmpty(), result.hasBase, daysLeft,
                    summary = "Dana darurat & ${s.goals.size} target",
                    initiallyOpen = focus == MenuItem.GOALS,
                ) {
                    if (result.hasBase) SavingsReality(result)
                    EmergencyLine(plan, result.salary, s.goals.firstOrNull { it.goal.id == plan.emergencyGoalId }, result.extraIncome) { allocDialog = true }
                    s.goals.filter { it.goal.id != plan.emergencyGoalId && !it.goal.isSinkingFund }.forEach { g -> GoalCard(g) { openGoal = g.goal.id } }
                    TextButton(onClick = { newGoal = true }) { Text("+ Target tabungan") }
                }
            }
            staggerItem(stagger) {
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpenCategories).padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Kelompok tiap kategori diatur di layar Kategori", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                    Text("Kategori ›", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        staggerItem(stagger) { DebtCard(s.debts, onAdd = { newDebt = true }, onOpen = { openDebt = it.debt.id }) }
        staggerItem(stagger) { ClaimCard(s.claims, onAdd = { newClaim = true }, onOpen = { openClaim = it.claim.id }) }
        staggerItem(stagger) {
            KopiCard(Modifier.fillMaxWidth().sharedContainer(REALITY_KEY), onClick = onOpenCalculator, tone = Tone.LEMON) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Outlined.Calculate, MaterialTheme.colorScheme.onSurface, 44.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Kalkulator realita", style = MaterialTheme.typography.titleSmall)
                        Text("Gaji per detik, umur, hutang tidur, rokok, langganan",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
    }

    if (allocDialog) {
        AllocationDialog(
            state = s.allocation,
            goals = s.goals,
            onDismiss = { allocDialog = false },
            onDisable = s.allocation.plan?.let { { vm.saveAllocation(null, null, null, null); allocDialog = false } },
        ) { plan, cycle, wallets, salaryWallet ->
            vm.saveAllocation(plan, cycle, wallets, salaryWallet)
            allocDialog = false
        }
    }
    if (limitDialog) {
        LimitDialog(s.monthlyLimit, onDismiss = { limitDialog = false }) { vm.setLimit(it); limitDialog = false }
    }
    if (newBudget || budgetDialog != null) {
        BudgetDialog(
            budget = budgetDialog,
            categories = s.expenseCategories,
            onDismiss = { newBudget = false; budgetDialog = null },
            onDelete = budgetDialog?.let { b -> { vm.deleteBudget(b.id); budgetDialog = null } },
        ) { name, cats, amount, period ->
            vm.saveBudget(budgetDialog?.id, name, cats, amount, period)
            newBudget = false
            budgetDialog = null
        }
    }
    if (newGoal || newSinking || goalDialog != null) {
        GoalDialog(goalDialog, sinkingDefault = newSinking, onDismiss = { newGoal = false; newSinking = false; goalDialog = null }) {
                name, target, date, icon, color, recurrence ->
            vm.saveGoal(goalDialog?.goal?.id, name, target, date, icon, color, recurrence)
            newGoal = false
            newSinking = false
            goalDialog = null
        }
    }
    if (newDebt || debtEdit != null) {
        val editing = debtEdit
        DebtDialog(
            editing,
            onDismiss = { newDebt = false; debtEdit = null },
            onDelete = editing?.let { e -> { vm.deleteDebt(e.debt.id); debtEdit = null } },
        ) { form ->
            vm.saveDebt(editing?.debt?.id, form)
            newDebt = false
            debtEdit = null
        }
    }
    if (newClaim || claimEdit != null) {
        val editing = claimEdit
        ClaimDialog(
            editing, s.allocation.wallets,
            onDismiss = { newClaim = false; claimEdit = null },
            onDelete = { editing?.let { vm.deleteClaim(it.claim.id) }; claimEdit = null },
        ) { form ->
            vm.saveClaim(editing?.claim?.id, form)
            newClaim = false
            claimEdit = null
        }
    }
    openClaim?.let { id ->
        s.claims.items.firstOrNull { it.claim.id == id }?.let { cl ->
            ClaimDetailDialog(
                cl, s.allocation.wallets,
                onDismiss = { openClaim = null },
                onEdit = { claimEdit = cl; openClaim = null },
                onMove = { w, amount, adds -> vm.moveClaim(id, w, amount, adds); openClaim = null },
            )
        }
    }
    openDebt?.let { id ->
        s.debts.items.firstOrNull { it.debt.id == id }?.let { d ->
            val links = s.debtLinks[id].orEmpty()
            val allLinked = s.debtLinks.values.flatten().toSet()
            DebtDetailDialog(
                d,
                wallets = s.allocation.wallets,
                candidates = com.aamnnr.duitku.domain.likelyPayments(d.debt, s.recentExpenses, allLinked),
                linked = s.recentExpenses.filter { it.id in links }.sortedByDescending { it.date },
                onDismiss = { openDebt = null },
                onEdit = { debtEdit = d; openDebt = null },
                onPay = { w, amt ->
                    vm.payDebt(id, w, amt)
                    openDebt = null
                    if (amt >= d.remaining) celebrate(BigMoment(
                        "${d.debt.name} lunas", "Satu beban selesai. Uang cicilannya sekarang bebas kamu pakai untuk tujuan lain.",
                        listOf("Pembayaran terakhir" to formatRupiah(amt), "Total dibayar" to formatRupiah(d.paid + amt),
                            "Dari dompet" to s.allocation.wallets.firstOrNull { it.id == w }?.name.orEmpty()), "card",
                    ))
                },
                onLink = { ids -> vm.linkDebt(id, ids); openDebt = null },
                onUnlink = { tx -> vm.unlinkDebt(id, tx) },
            )
        }
    }
    openGoal?.let { id ->
        s.goals.firstOrNull { it.goal.id == id }?.let { g ->
            GoalSheet(
                g, vm,
                onDismiss = { openGoal = null },
                onEdit = { goalDialog = g; openGoal = null },
                onReached = { saved ->
                    openGoal = null
                    celebrate(BigMoment("${g.goal.name} tercapai", "Hasil dari setoran yang kamu sisihkan sedikit demi sedikit.",
                        listOf("Terkumpul" to formatRupiah(saved), "Target" to formatRupiah(g.goal.targetAmount)), g.goal.icon))
                },
                onUsed = { amount -> openGoal = null; onRecordExpense(amount, g.goal.name) },
            )
        }
    }
}

@Composable
private fun PlanSection(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        action?.let { TextButton(onClick = onAction) { Text("+ $it") } }
    }
}

@Composable
private fun PlanHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp))
}

/** Batas per kategori di dalam kartu kelompok. */
@Composable
private fun GroupBudgets(
    budgets: List<BudgetProgress>,
    categories: List<CategoryEntity>,
    onOpen: (BudgetEntity) -> Unit,
    onAdd: () -> Unit,
) {
    if (budgets.isNotEmpty()) {
        Text("Batas per kategori", style = MaterialTheme.typography.labelLarge)
        budgets.forEach { b -> BudgetCard(b, categories) { onOpen(b.budget) } }
    }
    TextButton(onClick = onAdd) { Text("+ Batas kategori") }
}

@Composable
private fun ProgressLine(ratio: Float, color: Color) {
    ProgressTrack(ratio, color)
}

@Composable
private fun BudgetCard(b: BudgetProgress, categories: List<CategoryEntity>, onClick: () -> Unit) {
    val color = when {
        b.ratio >= 1f -> ExpenseRed
        b.ratio >= 0.9f -> MaterialTheme.colorScheme.secondary
        else -> IncomeGreen
    }
    val names = b.budget.categoryIdList.mapNotNull { id -> categories.firstOrNull { it.id == id }?.name }
    val firstCat = categories.firstOrNull { it.id == b.budget.categoryIdList.firstOrNull() }
    KopiCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KeyBadge(firstCat?.icon ?: "more", firstCat?.color.toColor(MaterialTheme.colorScheme.primary), 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(b.budget.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    (if (names.isEmpty()) "Semua pengeluaran" else names.joinToString(", ")) +
                        if (b.budget.period == "WEEKLY") " · mingguan" else " · bulanan",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            if (b.ratio >= 0.9f) {
                Text(
                    if (b.ratio >= 1f) "Terlampaui" else "Hampir habis",
                    style = MaterialTheme.typography.labelSmall, color = color,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(b.ratio, color)
        Spacer(Modifier.height(8.dp))
        Row {
            Text("${money(b.spent)} / ${formatCompact(b.budget.amount)}", style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f))
            Text(
                if (b.remaining >= 0) "Aman ${money(b.safePerDay())}/hari" else "Lebih ${money(-b.remaining)}",
                style = MaterialTheme.typography.bodySmall, color = if (b.remaining >= 0) MaterialTheme.colorScheme.onSurfaceVariant else ExpenseRed,
            )
        }
    }
}

@Composable
private fun GoalCard(g: GoalWithSaved, onClick: () -> Unit) {
    val color = g.goal.color.toColor(MaterialTheme.colorScheme.primary)
    val ratio = if (g.goal.targetAmount > 0) g.saved.toFloat() / g.goal.targetAmount else 0f
    KopiCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KeyBadge(g.goal.icon, color, 56.dp, if (g.goal.status == "DONE") Mood.WOW else goalMood(ratio))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(g.goal.name, style = MaterialTheme.typography.titleSmall)
                Text(goalSubtitle(g), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.titleSmall, color = color)
        }
        Spacer(Modifier.height(12.dp))
        ProgressLine(ratio, if (g.goal.status == "DONE") IncomeGreen else color)
        Spacer(Modifier.height(8.dp))
        Text("${money(g.saved)} dari ${formatCompact(g.goal.targetAmount)}", style = MaterialTheme.typography.bodySmall)
    }
}

private fun goalSubtitle(g: GoalWithSaved): String {
    if (g.goal.isSinkingFund) {
        val st = com.aamnnr.duitku.domain.SinkingFund.status(g.goal.id, g.goal.name, g.goal.targetAmount, g.saved, g.goal.targetDate, LocalDate.now())
        val due = st.due?.format(dateFmt) ?: "-"
        return when {
            st.overdue -> "Jatuh tempo $due lewat · ketuk Pakai dana bila sudah dibayar"
            st.ready -> "Siap dipakai · jatuh tempo $due"
            else -> "Sisihkan ${formatCompact(st.monthlyNeeded)}/bulan · jatuh tempo $due"
        }
    }
    if (g.goal.status == "DONE") return "Tercapai"
    val date = g.goal.targetDate?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate() }
        ?: return "Tanpa tenggat"
    val months = ChronoUnit.MONTHS.between(LocalDate.now().withDayOfMonth(1), date.withDayOfMonth(1)).coerceAtLeast(1)
    val perMonth = ((g.goal.targetAmount - g.saved).coerceAtLeast(0) / months)
    return "Target ${date.format(dateFmt)} · ${formatCompact(perMonth)}/bulan"
}

@Composable
private fun BillCard(bill: RecurringBill, onRecord: () -> Unit) {
    val daysLeft = ChronoUnit.DAYS.between(LocalDate.now(), bill.nextDue)
    val color = if (daysLeft <= 3) ExpenseRed else MaterialTheme.colorScheme.onSurfaceVariant
    KopiCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KeyBadge(bill.categoryIcon ?: "receipt", MaterialTheme.colorScheme.secondary, 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(bill.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("± ${money(bill.typicalAmount)} · tiap tanggal ${bill.dayOfMonth}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    if (daysLeft <= 0L) "Jatuh tempo hari ini" else "Jatuh tempo ${bill.nextDue.format(dateFmt)} ($daysLeft hari lagi)",
                    style = MaterialTheme.typography.labelSmall, color = color,
                )
            }
            OutlinedButton(onClick = onRecord) { Text("Catat") }
        }
        Row(Modifier.padding(top = 4.dp)) {
            Text("Terdeteksi dari ${bill.months} bulan · ${bill.categoryName ?: "tanpa kategori"}",
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BudgetDialog(
    budget: BudgetEntity?,
    categories: List<CategoryEntity>,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (String, List<String>, Long, String) -> Unit,
) {
    var name by remember { mutableStateOf(budget?.name.orEmpty()) }
    var amount by remember { mutableStateOf(amountFieldValue(budget?.amount ?: 0)) }
    var period by remember { mutableStateOf(budget?.period ?: "MONTHLY") }
    var cats by remember { mutableStateOf(budget?.categoryIdList?.toSet() ?: emptySet()) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (budget == null) "Anggaran baru" else "Ubah anggaran") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it.take(40) }, label = { Text("Nama (mis. Makan & jajan)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth())
                AmountField(amount, { amount = it }, label = "Batas")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MorphChip(period == "MONTHLY", { period = "MONTHLY" }, label = { Text("Bulanan") })
                    MorphChip(period == "WEEKLY", { period = "WEEKLY" }, label = { Text("Mingguan") })
                }
                Text("Kategori (kosong = semua pengeluaran)", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { c ->
                        MorphChip(
                            selected = c.id in cats,
                            onClick = { cats = if (c.id in cats) cats - c.id else cats + c.id },
                            label = { Text(c.name) },
                        )
                    }
                }
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Hapus anggaran", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            val value = amount.signedAmount()
            TextButton(
                onClick = { onSave(name.trim().ifEmpty { "Anggaran" }, cats.toList(), value, period) },
                enabled = value > 0,
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalDialog(
    goal: GoalWithSaved?,
    sinkingDefault: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, Long, Long?, String, Long, String?) -> Unit,
) {
    var sinking by remember { mutableStateOf(goal?.goal?.isSinkingFund ?: sinkingDefault) }
    var name by remember { mutableStateOf(goal?.goal?.name.orEmpty()) }
    var target by remember { mutableStateOf(amountFieldValue(goal?.goal?.targetAmount ?: 0)) }
    var date by remember { mutableStateOf(goal?.goal?.targetDate) }
    var icon by remember { mutableStateOf(goal?.goal?.icon ?: "savings") }
    var color by remember { mutableStateOf(goal?.goal?.color ?: 0xFFC08A5B) }
    var pickDate by remember { mutableStateOf(false) }
    AppDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (goal == null) (if (sinking) "Dana cadangan baru" else "Target tabungan baru") else "Ubah target") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Dana cadangan tahunan", style = MaterialTheme.typography.bodyMedium)
                        Text("Biaya yang datang tiap tahun; disisihkan per bulan dan dihitung ke Kebutuhan",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    androidx.compose.material3.Switch(checked = sinking, onCheckedChange = { sinking = it })
                }
                if (sinking && goal == null) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        com.aamnnr.duitku.domain.SinkingFund.suggestions.forEach { sug ->
                            MorphChip(name == sug, { name = sug }, label = { Text(sug) })
                        }
                    }
                }
                OutlinedTextField(name, { name = it.take(40) }, label = { Text(if (sinking) "Nama (mis. Pajak motor)" else "Nama (mis. Dana darurat)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                AmountField(target, { target = it }, label = if (sinking) "Perkiraan biaya per tahun" else "Target")
                OutlinedButton(onClick = { pickDate = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(date?.let { (if (sinking) "Jatuh tempo: " else "Tenggat: ") + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().format(dateFmt) }
                        ?: if (sinking) "Pilih tanggal jatuh tempo" else "Pilih tenggat (opsional)")
                }
                Text("Ikon", style = MaterialTheme.typography.labelLarge)
                IconPicker(listOf("savings", "home", "car", "flight", "school", "health", "gift", "phone", "child", "star"), icon, Color(color)) { icon = it }
                Text("Warna", style = MaterialTheme.typography.labelLarge)
                ColorPicker(color) { color = it }
            }
        },
        confirmButton = {
            val value = target.signedAmount()
            TextButton(
                onClick = {
                    onSave(name.trim().ifEmpty { if (sinking) "Dana cadangan" else "Tabungan" }, value, date, icon, color,
                        if (sinking) com.aamnnr.duitku.domain.SinkingFund.YEARLY else null)
                },
                enabled = value > 0 && (!sinking || date != null),
            ) { Text("Simpan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Batal") } },
    )
    if (pickDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    date = state.selectedDateMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    }
                    pickDate = false
                }) { Text("Pilih") }
            },
            dismissButton = { TextButton(onClick = { date = null; pickDate = false }) { Text("Tanpa tenggat") } },
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoalSheet(g: GoalWithSaved, vm: PlanViewModel, onDismiss: () -> Unit, onEdit: () -> Unit, onReached: (saved: Long) -> Unit,
    onUsed: (Long) -> Unit = {}) {
    val logs by vm.logs(g.goal.id).collectAsStateWithLifecycle(initialValue = emptyList())
    var amountDialog by remember { mutableStateOf<Boolean?>(null) } // true = setor, false = tarik
    var useDialog by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    // Lembar turun dulu dengan animasi keluar, baru [action] dijalankan.
    var leaving by remember { mutableStateOf(false) }
    val leave: (() -> Unit) -> Unit = { action ->
        if (!leaving) {
            leaving = true
            scope.launch { sheet.hide() }.invokeOnCompletion { action() }
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(g.goal.name, style = MaterialTheme.typography.titleLarge)
            RollingNumber("${money(g.saved)} dari ${formatCompact(g.goal.targetAmount)}", g.saved, MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            ProgressLine(if (g.goal.targetAmount > 0) g.saved.toFloat() / g.goal.targetAmount else 0f,
                if (g.goal.status == "DONE") IncomeGreen else g.goal.color.toColor(MaterialTheme.colorScheme.primary))
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { amountDialog = true }, modifier = Modifier.weight(1f)) { Text("Setor") }
                if (g.goal.isSinkingFund) {
                    OutlinedButton(onClick = { useDialog = true }, modifier = Modifier.weight(1f), enabled = g.saved > 0) { Text("Pakai dana") }
                } else {
                    OutlinedButton(onClick = { amountDialog = false }, modifier = Modifier.weight(1f)) { Text("Tarik") }
                }
            }
            if (g.goal.isSinkingFund) {
                Text(
                    "Saat biayanya dibayar, ketuk Pakai dana: saldo dana berkurang, jatuh tempo bergeser ke tahun depan, " +
                        "lalu form pengeluaran terbuka untuk mencatat pembayarannya. Pengeluaran itu tidak membuat Kebutuhan jebol.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Row {
                TextButton(onClick = { leave(onEdit) }) { Text("Ubah") }
                TextButton(onClick = {
                    val reached = g.goal.status != "DONE"
                    vm.setGoalStatus(g.goal.id, if (reached) "DONE" else "ACTIVE")
                    if (reached) onReached(g.saved)
                }) {
                    Text(if (g.goal.status == "DONE") "Tandai belum tercapai" else "Tandai tercapai")
                }
                TextButton(onClick = { leave { vm.deleteGoal(g.goal.id); onDismiss() } }) { Text("Hapus", color = MaterialTheme.colorScheme.error) }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text("Riwayat mutasi", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(vertical = 8.dp))
            if (logs.isEmpty()) {
                Text("Belum ada setoran.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            logs.take(20).forEach { l ->
                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(l.note ?: if (l.type == "DEPOSIT") "Setor" else "Tarik", style = MaterialTheme.typography.bodyMedium)
                        Text(l.logDate.toLocalDate().format(dateFmt), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        money(l.amount, if (l.type == "DEPOSIT") "+" else "-"),
                        color = if (l.type == "DEPOSIT") IncomeGreen else ExpenseRed,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
    if (useDialog) {
        var value by remember { mutableStateOf(amountFieldValue(minOf(g.saved, g.goal.targetAmount))) }
        AppDialog(
            onDismissRequest = { useDialog = false },
            title = { Text("Pakai ${g.goal.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(value, { value = it }, label = "Biaya yang dibayar")
                    Text("Terkumpul ${money(g.saved)}. Setelah ini form pengeluaran terbuka untuk mencatat pembayarannya.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val v = value.signedAmount()
                    SlideToConfirm("Geser untuk memakai", {
                        vm.useSinkingFund(g, minOf(v, g.saved))
                        useDialog = false
                        onUsed(v)
                    }, enabled = v > 0)
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { useDialog = false }) { Text("Batal") } },
        )
    }
    amountDialog?.let { deposit ->
        var value by remember { mutableStateOf(amountFieldValue(0)) }
        var note by remember { mutableStateOf("") }
        AppDialog(
            onDismissRequest = { amountDialog = null },
            title = { Text(if (deposit) "Setor tabungan" else "Tarik tabungan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AmountField(value, { value = it }, label = "Nominal")
                    OutlinedTextField(note, { note = it.take(60) }, label = { Text("Catatan (opsional)") }, singleLine = true)
                }
            },
            confirmButton = {
                val v = value.signedAmount()
                TextButton(onClick = {
                    vm.addLog(g, if (deposit) v else -v, note.trim().ifEmpty { null })
                    amountDialog = null
                    // Dirayakan sekali, tepat saat setoran ini melewati target.
                    if (deposit && g.goal.targetAmount > 0 && g.saved < g.goal.targetAmount && g.saved + v >= g.goal.targetAmount) onReached(g.saved + v)
                }, enabled = v > 0) { Text("Simpan") }
            },
            dismissButton = { TextButton(onClick = { amountDialog = null }) { Text("Batal") } },
        )
    }
}

/** Penghasilan per bulan untuk rasio cicilan: pemasukan periode ini, atau periode lalu bila belum ada (tanpa refund). */
internal fun monthlyIncomeFor(items: List<com.aamnnr.duitku.domain.TransactionItem>, cycle: PayCycle, today: LocalDate): Long {
    fun incomeIn(range: ClosedRange<LocalDate>) = items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && !com.aamnnr.duitku.domain.isRefund(it) && it.date.toLocalDate() in range
    }.sumOf { it.amount }
    val now = cycle.periodOf(today)
    val current = incomeIn(now)
    return if (current > 0) current else incomeIn(cycle.periodOf(now.start.minusDays(1)))
}

/** Dana cadangan tahunan di dalam kartu Kebutuhan. */
@Composable
private fun SinkingFunds(funds: List<GoalWithSaved>, onOpen: (String) -> Unit, onAdd: () -> Unit) {
    val today = LocalDate.now()
    val monthly = funds.sumOf {
        com.aamnnr.duitku.domain.SinkingFund.status(it.goal.id, it.goal.name, it.goal.targetAmount, it.saved, it.goal.targetDate, today).monthlyNeeded
    }
    Text("Dana cadangan tahunan" + if (monthly > 0) " · sisihkan ${formatCompact(monthly)}/bulan" else "",
        style = MaterialTheme.typography.labelLarge)
    if (funds.isEmpty()) {
        Text("Pajak kendaraan, premi asuransi, atau Lebaran dicicil tiap bulan supaya tidak menjebol satu periode.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    funds.forEach { g -> GoalCard(g) { onOpen(g.goal.id) } }
    TextButton(onClick = onAdd) { Text("+ Dana cadangan") }
}

private const val NO_BILLS = "Tagihan yang rutin kamu catat setiap bulan akan muncul di sini dengan perkiraan tanggalnya."

/** Nomor baris di daftar Rencana untuk [m]; urutannya sama dengan isi LazyColumn di [PlanScreen]. */
private fun planIndex(m: MenuItem, s: PlanState): Int? {
    if (s.allocation.plan != null && s.allocation.result != null) return when (m) {
        MenuItem.ALLOCATION -> 1
        MenuItem.BUDGETS, MenuItem.SINKING, MenuItem.BILLS -> 2
        MenuItem.GOALS -> 4
        MenuItem.DEBTS -> 6
        MenuItem.CLAIMS -> 7
        else -> null
    }
    // Tiap bagian: satu judul, lalu kartunya atau satu petunjuk bila kosong.
    val (sinking, regular) = s.goals.partition { it.goal.isSinkingFund }
    val goals = 3 + 1 + s.budgets.size.coerceAtLeast(1)
    val reserve = goals + 1 + regular.size.coerceAtLeast(1)
    val bills = reserve + 1 + sinking.size.coerceAtLeast(1)
    val debts = bills + 1 + s.bills.size.coerceAtLeast(1)
    return when (m) {
        MenuItem.ALLOCATION -> 1
        MenuItem.BUDGETS -> 3
        MenuItem.GOALS -> goals
        MenuItem.SINKING -> reserve
        MenuItem.BILLS -> bills
        MenuItem.DEBTS -> debts
        MenuItem.CLAIMS -> debts + 1
        else -> null
    }
}
