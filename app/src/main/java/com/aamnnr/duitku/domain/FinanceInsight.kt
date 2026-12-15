package com.aamnnr.duitku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Angka untuk Asisten AI dihitung di sini (di HP), bukan oleh AI: AI hanya menjelaskan dan memberi saran.

/** Ringkasan satu periode gajian. */
data class PeriodDigest(
    val range: ClosedRange<LocalDate>,
    val income: Long,
    /** Gaji bersih yang dihitung untuk periode ini (lihat [salaryIn]). */
    val salary: Long,
    val expense: Long,
    val count: Int,
    val avgExpensePerDay: Long,
    /** Pengeluaran per kategori, terbesar dulu. */
    val byCategory: List<Pair<String, Long>>,
) {
    /** Porsi pemasukan yang tidak dibelanjakan, dalam persen; null bila tidak ada pemasukan. */
    val savingsRatePercent: Int? get() = if (income > 0) (((income - expense) * 100) / income).toInt() else null
}

fun digestPeriod(
    items: List<TransactionItem>,
    range: ClosedRange<LocalDate>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): PeriodDigest {
    val inRange = items.filter { it.isCashflow && it.localDate(zone) in range }
    val stats = computeStats(inRange, range.start, range.endInclusive, today)
    val byCategory = inRange.filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryName ?: "Tanpa kategori" }
        .map { (name, list) -> name to list.sumOf { it.amount } }
        .sortedByDescending { it.second }
    return PeriodDigest(range, stats.income, salaryIn(items, range, zone), stats.expense, stats.count, stats.avgExpensePerDay, byCategory)
}

/** Perkiraan sampai akhir periode berjalan. */
data class PeriodOutlook(
    val daysElapsed: Int,
    val daysLeft: Int,
    val spent: Long,
    /** Rata-rata belanja per hari sejauh ini. */
    val dailyPace: Long,
    /** Perkiraan total belanja di akhir periode bila laju tetap. */
    val projectedExpense: Long,
    /** Batas belanja periode (jatah kebutuhan + keinginan, atau batas manual); 0 = tidak ada. */
    val spendingLimit: Long,
    /** Sisa batas dibagi sisa hari; null bila tidak ada batas. */
    val safePerDay: Long?,
    /** Saldo dompet harian (bukan dompet tabungan). */
    val spendableBalance: Long,
    /** Tagihan rutin yang diperkirakan jatuh tempo sebelum periode berakhir. */
    val upcomingBills: Long,
    /** Perkiraan saldo dompet harian di akhir periode = saldo − tagihan − laju × sisa hari. */
    val projectedEndBalance: Long,
) {
    val limitUsedPercent: Int? get() = if (spendingLimit > 0) ((spent * 100) / spendingLimit).toInt() else null
    val projectedLimitPercent: Int? get() = if (spendingLimit > 0) ((projectedExpense * 100) / spendingLimit).toInt() else null
    val enoughUntilPayday: Boolean get() = projectedEndBalance >= 0
}

fun periodOutlook(
    current: PeriodDigest,
    today: LocalDate,
    spendingLimit: Long,
    spendableBalance: Long,
    upcomingBills: Long,
): PeriodOutlook {
    val r = current.range
    val clamped = today.coerceIn(r.start, r.endInclusive)
    val elapsed = (clamped.toEpochDay() - r.start.toEpochDay() + 1).toInt().coerceAtLeast(1)
    val length = (r.endInclusive.toEpochDay() - r.start.toEpochDay() + 1).toInt()
    val left = (length - elapsed).coerceAtLeast(0)
    val pace = current.expense / elapsed
    // Tagihan rutin biasanya sudah ikut di laju harian; dipisah agar yang belum dibayar tidak terlupa.
    val paceWithoutBills = (pace * left - upcomingBills).coerceAtLeast(0)
    return PeriodOutlook(
        daysElapsed = elapsed,
        daysLeft = left,
        spent = current.expense,
        dailyPace = pace,
        projectedExpense = current.expense + pace * left,
        spendingLimit = spendingLimit,
        safePerDay = if (spendingLimit > 0) ((spendingLimit - current.expense).coerceAtLeast(0) / left.coerceAtLeast(1)) else null,
        spendableBalance = spendableBalance,
        upcomingBills = upcomingBills,
        projectedEndBalance = spendableBalance - upcomingBills - paceWithoutBills,
    )
}

/** Satu komponen skor kesehatan. */
data class HealthPart(val name: String, val points: Int, val max: Int, val detail: String)

data class FinancialHealth(val score: Int, val label: String, val parts: List<HealthPart>, val missing: List<String>)

/**
 * Skor kesehatan keuangan 0–100 dari data yang ada. Komponen yang datanya belum ada dilewati
 * dan skor diskalakan ulang, supaya tidak menghukum pengguna baru.
 * - Tabungan (30): porsi pemasukan yang tersisa periode lalu; ≥ 20% penuh.
 * - Kendali belanja (25): perkiraan belanja akhir periode dibanding batas; ≤ 100% penuh, ≥ 130% nol.
 * - Dana darurat (25): saldo tabungan dibanding pengeluaran rata-rata per periode; 6× penuh.
 * - Tren (20): belanja periode lalu dibanding rata-rata 3 periode sebelumnya; tidak naik penuh, naik ≥ 25% nol.
 */
