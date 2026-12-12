package com.aamnnr.duitku.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.aamnnr.duitku.domain.Debt
import com.aamnnr.duitku.domain.DebtKind
import com.aamnnr.duitku.domain.DebtPayment
import kotlinx.coroutines.flow.Flow

/** Utang/cicilan. Sisa utang = total − dibayar sebelum dicatat − pembayaran tertaut. */
@Entity(
    tableName = "debts",
    foreignKeys = [ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profile_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("profile_id")],
)
data class DebtEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    val name: String,
    /** Nama [DebtKind]. */
    val kind: String,
    @ColumnInfo(name = "total_amount") val totalAmount: Long,
    @ColumnInfo(name = "paid_before") val paidBefore: Long = 0,
    @ColumnInfo(name = "monthly_payment") val monthlyPayment: Long = 0,
    @ColumnInfo(name = "due_day") val dueDay: Int = 0,
    /** Bunga % per tahun × 100. */
    @ColumnInfo(name = "rate_bp") val rateBp: Int = 0,
    @ColumnInfo(name = "category_id") val categoryId: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = 0,
) {
    fun toDomain() = Debt(id, name, DebtKind.of(kind), totalAmount, paidBefore, monthlyPayment, dueDay, rateBp, categoryId)
}

/** Tautan pembayaran: satu transaksi pengeluaran dihitung sebagai cicilan satu utang. */
@Entity(
    tableName = "debt_payments",
    foreignKeys = [ForeignKey(entity = DebtEntity::class, parentColumns = ["id"], childColumns = ["debt_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("debt_id"), Index("profile_id"), Index("transaction_id")],
)
data class DebtPaymentEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "debt_id") val debtId: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = 0,
)

data class DebtPaymentRow(
    val debtId: String,
    val transactionId: String,
    val amount: Long,
    val date: Long,
) {
    fun toDomain() = DebtPayment(debtId, transactionId, amount, date)
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts WHERE profile_id = :profileId AND is_deleted = 0 ORDER BY created_at")
    fun observeDebts(profileId: String): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE id = :id")
    suspend fun get(id: String): DebtEntity?

    @Upsert
    suspend fun upsert(debt: DebtEntity)

    @Query("UPDATE debts SET is_deleted = 1, updated_at = :now WHERE id = :id")
    suspend fun delete(id: String, now: Long = System.currentTimeMillis())

    /** Pembayaran tertaut yang transaksinya masih ada. */
    @Query(
        """
        SELECT p.debt_id AS debtId, p.transaction_id AS transactionId, t.amount AS amount, t.transaction_date AS date
        FROM debt_payments p
        JOIN transactions t ON t.id = p.transaction_id AND t.is_deleted = 0
        JOIN debts d ON d.id = p.debt_id AND d.is_deleted = 0
        WHERE p.profile_id = :profileId AND p.is_deleted = 0
        """
    )
    fun observePayments(profileId: String): Flow<List<DebtPaymentRow>>

    @Upsert
    suspend fun upsertPayment(link: DebtPaymentEntity)

    @Query("UPDATE debt_payments SET is_deleted = 1, updated_at = :now WHERE debt_id = :debtId AND transaction_id = :transactionId")
    suspend fun unlink(debtId: String, transactionId: String, now: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM debt_payments WHERE transaction_id = :transactionId AND is_deleted = 0")
    suspend fun linkCount(transactionId: String): Int

    // --- Backup ---
    @Query("SELECT * FROM debts WHERE updated_at > :since")
    suspend fun changedDebts(since: Long): List<DebtEntity>

    @Query("SELECT * FROM debt_payments WHERE updated_at > :since")
    suspend fun changedPayments(since: Long): List<DebtPaymentEntity>

    @Upsert suspend fun upsertDebts(rows: List<DebtEntity>)
    @Upsert suspend fun upsertPayments(rows: List<DebtPaymentEntity>)
}
