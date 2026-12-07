package com.aamnnr.duitku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Cara bank mengkreditkan bunga. */
enum class InterestMode(val code: Char, val label: String) {
    /** Dikreditkan tiap hari (bank digital): Duitku mencatat otomatis. */
    DAILY('D', "Harian"),
    /** Dikreditkan sebulan sekali: Duitku membuat draf perkiraan di Inbox untuk dikonfirmasi. */
    MONTHLY('M', "Bulanan");

    companion object {
        fun of(c: Char?): InterestMode = entries.firstOrNull { it.code == c } ?: DAILY
    }
}

/** Pajak bunga (PPh final) yang umum di Indonesia. */
const val INTEREST_TAX_PERCENT = 20

/**
 * Pengaturan bunga satu dompet.
 * [ratePercent] = bunga per tahun (p.a.), seperti yang ditulis bank. [day] = tanggal kredit untuk mode bulanan.
 * [taxed] = dipotong pajak 20%. [since] = mulai dihitung; tidak ada bunga mundur sebelum tanggal ini.
 */
data class InterestSetting(
    val ratePercent: Double,
    val mode: InterestMode,
    val day: Int = 1,
    val taxed: Boolean = true,
    val since: LocalDate = LocalDate.now(),
) {
    private val netFactor: Double get() = if (taxed) (100 - INTEREST_TAX_PERCENT) / 100.0 else 1.0

    /** Bunga bersih satu hari dari saldo akhir hari [balance] (dibulatkan ke bawah, seperti bank). */
    fun dailyInterest(balance: Long): Long =
        if (balance <= 0 || ratePercent <= 0) 0 else (balance * ratePercent / 100.0 / 365.0 * netFactor).toLong()

    /** Tanggal kredit bulanan di bulan [month] (hari terakhir bila bulan lebih pendek). */
    fun creditDate(month: YearMonth): LocalDate = month.atDay(day.coerceIn(1, month.lengthOfMonth()))

    /** Tanggal kredit bulanan yang sudah lewat per [today] (bulan lalu & bulan ini, untuk mengejar yang terlewat). */
    fun dueCreditDates(today: LocalDate): List<LocalDate> =
        listOf(YearMonth.from(today).minusMonths(1), YearMonth.from(today))
            .map(::creditDate)
            .filter { it > since && it <= today }

    /** "4,5% p.a. · harian · pajak 20%" */
    fun describe(): String = buildString {
        append(formatRate(ratePercent)).append("% p.a. · ")
        append(if (mode == InterestMode.DAILY) "harian, dicatat otomatis" else "bulanan tiap tanggal $day")
        if (taxed) append(" · pajak $INTEREST_TAX_PERCENT%")
    }

    /** Parameter hitung sama (tanggal mulai diabaikan). */
    fun sameTerms(other: InterestSetting?): Boolean =
        other != null && other.ratePercent == ratePercent && other.mode == mode && other.day == day && other.taxed == taxed

    companion object {
        /** "walletId=rate@D@day@1@since,..." */
        fun decodeAll(s: String?): Map<String, InterestSetting> = s.orEmpty().split(",").mapNotNull { e ->
            val i = e.indexOf('=')
            if (i <= 0) return@mapNotNull null
            val p = e.substring(i + 1).split("@")
            val rate = p.getOrNull(0)?.toDoubleOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            e.substring(0, i) to InterestSetting(
                ratePercent = rate,
                mode = InterestMode.of(p.getOrNull(1)?.firstOrNull()),
                day = p.getOrNull(2)?.toIntOrNull() ?: 1,
                taxed = p.getOrNull(3) != "0",
                since = p.getOrNull(4)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(),
            )
        }.toMap()

        fun encodeAll(all: Map<String, InterestSetting>): String = all.entries.joinToString(",") { (id, s) ->
            "$id=${s.ratePercent}@${s.mode.code}@${s.day}@${if (s.taxed) 1 else 0}@${s.since}"
        }

        fun formatRate(rate: Double): String =
            if (rate % 1.0 == 0.0) rate.toLong().toString() else rate.toString().replace('.', ',')

        /** "4,5" atau "4.5" → 4.5; null bila bukan angka atau di luar 0–100. */
        fun parseRate(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 && it < 100 }
    }
}

/** Pemasukan berkategori bunga (dicatat otomatis maupun manual). */
fun isInterestCategory(categoryName: String?): Boolean {
    val n = categoryName?.lowercase() ?: return false
    return "bunga" in n || "interest" in n
}

/** Perubahan saldo dompet oleh satu transaksi (termasuk transfer dan koreksi). */
val TransactionItem.signedAmount: Long get() = if (type == TransactionType.INCOME) amount else -amount

/**
 * Saldo akhir hari tiap tanggal di [days] untuk satu dompet, dihitung mundur dari [currentBalance]:
 * saldo akhir hari D = saldo sekarang − semua transaksi dompet itu setelah hari D.
 */
fun endOfDayBalances(
    currentBalance: Long,
    walletItems: List<TransactionItem>,
    days: List<LocalDate>,
    zone: ZoneId = ZoneId.systemDefault(),
): Map<LocalDate, Long> {
    val dated = walletItems.map { Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() to it.signedAmount }
    return days.associateWith { d -> currentBalance - dated.filter { (date, _) -> date > d }.sumOf { it.second } }
}

/** Bunga harian per tanggal dari saldo akhir hari. */
fun accrueDaily(setting: InterestSetting, balances: Map<LocalDate, Long>): Map<LocalDate, Long> =
    balances.mapValues { (_, b) -> setting.dailyInterest(b) }

/** Hari-hari yang belum dihitung bunganya: setelah [lastDone] (atau sejak [InterestSetting.since]) sampai kemarin. */
fun pendingInterestDays(setting: InterestSetting, lastDone: LocalDate?, today: LocalDate, maxDays: Int = 62): List<LocalDate> {
    val first = maxOf(lastDone?.plusDays(1) ?: setting.since, setting.since, today.minusDays(maxDays.toLong()))
    val last = today.minusDays(1)
    if (first > last) return emptyList()
    return generateSequence(first) { it.plusDays(1) }.takeWhile { it <= last }.toList()
}

/** Pembagian saldo: uang pokok vs bunga yang masih mengendap (bunga dianggap terpakai paling akhir). */
data class InterestSplit(val principal: Long, val interest: Long)

fun splitBalance(balance: Long, interestReceived: Long): InterestSplit {
    val interest = interestReceived.coerceAtLeast(0).coerceAtMost(balance.coerceAtLeast(0))
    return InterestSplit(balance - interest, interest)
}
