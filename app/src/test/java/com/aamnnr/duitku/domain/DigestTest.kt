package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DigestTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    private fun tx(
        day: LocalDate,
        amount: Long,
        type: TransactionType = TransactionType.EXPENSE,
        category: String = "Makan",
        adjustment: Boolean = false,
    ) = TransactionItem(
        id = "${day}_$amount", type = type, amount = amount, note = null,
        date = day.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
        categoryId = category, categoryName = category, categoryIcon = null, categoryColor = null,
        walletId = "w", walletName = "Cash", isAdjustment = adjustment, linkedTransferId = null, transferType = null,
    )

    private val today = LocalDate.of(2026, 11, 2) // Senin

    @Test
    fun streakCountsConsecutiveDaysEndingToday() {
        val items = listOf(tx(today, 10), tx(today.minusDays(1), 10), tx(today.minusDays(2), 10), tx(today.minusDays(4), 10))
        assertEquals(3, streakDays(items, today, zone))
    }

    @Test
    fun streakSurvivesUntilTodayIsOver() {
        val s = streakStatus(listOf(tx(today.minusDays(1), 10), tx(today.minusDays(2), 10), tx(today.minusDays(5), 10)), today, zone)
        assertEquals(2, s.days)
        assertEquals(false, s.todayDone)
        assertEquals(listOf(false, true, false, false, true, true, false), s.week.map { it.second })
        assertEquals(today, s.week.last().first)
        val done = streakStatus(listOf(tx(today, 10), tx(today.minusDays(1), 10)), today, zone)
        assertEquals(2, done.days)
        assertTrue(done.todayDone)
        assertEquals(0, streakStatus(emptyList(), today, zone).days)
    }

    @Test
    fun adjustmentsDoNotKeepAStreakAlive() {
        val items = listOf(tx(today, 10), tx(today.minusDays(1), 3_000, adjustment = true))
        assertEquals(1, streakDays(items, today, zone))
    }

    @Test
    fun weeklyRecapComparesWithWeekBefore() {
        val lastMonday = today.minusWeeks(1)
        val items = listOf(
            tx(lastMonday, 300_000, category = "Makan"),
            tx(lastMonday.plusDays(2), 100_000, category = "Transportasi"),
            tx(lastMonday.minusDays(3), 500_000),
            tx(lastMonday.plusDays(1), 999_000, adjustment = true), // koreksi tidak ikut
        )
        val d = weeklyDigest(items, today, zone)
        assertNotNull(d)
        assertTrue(d!!.text, d.text.contains("Rp 400.000"))
        assertTrue(d.text, d.text.contains("turun 20%"))
        assertTrue(d.text, d.text.contains("Makan"))
    }

    @Test
    fun emptyWeekSendsNothing() {
        assertNull(weeklyDigest(listOf(tx(today, 50_000)), today, zone))
    }

    @Test
    fun monthlyRecapMentionsLimit() {
        val first = LocalDate.of(2026, 11, 1)
        val items = listOf(
            tx(LocalDate.of(2026, 10, 5), 5_000_000, TransactionType.INCOME, "Gaji"),
            tx(LocalDate.of(2026, 10, 9), 3_600_000),
        )
        val d = monthlyDigest(items, first, limit = 3_500_000, zone = zone)!!
        assertTrue(d.title, d.title.startsWith("Oktober"))
        assertTrue(d.text, d.text.contains("Melewati batas"))
    }
}
