package com.aamnnr.duitku.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Kelompok alokasi gaji. */
enum class Bucket(val label: String, val short: String, val code: Char) {
    NEEDS("Kebutuhan", "Kebutuhan", 'N'),
    WANTS("Keinginan", "Keinginan", 'W'),
    SAVINGS("Dana darurat & tabungan", "Tabungan", 'S');

    companion object {
        fun of(code: Char): Bucket? = entries.firstOrNull { it.code == code }
    }
}

/**
 * Rencana alokasi: persentase tiap kelompok (jumlahnya 100) dari dasar pembagian periode berjalan
 * (gaji bersih + pemasukan sampingan yang sudah masuk, lihat [computeAllocation]).
 * [emergencyGoalId] = target tabungan yang dipakai sebagai dana darurat (opsional).
 */
data class AllocationPlan(
    val needs: Int = 50,
    val wants: Int = 30,
    val savings: Int = 20,
    val emergencyGoalId: String? = null,
) {
    fun percent(b: Bucket) = when (b) {
        Bucket.NEEDS -> needs
        Bucket.WANTS -> wants
        Bucket.SAVINGS -> savings
    }

    /** Jatah tiap kelompok dari gaji [salary]. */
    fun allocate(salary: Long): Map<Bucket, Long> = Bucket.entries.associateWith { salary * percent(it) / 100 }

    /** Batas belanja periode = jatah kebutuhan + keinginan. */
    fun spendingLimit(salary: Long): Long = salary * (needs + wants) / 100

    // Kolom pertama dulu berisi gaji acuan; kini tidak dipakai tapi formatnya dipertahankan agar data lama terbaca.
    fun encode(): String = listOf(0, needs, wants, savings, emergencyGoalId.orEmpty()).joinToString(";")

    companion object {
        fun decode(s: String?): AllocationPlan? {
            val p = s?.split(";") ?: return null
            if (p.size < 4) return null
            return AllocationPlan(
                needs = p[1].toIntOrNull() ?: 50,
                wants = p[2].toIntOrNull() ?: 30,
                savings = p[3].toIntOrNull() ?: 20,
                emergencyGoalId = p.getOrNull(4)?.takeIf { it.isNotBlank() },
            )
        }
    }
}

/** Preset yang ditawarkan saat mengatur alokasi. */
val allocationPresets = listOf(
    Triple("50/30/20", "Seimbang (klasik)", Triple(50, 30, 20)),
    Triple("60/20/20", "Kebutuhan pokok tinggi", Triple(60, 20, 20)),
    Triple("40/30/30", "Agresif menabung", Triple(40, 30, 30)),
    Triple("70/10/20", "Sedang berhemat ketat", Triple(70, 10, 20)),
)

/** Pemetaan kategori pengeluaran → kelompok, disimpan sebagai "id:N,id:W". */
object BucketMap {
    fun decode(s: String?): Map<String, Bucket> = s.orEmpty().split(",").mapNotNull { e ->
        val i = e.lastIndexOf(':')
        if (i <= 0 || i == e.length - 1) null else Bucket.of(e[i + 1])?.let { e.substring(0, i) to it }
    }.toMap()

    fun encode(map: Map<String, Bucket>): String = map.entries.joinToString(",") { "${it.key}:${it.value.code}" }

    /** Tebakan awal dari nama kategori; pengguna bisa mengubahnya di layar Kategori. */
    fun guess(name: String): Bucket {
        val n = name.lowercase()
        val savings = listOf("invest", "tabung", "saham", "reksa", "emas", "darurat", "deposito", "crypto", "kripto")
        val needs = listOf(
            "makan", "minum", "transport", "bensin", "bbm", "tagihan", "listrik", "air", "internet", "pulsa", "kesehatan",
            "obat", "pendidikan", "sekolah", "kos", "sewa", "rumah", "cicilan", "asuransi", "belanja harian", "sembako",
            "keluarga", "anak", "pajak", "zakat", "sedekah", "donasi", "utang", "hutang", "gaji karyawan", "bahan baku", "operasional",
        )
        return when {
            savings.any { it in n } -> Bucket.SAVINGS
            needs.any { it in n } -> Bucket.NEEDS
            else -> Bucket.WANTS
        }
    }

    /** Kelompok efektif tiap kategori (id, nama): pilihan pengguna, sisanya tebakan dari nama. */
    fun effective(categories: List<Pair<String, String>>, stored: Map<String, Bucket>): Map<String, Bucket> =
        categories.associate { (id, name) -> id to (stored[id] ?: guess(name)) }
}

