package com.aamnnr.duitku.ui.screens.assistant

import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.remote.CategoryRef
import com.aamnnr.duitku.data.remote.LedgerContext
import com.aamnnr.duitku.data.remote.WalletRef
import com.aamnnr.duitku.domain.AllocationResult
import com.aamnnr.duitku.domain.BucketMap
import com.aamnnr.duitku.domain.FinancialHealth
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.PeriodDigest
import com.aamnnr.duitku.domain.PeriodOutlook
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.computeAllocation
import com.aamnnr.duitku.domain.detectRecurring
import com.aamnnr.duitku.domain.digestPeriod
import com.aamnnr.duitku.domain.effectiveSpendingLimit
import com.aamnnr.duitku.domain.financialHealth
import com.aamnnr.duitku.domain.isInterestCategory
import com.aamnnr.duitku.domain.isCashflow
import com.aamnnr.duitku.domain.periodOutlook
import com.aamnnr.duitku.domain.savingsTransfers
import com.aamnnr.duitku.ui.endMillis
import com.aamnnr.duitku.ui.startMillis
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.time.LocalDate

/** Daftar kategori & dompet profil aktif agar AI memakai ID yang benar. Hanya nama, tanpa saldo. */
suspend fun buildLedgerContext(c: AppContainer): LedgerContext {
    val pid = c.profiles.activeProfileId.first()
    val categories = c.categories.observeAll(pid).first().map { CategoryRef(it.id, it.name, it.type.name) }
    val wallets = c.wallets.observeWithBalance(pid).first().map { WalletRef(it.id, it.name) }
    return LedgerContext(categories, wallets, LocalDate.now().toString())
}

/** Jumlah periode lalu yang dikirim (untuk tren). */
private const val PAST_PERIODS = 3

/**
 * Ringkasan keuangan untuk pertanyaan analisa, dihitung di HP per periode gajian:
 * periode berjalan + 3 periode lalu, rencana alokasi, perkiraan sampai gajian, skor kesehatan,
 * total saldo (tanpa nama dompet/rekening), target tabungan, dan tagihan rutin terdekat.
 * Catatan per transaksi tidak pernah dikirim.
 */
