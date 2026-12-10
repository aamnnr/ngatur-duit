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
    val savingsBalance = wallets.filter { it.id in savingsWallets }.sumOf { it.balance }
        .let { if (savingsWallets.isEmpty()) goals.sumOf { g -> g.saved } else it }
    val spendable = wallets.filter { it.id !in savingsWallets }.sumOf { it.balance }

    val plan = c.settings.allocationPlan(pid).first()
    val allocation: AllocationResult? = plan?.let {
        val cats = c.categories.observeAll(pid).first().filter { cat -> cat.type == TransactionType.EXPENSE }
        val mapping = BucketMap.effective(cats.map { cat -> cat.id to cat.name }, c.settings.bucketMap(pid).first())
        val deposits = c.plans.observeNetDeposits(pid, current.start.startMillis(), current.endInclusive.endMillis()).first()
        computeAllocation(items, current, it, mapping, deposits, savingsTransfers(items, current, savingsWallets))
    }
    val limit = effectiveSpendingLimit(plan, allocation?.base ?: 0, c.settings.monthlyLimit(pid).first())

    val bills = detectRecurring(items, today).filter { it.nextDue in today..current.endInclusive }
    val outlook = periodOutlook(currentDigest, today, limit, spendable, bills.sumOf { it.typicalAmount })
    val interestSettings = c.settings.interestSettings(pid).first()
    val interestTotal = c.transactions.observeInterestTotals(pid).first().sumOf { it.total }
    val interestThisPeriod = items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && isInterestCategory(it.categoryName) &&
            java.time.Instant.ofEpochMilli(it.date).atZone(java.time.ZoneId.systemDefault()).toLocalDate() in current
    }.sumOf { it.amount }
    val health = financialHealth(outlook, pastDigests.firstOrNull(), pastDigests.drop(1), savingsBalance)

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
            }
        } else {
            put("allocation_plan", "belum diatur")
        }
        putJsonObject("balances") {
            put("everyday_wallets_total", spendable)
            put("savings_total", savingsBalance)
            put("wallet_count", wallets.size)
        }
        putJsonArray("saving_goals") {
            goals.take(5).forEach { g ->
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
