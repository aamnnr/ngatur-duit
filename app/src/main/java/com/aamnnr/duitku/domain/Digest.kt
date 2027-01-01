package com.aamnnr.duitku.domain

import com.aamnnr.duitku.ui.formatCompact
import com.aamnnr.duitku.ui.formatRupiah
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

// Isi notifikasi "hidup" (rekap, streak, tagihan). Fungsi murni agar mudah diuji; penjadwalannya di work/Workers.kt.

/** Judul + isi notifikasi yang siap dikirim. */
data class Digest(val title: String, val text: String)

private val localeId: Locale = Locale.forLanguageTag("id-ID")

private fun TransactionItem.day(zone: ZoneId): LocalDate = Instant.ofEpochMilli(date).atZone(zone).toLocalDate()

/** Pemasukan/pengeluaran sungguhan saja: transfer dan koreksi saldo tidak dihitung. */
private fun List<TransactionItem>.cashflowIn(start: LocalDate, end: LocalDate, zone: ZoneId) =
    filter { it.isCashflow && it.day(zone) in start..end }

/** Jumlah hari berturut-turut (berakhir [today]) yang punya minimal satu pemasukan/pengeluaran. */
fun streakDays(items: List<TransactionItem>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Int {
    val days = items.filter { it.isCashflow }.map { it.day(zone) }.toSet()
    var streak = 0
    var d = today
    while (d in days) {
        streak++
        d = d.minusDays(1)
    }
    return streak
}

/**
 * Kebiasaan mencatat untuk kartu di Beranda. Streak belum putus selama hari ini belum lewat:
 * bila hari ini masih kosong, hitungannya berakhir kemarin.
 */
data class StreakStatus(
    val days: Int,
    val todayDone: Boolean,
    /** Tujuh hari terakhir (terlama dulu) dan apakah ada catatannya. */
    val week: List<Pair<LocalDate, Boolean>>,
)

fun streakStatus(items: List<TransactionItem>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): StreakStatus {
    val days = items.filter { it.isCashflow }.map { it.day(zone) }.toSet()
    val done = today in days
    return StreakStatus(
        streakDays(items, if (done) today else today.minusDays(1), zone),
        done,
        (6L downTo 0L).map { today.minusDays(it) }.map { it to (it in days) },
    )
}

/** Streak yang layak dirayakan; selain angka ini Tupi diam saja agar tidak berisik. */
val streakMilestones = setOf(3, 7, 14, 21, 30, 45, 60, 90, 120, 180, 365)

fun streakDigest(days: Int): Digest = Digest(
    "$days hari berturut-turut mencatat",
    when {
        days >= 30 -> "Kebiasaan sudah terbentuk. Tupi bangga, catatanmu jadi cermin keuangan yang jujur."
        days >= 7 -> "Seminggu lebih tanpa bolong. Pola belanjamu makin kelihatan di Insight."
        else -> "Awal yang bagus. Pertahankan, besok tinggal tiga ketukan lagi."
    },
)

private fun topCategory(items: List<TransactionItem>): Pair<String, Long>? =
    items.filter { it.type == TransactionType.EXPENSE }
        .groupBy { it.categoryName ?: "Tanpa kategori" }
        .mapValues { (_, l) -> l.sumOf { it.amount } }
        .maxByOrNull { it.value }?.toPair()

private fun changeText(now: Long, before: Long): String = when {
    before <= 0 -> ""
    else -> {
        val pct = ((now - before) * 100 / before).toInt()
        when {
            pct > 0 -> ", naik $pct% dari sebelumnya"
            pct < 0 -> ", turun ${-pct}% dari sebelumnya"
            else -> ", sama seperti sebelumnya"
        }
    }
}

/** Rekap minggu Senin–Minggu yang berakhir sebelum [today]. Null bila minggu itu kosong. */
fun weeklyDigest(items: List<TransactionItem>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Digest? {
    val start = today.with(DayOfWeek.MONDAY).minusWeeks(1)
    val end = start.plusDays(6)
    val week = items.cashflowIn(start, end, zone)
    if (week.isEmpty()) return null
    val prev = items.cashflowIn(start.minusWeeks(1), end.minusWeeks(1), zone)
    val expense = week.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val prevExpense = prev.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val top = topCategory(week)
    val text = buildString {
        append("Pengeluaran ${formatRupiah(expense)}${changeText(expense, prevExpense)}.")
        top?.let { append(" Terbesar: ${it.first} ${formatCompact(it.second)}.") }
    }
    return Digest("Rekap minggu lalu", text)
}

/** Rekap periode sebelum [today] (dikirim di hari pertama periode baru). Null bila periode itu kosong. */
fun monthlyDigest(
    items: List<TransactionItem>,
    today: LocalDate,
    limit: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    cycle: PayCycle = PayCycle(),
): Digest? {
    val month = cycle.monthOf(today).minusMonths(1)
    val range = cycle.rangeOf(month)
    val list = items.cashflowIn(range.start, range.endInclusive, zone)
    if (list.isEmpty()) return null
    val income = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
    val expense = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    val name = if (cycle.isCalendar) month.month.getDisplayName(TextStyle.FULL, localeId) else "Periode ${cycle.label(month)}"
    val text = buildString {
        append("Masuk ${formatCompact(income)}, keluar ${formatCompact(expense)}, selisih ${formatCompact(income - expense)}.")
        if (limit > 0) {
            append(if (expense <= limit) " Tetap di bawah batas bulanan." else " Melewati batas ${formatCompact(expense - limit)}.")
        }
        topCategory(list)?.let { append(" Terbesar: ${it.first}.") }
    }
    return Digest("${name.replaceFirstChar { it.uppercase() }} selesai, ini rekapnya", text)
}

/** Kabar pertengahan periode (hari ke-15): sudah berapa terpakai dan proyeksi akhir periode. */
fun midMonthDigest(
    items: List<TransactionItem>,
    today: LocalDate,
    limit: Long,
    zone: ZoneId = ZoneId.systemDefault(),
    cycle: PayCycle = PayCycle(),
): Digest? {
    val start = cycle.periodOf(today).start
    val expense = items.cashflowIn(start, today, zone).filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
    if (expense <= 0) return null
    val projection = projectSpending(expense, today, cycle).monthEnd
    val text = buildString {
        append("Separuh bulan lewat: terpakai ${formatRupiah(expense)}")
        if (limit > 0) append(" (${expense * 100 / limit}% dari batas)")
        append(". Dengan laju ini, akhir bulan sekitar ${formatCompact(projection)}.")
    }
    return Digest("Kabar tengah bulan", text)
}

/** Pengingat malam hari gajian bila gaji periode ini belum dicatat. */
fun salaryReminderDigest(dayOfPeriod: Long): Digest = Digest(
    if (dayOfPeriod == 0L) "Gaji sudah masuk?" else "Gaji belum dicatat",
    "Catat gaji bersih yang masuk hari ini agar jatah kebutuhan, keinginan, dan tabungan periode ini bisa dihitung.",
)

/** Tagihan rutin yang biasanya jatuh tempo besok dan belum dicatat bulan ini. */
fun billsDueTomorrow(items: List<TransactionItem>, today: LocalDate): List<Digest> =
    detectRecurring(items, today)
        .filter { it.nextDue == today.plusDays(1) }
        .map { Digest("Besok biasanya bayar ${it.name}", "Sekitar ${formatRupiah(it.typicalAmount)}. Ketuk untuk melihat di Rencana.") }
