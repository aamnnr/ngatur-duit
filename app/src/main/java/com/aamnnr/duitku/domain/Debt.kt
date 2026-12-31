package com.aamnnr.duitku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Jenis utang. Kartu kredit & paylater biasanya tanpa cicilan tetap. */
enum class DebtKind(val label: String) {
    INSTALLMENT("Cicilan"),
    CREDIT_CARD("Kartu kredit"),
    PAYLATER("Paylater"),
    PERSONAL("Pinjaman pribadi"),
    OTHER("Lainnya");

    companion object {
        fun of(name: String?): DebtKind = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

/**
 * Satu utang. [total] = total yang harus dibayar saat mulai dicatat (pokok + bunga untuk cicilan tetap,
 * atau tagihan saat ini untuk kartu kredit). [paidBefore] = yang sudah dibayar sebelum dicatat di aplikasi.
 */
data class Debt(
    val id: String,
    val name: String,
    val kind: DebtKind,
    val total: Long,
    val paidBefore: Long = 0,
    /** Cicilan per bulan; 0 = tidak tetap. */
    val monthly: Long = 0,
    /** Tanggal jatuh tempo (1–31); 0 = tidak ada. */
    val dueDay: Int = 0,
    /** Bunga % per tahun × 100 (mis. 1250 = 12,5%); 0 = tidak diisi. */
    val rateBp: Int = 0,
    /** Kategori pengeluaran untuk pembayaran (biasanya "Tagihan"). */
    val categoryId: String? = null,
)

/** Pembayaran yang ditautkan ke utang: transaksi pengeluaran biasa. */
data class DebtPayment(val debtId: String, val transactionId: String, val amount: Long, val date: Long)

data class DebtProgress(
    val debt: Debt,
    /** Total terbayar (sebelum dicatat + pembayaran tertaut). */
    val paid: Long,
    val remaining: Long,
    val paidThisPeriod: Long,
    val lastPaid: LocalDate?,
    /** Jatuh tempo berikutnya (null bila tanggal tidak diisi atau sudah lunas). */
    val nextDue: LocalDate?,
    /** Ada jatuh tempo di periode ini yang belum dibayar penuh. */
    val dueUnpaid: Boolean,
    /** Perkiraan sisa bulan cicilan (null bila cicilan tidak tetap). */
    val monthsLeft: Int?,
    /** Yang masih harus dibayar sebelum periode ini berakhir. */
    val dueThisPeriod: Long = 0,
) {
    val settled: Boolean get() = remaining <= 0
    val progress: Float get() = if (debt.total <= 0) 1f else (paid.toFloat() / debt.total).coerceIn(0f, 1f)

    /** Kewajiban per bulan untuk rasio cicilan: cicilan tetap, atau yang dibayar periode ini bila tidak tetap. */
    val monthlyObligation: Long get() = when {
        settled -> 0
        debt.monthly > 0 -> minOf(debt.monthly, remaining)
        else -> paidThisPeriod
    }
}

/** Tanggal [day] di bulan [ym], dibatasi ke akhir bulan (mis. 31 → 28/29/30). */
private fun dayIn(year: Int, month: Int, day: Int): LocalDate {
    val first = LocalDate.of(year, month, 1)
    return first.withDayOfMonth(day.coerceAtMost(first.lengthOfMonth()))
}

/** Jatuh tempo pertama yang ≥ [from]. */
fun nextDueDate(dueDay: Int, from: LocalDate): LocalDate? {
    if (dueDay !in 1..31) return null
    val thisMonth = dayIn(from.year, from.monthValue, dueDay)
    return if (thisMonth >= from) thisMonth else from.plusMonths(1).let { dayIn(it.year, it.monthValue, dueDay) }
}

fun debtProgress(
    debt: Debt,
    payments: List<DebtPayment>,
    period: ClosedRange<LocalDate>,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): DebtProgress {
    val mine = payments.filter { it.debtId == debt.id }
    fun DebtPayment.day() = Instant.ofEpochMilli(date).atZone(zone).toLocalDate()
    val paid = debt.paidBefore + mine.sumOf { it.amount }
    val remaining = (debt.total - paid).coerceAtLeast(0)
    val paidThisPeriod = mine.filter { it.day() in period }.sumOf { it.amount }
    val settled = remaining <= 0
    // Jatuh tempo di periode ini (periode gajian bisa melintasi dua bulan kalender).
    val dueInPeriod = if (debt.dueDay in 1..31) {
        generateSequence(nextDueDate(debt.dueDay, period.start)) { nextDueDate(debt.dueDay, it.plusDays(1)) }
            .takeWhile { it <= period.endInclusive }.toList()
    } else emptyList()
    val needed = if (debt.monthly > 0) debt.monthly * dueInPeriod.size else 0
    val dueUnpaid = !settled && dueInPeriod.any { it <= today.plusDays(7) } && paidThisPeriod < minOf(needed, remaining).coerceAtLeast(1)
    val revolving = debt.kind == DebtKind.CREDIT_CARD || debt.kind == DebtKind.PAYLATER
    val dueThisPeriod = when {
        // Tanpa tanggal jatuh tempo, anggap satu cicilan per periode.
        debt.monthly > 0 -> debt.monthly * (if (debt.dueDay in 1..31) dueInPeriod.size else 1) - paidThisPeriod
        revolving && dueInPeriod.isNotEmpty() && paidThisPeriod == 0L -> remaining
        else -> 0
    }.coerceIn(0, remaining)
    return DebtProgress(
        debt = debt,
        paid = paid,
        remaining = remaining,
        paidThisPeriod = paidThisPeriod,
        lastPaid = mine.maxOfOrNull { it.date }?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() },
        nextDue = if (settled) null else nextDueDate(debt.dueDay, today),
        dueUnpaid = dueUnpaid,
        monthsLeft = if (debt.monthly > 0 && !settled) ((remaining + debt.monthly - 1) / debt.monthly).toInt() else null,
        dueThisPeriod = dueThisPeriod,
    )
}

/** Rasio cicilan terhadap penghasilan (debt service ratio). Batas aman umum: ≤ 30%, maksimal 35%. */
data class DebtSummary(
    val items: List<DebtProgress>,
    val totalRemaining: Long,
    val monthlyObligation: Long,
    /** Penghasilan per bulan yang dipakai sebagai pembagi (0 = belum ada). */
    val income: Long,
    val dsrPercent: Int?,
) {
    val active: List<DebtProgress> get() = items.filter { !it.settled }
    val level: String get() = when {
        active.isEmpty() -> "Tanpa utang"
        dsrPercent == null -> "Belum bisa dihitung"
        dsrPercent <= DSR_SAFE -> "Aman"
        dsrPercent <= DSR_MAX -> "Di batas"
        else -> "Terlalu berat"
    }
    val overLimit: Boolean get() = (dsrPercent ?: 0) > DSR_MAX

    companion object {
        const val DSR_SAFE = 30
        const val DSR_MAX = 35
    }
}

fun debtSummary(items: List<DebtProgress>, monthlyIncome: Long): DebtSummary {
    val obligation = items.sumOf { it.monthlyObligation }
    return DebtSummary(
        items = items.sortedWith(compareBy<DebtProgress> { it.settled }.thenByDescending { it.dueUnpaid }.thenByDescending { it.remaining }),
        totalRemaining = items.sumOf { it.remaining },
        monthlyObligation = obligation,
        income = monthlyIncome,
        dsrPercent = if (monthlyIncome > 0) ((obligation * 100) / monthlyIncome).toInt() else null,
    )
}

/**
 * Pengeluaran yang mungkin pembayaran utang ini tapi belum ditautkan: kategori sama dan
 * catatannya memuat nama utang, atau nominalnya sama dengan cicilan.
 */
fun likelyPayments(debt: Debt, items: List<TransactionItem>, linked: Set<String>): List<TransactionItem> {
    val name = debt.name.trim().lowercase()
    return items.filter { t ->
        t.type == TransactionType.EXPENSE && !t.isTransfer && !t.isAdjustment && t.id !in linked &&
            (t.categoryId == debt.categoryId || debt.categoryId == null) &&
            (t.note?.lowercase()?.contains(name) == true || (debt.monthly > 0 && t.amount == debt.monthly))
    }.sortedByDescending { it.date }
}