/** [allocated] = jatah total; [fromSalary] = bagian jatah yang berasal dari gaji (sisanya dari sampingan). */
data class BucketProgress(val bucket: Bucket, val allocated: Long, val used: Long, val fromSalary: Long = allocated) {
    val fromSide: Long get() = allocated - fromSalary
    val remaining: Long get() = allocated - used
    val ratio: Float get() = if (allocated > 0) used.toFloat() / allocated else 0f
}

data class AllocationResult(
    /** Gaji bersih yang tercatat di periode ini (0 = belum dicatat). */
    val salary: Long,
    /** Pemasukan sampingan di periode ini (usaha, jasa, bonus, THR, bunga) — ikut dasar pembagian, ditampilkan terpisah. */
    val extraIncome: Long,
    val buckets: List<BucketProgress>,
    /** Rincian terpakai per kelompok: nama kategori → nominal, terbesar dulu. */
    val breakdown: Map<Bucket, List<Pair<String, Long>>>,
    /** Pengeluaran tanpa kategori, dihitung ke Keinginan. */
    val unmapped: Long,
    /** Rincian pemasukan sampingan per sumber, terbesar dulu. */
    val sideSources: List<IncomeSource> = emptyList(),
    /** Refund/cashback/pengembalian dana: tidak menambah dasar pembagian, mengurangi "terpakai". */
    val refunds: Long = 0,
    /** Total pengeluaran periode ini (setelah dikurangi refund). */
    val totalExpense: Long = 0,
) {
    /** Sisa uang periode ini = dasar pembagian − pengeluaran (bisa negatif). */
    val leftover: Long get() = base - totalExpense

    /** Kelebihan belanja kebutuhan + keinginan di atas jatahnya. */
    val overspend: Long get() = buckets.filter { it.bucket != Bucket.SAVINGS }.sumOf { (it.used - it.allocated).coerceAtLeast(0) }

    /** Ruang tabungan setelah dikurangi kelebihan belanja (jatah tabungan − overspend). */
    val savingsRoom: Long get() = (buckets.first { it.bucket == Bucket.SAVINGS }.allocated - overspend)

    val salaryRecorded: Boolean get() = salary > 0
    /** Dasar pembagian = gaji + sampingan. */
    val base: Long get() = salary + extraIncome
    /** Jatah bisa dihitung (sudah ada gaji atau pemasukan sampingan). */
    val hasBase: Boolean get() = base > 0
}

/**
 * Hitung alokasi untuk satu periode gaji.
 * - Dasar = gaji bersih periode ini (lihat [salaryIn]; boleh dicatat s.d. 3 hari sebelum periode)
 *   + pemasukan sampingan yang sudah masuk di periode ini ([extraIncomeIn]), dibagi dengan persentase yang sama.
 *   Sampingan hanya menambah jatah setelah benar-benar dicatat, jadi bulan sepi kembali ke jatah dari gaji.
 * - Kebutuhan/Keinginan/Tabungan terpakai = pengeluaran kategori yang masuk kelompok itu.
 * - Tabungan juga bertambah dari setoran target tabungan ([goalDeposits]) dan transfer ke dompet
 *   tabungan ([savingsTransfers]); keduanya bukan pengeluaran tapi memang "menyisihkan".
 * - Pengeluaran tanpa kategori dihitung ke Keinginan, supaya tidak ada yang lolos dari hitungan.
 */