suspend fun buildSummary(c: AppContainer, today: LocalDate = LocalDate.now()): JsonObject {
    val pid = c.profiles.activeProfileId.first()
    val cycle = c.settings.payCycle.first()
    val currentMonth = cycle.monthOf(today)
    val current = cycle.rangeOf(currentMonth)
    val past = (1..PAST_PERIODS).map { cycle.rangeOf(currentMonth.minusMonths(it.toLong())) }
    // Mulai beberapa hari lebih awal agar gaji yang dicatat sebelum periode tertua tetap terbaca.
    val from = past.last().start.minusDays(7).startMillis()
    val items = c.transactions.observeItems(pid, from, today.endMillis()).first()

    val currentDigest = digestPeriod(items, current, today)
    val pastDigests = past.map { digestPeriod(items, it, today) }

    val wallets = c.wallets.observeWithBalance(pid).first()
    val savingsWallets = c.settings.savingsWallets(pid).first()
    val goals = c.plans.observeGoals(pid).first().filter { it.goal.status == "ACTIVE" }
    val investmentWallets = c.settings.investmentWallets(pid).first()
    // Dana darurat hanya dari tabungan likuid; dompet investasi tidak dihitung.
    val savingsBalance = wallets.filter { it.id in savingsWallets && it.id !in investmentWallets }.sumOf { it.balance }
        .let { if (savingsWallets.isEmpty()) goals.filterNot { g -> g.goal.isSinkingFund }.sumOf { g -> g.saved } else it }
    val claims = c.claims.observeSummary(pid).first()
    // Titipan orang lain bukan uang yang bisa dipakai.
    val spendable = wallets.filter { it.id !in savingsWallets && it.id !in investmentWallets }.sumOf { it.balance } - claims.held

    val plan = c.settings.allocationPlan(pid).first()
    val allocation: AllocationResult? = plan?.let {
        val cats = c.categories.observeAll(pid).first().filter { cat -> cat.type == TransactionType.EXPENSE }
        val mapping = BucketMap.effective(cats.map { cat -> cat.id to cat.name }, c.settings.bucketMap(pid).first())
        val perGoal = c.plans.observeGoalDeposits(pid, current.start.startMillis(), current.endInclusive.endMillis()).first()
        val sinkingIds = goals.filter { g -> g.goal.isSinkingFund }.map { g -> g.goal.id }.toSet()
        computeAllocation(
            items, current, it, mapping, perGoal.filter { d -> d.goalId !in sinkingIds }.sumOf { d -> d.net },
            savingsTransfers(items, current, savingsWallets),
            sinkingDeposits = perGoal.filter { d -> d.goalId in sinkingIds }.sumOf { d -> d.net },
        )
    }
    val limit = effectiveSpendingLimit(plan, allocation?.base ?: 0, c.settings.monthlyLimit(pid).first())

    val debtList = c.debts.observeDebts(pid).first()
    val debtPayments = c.debts.observePayments(pid).first()
    val debtProgress = debtList.map { com.aamnnr.duitku.domain.debtProgress(it, debtPayments, current, today) }
    val debtSummary = com.aamnnr.duitku.domain.debtSummary(
        debtProgress, com.aamnnr.duitku.ui.screens.plan.monthlyIncomeFor(items, cycle, today),
    )
    val debtNames = debtList.map { it.name.lowercase() }.toSet()
    // Tagihan rutin yang ternyata cicilan utang tidak dihitung dua kali.
    val bills = detectRecurring(items, today).filter { it.nextDue in today..current.endInclusive && it.name.lowercase() !in debtNames }
    val unpaidInstallments = debtProgress.filter { it.dueUnpaid }.sumOf { (it.debt.monthly - it.paidThisPeriod).coerceIn(0, it.remaining) }
    val outlook = periodOutlook(currentDigest, today, limit, spendable, bills.sumOf { it.typicalAmount } + unpaidInstallments)
    val interestSettings = c.settings.interestSettings(pid).first()
    val interestTotal = c.transactions.observeInterestTotals(pid).first().sumOf { it.total }
    val interestThisPeriod = items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && isInterestCategory(it.categoryName) &&
            java.time.Instant.ofEpochMilli(it.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate() in current
    }.sumOf { it.amount }
    val worth = com.aamnnr.duitku.domain.netWorth(wallets, savingsWallets, investmentWallets, debtSummary.totalRemaining, claims)
    val worthHistory = com.aamnnr.duitku.domain.NetWorthHistory.decode(c.settings.netWorthHistory(pid).first())
    val emergencyIdeal = com.aamnnr.duitku.domain.emergencyMultipliers(
        allocation?.salary ?: com.aamnnr.duitku.domain.salaryIn(items, current), allocation?.extraIncome ?: com.aamnnr.duitku.domain.extraIncomeIn(items, current),
    ).second
    val health = financialHealth(outlook, pastDigests.firstOrNull(), pastDigests.drop(1), savingsBalance, debtSummary, worth, emergencyIdeal)
    val sinkingFunds = goals.filter { it.goal.isSinkingFund }.map {
        com.aamnnr.duitku.domain.SinkingFund.status(it.goal.id, it.goal.name, it.goal.targetAmount, it.saved, it.goal.targetDate, today)
    }

    return buildJsonObject {
        put("today", today.toString())
        put("currency", "IDR")
        put("period_note", periodNote(cycle))
        put("current_period", digestJson(cycle, currentMonth.let { cycle.label(it) }, currentDigest, topN = 8))
        putJsonArray("previous_periods") {
            pastDigests.forEachIndexed { i, d ->
                add(digestJson(cycle, cycle.label(currentMonth.minusMonths(i + 1L)), d, topN = 5))
            }
        }
        put("outlook", outlookJson(outlook))
        // Sumber pemasukan sampingan per kategori (tanpa isi catatan transaksi).
        val sideByCategory = com.aamnnr.duitku.domain.sideIncomeSources(items, current)
            .groupBy { it.category }
            .map { (cat, list) -> Triple(cat, list.sumOf { it.total }, list.sumOf { it.count }) }
            .sortedByDescending { it.second }
        putJsonArray("side_income_by_category") {
            sideByCategory.take(8).forEach { (cat, total, count) ->
                addJsonObject { put("category", cat); put("total", total); put("count", count) }
            }
        }
        if (plan != null && allocation != null) {
            putJsonObject("allocation_plan") {
                put("needs_percent", plan.needs)
                put("wants_percent", plan.wants)
                put("savings_percent", plan.savings)
                put("note", "Dasar pembagian = gaji + pemasukan sampingan yang sudah masuk; persentase sama.")
                put("base", allocation.base)
                put("from_salary", allocation.salary)
                put("from_side_income", allocation.extraIncome)
                putJsonArray("buckets") {
                    allocation.buckets.forEach { b ->
                        addJsonObject {
                            put("name", b.bucket.label)
                            put("allocated", b.allocated)
                            put("allocated_from_salary", b.fromSalary)
                            put("used", b.used)
                            put("remaining", b.remaining)
                        }
                    }
                }
                put("uncategorized_expense", allocation.unmapped)
                put("refunds_offset", allocation.refunds)
                put("leftover_this_period", allocation.leftover)
                put("overspend_needs_wants", allocation.overspend)
                put("savings_room_after_overspend", allocation.savingsRoom)
            }
        } else {
            put("allocation_plan", "belum diatur")
        }
        putJsonObject("balances") {
            put("everyday_wallets_total", spendable)
            put("savings_total", savingsBalance)
            put("investments_total", worth.investments)
            put("wallet_count", wallets.size)
        }
        putJsonArray("saving_goals") {
            goals.filterNot { it.goal.isSinkingFund }.take(5).forEach { g ->
                addJsonObject {
                    put("name", g.goal.name)
                    put("target", g.goal.targetAmount)
                    put("saved", g.saved)
                    g.goal.targetDate?.let { put("target_date", java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString()) }
                }
            }
        }
        putJsonArray("upcoming_bills") {
            // Nama kategori saja, bukan catatan transaksi.
            bills.take(5).forEach { b ->
                addJsonObject {
                    put("category", b.categoryName ?: "Tagihan rutin")
                    put("amount", b.typicalAmount)
                    put("due", b.nextDue.toString())
                }
            }
        }
        if (interestSettings.isNotEmpty() || interestTotal > 0) {
            putJsonObject("interest") {
                put("note", "Bunga dari bank, dicatat sebagai pemasukan tambahan (bukan gaji).")
                put("this_period", interestThisPeriod)
                put("total_received_all_time", interestTotal)
                put("wallets_earning_interest", interestSettings.size)
                putJsonArray("rates_percent_per_year") { interestSettings.values.forEach { add(kotlinx.serialization.json.JsonPrimitive(it.ratePercent)) } }
            }
        }
        putJsonObject("sinking_funds") {
            put("note", "biaya tahunan yang dicicil tiap bulan; setorannya dihitung ke Kebutuhan")
            put("monthly_set_aside_needed", sinkingFunds.sumOf { it.monthlyNeeded })
            put("emergency_fund_ideal_months", emergencyIdeal)
            putJsonArray("items") {
                sinkingFunds.take(8).forEach { f ->
                    addJsonObject {
                        put("name", f.name)
                        put("target", f.target)
                        put("saved", f.saved)
                        f.due?.let { put("due", it.toString()) }
                        put("monthly_needed", f.monthlyNeeded)
                    }
                }
            }
        }
        putJsonObject("net_worth") {
            put("assets", worth.assets)
            put("liquid_assets", worth.liquid)
            put("debts", worth.debts)
            put("net", worth.net)
            worth.debtToAssetPercent?.takeIf { worth.debts > 0 }?.let { put("debt_to_asset_percent", it) }
            com.aamnnr.duitku.domain.NetWorthHistory.change(worthHistory, java.time.YearMonth.from(today), worth.net)
                ?.let { put("change_vs_last_month", it) }
            putJsonArray("monthly_history") {
                worthHistory.entries.sortedBy { it.key }.takeLast(6).forEach { (m, v) ->
                    addJsonObject { put("month", m.toString()); put("net", v) }
                }
            }
        }
        // Utang: jenis & nominal saja, tanpa nama.
        putJsonObject("debts") {
            put("active_count", debtSummary.active.size)
            put("total_remaining", debtSummary.totalRemaining)
            put("monthly_installments", debtSummary.monthlyObligation)
            debtSummary.dsrPercent?.let { put("installment_to_income_percent", it) }
            put("level", debtSummary.level)
            put("guideline", "aman <= ${com.aamnnr.duitku.domain.DebtSummary.DSR_SAFE}%, maksimal ${com.aamnnr.duitku.domain.DebtSummary.DSR_MAX}% dari pemasukan")
            putJsonArray("items") {
                debtSummary.active.take(8).forEach { d ->
                    addJsonObject {
                        put("kind", d.debt.kind.label)
                        put("remaining", d.remaining)
                        if (d.debt.monthly > 0) put("monthly", d.debt.monthly)
                        if (d.debt.rateBp > 0) put("rate_percent_per_year", d.debt.rateBp / 100.0)
                        d.monthsLeft?.let { put("months_left", it) }
                        put("unpaid_this_period", d.dueUnpaid)
                    }
                }
            }
        }
        put("health", healthJson(health))
    }
}

