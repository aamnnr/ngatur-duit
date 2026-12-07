package com.aamnnr.duitku.data.repository

import android.content.Context
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.notif.Notifications
import com.aamnnr.duitku.ui.formatRupiah
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Mencatat potongan admin bulanan yang sudah jatuh tempo sebagai pengeluaran di dompetnya.
 * Dipanggil saat aplikasi dibuka dan oleh worker pagi/malam; aman dipanggil berkali-kali karena
 * tiap potongan ditandai per dompet per tanggal. Tanggal transaksinya = tanggal potongan, bukan hari pencatatan.
 */
object AdminFees {
    private const val CATEGORY_NAME = "Biaya admin"
    private val dayFmt = DateTimeFormatter.ofPattern("d MMM", Locale.forLanguageTag("id-ID"))

    suspend fun applyDue(c: AppContainer, context: Context, today: LocalDate = LocalDate.now()) {
        val pid = c.profiles.activeProfileId.first()
        val fees = c.settings.adminFees(pid).first()
        if (fees.isEmpty()) return
        val wallets = c.wallets.observeWithBalance(pid).first().associateBy { it.id }
        fees.forEach { (walletId, fee) ->
            val wallet = wallets[walletId] ?: return@forEach
            fee.dueDates(today).forEach { due ->
                val marker = "admin_fee_done_${walletId}_$due"
                if (c.settings.text(marker) != null) return@forEach
                c.settings.setText(marker, "1")
                val categoryId = categoryId(c, pid)
                val millis = due.atTime(9, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                c.transactions.saveTransaction(pid, null, TransactionType.EXPENSE, fee.amount, categoryId, walletId, "Biaya admin bulanan", millis)
                Notifications.insight(
                    context, "admin_$walletId",
                    "Biaya admin ${wallet.name} dicatat",
                    "-${formatRupiah(fee.amount)} pada ${due.format(dayFmt)}. Ubah atau matikan di Dompet → Ubah.",
                    Notifications.OPEN_HOME,
                )
            }
        }
    }

    /** Kategori "Biaya admin" (dibuat bila belum ada, dikelompokkan ke Kebutuhan). */
    private suspend fun categoryId(c: AppContainer, pid: String): String {
        val existing = c.categories.observeAll(pid).first()
            .firstOrNull { it.type == TransactionType.EXPENSE && it.name.contains("admin", ignoreCase = true) }
        if (existing != null) return existing.id
        val id = c.categories.save(pid, null, CATEGORY_NAME, TransactionType.EXPENSE, "bank", null)
        c.settings.setBucketMap(pid, c.settings.bucketMap(pid).first() + (id to Bucket.NEEDS))
        return id
    }
}
