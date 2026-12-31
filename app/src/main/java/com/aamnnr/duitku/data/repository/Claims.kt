package com.aamnnr.duitku.data.repository

import androidx.room.withTransaction
import com.aamnnr.duitku.data.local.AppDatabase
import com.aamnnr.duitku.data.local.ClaimEntity
import com.aamnnr.duitku.data.local.TransactionEntity
import com.aamnnr.duitku.domain.ClaimKind
import com.aamnnr.duitku.domain.ClaimSummary
import com.aamnnr.duitku.domain.claimSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID

/**
 * Piutang dan titipan. Uangnya mengubah saldo dompet lewat transaksi bertanda isAdjustment,
 * jadi tidak pernah terhitung sebagai pemasukan atau pengeluaran.
 */
class ClaimRepository(private val db: AppDatabase) {
    private val dao = db.claimDao()

    fun observeSummary(profileId: String): Flow<ClaimSummary> =
        combine(dao.observeClaims(profileId).map { l -> l.map { it.toDomain() } }, dao.observeMoves(profileId)) { claims, moves ->
            claimSummary(claims, moves, LocalDate.now())
        }

    /** [walletId] null = uangnya sudah berpindah sebelum dicatat, saldo dompet tidak diubah. */
    suspend fun create(profileId: String, kind: ClaimKind, person: String, note: String?, dueDate: LocalDate?, amount: Long, walletId: String?) =
        db.withTransaction {
            val now = System.currentTimeMillis()
            val claim = ClaimEntity(
                id = UUID.randomUUID().toString(), profileId = profileId, kind = kind.name, person = person.trim(),
                note = note?.trim()?.takeIf { it.isNotEmpty() }, initialAmount = if (walletId == null) amount else 0,
                dueDate = dueDate?.toString(), createdAt = now, updatedAt = now,
            )
            dao.upsert(claim)
            if (walletId != null) insertMove(claim, walletId, amount, adds = true)
        }

    suspend fun edit(id: String, person: String, note: String?, dueDate: LocalDate?) = db.withTransaction {
        val old = dao.get(id) ?: return@withTransaction
        dao.upsert(old.copy(person = person.trim(), note = note?.trim()?.takeIf { it.isNotEmpty() }, dueDate = dueDate?.toString(),
            updatedAt = System.currentTimeMillis()))
    }

    /** [adds] true = pinjaman/titipan bertambah, false = dibayar kembali/dikembalikan. */
    suspend fun move(id: String, walletId: String, amount: Long, adds: Boolean) = db.withTransaction {
        dao.get(id)?.let { insertMove(it, walletId, amount, adds) }
    }

    /** Transaksinya tetap ada, jadi saldo dompet tidak berubah. */
    suspend fun delete(id: String) = dao.delete(id)

    private suspend fun insertMove(claim: ClaimEntity, walletId: String, amount: Long, adds: Boolean) {
        val kind = ClaimKind.of(claim.kind)
        val now = System.currentTimeMillis()
        val text = when {
            kind == ClaimKind.RECEIVABLE && adds -> "Pinjaman ke ${claim.person}"
            kind == ClaimKind.RECEIVABLE -> "${claim.person} mengembalikan pinjaman"
            adds -> "Titipan dari ${claim.person}"
            else -> "Titipan ${claim.person} dikembalikan"
        }
        db.transactionDao().upsert(
            TransactionEntity(
                id = UUID.randomUUID().toString(), profileId = claim.profileId, type = if (adds) kind.adds else kind.returns,
                amount = amount, categoryId = null, walletId = walletId, note = text, transactionDate = now, createdAt = now,
                isAdjustment = true, updatedAt = now, claimId = claim.id,
            ),
        )
    }
}

/**
 * Sebelum transaksi sebuah dompet ikut terhapus: pindahkan pengaruhnya ke nominal awal,
 * supaya sisa piutang/titipan tidak hilang bersama dompetnya.
 */
internal suspend fun keepClaimsOf(db: AppDatabase, walletId: String) {
    val dao = db.claimDao()
    dao.movesInWallet(walletId).groupBy { it.claimId }.forEach { (claimId, moves) ->
        val claim = claimId?.let { dao.get(it) } ?: return@forEach
        val adds = ClaimKind.of(claim.kind).adds
        val net = moves.sumOf { if (it.type == adds) it.amount else -it.amount }
        dao.upsert(claim.copy(initialAmount = claim.initialAmount + net, updatedAt = System.currentTimeMillis()))
    }
}
