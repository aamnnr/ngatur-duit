package com.aamnnr.duitku.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Periode keuangan yang mengikuti tanggal gajian, bukan kalender.
 * [day] = tanggal gajian; 1 berarti periode kalender biasa. Dengan [day] = 5, periode Oktober berjalan 5 Okt – 4 Nov.
 * [shiftWeekend]: bila tanggal gajian jatuh Sabtu/Minggu, gajian maju ke Jumat sebelumnya
 * (gaji biasanya cair di hari kerja terakhir sebelum tanggalnya).
 * [startNextDay]: periode dimulai sehari setelah gajian, mis. gajian tanggal 5 → periode 6 – 5.
 */
data class PayCycle(val day: Int = 1, val shiftWeekend: Boolean = true, val startNextDay: Boolean = false) {
    val isCalendar: Boolean get() = day <= 1 && !startNextDay

    /** Tanggal gajian di bulan [month] (sudah digeser ke Jumat bila perlu). */
    fun paydayOf(month: YearMonth): LocalDate {
        var d = month.atDay(day.coerceIn(1, month.lengthOfMonth()))
        // Tanggal 1–2 tidak digeser agar gajian tidak pindah ke bulan sebelumnya.
        if (shiftWeekend && day > 2) {
            while (d.dayOfWeek == DayOfWeek.SATURDAY || d.dayOfWeek == DayOfWeek.SUNDAY) d = d.minusDays(1)
        }
        return d
    }

    /** Tanggal mulai periode milik bulan [month]. */
    fun startOf(month: YearMonth): LocalDate = paydayOf(month).let { if (startNextDay) it.plusDays(1) else it }

    /** Bulan pemilik periode yang memuat [date]. */
    fun monthOf(date: LocalDate): YearMonth {
        var m = YearMonth.from(date)
        if (date < startOf(m)) m = m.minusMonths(1)
        if (date >= startOf(m.plusMonths(1))) m = m.plusMonths(1)
        return m
    }

    fun rangeOf(month: YearMonth): ClosedRange<LocalDate> = startOf(month)..startOf(month.plusMonths(1)).minusDays(1)

    /** Rentang periode yang memuat [date]. */
    fun periodOf(date: LocalDate): ClosedRange<LocalDate> = rangeOf(monthOf(date))

    /** "Oktober 2026" untuk periode kalender, "5 Okt – 4 Nov" untuk periode gaji. */
    fun label(month: YearMonth): String {
        if (isCalendar) {
            val name = month.month.getDisplayName(java.time.format.TextStyle.FULL, ID)
            return "${name.replaceFirstChar { it.uppercase() }} ${month.year}"
        }
        val r = rangeOf(month)
        return "${r.start.format(SHORT)} – ${r.endInclusive.format(SHORT)}"
    }

    companion object {
        private val ID: Locale = Locale.forLanguageTag("id-ID")
        private val SHORT: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM", ID)

        /**
         * Periode aktif saat ini, diperbarui dari Pengaturan oleh DuitkuApp.
         * Dipakai kode non-UI (worker, widget) yang tidak berlangganan flow pengaturan.
         */
        @Volatile
        var current: PayCycle = PayCycle()
    }
}
