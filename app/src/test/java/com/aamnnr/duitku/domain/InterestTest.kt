package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class InterestTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    private fun tx(day: LocalDate, amount: Long, type: TransactionType, wallet: String = "w") = TransactionItem(
        id = "$day-$amount", type = type, amount = amount, note = null,
        date = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        categoryId = null, categoryName = null, categoryIcon = null, categoryColor = null,
        walletId = wallet, walletName = "Bank", isAdjustment = false, linkedTransferId = null, transferType = null,
    )

    @Test
    fun dailyInterestAfterTax() {
        // 10 jt × 3,65% / 365 = 1.000/hari; dipotong pajak 20% → 800.
        val taxed = InterestSetting(3.65, InterestMode.DAILY, taxed = true)
        assertEquals(800, taxed.dailyInterest(10_000_000))
        assertEquals(1_000, taxed.copy(taxed = false).dailyInterest(10_000_000))
        assertEquals(0, taxed.dailyInterest(-5_000))
    }

    @Test
    fun endOfDayBalancesWalkBackFromCurrent() {
        val d1 = LocalDate.of(2026, 12, 1)
        val d2 = d1.plusDays(1)
        val d3 = d1.plusDays(2)
        val items = listOf(
            tx(d2, 2_000_000, TransactionType.INCOME),
            tx(d3, 500_000, TransactionType.EXPENSE),
        )
        // Sekarang 6,5 jt → akhir 3 Des 6,5 jt; akhir 2 Des 7 jt; akhir 1 Des 5 jt.
        val b = endOfDayBalances(6_500_000, items, listOf(d1, d2, d3), zone)
        assertEquals(5_000_000L, b[d1])
        assertEquals(7_000_000L, b[d2])
        assertEquals(6_500_000L, b[d3])
    }

    @Test
    fun pendingDaysStartAtSinceAndStopYesterday() {
        val s = InterestSetting(4.0, InterestMode.DAILY, since = LocalDate.of(2026, 12, 1))
        val today = LocalDate.of(2026, 12, 4)
        assertEquals(listOf(1, 2, 3), pendingInterestDays(s, null, today).map { it.dayOfMonth })
        assertEquals(listOf(3), pendingInterestDays(s, LocalDate.of(2026, 12, 2), today).map { it.dayOfMonth })
        assertTrue(pendingInterestDays(s, LocalDate.of(2026, 12, 3), today).isEmpty())
        // Tidak ada bunga mundur sebelum diatur.
        assertTrue(pendingInterestDays(s, null, LocalDate.of(2026, 12, 1)).isEmpty())
    }

    @Test
    fun pendingDaysCapLongGaps() {
        val s = InterestSetting(4.0, InterestMode.DAILY, since = LocalDate.of(2026, 1, 1))
        assertEquals(62, pendingInterestDays(s, null, LocalDate.of(2026, 12, 1)).size)
    }

    @Test
    fun monthlyCreditDatesClampAndSkipBeforeSince() {
        val s = InterestSetting(3.0, InterestMode.MONTHLY, day = 31, since = LocalDate.of(2026, 11, 10))
        assertEquals(LocalDate.of(2027, 2, 28), s.creditDate(YearMonth.of(2027, 2)))
        assertEquals(listOf(LocalDate.of(2026, 11, 30)), s.dueCreditDates(LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun splitKeepsInterestSeparateFromPrincipal() {
        assertEquals(InterestSplit(9_950_000, 50_000), splitBalance(10_000_000, 50_000))
        // Saldo tinggal sedikit: bunga tidak bisa melebihi saldo.
        assertEquals(InterestSplit(0, 30_000), splitBalance(30_000, 50_000))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val all = mapOf(
            "a" to InterestSetting(4.5, InterestMode.DAILY, 1, true, LocalDate.of(2026, 12, 1)),
            "b" to InterestSetting(2.0, InterestMode.MONTHLY, 25, false, LocalDate.of(2026, 11, 3)),
        )
        assertEquals(all, InterestSetting.decodeAll(InterestSetting.encodeAll(all)))
    }

    @Test
    fun rateParsingAndCategory() {
        assertEquals(4.5, InterestSetting.parseRate("4,5")!!, 0.0)
        assertNull(InterestSetting.parseRate("abc"))
        assertNull(InterestSetting.parseRate("0"))
        assertEquals("4,5", InterestSetting.formatRate(4.5))
        assertTrue(isInterestCategory("Bunga"))
        assertFalse(isInterestCategory("Gaji"))
        assertFalse(isRoutineIncome("Bunga"))
    }
}
