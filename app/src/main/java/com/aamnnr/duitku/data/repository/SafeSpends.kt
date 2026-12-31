package com.aamnnr.duitku.data.repository

import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketMap
import com.aamnnr.duitku.domain.SafeToSpend
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.budgetProgress
import com.aamnnr.duitku.domain.computeAllocation
import com.aamnnr.duitku.domain.computeStats
import com.aamnnr.duitku.domain.debtProgress
import com.aamnnr.duitku.domain.detectRecurring
import com.aamnnr.duitku.domain.effectiveSpendingLimit
import com.aamnnr.duitku.domain.safeToSpend
import com.aamnnr.duitku.domain.savingsTransfers
import com.aamnnr.duitku.ui.endMillis
import com.aamnnr.duitku.ui.startMillis
import com.aamnnr.duitku.ui.toLocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import java.time.LocalDate

/** Sisa Aman profil aktif, dihitung ulang setiap kali datanya berubah. */
object SafeSpends {
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(c: AppContainer): Flow<SafeToSpend> =
        combine(c.profiles.activeProfileId, c.settings.payCycle, ::Pair).flatMapLatest { (pid, cycle) ->
            val today = LocalDate.now()
            val range = cycle.periodOf(today)
            // ±4 bulan ke belakang: cukup untuk mengenali tagihan rutin.
            val from = minOf(today.minusMonths(4).withDayOfMonth(1), range.start).startMillis()
            val money = combine(
                c.wallets.observeWithBalance(pid), c.settings.savingsWallets(pid), c.settings.investmentWallets(pid),
                c.claims.observeSummary(pid), ::WalletInputs,
            )
            val plans = combine(
                c.plans.observeBudgets(pid), c.plans.observeGoals(pid), c.categories.observeAll(pid),
                c.plans.observeGoalDeposits(pid, range.start.startMillis(), range.endInclusive.endMillis()), ::PlanInputs,
            )
            val rules = combine(c.settings.allocationPlan(pid), c.settings.bucketMap(pid), c.settings.monthlyLimit(pid), ::Triple)
            val debtFlow = combine(c.debts.observeDebts(pid), c.debts.observePayments(pid), ::Pair)
            combine(money, plans, rules, debtFlow, c.transactions.observeItems(pid, from, today.endMillis())) { m, p, (plan, map, manualLimit), (debts, payments), items ->
                val apart = m.savings + m.investments
                val mapping = BucketMap.effective(p.categories.filter { it.type == TransactionType.EXPENSE }.map { it.id to it.name }, map)
                val sinking = p.goals.filter { it.goal.isSinkingFund }.map { it.goal.id }.toSet()
                val allocation = plan?.let {
                    computeAllocation(
                        items, range, it, mapping, p.deposits.filter { d -> d.goalId !in sinking }.sumOf { d -> d.net },
                        savingsTransfers(items, range, m.savings), sinkingDeposits = p.deposits.filter { d -> d.goalId in sinking }.sumOf { d -> d.net },
                    )
                }?.takeIf { it.hasBase }
                val limit = effectiveSpendingLimit(plan, allocation?.base ?: 0, manualLimit)
                val spent = computeStats(items.filter { it.date.toLocalDate() in range }, range.start, range.endInclusive).expense
                // Setoran target hanya catatan; bagian yang melebihi saldo dompet tabungan berarti masih di dompet harian.
                val saved = p.goals.filter { it.goal.status == "ACTIVE" }.sumOf { it.saved }
                val inSavingsWallets = m.wallets.filter { it.id in apart }.sumOf { it.balance }
                safeToSpend(
                    balance = m.wallets.filter { it.id !in apart }.sumOf { it.balance },
                    held = m.claims.held,
                    bills = detectRecurring(items, today).filter { b -> debts.none { it.name.equals(b.name, true) } },
                    debts = debts.map { debtProgress(it, payments, range, today) },
                    // Anggaran kategori tabungan sudah terhitung di "belum disisihkan".
                    budgets = p.budgets.filterNot { b ->
                        allocation != null && b.categoryIdList.isNotEmpty() && b.categoryIdList.all { mapping[it] == Bucket.SAVINGS }
                    }.map { budgetProgress(it, items, today, cycle) },
                    savedInWallets = (saved - inSavingsWallets.coerceAtLeast(0)).coerceAtLeast(0),
                    savingsLeft = allocation?.buckets?.first { it.bucket == Bucket.SAVINGS }?.remaining?.coerceAtLeast(0) ?: 0,
                    limitLeft = if (limit > 0) limit - spent else null,
                    today = today,
                    periodEnd = range.endInclusive,
                )
            }
        }

    private data class WalletInputs(
        val wallets: List<com.aamnnr.duitku.domain.WalletWithBalance>,
        val savings: Set<String>,
        val investments: Set<String>,
        val claims: com.aamnnr.duitku.domain.ClaimSummary,
    )

    private data class PlanInputs(
        val budgets: List<com.aamnnr.duitku.data.local.BudgetEntity>,
        val goals: List<com.aamnnr.duitku.data.local.GoalWithSaved>,
        val categories: List<com.aamnnr.duitku.data.local.CategoryEntity>,
        val deposits: List<com.aamnnr.duitku.data.local.GoalDeposit>,
    )
}
