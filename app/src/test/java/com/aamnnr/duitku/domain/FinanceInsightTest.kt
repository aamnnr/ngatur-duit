package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FinanceInsightTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val nov = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)

    private fun tx(day: LocalDate, amount: Long, type: TransactionType, cat: String) = TransactionItem(
        id = "$day-$amount-$cat", type = type, amount = amount, note = null,
        date = day.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        categoryId = cat, categoryName = cat, categoryIcon = null, categoryColor = null,
        walletId = "w", walletName = "Cash", isAdjustment = false, linkedTransferId = null, transferType = null,
    )

    private fun digest(range: ClosedRange<LocalDate>, income: Long, expense: Long) = PeriodDigest(
        range = range, income = income, salary = income, expense = expense, count = 1, avgExpensePerDay = 0, byCategory = emptyList(),
    )

    @Test
    fun digestGroupsCategoriesAndSalaryInGraceWindow() {
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 5_000_000, TransactionType.INCOME, "Gaji"), // 1 hari sebelum periode: ikut
            tx(LocalDate.of(2026, 11, 7), 300_000, TransactionType.EXPENSE, "Makan"),
            tx(LocalDate.of(2026, 11, 8), 200_000, TransactionType.EXPENSE, "Makan"),
            tx(LocalDate.of(2026, 11, 9), 100_000, TransactionType.EXPENSE, "Bensin"),
            tx(LocalDate.of(2026, 12, 9), 999_000, TransactionType.EXPENSE, "Makan"), // di luar periode
        )
        val d = digestPeriod(items, nov, today = LocalDate.of(2026, 11, 15), zone = zone)
        assertEquals(5_000_000, d.salary)
        assertEquals(600_000, d.expense)
        assertEquals(listOf("Makan" to 500_000L, "Bensin" to 100_000L), d.byCategory)
    }

    @Test
    fun outlookProjectsPaceAndBalance() {
        val current = digest(nov, 5_000_000, 1_000_000)
        // 10 hari berjalan (6–15 Nov), 20 hari tersisa.
        val o = periodOutlook(current, LocalDate.of(2026, 11, 15), spendingLimit = 4_000_000, spendableBalance = 2_500_000, upcomingBills = 300_000)
        assertEquals(10, o.daysElapsed)
        assertEquals(20, o.daysLeft)
        assertEquals(100_000, o.dailyPace)
        assertEquals(3_000_000, o.projectedExpense)
        assertEquals(75, o.projectedLimitPercent)
        assertEquals(150_000L, o.safePerDay) // (4jt − 1jt) / 20
        // Saldo − max(laju × sisa hari, tagihan) = 2,5jt − 2jt
        assertEquals(500_000, o.projectedEndBalance)
        assertTrue(o.enoughUntilPayday)
    }

    @Test
    fun outlookFlagsShortfall() {
        val o = periodOutlook(digest(nov, 0, 2_000_000), LocalDate.of(2026, 11, 15), 0, 1_000_000, 0)
        assertEquals(null, o.safePerDay)
        assertFalse(o.enoughUntilPayday)
    }

    @Test
    fun healthyProfileScoresHigh() {
        val o = periodOutlook(digest(nov, 5_000_000, 1_000_000), LocalDate.of(2026, 11, 15), 4_000_000, 2_500_000, 0)
        val last = digest(nov, 5_000_000, 3_500_000) // sisa 30%
        val older = listOf(digest(nov, 5_000_000, 3_600_000), digest(nov, 5_000_000, 3_700_000))
        val h = financialHealth(o, last, older, savingsBalance = 25_000_000) // ±7× pengeluaran
        assertEquals(100, h.score)
        assertEquals("Sehat", h.label)
        assertTrue(h.missing.isEmpty())
    }

    @Test
    fun missingDataIsSkippedNotPunished() {
        val o = periodOutlook(digest(nov, 0, 500_000), LocalDate.of(2026, 11, 15), 0, 0, 0)
        val h = financialHealth(o, lastPeriod = null, olderPeriods = emptyList(), savingsBalance = 0)
        assertEquals("Belum bisa dinilai", h.label)
        assertEquals(4, h.missing.size)
    }

    @Test
    fun overspendingLowersScore() {
        val o = periodOutlook(digest(nov, 5_000_000, 2_000_000), LocalDate.of(2026, 11, 15), 4_000_000, 500_000, 0)
        val last = digest(nov, 5_000_000, 5_200_000) // minus
        val older = listOf(digest(nov, 5_000_000, 3_000_000))
        val h = financialHealth(o, last, older, savingsBalance = 0)
        assertTrue(h.score < 50)
        assertEquals("Perlu perhatian", h.label)
    }
}
