package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

class AllocationTest {
    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun calendarCycleIsWholeMonth() {
        val r = PayCycle().periodOf(LocalDate.of(2026, 11, 17))
        assertEquals(LocalDate.of(2026, 11, 1), r.start)
        assertEquals(LocalDate.of(2026, 11, 30), r.endInclusive)
    }

    @Test
    fun paydayCycleStartsOnTheFifth() {
        val c = PayCycle(5, shiftWeekend = false)
        assertEquals(LocalDate.of(2026, 10, 5)..LocalDate.of(2026, 11, 4), c.periodOf(LocalDate.of(2026, 11, 4)))
        assertEquals(LocalDate.of(2026, 11, 5), c.periodOf(LocalDate.of(2026, 11, 5)).start)
    }

    @Test
    fun weekendPaydayMovesToFriday() {
        // 5 Desember 2026 jatuh hari Sabtu → periode Desember dimulai Jumat 4 Desember.
        val c = PayCycle(5, shiftWeekend = true)
        assertEquals(LocalDate.of(2026, 12, 4), c.startOf(YearMonth.of(2026, 12)))
        assertEquals(LocalDate.of(2026, 12, 3), c.periodOf(LocalDate.of(2026, 12, 3)).endInclusive)
        assertEquals(LocalDate.of(2026, 12, 4), c.periodOf(LocalDate.of(2026, 12, 4)).start)
    }

    private fun tx(day: LocalDate, amount: Long, type: TransactionType, cat: String?, catName: String? = cat) = TransactionItem(
        id = "$day-$amount-$cat", type = type, amount = amount, note = null,
        date = day.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        categoryId = cat, categoryName = catName, categoryIcon = null, categoryColor = null,
        walletId = "w", walletName = "Cash", isAdjustment = false, linkedTransferId = null, transferType = null,
    )

