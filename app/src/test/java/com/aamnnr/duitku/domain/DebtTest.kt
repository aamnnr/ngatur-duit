package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class DebtTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private val period = LocalDate.of(2026, 12, 6)..LocalDate.of(2027, 1, 5)
    private fun at(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()
    private val motor = Debt("m", "Cicilan motor", DebtKind.INSTALLMENT, total = 12_000_000, paidBefore = 6_000_000, monthly = 1_000_000, dueDay = 10)

    @Test
    fun remainingCountsPaidBeforeAndLinkedPayments() {
        val pays = listOf(DebtPayment("m", "t1", 1_000_000, at(LocalDate.of(2026, 11, 10))))
        val p = debtProgress(motor, pays, period, LocalDate.of(2026, 12, 12), zone)
        assertEquals(7_000_000, p.paid)
        assertEquals(5_000_000, p.remaining)
        assertEquals(5, p.monthsLeft)
        assertEquals(LocalDate.of(2027, 1, 10), p.nextDue)
        assertTrue(p.dueUnpaid) // tgl 10 Des sudah lewat, belum dibayar periode ini
        assertEquals(1_000_000, p.monthlyObligation)
    }

    @Test
    fun paidThisPeriodClearsDueFlag() {
        val pays = listOf(DebtPayment("m", "t2", 1_000_000, at(LocalDate.of(2026, 12, 9))))
        val p = debtProgress(motor, pays, period, LocalDate.of(2026, 12, 12), zone)
        assertFalse(p.dueUnpaid)
        assertEquals(1_000_000, p.paidThisPeriod)
    }

    @Test
    fun settledDebtHasNoObligation() {
        val done = motor.copy(paidBefore = 12_000_000)
        val p = debtProgress(done, emptyList(), period, LocalDate.of(2026, 12, 12), zone)
        assertTrue(p.settled)
        assertNull(p.nextDue)
        assertEquals(0, p.monthlyObligation)
    }

    @Test
    fun dsrLevels() {
        val p = debtProgress(motor, emptyList(), period, LocalDate.of(2026, 12, 12), zone)
        assertEquals(20, debtSummary(listOf(p), 5_000_000).dsrPercent)
        assertEquals("Aman", debtSummary(listOf(p), 5_000_000).level)
        assertEquals("Di batas", debtSummary(listOf(p), 3_000_000).level) // 33%
        assertTrue(debtSummary(listOf(p), 2_000_000).overLimit) // 50%
        assertNull(debtSummary(listOf(p), 0).dsrPercent)
    }

    @Test
    fun dueDayClampsToMonthEnd() {
        assertEquals(LocalDate.of(2027, 2, 28), nextDueDate(31, LocalDate.of(2027, 2, 1)))
        assertEquals(LocalDate.of(2027, 3, 31), nextDueDate(31, LocalDate.of(2027, 3, 1)))
    }
}