fun computeAllocation(
    items: List<TransactionItem>,
    range: ClosedRange<LocalDate>,
    plan: AllocationPlan,
    mapping: Map<String, Bucket>,
    goalDeposits: Long = 0,
    savingsTransfers: Long = 0,
    zone: ZoneId = ZoneId.systemDefault(),
    /** Setoran bersih ke dana cadangan tahunan (setor − pakai) periode ini; dihitung ke Kebutuhan. */
    sinkingDeposits: Long = 0,
): AllocationResult {
    val inRange = items.filter { it.isCashflow && Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() in range }
    val salary = salaryIn(items, range, zone)
    val extra = extraIncomeIn(items, range, zone)
    val used = mutableMapOf(Bucket.NEEDS to 0L, Bucket.WANTS to 0L, Bucket.SAVINGS to goalDeposits + savingsTransfers)
    val perCategory = mutableMapOf<Bucket, MutableMap<String, Long>>()
    var unmapped = 0L
    val expenses = inRange.filter { it.type == TransactionType.EXPENSE }
    expenses.forEach { t ->
        val b = t.categoryId?.let { mapping[it] }
        if (b == null) unmapped += t.amount
        val target = b ?: Bucket.WANTS
        used[target] = used.getValue(target) + t.amount
        val name = t.categoryName ?: "Tanpa kategori"
        perCategory.getOrPut(target) { mutableMapOf() }.merge(name, t.amount, Long::plus)
    }
    // Refund mengurangi kelompok belanja asalnya: kategori pengeluaran yang namanya disebut di catatan, selain itu Keinginan.
    val refundItems = inRange.filter { it.type == TransactionType.INCOME && isRefund(it) }
    refundItems.forEach { r ->
        val text = "${r.note.orEmpty()} ${r.categoryName.orEmpty()}".lowercase()
        val source = expenses.firstOrNull { e -> e.categoryName?.lowercase()?.let { it.length >= 3 && it in text } == true }
        val target = source?.categoryId?.let { mapping[it] } ?: Bucket.WANTS
        val reduce = r.amount.coerceAtMost(used.getValue(target))
        used[target] = used.getValue(target) - reduce
        perCategory.getOrPut(target) { mutableMapOf() }.merge("Refund/cashback", -r.amount, Long::plus)
    }
    val refunds = refundItems.sumOf { it.amount }
    // Dana cadangan: setoran menambah terpakai Kebutuhan; saat dana dipakai, penarikannya mengimbangi
    // pengeluaran tahunan itu sehingga periode tersebut tidak jebol.
    if (sinkingDeposits != 0L) {
        used[Bucket.NEEDS] = (used.getValue(Bucket.NEEDS) + sinkingDeposits).coerceAtLeast(0)
        perCategory.getOrPut(Bucket.NEEDS) { mutableMapOf() }.merge("Dana cadangan", sinkingDeposits, Long::plus)
    }
    val allocation = plan.allocate(salary + extra)
    val fromSalary = plan.allocate(salary)
    return AllocationResult(
        salary = salary,
        extraIncome = extra,
        buckets = Bucket.entries.map { BucketProgress(it, allocation.getValue(it), used.getValue(it), fromSalary.getValue(it)) },
        breakdown = perCategory.mapValues { (_, m) -> m.entries.sortedByDescending { it.value }.map { it.key to it.value } },
        unmapped = unmapped,
        sideSources = sideIncomeSources(items, range, zone),
        refunds = refunds,
        totalExpense = (expenses.sumOf { it.amount } - refunds).coerceAtLeast(0),
    )
}

private val refundWords = listOf("refund", "cashback", "cash back", "pengembalian", "dikembalikan", "reimburse", "reimbursement", "kembali dana")

/** Pemasukan yang sebenarnya pengembalian belanja (refund, cashback, reimburse), dari nama kategori atau catatan. */
fun isRefund(t: TransactionItem): Boolean {
    if (t.type != TransactionType.INCOME) return false
    val text = "${t.categoryName.orEmpty()} ${t.note.orEmpty()}".lowercase()
    return refundWords.any { it in text }
}

/**
 * Uang yang dipindah dari dompet biasa ke dompet tabungan/investasi (dikurangi yang ditarik kembali) dalam [range].
 * Transfer antar-dompet tabungan tidak dihitung.
 */
fun savingsTransfers(
    items: List<TransactionItem>,
    range: ClosedRange<LocalDate>,
    savingsWallets: Set<String>,
    zone: ZoneId = ZoneId.systemDefault(),
): Long {
    if (savingsWallets.isEmpty()) return 0
    val byLink = items.filter { it.isTransfer && it.linkedTransferId != null }.groupBy { it.linkedTransferId }
    return byLink.values.sumOf { pair ->
        val incoming = pair.firstOrNull { it.transferType == TransferType.IN } ?: return@sumOf 0L
        val outgoing = pair.firstOrNull { it.transferType == TransferType.OUT } ?: return@sumOf 0L
        if (Instant.ofEpochMilli(incoming.date).atZone(zone).toLocalDate() !in range) return@sumOf 0L
        val toSavings = incoming.walletId in savingsWallets
        val fromSavings = outgoing.walletId in savingsWallets
        when {
            toSavings && !fromSavings -> incoming.amount
            fromSavings && !toSavings -> -incoming.amount
            else -> 0L
        }
    }
}

/**
 * Gaji tercatat hingga sekian hari sebelum periode dimulai tetap milik periode baru:
 * mis. periode 6–5, gaji cair tanggal 5 (atau maju ke Jumat) membiayai periode yang dimulai tanggal 6.
 */
const val SALARY_GRACE_DAYS = 3L

/** Rentang tanggal pencatatan gaji yang dihitung untuk periode [range]. */
fun salaryWindow(range: ClosedRange<LocalDate>): ClosedRange<LocalDate> =
    range.start.minusDays(SALARY_GRACE_DAYS)..range.endInclusive.minusDays(SALARY_GRACE_DAYS)

