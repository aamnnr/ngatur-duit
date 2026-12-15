package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SinkingFundTest {
    private val zone = ZoneId.of("Asia/Jakarta")
    private fun ms(d: LocalDate) = d.atStartOfDay(zone).toInstant().toEpochMilli()

    @Test
    fun monthlyNeededSpreadsRemainingOverMonthsLeft() {
        // Pajak motor Rp 1,2 jt jatuh tempo Mei; sekarang Desember → Des..Mei = 6 bulan.
        val st = SinkingFund.status("p", "Pajak motor", 1_200_000, 0, ms(LocalDate.of(2027, 5, 20)), LocalDate.of(2026, 12, 12), zone)
        assertEquals(6, st.monthsLeft)
        assertEquals(200_000, st.monthlyNeeded)
        val half = SinkingFund.status("p", "Pajak motor", 1_200_000, 900_000, ms(LocalDate.of(2027, 5, 20)), LocalDate.of(2026, 12, 12), zone)
        assertEquals(50_000, half.monthlyNeeded)
        assertTrue(SinkingFund.status("p", "x", 1_000, 1_000, null, LocalDate.of(2026, 12, 12), zone).ready)
    }

    @Test
    fun nextYearSkipsPastDates() {
        val next = SinkingFund.nextYear(ms(LocalDate.of(2025, 3, 1)), LocalDate.of(2026, 12, 12), zone)
        assertEquals(LocalDate.of(2027, 3, 1), SinkingFund.dueDate(next, zone))
    }

    @Test
    fun sinkingDepositsCountAsNeedsAndUsageOffsetsExpense() {
        val range = LocalDate.of(2026, 12, 6)..LocalDate.of(2027, 1, 5)
        fun tx(day: Int, amount: Long, type: TransactionType, cat: String) = TransactionItem(
            "$cat$day", type, amount, null, ms(LocalDate.of(2026, 12, day)), cat, cat, null, null, "w", "W", false, null, null,
        )
        val plan = AllocationPlan(50, 30, 20)
        val map = mapOf("pajak" to Bucket.NEEDS)
        val base = listOf(tx(6, 10_000_000, TransactionType.INCOME, "Gaji"))
        // Bulan biasa: sisihkan 200rb → terpakai Kebutuhan 200rb.
        val r1 = computeAllocation(base, range, plan, map, zone = zone, sinkingDeposits = 200_000)
        assertEquals(200_000, r1.buckets[0].used)
        // Bulan jatuh tempo: bayar pajak 1,2 jt dari dana (tarik 1,2 jt) → Kebutuhan tidak jebol.
        val r2 = computeAllocation(base + tx(10, 1_200_000, TransactionType.EXPENSE, "pajak"), range, plan, map, zone = zone, sinkingDeposits = -1_200_000)
        assertEquals(0, r2.buckets[0].used)
    }

    @Test
    fun irregularIncomeNeedsBiggerEmergencyFund() {
        assertEquals(3 to 6, emergencyMultipliers(10_000_000, 1_000_000))
        assertEquals(6 to 12, emergencyMultipliers(6_000_000, 2_000_000)) // 25%
        assertEquals(6 to 12, emergencyMultipliers(0, 3_000_000))
        val (min, ideal) = emergencyTarget(AllocationPlan(50, 30, 20), 6_000_000, 2_000_000)
        assertEquals(18_000_000, min) // jatah kebutuhan 3 jt × 6
        assertEquals(36_000_000, ideal)
    }
}
