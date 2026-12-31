package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ClaimTest {
    private val today = LocalDate.of(2026, 12, 31)
    private fun claim(id: String, kind: ClaimKind, initial: Long = 0, due: LocalDate? = null) = Claim(id, kind, "Budi", null, initial, due)
    private fun move(id: String, type: TransactionType, amount: Long) = ClaimMove(id, "$id$type$amount", type, amount, 0, "BCA")

    @Test
    fun `piutang bertambah saat uang keluar dan berkurang saat dibayar`() {
        val s = claimSummary(
            listOf(claim("p", ClaimKind.RECEIVABLE, 100_000, today.minusDays(1))),
            listOf(move("p", TransactionType.EXPENSE, 500_000), move("p", TransactionType.INCOME, 200_000)), today,
        )
        assertEquals(400_000, s.receivable)
        assertEquals(0, s.held)
        assertTrue(s.items.single().overdue)
    }

    @Test
    fun `titipan kebalikannya, dan yang lunas tidak dianggap lewat tempo`() {
        val s = claimSummary(
            listOf(claim("t", ClaimKind.HELD, due = today.minusDays(3))),
            listOf(move("t", TransactionType.INCOME, 300_000), move("t", TransactionType.EXPENSE, 300_000)), today,
        )
        assertEquals(0, s.held)
        assertTrue(s.items.single().settled)
        assertFalse(s.items.single().overdue)
    }

    @Test
    fun `catatan tanpa transaksi tersisa tidak ditampilkan`() {
        assertTrue(claimSummary(listOf(claim("x", ClaimKind.HELD)), emptyList(), today).items.isEmpty())
    }

    @Test
    fun `meminjamkan uang tidak mengubah kekayaan bersih, titipan tidak menambahnya`() {
        val wallets = listOf(WalletWithBalance("w", "BCA", "bank", null, true, 1_300_000))
        val claims = claimSummary(listOf(claim("p", ClaimKind.RECEIVABLE, 200_000), claim("t", ClaimKind.HELD, 300_000)), emptyList(), today)
        val nw = netWorth(wallets, emptySet(), emptySet(), 0, claims)
        assertEquals(1_200_000, nw.net)
        assertEquals(1_000_000, nw.liquid)
    }
}