fun financialHealth(
    outlook: PeriodOutlook,
    lastPeriod: PeriodDigest?,
    olderPeriods: List<PeriodDigest>,
    savingsBalance: Long,
    /** Ringkasan utang; null = tidak dinilai. */
    debts: DebtSummary? = null,
    /** Kekayaan bersih; null = tidak dinilai. */
    netWorth: NetWorth? = null,
    /** Dana darurat ideal dalam kelipatan pengeluaran: 6, atau 12 untuk penghasilan tidak tetap. */
    emergencyIdeal: Int = 6,
): FinancialHealth {
    val parts = mutableListOf<HealthPart>()
    val missing = mutableListOf<String>()

    val rate = lastPeriod?.savingsRatePercent
    if (rate != null) {
        val pts = (rate.coerceIn(0, 20) * 30) / 20
        parts += HealthPart("Tabungan", pts, 30, "Sisa $rate% dari pemasukan periode lalu (sehat ≥ 20%)")
    } else missing += "Tabungan: belum ada pemasukan tercatat periode lalu"

    val projected = outlook.projectedLimitPercent
    if (projected != null) {
        val pts = when {
            projected <= 100 -> 25
            projected >= 130 -> 0
            else -> (25 * (130 - projected)) / 30
        }
        parts += HealthPart("Kendali belanja", pts, 25, "Perkiraan belanja akhir periode $projected% dari batas")
    } else missing += "Kendali belanja: belum ada batas belanja atau gaji periode ini"

    val history = listOfNotNull(lastPeriod) + olderPeriods
    val avgExpense = history.map { it.expense }.filter { it > 0 }.takeIf { it.isNotEmpty() }?.average()?.toLong()
    if (avgExpense != null && avgExpense > 0) {
        val months10 = ((savingsBalance * 10) / avgExpense).toInt() // dalam persepuluhan bulan
        val full = emergencyIdeal * 10
        val pts = (months10.coerceIn(0, full) * 25) / full
        parts += HealthPart(
            "Dana darurat", pts, 25,
            "Tabungan setara ${months10 / 10},${months10 % 10}× pengeluaran per periode (ideal $emergencyIdeal×)",
        )
    } else missing += "Dana darurat: belum ada riwayat pengeluaran"

    val older = olderPeriods.map { it.expense }.filter { it > 0 }
    if (lastPeriod != null && lastPeriod.expense > 0 && older.isNotEmpty()) {
        val base = older.average()
        val change = (((lastPeriod.expense - base) * 100) / base).toInt()
        val pts = when {
            change <= 0 -> 20
            change >= 25 -> 0
            else -> (20 * (25 - change)) / 25
        }
        val word = if (change <= 0) "turun ${-change}%" else "naik $change%"
        parts += HealthPart("Tren belanja", pts, 20, "Belanja periode lalu $word dibanding rata-rata sebelumnya")
    } else missing += "Tren belanja: riwayat kurang dari 2 periode"

    if (debts != null) {
        val dsr = debts.dsrPercent
        when {
            debts.active.isEmpty() -> parts += HealthPart("Cicilan", 20, 20, "Tidak ada utang aktif")
            dsr == null -> missing += "Cicilan: belum ada pemasukan untuk menghitung rasio cicilan"
            else -> {
                val pts = when {
                    dsr <= DebtSummary.DSR_SAFE -> 20
                    dsr >= 50 -> 0
                    else -> (20 * (50 - dsr)) / (50 - DebtSummary.DSR_SAFE)
                }
                parts += HealthPart("Cicilan", pts, 20, "Cicilan $dsr% dari pemasukan (aman ≤ ${DebtSummary.DSR_SAFE}%, maks ${DebtSummary.DSR_MAX}%)")
            }
        }
    }

    if (netWorth != null && netWorth.assets + netWorth.debts > 0) {
        val dta = netWorth.debtToAssetPercent
        val pts = when {
            netWorth.debts <= 0 -> 15
            netWorth.net < 0 || dta == null -> 0
            dta <= 50 -> 15
            dta >= 100 -> 0
            else -> (15 * (100 - dta)) / 50
        }
        val detail = if (netWorth.debts <= 0) "Tidak ada utang; kekayaan bersih = total aset"
        else "Utang $dta% dari aset (sehat ≤ 50%)"
        parts += HealthPart("Kekayaan bersih", pts, 15, detail)
    }

    val max = parts.sumOf { it.max }
    val score = if (max > 0) (parts.sumOf { it.points } * 100) / max else 0
    val label = when {
        max == 0 -> "Belum bisa dinilai"
        score >= 75 -> "Sehat"
        score >= 50 -> "Cukup"
        else -> "Perlu perhatian"
    }
    return FinancialHealth(score, label, parts, missing)
}

private fun TransactionItem.localDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(date).atZone(zone).toLocalDate()

private fun LocalDate.coerceIn(min: LocalDate, max: LocalDate): LocalDate = if (this < min) min else if (this > max) max else this
