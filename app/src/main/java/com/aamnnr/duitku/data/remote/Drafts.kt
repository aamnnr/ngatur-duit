package com.aamnnr.duitku.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Draf transaksi dari AI (asisten/scan) atau notifikasi bank, ditinjau dulu sebelum disimpan. */
@Serializable
data class DraftPayload(
    val type: String,
    val amount: Long,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("wallet_id") val walletId: String? = null,
    val note: String? = null,
    /** "YYYY-MM-DD" */
    val date: String,
    val confidence: Double = 0.0,
    @SerialName("profile_id") val profileId: String? = null,
)

/** Satu kartu di Inbox (draf dari notifikasi bank/e-wallet). */
data class InboxDraft(
    val id: String,
    val source: String,
    val rawText: String? = null,
    val parsed: DraftPayload,
    val status: String,
    val createdAt: String,
)
