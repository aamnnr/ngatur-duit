package com.aamnnr.duitku.domain

import java.time.LocalDate

/** Uang antar-orang: [RECEIVABLE] = uangmu di orang lain, [HELD] = uang orang lain di dompetmu. */
enum class ClaimKind(val label: String) {
    RECEIVABLE("Piutang"),
    HELD("Titipan");

    /** Arah transaksi yang menambah: meminjamkan = uang keluar, dititipi = uang masuk. */
    val adds: TransactionType get() = if (this == RECEIVABLE) TransactionType.EXPENSE else TransactionType.INCOME

    /** Arah transaksi yang mengurangi: dibayar kembali = uang masuk, dikembalikan = uang keluar. */
    val returns: TransactionType get() = if (this == RECEIVABLE) TransactionType.INCOME else TransactionType.EXPENSE

    companion object {
        fun of(name: String?): ClaimKind = entries.firstOrNull { it.name == name } ?: RECEIVABLE
    }
}

/** [initialAmount] = nominal yang sudah ada sebelum dicatat (tidak mengubah saldo dompet). */
data class Claim(
    val id: String,
    val kind: ClaimKind,
    val person: String,
    val note: String?,
    val initialAmount: Long,
    val dueDate: LocalDate?,
)

/** Uang yang benar-benar berpindah: transaksi yang bukan pemasukan/pengeluaran, ditautkan ke satu catatan. */
data class ClaimMove(val claimId: String, val transactionId: String, val type: TransactionType, val amount: Long, val date: Long, val walletName: String?)

data class ClaimProgress(val claim: Claim, val total: Long, val returned: Long, val moves: List<ClaimMove>, val overdue: Boolean) {
    val remaining: Long get() = (total - returned).coerceAtLeast(0)
    val settled: Boolean get() = remaining <= 0
    val progress: Float get() = if (total <= 0) 1f else (returned.toFloat() / total).coerceIn(0f, 1f)
}

data class ClaimSummary(val items: List<ClaimProgress> = emptyList()) {
    /** Uangmu yang masih di orang lain. */
    val receivable: Long get() = items.filter { it.claim.kind == ClaimKind.RECEIVABLE }.sumOf { it.remaining }

    /** Uang orang lain yang masih ada di dompetmu. */
    val held: Long get() = items.filter { it.claim.kind == ClaimKind.HELD }.sumOf { it.remaining }
}

fun claimSummary(claims: List<Claim>, moves: List<ClaimMove>, today: LocalDate): ClaimSummary {
    val byClaim = moves.groupBy { it.claimId }
    return ClaimSummary(
        claims.map { c ->
            val mine = byClaim[c.id].orEmpty()
            val total = c.initialAmount + mine.filter { it.type == c.kind.adds }.sumOf { it.amount }
            val returned = mine.filter { it.type == c.kind.returns }.sumOf { it.amount }
            ClaimProgress(c, total, returned, mine.sortedByDescending { it.date }, overdue = total > returned && c.dueDate != null && c.dueDate < today)
        }
            // Semua transaksinya dihapus: tidak ada lagi yang dicatat (muncul lagi bila penghapusan diurungkan).
            .filter { it.total > 0 || it.returned > 0 }
            .sortedWith(compareBy<ClaimProgress> { it.settled }.thenByDescending { it.overdue }.thenBy { it.claim.dueDate ?: LocalDate.MAX }.thenByDescending { it.remaining }),
    )
}
