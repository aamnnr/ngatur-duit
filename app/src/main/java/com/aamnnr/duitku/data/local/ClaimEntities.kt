package com.aamnnr.duitku.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import com.aamnnr.duitku.domain.Claim
import com.aamnnr.duitku.domain.ClaimKind
import com.aamnnr.duitku.domain.ClaimMove
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Piutang/titipan. Uang yang berpindah dicatat di transactions.claim_id. */
@Entity(
    tableName = "claims",
    foreignKeys = [ForeignKey(entity = ProfileEntity::class, parentColumns = ["id"], childColumns = ["profile_id"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("profile_id")],
)
data class ClaimEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    /** Nama [ClaimKind]. */
    val kind: String,
    val person: String,
    val note: String? = null,
    @ColumnInfo(name = "initial_amount") val initialAmount: Long = 0,
    /** "YYYY-MM-DD" */
    @ColumnInfo(name = "due_date") val dueDate: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "is_deleted") val isDeleted: Boolean = false,
    @ColumnInfo(name = "updated_at", defaultValue = "0") val updatedAt: Long = 0,
) {
    fun toDomain() = Claim(id, ClaimKind.of(kind), person, note, initialAmount, dueDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() })
}

@Dao
interface ClaimDao {
    @Query("SELECT * FROM claims WHERE profile_id = :profileId AND is_deleted = 0 ORDER BY created_at")
    fun observeClaims(profileId: String): Flow<List<ClaimEntity>>

    @Query(
        """
        SELECT t.claim_id AS claimId, t.id AS transactionId, t.type AS type, t.amount AS amount,
            t.transaction_date AS date, w.name AS walletName
        FROM transactions t LEFT JOIN wallets w ON w.id = t.wallet_id
        WHERE t.profile_id = :profileId AND t.is_deleted = 0 AND t.claim_id IS NOT NULL
        """
    )
    fun observeMoves(profileId: String): Flow<List<ClaimMove>>

    @Query("SELECT * FROM transactions WHERE wallet_id = :walletId AND is_deleted = 0 AND claim_id IS NOT NULL")
    suspend fun movesInWallet(walletId: String): List<TransactionEntity>

    @Query("SELECT * FROM claims WHERE id = :id")
    suspend fun get(id: String): ClaimEntity?

    @Upsert
    suspend fun upsert(claim: ClaimEntity)

    @Query("UPDATE claims SET is_deleted = 1, updated_at = :now WHERE id = :id")
    suspend fun delete(id: String, now: Long = System.currentTimeMillis())

    // --- Backup ---
    @Query("SELECT * FROM claims WHERE updated_at > :since")
    suspend fun changedClaims(since: Long): List<ClaimEntity>

    @Upsert suspend fun upsertClaims(rows: List<ClaimEntity>)
}
