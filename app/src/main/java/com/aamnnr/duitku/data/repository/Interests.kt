package com.aamnnr.duitku.data.repository

import android.content.Context
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.data.local.NotificationDraftEntity
import com.aamnnr.duitku.domain.InterestMode
import com.aamnnr.duitku.domain.InterestSetting
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.WalletWithBalance
import com.aamnnr.duitku.domain.accrueDaily
import com.aamnnr.duitku.domain.endOfDayBalances
import com.aamnnr.duitku.domain.pendingInterestDays
import com.aamnnr.duitku.notif.Notifications
import com.aamnnr.duitku.ui.formatRupiah
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/**
 * Bunga dompet.
 * - Harian: bunga tiap hari yang sudah lewat dihitung dari saldo akhir hari, lalu ditambahkan ke SATU transaksi
 *   pemasukan per dompet per bulan ("Bunga harian (perkiraan)"). Bila kamu mengubah nominalnya agar sama dengan bank,
 *   bunga hari berikutnya ditambahkan ke angka yang sudah kamu ubah.
 * - Bulanan: pada tanggal kredit, perkiraan bunga sebulan masuk Inbox sebagai draf untuk dikonfirmasi.
 * Dipanggil saat aplikasi dibuka dan oleh worker pagi/malam; aman dipanggil berkali-kali (ditandai per hari/tanggal).
 */
object Interests {
    private const val CATEGORY_NAME = "Bunga"
    const val DRAFT_SOURCE = "com.aamnnr.duitku.interest"
    private val zone: ZoneId get() = ZoneId.systemDefault()
    /** Aplikasi dan worker bisa memanggil bersamaan; kunci mencegah bunga terhitung dua kali. */
    private val lock = Mutex()

    suspend fun applyDue(c: AppContainer, context: Context, today: LocalDate = LocalDate.now()) = lock.withLock {
        val pid = c.profiles.activeProfileId.first()
        val settings = c.settings.interestSettings(pid).first()
        if (settings.isEmpty()) return@withLock
        val wallets = c.wallets.observeWithBalance(pid).first().associateBy { it.id }
        settings.forEach { (walletId, setting) ->
            val wallet = wallets[walletId] ?: return@forEach
            when (setting.mode) {
                InterestMode.DAILY -> accrueDailyInterest(c, pid, wallet, setting, today)
                InterestMode.MONTHLY -> draftMonthlyInterest(c, context, pid, wallet, setting, today)
            }
        }
    }

    private suspend fun accrueDailyInterest(c: AppContainer, pid: String, wallet: WalletWithBalance, setting: InterestSetting, today: LocalDate) {
        val lastKey = "interest_last_${wallet.id}"
        val lastDone = c.settings.text(lastKey)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val days = pendingInterestDays(setting, lastDone, today)
        if (days.isEmpty()) return
        val balances = endOfDayBalances(wallet.balance, walletItemsAfter(c, pid, wallet.id, days.first()), days, zone)
        val perDay = accrueDaily(setting, balances)
        val categoryId = categoryId(c, pid)
        perDay.entries.groupBy { YearMonth.from(it.key) }.forEach { (month, entries) ->
            val add = entries.sumOf { it.value }
            if (add <= 0) return@forEach
            val txKey = "interest_tx_${wallet.id}_$month"
            val daysKey = "interest_days_${wallet.id}_$month"
            val existing = c.settings.text(txKey)?.let { c.transactions.get(it) }?.takeIf { !it.isDeleted }
            val dayCount = (if (existing != null) c.settings.text(daysKey)?.toIntOrNull() ?: 0 else 0) + entries.size
            val lastDay = entries.maxOf { it.key }
            val id = c.transactions.saveTransaction(
                profileId = pid,
                id = existing?.id,
                type = TransactionType.INCOME,
                amount = (existing?.amount ?: 0) + add,
                categoryId = existing?.categoryId ?: categoryId,
                walletId = wallet.id,
                note = "Bunga harian (perkiraan) · $dayCount hari",
                date = lastDay.atTime(23, 0).atZone(zone).toInstant().toEpochMilli(),
            )
            c.settings.setText(txKey, id)
            c.settings.setText(daysKey, dayCount.toString())
        }
        c.settings.setText(lastKey, days.last().toString())
    }

    private suspend fun draftMonthlyInterest(
        c: AppContainer, context: Context, pid: String, wallet: WalletWithBalance, setting: InterestSetting, today: LocalDate,
    ) {
        setting.dueCreditDates(today).forEach { credit ->
            val marker = "interest_draft_${wallet.id}_$credit"
            if (c.settings.text(marker) != null) return@forEach
            c.settings.setText(marker, "1")
            // Perkiraan dari saldo akhir hari sebulan sebelum tanggal kredit (dan tidak sebelum bunga diatur).
            val from = maxOf(credit.minusMonths(1), setting.since)
            val days = generateSequence(from) { it.plusDays(1) }.takeWhile { it < credit }.toList()
            if (days.isEmpty()) return@forEach
            val estimate = accrueDaily(setting, endOfDayBalances(wallet.balance, walletItemsAfter(c, pid, wallet.id, from), days, zone))
                .values.sum()
            if (estimate <= 0) return@forEach
            c.notificationDrafts.add(
                NotificationDraftEntity(
                    fingerprint = "interest_${wallet.id}_$credit",
                    sourcePackage = DRAFT_SOURCE,
                    sourceName = "Bunga ${wallet.name}",
                    rawText = "Perkiraan bunga ${setting.describe()}. Samakan nominalnya dengan yang tertera di aplikasi bank, lalu simpan.",
                    type = TransactionType.INCOME.name,
                    amount = estimate,
                    note = "Bunga bulanan",
                    walletId = wallet.id,
                    categoryId = categoryId(c, pid),
                    confidence = 0.5,
                    receivedAt = credit.atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
                ),
            )
            Notifications.insight(
                context, "interest_${wallet.id}",
                "Bunga ${wallet.name} sudah masuk?",
                "Perkiraan ${formatRupiah(estimate)}. Cek angka sebenarnya di aplikasi bank, lalu konfirmasi di Inbox.",
                Notifications.OPEN_INBOX,
            )
        }
    }

    /** Transaksi dompet itu dari [from] sampai seterusnya (untuk menghitung mundur saldo akhir hari). */
    private suspend fun walletItemsAfter(c: AppContainer, pid: String, walletId: String, from: LocalDate) =
        c.transactions.observeItems(pid, from.atStartOfDay(zone).toInstant().toEpochMilli(), Long.MAX_VALUE / 2).first()
            .filter { it.walletId == walletId }

    /** Kategori pemasukan "Bunga" (dibuat bila belum ada). Tidak dihitung sebagai gaji. */
    private suspend fun categoryId(c: AppContainer, pid: String): String {
        val existing = c.categories.observeAll(pid).first()
            .firstOrNull { it.type == TransactionType.INCOME && com.aamnnr.duitku.domain.isInterestCategory(it.name) }
        if (existing != null) return existing.id
        return c.categories.save(pid, null, CATEGORY_NAME, TransactionType.INCOME, "trending_up", null)
    }
}
