package com.aamnnr.duitku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Dana cadangan (sinking fund): biaya tahunan yang pasti datang (pajak kendaraan, premi asuransi,
 * Lebaran, biaya sekolah) dicicil dengan menyisihkan sebagian tiap bulan, agar satu periode tidak jebol.
 */
data class SinkingFundStatus(
    val goalId: String,
    val name: String,
    val target: Long,
    val saved: Long,
    val due: LocalDate?,
    /** Bulan tersisa sampai jatuh tempo, termasuk bulan ini (min. 1). */
    val monthsLeft: Int,
    /** Yang perlu disisihkan per bulan agar cukup tepat waktu. */
    val monthlyNeeded: Long,
) {
    val ready: Boolean get() = saved >= target
    val overdue: Boolean get() = due != null && due < LocalDate.now()
}

object SinkingFund {
    const val YEARLY = "YEARLY"

    /** Contoh biaya tahunan untuk mempercepat pengisian. */
    val suggestions = listOf("Pajak kendaraan", "Premi asuransi", "Lebaran & THR keluarga", "Biaya sekolah", "Servis kendaraan", "Perpanjang domain/langganan")

    fun dueDate(targetDate: Long?, zone: ZoneId = ZoneId.systemDefault()): LocalDate? =
        targetDate?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() }

    /** Jatuh tempo berikutnya: tanggal lama ditambah setahun (diulang sampai lewat dari [today]). */
    fun nextYear(targetDate: Long?, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Long? {
        var d = dueDate(targetDate, zone) ?: return null
        do { d = d.plusYears(1) } while (d <= today)
        return d.atStartOfDay(zone).toInstant().toEpochMilli()
    }

    fun monthsLeft(today: LocalDate, due: LocalDate?): Int {
        if (due == null) return 12
        val months = ChronoUnit.MONTHS.between(today.withDayOfMonth(1), due.withDayOfMonth(1)).toInt() + 1
        return months.coerceAtLeast(1)
    }

    fun status(goalId: String, name: String, target: Long, saved: Long, targetDate: Long?, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): SinkingFundStatus {
        val due = dueDate(targetDate, zone)
        val months = monthsLeft(today, due)
        val remaining = (target - saved).coerceAtLeast(0)
        return SinkingFundStatus(goalId, name, target, saved, due, months, (remaining + months - 1) / months)
    }
}
