package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CycleFeeTransferTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    private fun tx(
        id: String, day: LocalDate, amount: Long, type: TransactionType, cat: String? = null,
        wallet: String = "w", link: String? = null, dir: TransferType? = null,
    ) = TransactionItem(
        id = id, type = type, amount = amount, note = null,
        date = day.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        categoryId = cat, categoryName = cat, categoryIcon = null, categoryColor = null,
        walletId = wallet, walletName = wallet, isAdjustment = false, linkedTransferId = link, transferType = dir,
    )

    @Test
    fun periodStartsDayAfterPayday() {
        val c = PayCycle(5, shiftWeekend = false, startNextDay = true)
        assertEquals(LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5), c.periodOf(LocalDate.of(2026, 11, 20)))
        assertEquals(LocalDate.of(2026, 11, 5), c.paydayOf(java.time.YearMonth.of(2026, 11)))
    }

    @Test
    fun salaryPaidOnThe5thFundsThePeriodStartingThe6th() {
        val c = PayCycle(5, shiftWeekend = false, startNextDay = true)
        val nov = c.periodOf(LocalDate.of(2026, 11, 20))
        val items = listOf(
            tx("nov", LocalDate.of(2026, 11, 5), 6_000_000, TransactionType.INCOME, "Gaji"),
            tx("dec", LocalDate.of(2026, 12, 5), 6_100_000, TransactionType.INCOME, "Gaji"), // milik periode berikutnya
        )
        assertEquals(6_000_000, salaryIn(items, nov, zone))
        assertEquals(6_100_000, salaryIn(items, c.periodOf(LocalDate.of(2026, 12, 20)), zone))
    }

    @Test
    fun adminFeeDueDatesRespectStartAndShortMonths() {
        val fee = AdminFee(6_500, day = 31, since = LocalDate.of(2026, 11, 10))
        // Bulan lalu (31 Okt) sebelum mulai berlaku → tidak dicatat; 30 Nov (hari terakhir) jatuh tempo.
        assertEquals(listOf(LocalDate.of(2026, 11, 30)), fee.dueDates(LocalDate.of(2026, 12, 1)).filter { it.monthValue == 11 })
        assertTrue(fee.dueDates(LocalDate.of(2026, 11, 20)).isEmpty())
        val all = AdminFee.decodeAll(AdminFee.encodeAll(mapOf("octo" to fee)))
        assertEquals(fee, all["octo"])
    }

    @Test
    fun transferPairBecomesOneRowButPeersStayPerWallet() {
        val d = LocalDate.of(2026, 11, 7)
        val out = tx("out", d, 200_000, TransactionType.EXPENSE, wallet = "GoPay", link = "L", dir = TransferType.OUT)
        val inn = tx("in", d, 200_000, TransactionType.INCOME, wallet = "OctoSav", link = "L", dir = TransferType.IN)
        val food = tx("food", d, 25_000, TransactionType.EXPENSE, "Makan")
        val merged = mergeTransfers(listOf(inn, out, food))
        assertEquals(listOf("out" to "OctoSav", "food" to null), merged.map { it.first.id to it.second })
        val peers = transferPeers(listOf(out, inn))
        assertEquals("OctoSav", peers["out"])
        assertEquals("GoPay", peers["in"])
    }
}
