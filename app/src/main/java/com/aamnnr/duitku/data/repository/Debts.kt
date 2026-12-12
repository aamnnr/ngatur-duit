package com.aamnnr.duitku.data.repository

import androidx.room.withTransaction
import com.aamnnr.duitku.data.local.AppDatabase
import com.aamnnr.duitku.data.local.DebtEntity
import com.aamnnr.duitku.data.local.DebtPaymentEntity
import com.aamnnr.duitku.domain.DebtKind
import com.aamnnr.duitku.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

/** Utang & cicilan. Pembayaran = transaksi pengeluaran biasa yang ditautkan ke satu utang. */
class DebtRepository(private val db: AppDatabase, private val transactions: TransactionRepository) {
    private val dao = db.debtDao()

    fun observeDebts(profileId: String) = dao.observeDebts(profileId).map { list -> list.map { it.toDomain() } }
    fun observePayments(profileId: String) = dao.observePayments(profileId).map { list -> list.map { it.toDomain() } }

    suspend fun save(
        profileId: String,
        id: String?,
        name: String,
        kind: DebtKind,
        total: Long,
        paidBefore: Long,
        monthly: Long,
        dueDay: Int,
        rateBp: Int,
        categoryId: String?,
    ): String {
        val now = System.currentTimeMillis()
        val existing = id?.let { dao.get(it) }
        val entity = DebtEntity(
            id = existing?.id ?: UUID.randomUUID().toString(),
            profileId = profileId,
            name = name.trim(),
            kind = kind.name,
            totalAmount = total,
            paidBefore = paidBefore,
            monthlyPayment = monthly,
            dueDay = dueDay,
            rateBp = rateBp,
            categoryId = categoryId ?: existing?.categoryId ?: defaultCategory(profileId),
            note = existing?.note,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        dao.upsert(entity)
        return entity.id
    }

    suspend fun delete(id: String) = dao.delete(id)

    /** Catat pembayaran: buat pengeluaran di [walletId] lalu tautkan ke utang. */
    suspend fun pay(debtId: String, walletId: String, amount: Long, date: Long, note: String?): String = db.withTransaction {
        val debt = dao.get(debtId) ?: error("Utang tidak ditemukan")
        val txId = transactions.saveTransaction(
            profileId = debt.profileId,
            id = null,
            type = TransactionType.EXPENSE,
            amount = amount,
            categoryId = debt.categoryId ?: defaultCategory(debt.profileId),
            walletId = walletId,
            note = note?.takeIf { it.isNotBlank() } ?: debt.name,
            date = date,
        )
        link(debt, txId)
        txId
    }

    /** Tautkan transaksi yang sudah tercatat (mis. cicilan lama di kategori Tagihan). */
    suspend fun linkExisting(debtId: String, transactionIds: Collection<String>) = db.withTransaction {
        val debt = dao.get(debtId) ?: return@withTransaction
        transactionIds.forEach { link(debt, it) }
    }

    suspend fun unlink(debtId: String, transactionId: String) = dao.unlink(debtId, transactionId)

    private suspend fun link(debt: DebtEntity, transactionId: String) {
        // Satu transaksi hanya untuk satu utang.
        if (dao.linkCount(transactionId) > 0) return
        val now = System.currentTimeMillis()
        dao.upsertPayment(
            DebtPaymentEntity(
                id = UUID.randomUUID().toString(),
                debtId = debt.id,
                profileId = debt.profileId,
                transactionId = transactionId,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    /** Kategori pengeluaran "Tagihan" (atau yang namanya mengandung cicilan/utang), bila ada. */
    private suspend fun defaultCategory(profileId: String): String? {
        val cats = db.categoryDao().observeAll(profileId).first().filter { it.type == TransactionType.EXPENSE }
        return (cats.firstOrNull { it.name.contains("cicilan", true) || it.name.contains("utang", true) }
            ?: cats.firstOrNull { it.name.equals("Tagihan", true) })?.id
    }
}
