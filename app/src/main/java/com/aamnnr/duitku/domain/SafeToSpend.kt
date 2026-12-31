package com.aamnnr.duitku.domain

import java.time.LocalDate

/** Satu alasan uang di dompet belum bebas dipakai. */
data class Reserve(val label: String, val amount: Long)

/** Sisa jatah satu anggaran yang disisihkan (di luar tagihan yang sudah dihitung sendiri). */
data class BudgetReserve(val budgetId: String, val name: String, val amount: Long)

/**
 * Sisa Aman = saldo dompet harian − uang yang sudah punya tujuan sampai [until] (akhir periode).
 * Bisa negatif: kebutuhan sampai akhir periode lebih besar daripada uang yang ada.
 */
data class SafeToSpend(
    val balance: Long,
    /** Titipan orang lain di dompet; bukan uangmu. */
    val held: Long,
    val reserves: List<Reserve>,
    val budgets: List<BudgetReserve>,
    val until: LocalDate,
    /** Termasuk hari ini. */
    val daysLeft: Int,
    /** Sisa batas belanja periode; null = tidak ada batas. */
    val limitLeft: Long? = null,
) {
    val free: Long get() = balance - held - reserves.sumOf { it.amount }
    val perDay: Long get() = (free / daysLeft).coerceAtLeast(0)
}

/**
 * @param bills tagihan rutin (cicilan utang sudah dikeluarkan dari daftar ini)
 * @param savedInWallets tabungan target yang uangnya masih bercampur di dompet harian
 * @param savingsLeft jatah tabungan periode ini yang belum disisihkan
 */
fun safeToSpend(
    balance: Long,
    held: Long,
    bills: List<RecurringBill>,
    debts: List<DebtProgress>,
    budgets: List<BudgetProgress>,
    savedInWallets: Long,
    savingsLeft: Long,
    limitLeft: Long?,
    today: LocalDate,
    periodEnd: LocalDate,
): SafeToSpend {
    // (kategori, nominal) supaya tagihan yang juga punya anggaran tidak dikurangkan dua kali.
    val dueBills = bills.mapNotNull { b ->
        val times = (if (b.overdue) 1 else 0) + (if (b.nextDue in today..periodEnd) 1 else 0)
        if (times > 0) b.categoryId to b.typicalAmount * times else null
    }
    val dueDebts = debts.filter { it.dueThisPeriod > 0 }.map { it.debt.categoryId to it.dueThisPeriod }
    val fixed = dueBills + dueDebts

    val covered = mutableSetOf<String>()
    val budgetReserves = budgets.mapNotNull { b ->
        val cats = b.budget.categoryIdList.toSet() - covered
        // Anggaran "semua pengeluaran" adalah batas, bukan jatah yang disisihkan.
        if (cats.isEmpty()) return@mapNotNull null
        covered += cats
        val daysAfter = (periodEnd.toEpochDay() - b.end.toEpochDay()).coerceAtLeast(0)
        val nextWeeks = if (b.budget.period == "WEEKLY") b.budget.amount * daysAfter / 7 else 0
        val left = b.remaining.coerceAtLeast(0) + nextWeeks - fixed.filter { it.first in cats }.sumOf { it.second }
        if (left > 0) BudgetReserve(b.budget.id, b.budget.name, left) else null
    }
    return SafeToSpend(
        balance = balance,
        held = held,
        reserves = listOf(
            Reserve("Tagihan rutin", dueBills.sumOf { it.second }),
            Reserve("Cicilan utang", dueDebts.sumOf { it.second }),
            Reserve("Sisa jatah kategori", budgetReserves.sumOf { it.amount }),
            Reserve("Tabungan target di dompet harian", savedInWallets),
            Reserve("Tabungan yang belum disisihkan", savingsLeft),
        ).filter { it.amount > 0 },
        budgets = budgetReserves,
        until = periodEnd,
        daysLeft = (periodEnd.toEpochDay() - today.toEpochDay() + 1).toInt().coerceAtLeast(1),
        limitLeft = limitLeft,
    )
}

enum class Verdict(val title: String) {
    YES("Boleh"),
    THINK("Pikir lagi"),
    WAIT("Tunggu dulu"),
    SHORT("Uangnya belum cukup"),
}

data class PurchaseCheck(val verdict: Verdict, val reason: String, /** Sisa Aman per hari setelah beli. */ val perDayAfter: Long)

/** "Boleh beli nggak?" untuk barang seharga [price]. [budgetId] = belanja ini memakai jatah anggaran itu. */
fun checkPurchase(s: SafeToSpend, price: Long, budgetId: String? = null): PurchaseCheck {
    val budget = s.budgets.firstOrNull { it.budgetId == budgetId }
    // Bagian yang sudah disisihkan di anggarannya tidak mengurangi Sisa Aman.
    val fromBudget = minOf(price, budget?.amount ?: 0)
    val extra = price - fromBudget
    val after = s.free - extra
    val perDay = (after / s.daysLeft).coerceAtLeast(0)
    val own = s.balance - s.held
    return when {
        price > own -> PurchaseCheck(Verdict.SHORT, "Kurang ${rupiah(price - own.coerceAtLeast(0))} dari uangmu di dompet harian.", 0)
        extra > 0 && after < 0 -> PurchaseCheck(Verdict.WAIT, "Uangnya ada, tapi ${rupiah(minOf(-after, extra))} di antaranya sudah punya tujuan.", 0)
        s.limitLeft != null && price > s.limitLeft ->
            PurchaseCheck(Verdict.THINK, "Batas belanja periode ini jadi lewat ${rupiah(price - s.limitLeft.coerceAtLeast(0))}.", perDay)
        extra * 2 > s.free && extra > 0 -> PurchaseCheck(Verdict.THINK, "Ini memakai lebih dari separuh Sisa Aman.", perDay)
        budget != null && extra == 0L -> PurchaseCheck(Verdict.YES, "Masih masuk jatah ${budget.name}.", perDay)
        else -> PurchaseCheck(Verdict.YES, "Kebutuhan sampai akhir periode tetap aman.", perDay)
    }
}

private fun rupiah(n: Long) = com.aamnnr.duitku.ui.formatRupiah(n)
