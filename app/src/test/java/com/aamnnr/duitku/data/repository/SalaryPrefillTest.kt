package com.aamnnr.duitku.data.repository

import com.aamnnr.duitku.domain.PayCycle
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SalaryPrefillTest {
    @Test
    fun cimbNotificationMatchesOctoSavWallet() {
        assertTrue(walletMatchesSource("OctoSav", null, "CIMB"))
        assertTrue(walletMatchesSource("Rekening gaji", "CIMB Niaga", "CIMB"))
        assertFalse(walletMatchesSource("GoPay", null, "CIMB"))
    }

    @Test
    fun salaryDetectedByKeywordOrPaydayWindow() {
        val cycle = PayCycle(5, shiftWeekend = false)
        assertTrue(looksLikeSalary("Dana masuk PAYROLL PT ABC Rp6.000.000", false, LocalDate.of(2026, 11, 20), cycle))
        // Tanpa kata kunci: hanya bila masuk dompet gaji dalam 0–3 hari sejak tanggal gajian.
        assertTrue(looksLikeSalary("Transfer masuk Rp6.000.000", true, LocalDate.of(2026, 11, 6), cycle))
        assertFalse(looksLikeSalary("Transfer masuk Rp6.000.000", true, LocalDate.of(2026, 11, 20), cycle))
        assertFalse(looksLikeSalary("Transfer masuk Rp6.000.000", false, LocalDate.of(2026, 11, 5), cycle))
    }
}
