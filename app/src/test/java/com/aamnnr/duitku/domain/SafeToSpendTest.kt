package com.aamnnr.duitku.domain

import com.aamnnr.duitku.data.local.BudgetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class SafeToSpendTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val start = LocalDate.of(2026, 12, 1)
    private val end = LocalDate.of(2026, 12, 25)

    private fun bill(cat: String, amount: Long, due: LocalDate, overdue: Boolean = false) =
        RecurringBill(cat, cat, cat, null, amount, due.dayOfMonth, due, 3, overdue)

    private fun budget(id: String, cats: String, amount: Long, spent: Long, period: String = "MONTHLY", until: LocalDate = end) =
        BudgetProgress(BudgetEntity(id, "p", id, cats, amount, period, 0), spent, start, until)

    private fun safe(
        balance: Long = 2_000_000, held: Long = 0, bills: List<RecurringBill> = emptyList(), debts: List<DebtProgress> = emptyList(),
        budgets: List<BudgetProgress> = emptyList(), limitLeft: Long? = null,
    ) = safeToSpend(balance, held, bills, debts, budgets, 0, 0, limitLeft, today, end)

    @Test
    fun `titipan dan tagihan sebelum akhir periode dikurangkan`() {
        val s = safe(held = 300_000, bills = listOf(bill("listrik", 200_000, today.plusDays(3)), bill("wifi", 400_000, end.plusDays(1))))
        assertEquals(1_500_000, s.free)
        assertEquals(10, s.daysLeft)
        assertEquals(150_000, s.perDay)
    }

    @Test
    fun `tagihan yang terlambat tetap dihitung`() {
        assertEquals(1_800_000, safe(bills = listOf(bill("listrik", 200_000, end.plusDays(10), overdue = true))).free)
    }

    @Test
    fun `tagihan di dalam anggaran tidak dikurangkan dua kali`() {
        val s = safe(bills = listOf(bill("tagihan", 200_000, today)), budgets = listOf(budget("b", "tagihan", 500_000, 0)))
        assertEquals(1_500_000, s.free)
    }

    @Test
    fun `anggaran semua pengeluaran dan kategori yang sama tidak disisihkan lagi`() {
        val s = safe(budgets = listOf(budget("a", "makan", 500_000, 100_000), budget("b", "makan", 900_000, 0), budget("all", "", 5_000_000, 0)))
        assertEquals(1_600_000, s.free)
    }

    @Test
    fun `anggaran mingguan memperhitungkan minggu berikutnya`() {
        val s = safe(budgets = listOf(budget("a", "makan", 70_000, 70_000, "WEEKLY", until = end.minusDays(7))))
        assertEquals(1_930_000, s.free)
    }

    @Test
    fun `cicilan yang belum dibayar di periode ini disisihkan`() {
        val debt = Debt("d", "Motor", DebtKind.INSTALLMENT, 10_000_000, monthly = 800_000, dueDay = 20)
        val p = debtProgress(debt, listOf(DebtPayment("d", "t", 300_000, today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli())), start..end, today)
        assertEquals(500_000, p.dueThisPeriod)
        assertEquals(1_500_000, safe(debts = listOf(p)).free)
    }

    @Test
    fun `jawaban boleh beli`() {
        val s = safe(held = 500_000, budgets = listOf(budget("makan", "makan", 500_000, 0))) // bebas 1 jt, milik sendiri 1,5 jt
        assertEquals(Verdict.YES, checkPurchase(s, 400_000).verdict)
        assertEquals(60_000, checkPurchase(s, 400_000).perDayAfter)
        assertEquals(Verdict.THINK, checkPurchase(s, 600_000).verdict)
        assertEquals(Verdict.WAIT, checkPurchase(s, 1_200_000).verdict)
        assertEquals(Verdict.SHORT, checkPurchase(s, 1_600_000).verdict)
        // Memakai jatah kategori tidak mengurangi Sisa Aman.
        assertEquals(100_000, checkPurchase(s, 400_000, "makan").perDayAfter)
        assertEquals(Verdict.YES, checkPurchase(s, 900_000, "makan").verdict)
    }

    @Test
    fun `batas belanja terlewati membuat jawabannya pikir lagi`() {
        assertEquals(Verdict.THINK, checkPurchase(safe(limitLeft = 50_000), 100_000).verdict)
    }

    @Test
    fun `sisa aman negatif tetap jujur`() {
        val s = safe(balance = 100_000, bills = listOf(bill("kos", 900_000, today)))
        assertEquals(-800_000, s.free)
        assertEquals(0, s.perDay)
        assertTrue(checkPurchase(s, 50_000).verdict == Verdict.WAIT)
    }
}