    @Test
    fun allocationUsesRecordedSalaryAndMapping() {
        val range = LocalDate.of(2026, 11, 5)..LocalDate.of(2026, 12, 4)
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 10_000_000, TransactionType.INCOME, "gaji", "Gaji"),
            tx(LocalDate.of(2026, 11, 6), 2_000_000, TransactionType.EXPENSE, "makan"),
            tx(LocalDate.of(2026, 11, 7), 500_000, TransactionType.EXPENSE, "hiburan"),
            tx(LocalDate.of(2026, 11, 8), 100_000, TransactionType.EXPENSE, null),
            tx(LocalDate.of(2026, 11, 2), 900_000, TransactionType.EXPENSE, "makan"), // periode sebelumnya
        )
        val map = mapOf("makan" to Bucket.NEEDS, "hiburan" to Bucket.WANTS)
        val r = computeAllocation(items, range, AllocationPlan(), map, goalDeposits = 1_000_000, zone = zone)
        assertTrue(r.salaryRecorded)
        assertEquals(10_000_000, r.salary)
        val (needs, wants, savings) = r.buckets
        assertEquals(5_000_000, needs.allocated)
        assertEquals(2_000_000, needs.used)
        assertEquals(600_000, wants.used) // termasuk 100rb tanpa kategori
        assertEquals(1_000_000, savings.used)
        assertEquals(100_000, r.unmapped)
        assertEquals(listOf("makan" to 2_000_000L), r.breakdown[Bucket.NEEDS])
    }

    @Test
    fun noSalaryYetMeansNoAllowanceButSpendingStillCounted() {
        val range = LocalDate.of(2026, 11, 5)..LocalDate.of(2026, 12, 4)
        val r = computeAllocation(
            listOf(tx(LocalDate.of(2026, 11, 6), 75_000, TransactionType.EXPENSE, "makan")), range, AllocationPlan(),
            mapOf("makan" to Bucket.NEEDS), zone = zone,
        )
        assertEquals(false, r.salaryRecorded)
        assertEquals(0, r.buckets.first().allocated)
        assertEquals(75_000, r.buckets.first().used)
    }

    @Test
    fun bonusIsExtraIncomeNotSalary() {
        val range = LocalDate.of(2026, 11, 5)..LocalDate.of(2026, 12, 4)
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 6_000_000, TransactionType.INCOME, "gaji", "Gaji"),
            tx(LocalDate.of(2026, 11, 9), 1_000_000, TransactionType.INCOME, "bonus", "Bonus"),
        )
        val r = computeAllocation(items, range, AllocationPlan(), emptyMap(), zone = zone)
        assertEquals(6_000_000, r.salary)
        assertEquals(1_000_000, r.extraIncome)
    }

    @Test
    fun sideIncomeJoinsBaseButIsShownSeparately() {
        val range = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 5_000_000, TransactionType.INCOME, "gaji", "Gaji"),
            tx(LocalDate.of(2026, 11, 20), 1_500_000, TransactionType.INCOME, "usaha", "Usaha sampingan"),
            tx(LocalDate.of(2026, 11, 2), 900_000, TransactionType.INCOME, "usaha", "Usaha sampingan"), // periode lalu
        )
        val r = computeAllocation(items, range, AllocationPlan(50, 30, 20), emptyMap(), zone = zone)
        assertEquals(6_500_000, r.base)
        val needs = r.buckets.first { it.bucket == Bucket.NEEDS }
        assertEquals(3_250_000, needs.allocated)
        assertEquals(2_500_000, needs.fromSalary)
        assertEquals(750_000, needs.fromSide)
        assertEquals(6_500_000, allocationBase(items, range, zone))
        assertEquals(5_200_000, effectiveSpendingLimit(AllocationPlan(50, 30, 20), r.base, manualLimit = 0))
    }

    @Test
    fun sideSourcesGroupByCategoryOrNote() {
        val range = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)
        fun income(day: Int, amount: Long, cat: String?, note: String?) =
            tx(LocalDate.of(2026, 11, day), amount, TransactionType.INCOME, cat, cat).copy(note = note, id = "$day-$amount")
        val items = listOf(
            income(10, 500_000, "Jasa", "desain logo"),
            income(15, 500_000, "Jasa", "desain poster"),
            income(12, 300_000, "Lainnya", "jual sepatu"),
            income(13, 100_000, "Lainnya", "Jual sepatu"),
            income(14, 50_000, null, "kembalian"),
            income(7, 5_000_000, "Gaji", null), // gaji tidak masuk rincian
        )
        val src = sideIncomeSources(items, range, zone)
        assertEquals(listOf("Jasa", "Jual sepatu", "Kembalian"), src.map { it.label })
        assertEquals(2, src[0].count)
        assertEquals(400_000, src[1].total)
        assertEquals("Lainnya", src[1].category)
        assertEquals(1_450_000, src.sumOf { it.total })
    }

    @Test
    fun refundReducesUsedAndIsNotIncome() {
        val range = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 5_000_000, TransactionType.INCOME, "gaji", "Gaji"),
            tx(LocalDate.of(2026, 11, 8), 400_000, TransactionType.EXPENSE, "belanja", "Belanja online"),
            tx(LocalDate.of(2026, 11, 9), 150_000, TransactionType.EXPENSE, "makan", "Makan"),
            tx(LocalDate.of(2026, 11, 12), 100_000, TransactionType.INCOME, "lain", "Lainnya")
                .copy(note = "refund belanja online", id = "r1"),
            tx(LocalDate.of(2026, 11, 13), 20_000, TransactionType.INCOME, "cb", "Cashback"),
        )
        val mapping = mapOf("belanja" to Bucket.WANTS, "makan" to Bucket.NEEDS)
        val r = computeAllocation(items, range, AllocationPlan(50, 30, 20), mapping, zone = zone)
        assertEquals(0, r.extraIncome) // refund & cashback bukan pemasukan sampingan
        assertEquals(5_000_000, r.base)
        assertEquals(120_000, r.refunds)
        assertEquals(280_000, r.buckets.first { it.bucket == Bucket.WANTS }.used) // 400rb − 120rb
        assertEquals(150_000, r.buckets.first { it.bucket == Bucket.NEEDS }.used)
        assertEquals(430_000, r.totalExpense)
        assertEquals(4_570_000, r.leftover)
        assertTrue(r.sideSources.isEmpty())
    }

    @Test
    fun overspendEatsSavingsRoom() {
        val range = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)
        val items = listOf(
            tx(LocalDate.of(2026, 11, 5), 5_000_000, TransactionType.INCOME, "gaji", "Gaji"),
            tx(LocalDate.of(2026, 11, 8), 1_800_000, TransactionType.EXPENSE, "hobi", "Hobi"), // jatah keinginan 1,5jt
        )
        val r = computeAllocation(items, range, AllocationPlan(50, 30, 20), mapOf("hobi" to Bucket.WANTS), zone = zone)
        assertEquals(300_000, r.overspend)
        assertEquals(700_000, r.savingsRoom) // 1jt − 300rb
    }

    @Test
    fun sideIncomeAloneStillGivesAllowance() {
        val range = LocalDate.of(2026, 11, 6)..LocalDate.of(2026, 12, 5)
        val items = listOf(tx(LocalDate.of(2026, 11, 20), 1_000_000, TransactionType.INCOME, "jasa", "Jasa"))
        val r = computeAllocation(items, range, AllocationPlan(50, 30, 20), emptyMap(), zone = zone)
        assertEquals(false, r.salaryRecorded)
        assertTrue(r.hasBase)
        assertEquals(300_000, r.buckets.first { it.bucket == Bucket.WANTS }.allocated)
    }

    @Test
    fun spendingLimitUsesNeedsPlusWantsOnlyWhenSalaryRecorded() {
        val plan = AllocationPlan(50, 30, 20)
        assertEquals(4_800_000, effectiveSpendingLimit(plan, 6_000_000, manualLimit = 3_000_000))
        assertEquals(3_000_000, effectiveSpendingLimit(plan, 0, manualLimit = 3_000_000))
        assertEquals(3_000_000, effectiveSpendingLimit(null, 6_000_000, manualLimit = 3_000_000))
    }

    @Test
    fun oldPlanFormatStillDecodes() {
        val p = AllocationPlan.decode("8000000;60;20;20;goal1;4500000")!!
        assertEquals(AllocationPlan(60, 20, 20, "goal1"), p)
    }

    @Test
    fun guessesBucketsFromNames() {
        assertEquals(Bucket.NEEDS, BucketMap.guess("Makan & Minum"))
        assertEquals(Bucket.SAVINGS, BucketMap.guess("Investasi"))
        assertEquals(Bucket.WANTS, BucketMap.guess("Hiburan"))
        assertEquals(mapOf("a" to Bucket.NEEDS, "b" to Bucket.SAVINGS), BucketMap.decode(BucketMap.encode(mapOf("a" to Bucket.NEEDS, "b" to Bucket.SAVINGS))))
    }
}