private fun periodNote(cycle: PayCycle): String =
    if (cycle.isCalendar) "Periode = bulan kalender."
    else "Periode = siklus gajian (bukan bulan kalender); gaji yang dicatat sampai 3 hari sebelum periode dimulai ikut periode itu."

private fun digestJson(cycle: PayCycle, label: String, d: PeriodDigest, topN: Int): JsonObject = buildJsonObject {
    put("label", label)
    put("start", d.range.start.toString())
    put("end", d.range.endInclusive.toString())
    put("income", d.income)
    put("salary", d.salary)
    put("expense", d.expense)
    put("net", d.income - d.expense)
    d.savingsRatePercent?.let { put("savings_rate_percent", it) }
    put("transaction_count", d.count)
    put("avg_expense_per_day", d.avgExpensePerDay)
    putJsonArray("expense_by_category") {
        d.byCategory.take(topN).forEach { (name, total) -> addJsonObject { put("name", name); put("total", total) } }
    }
}

private fun outlookJson(o: PeriodOutlook): JsonObject = buildJsonObject {
    put("days_elapsed", o.daysElapsed)
    put("days_left_until_next_period", o.daysLeft)
    put("spent_so_far", o.spent)
    put("daily_pace", o.dailyPace)
    put("projected_period_expense", o.projectedExpense)
    if (o.spendingLimit > 0) {
        put("spending_limit", o.spendingLimit)
        o.limitUsedPercent?.let { put("limit_used_percent", it) }
        o.projectedLimitPercent?.let { put("projected_limit_percent", it) }
        o.safePerDay?.let { put("safe_spend_per_day", it) }
    } else {
        put("spending_limit", "belum diatur")
    }
    put("everyday_balance_now", o.spendableBalance)
    put("upcoming_bills_this_period", o.upcomingBills)
    put("projected_everyday_balance_at_period_end", o.projectedEndBalance)
    put("enough_until_next_payday", o.enoughUntilPayday)
}

private fun healthJson(h: FinancialHealth): JsonObject = buildJsonObject {
    put("score", h.score)
    put("label", h.label)
    putJsonArray("components") {
        h.parts.forEach { p ->
            addJsonObject { put("name", p.name); put("points", p.points); put("max", p.max); put("detail", p.detail) }
        }
    }
    putJsonArray("not_rated") { h.missing.forEach { add(kotlinx.serialization.json.JsonPrimitive(it)) } }
}
