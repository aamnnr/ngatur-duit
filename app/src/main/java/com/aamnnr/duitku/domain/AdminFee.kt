package com.aamnnr.duitku.domain

import java.time.LocalDate
import java.time.YearMonth

/**
 * Potongan admin bulanan otomatis untuk satu dompet: [amount] rupiah setiap tanggal [day]
 * (bila bulan lebih pendek, dipotong di hari terakhir bulan). [since] = tanggal mulai berlaku;
 * potongan sebelum tanggal itu tidak dicatat agar tidak ada potongan mundur saat baru diatur.
 */
data class AdminFee(val amount: Long, val day: Int, val since: LocalDate) {
    fun dueDate(month: YearMonth): LocalDate = month.atDay(day.coerceIn(1, month.lengthOfMonth()))

    /** Tanggal potongan yang sudah jatuh tempo per [today], dari bulan lalu dan bulan ini (untuk mengejar yang terlewat). */
    fun dueDates(today: LocalDate): List<LocalDate> =
        listOf(YearMonth.from(today).minusMonths(1), YearMonth.from(today))
            .map(::dueDate)
            .filter { it >= since && it <= today }

    companion object {
        /** "walletId=jumlah@tanggal@sejak,..." */
        fun decodeAll(s: String?): Map<String, AdminFee> = s.orEmpty().split(",").mapNotNull { e ->
            val i = e.indexOf('=')
            if (i <= 0) return@mapNotNull null
            val p = e.substring(i + 1).split("@")
            val amount = p.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            val day = p.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null
            val since = p.getOrNull(2)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now()
            e.substring(0, i) to AdminFee(amount, day, since)
        }.toMap()

        fun encodeAll(fees: Map<String, AdminFee>): String =
            fees.entries.joinToString(",") { (id, f) -> "$id=${f.amount}@${f.day}@${f.since}" }
    }
}
