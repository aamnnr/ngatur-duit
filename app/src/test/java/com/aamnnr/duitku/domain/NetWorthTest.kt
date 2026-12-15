package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.YearMonth

class NetWorthTest {
    private fun w(id: String, balance: Long) = WalletWithBalance(id, id, "wallet", null, false, balance)

    @Test
    fun splitsEverydaySavingsInvestments() {
        val wallets = listOf(w("gopay", 500_000), w("bca", 4_500_000), w("tabungan", 10_000_000), w("reksadana", 5_000_000))
        val nw = netWorth(wallets, savingsWallets = setOf("tabungan", "reksadana"), investmentWallets = setOf("reksadana"), debtRemaining = 8_000_000)
        assertEquals(5_000_000, nw.everyday)
        assertEquals(10_000_000, nw.savings) // investasi tidak ikut tabungan meski ditandai tabungan
        assertEquals(5_000_000, nw.investments)
        assertEquals(20_000_000, nw.assets)
        assertEquals(15_000_000, nw.liquid)
        assertEquals(12_000_000, nw.net)
        assertEquals(40, nw.debtToAssetPercent)
        assertEquals("Sehat", nw.level)
    }

    @Test
    fun debtAboveAssetsIsNegative() {
        val nw = netWorth(listOf(w("bca", 2_000_000)), emptySet(), emptySet(), 5_000_000)
        assertEquals(-3_000_000, nw.net)
        assertEquals("Utang melebihi aset", nw.level)
    }

    @Test
    fun historyRoundTripAndChange() {
        val h = NetWorthHistory.record(NetWorthHistory.record(emptyMap(), YearMonth.of(2026, 11), 10_000_000), YearMonth.of(2026, 12), 11_000_000)
        val decoded = NetWorthHistory.decode(NetWorthHistory.encode(h))
        assertEquals(h, decoded)
        assertEquals(1_500_000L, NetWorthHistory.change(decoded, YearMonth.of(2026, 12), 11_500_000))
        assertNull(NetWorthHistory.change(decoded, YearMonth.of(2026, 11), 9_000_000))
        assertEquals(emptyMap<YearMonth, Long>(), NetWorthHistory.decode("rusak;;x=y"))
    }

    @Test
    fun keepsOnly24Months() {
        var h = emptyMap<YearMonth, Long>()
        repeat(30) { h = NetWorthHistory.record(h, YearMonth.of(2025, 1).plusMonths(it.toLong()), it.toLong()) }
        val kept = NetWorthHistory.decode(NetWorthHistory.encode(h))
        assertEquals(24, kept.size)
        assertEquals(YearMonth.of(2025, 7), kept.keys.min())
    }
}