/** Gaji bersih untuk periode [range] (pemasukan berkategori gaji di [salaryWindow]). */
fun salaryIn(items: List<TransactionItem>, range: ClosedRange<LocalDate>, zone: ZoneId = ZoneId.systemDefault()): Long {
    val window = salaryWindow(range)
    return items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && isRoutineIncome(it.categoryName) &&
            Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() in window
    }.sumOf { it.amount }
}

/** Pemasukan sampingan (semua pemasukan selain gaji dan refund: usaha, jasa, bonus, THR, bunga) yang masuk di [range]. */
fun extraIncomeIn(items: List<TransactionItem>, range: ClosedRange<LocalDate>, zone: ZoneId = ZoneId.systemDefault()): Long =
    items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && !isRoutineIncome(it.categoryName) && !isRefund(it) &&
            Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() in range
    }.sumOf { it.amount }

/**
 * Satu sumber pemasukan sampingan. [label] = nama kategori, atau catatan transaksi bila kategorinya umum
 * ("Lainnya", tanpa kategori). [category] = nama kategori asli (dipakai ringkasan AI, tanpa isi catatan).
 */
data class IncomeSource(val label: String, val category: String, val total: Long, val count: Int)

private val genericIncomeCategories = listOf("lain", "pemasukan", "other", "misc")

private fun isGenericCategory(name: String?): Boolean {
    val n = name?.trim()?.lowercase() ?: return true
    return n.isEmpty() || genericIncomeCategories.any { n == it || n.startsWith("$it ") || n.endsWith(" $it") || n == "${it}nya" }
}

/** Rincian pemasukan sampingan di [range]: per kategori, atau per catatan untuk kategori umum. */
fun sideIncomeSources(items: List<TransactionItem>, range: ClosedRange<LocalDate>, zone: ZoneId = ZoneId.systemDefault()): List<IncomeSource> =
    items.filter {
        it.isCashflow && it.type == TransactionType.INCOME && !isRoutineIncome(it.categoryName) && !isRefund(it) &&
            Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() in range
    }.groupBy { t ->
        val category = t.categoryName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Tanpa kategori"
        val note = t.note?.trim()?.takeIf { it.isNotEmpty() }
        val label = if (isGenericCategory(t.categoryName) && note != null) note.replaceFirstChar { it.uppercase() } else category
        label.lowercase() to category
    }.map { (key, list) ->
        val label = list.first().let { t ->
            val note = t.note?.trim()?.takeIf { it.isNotEmpty() }
            if (isGenericCategory(t.categoryName) && note != null) note.replaceFirstChar { it.uppercase() } else key.second
        }
        IncomeSource(label, key.second, list.sumOf { it.amount }, list.size)
    }.sortedByDescending { it.total }

/** Dasar pembagian periode [range] = gaji + pemasukan sampingan. */
fun allocationBase(items: List<TransactionItem>, range: ClosedRange<LocalDate>, zone: ZoneId = ZoneId.systemDefault()): Long =
    salaryIn(items, range, zone) + extraIncomeIn(items, range, zone)

/**
 * Batas belanja periode: bila alokasi aktif dan sudah ada dasar pembagian (gaji/sampingan) = jatah kebutuhan + keinginan,
 * selain itu batas bulanan manual dari pengaturan.
 */
fun effectiveSpendingLimit(plan: AllocationPlan?, base: Long, manualLimit: Long): Long =
    if (plan != null && base > 0) plan.spendingLimit(base) else manualLimit

/** Pemasukan berkategori gaji (gaji, salary, upah, honor). Bonus/THR sengaja tidak termasuk. */
fun isRoutineIncome(categoryName: String?): Boolean {
    val n = categoryName?.lowercase() ?: return false
    if (listOf("bonus", "thr", "hadiah", "jual", "investasi", "dividen", "bunga").any { it in n }) return false
    return listOf("gaji", "salary", "upah", "honor").any { it in n }
}

/**
 * Kelipatan dana darurat (minimal, ideal) dikali jatah kebutuhan. Penghasilan tetap: 3–6×.
 * Bila pemasukan sampingan (tidak menentu) ≥ 25% dari total, anjurannya 6–12×.
 */
fun emergencyMultipliers(salary: Long, sideIncome: Long): Pair<Int, Int> {
    val total = salary + sideIncome
    return if (total > 0 && sideIncome * 100 / total >= 25) 6 to 12 else 3 to 6
}

/** Target dana darurat yang disarankan: kelipatan jatah kebutuhan (lihat [emergencyMultipliers]). */
fun emergencyTarget(plan: AllocationPlan, salary: Long, sideIncome: Long = 0): Pair<Long, Long> {
    val needs = plan.allocate(if (salary > 0) salary else sideIncome).getValue(Bucket.NEEDS)
    val (min, ideal) = emergencyMultipliers(salary, sideIncome)
    return needs * min to needs * ideal
}
