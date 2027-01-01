package com.aamnnr.duitku.data.repository

import com.aamnnr.duitku.domain.AdminFee
import com.aamnnr.duitku.domain.InterestSetting
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.AllocationPlan
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketMap
import androidx.room.withTransaction
import com.aamnnr.duitku.data.local.AppDatabase
import com.aamnnr.duitku.data.local.CategoryEntity
import com.aamnnr.duitku.data.local.DefaultData
import com.aamnnr.duitku.data.local.ProfileEntity
import com.aamnnr.duitku.data.local.SettingEntity
import com.aamnnr.duitku.data.local.TransactionEntity
import com.aamnnr.duitku.data.local.WalletEntity
import com.aamnnr.duitku.domain.ProfileType
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.TransferType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import java.util.UUID

private const val KEY_ACTIVE_PROFILE = "active_profile_id"

private fun newId() = UUID.randomUUID().toString()

class ProfileRepository(private val db: AppDatabase) {
    private val profileDao = db.profileDao()
    private val settingDao = db.settingDao()

    val activeProfileId: Flow<String> = settingDao.observe(KEY_ACTIVE_PROFILE).filterNotNull()

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeProfile: Flow<ProfileEntity?> = activeProfileId.flatMapLatest { profileDao.observe(it) }

    val profiles: Flow<List<ProfileEntity>> = profileDao.observeAll()

    /** Membuat profil pertama beserta dompet & kategori bawaan saat aplikasi pertama kali dibuka. */
    suspend fun ensureInitialized() {
        db.withTransaction {
            if (profileDao.count() == 0) {
                createProfileInternal("Pribadi", ProfileType.PERSONAL)
            } else if (settingDao.get(KEY_ACTIVE_PROFILE) == null) {
                profileDao.first()?.let { settingDao.put(SettingEntity(KEY_ACTIVE_PROFILE, it.id)) }
            }
        }
    }

    suspend fun createProfile(name: String, type: ProfileType): String =
        db.withTransaction { createProfileInternal(name, type) }

    private suspend fun createProfileInternal(name: String, type: ProfileType): String {
        val now = System.currentTimeMillis()
        val id = newId()
        profileDao.upsert(ProfileEntity(id, name, type, now, updatedAt = now))
        db.walletDao().upsert(DefaultData.mainWallet(id, now))
        db.categoryDao().insertAll(DefaultData.categoriesFor(id, type, now))
        settingDao.put(SettingEntity(KEY_ACTIVE_PROFILE, id))
        return id
    }

    suspend fun switchTo(profileId: String) = settingDao.put(SettingEntity(KEY_ACTIVE_PROFILE, profileId))

    suspend fun rename(profile: ProfileEntity, name: String) =
        profileDao.upsert(profile.copy(name = name, updatedAt = System.currentTimeMillis()))
}

class WalletRepository(private val db: AppDatabase) {
    private val walletDao = db.walletDao()
    private val txDao = db.transactionDao()

    fun observeWithBalance(profileId: String) = walletDao.observeWithBalance(profileId)

    suspend fun get(id: String) = walletDao.get(id)

    suspend fun save(
        profileId: String,
        id: String?,
        name: String,
        icon: String,
        color: Long?,
        initialBalance: Long = 0,
        accountSuffix: String? = null,
        institution: String? = null,
    ) {
        val existing = id?.let { walletDao.get(it) }
        if (existing != null) {
            walletDao.upsert(
                existing.copy(
                    name = name, icon = icon, color = color, accountSuffix = accountSuffix, institution = institution,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            return
        }
        db.withTransaction {
            val now = System.currentTimeMillis()
            val wallet = WalletEntity(
                id = newId(),
                profileId = profileId,
                name = name,
                icon = icon,
                color = color,
                isDefault = false,
                sortOrder = walletDao.maxSortOrder(profileId) + 1,
                createdAt = now,
                updatedAt = now,
                accountSuffix = accountSuffix,
                institution = institution,
            )
            walletDao.upsert(wallet)
            if (initialBalance != 0L) insertAdjustment(wallet, initialBalance, "Saldo awal", now)
        }
    }

    /**
     * Menyamakan saldo dompet dengan saldo sebenarnya lewat transaksi koreksi (isAdjustment).
     * Koreksi tetap dicatat agar saldo bisa dihitung ulang dari riwayat dan selisihnya bisa dilacak,
     * tetapi tidak pernah dihitung sebagai pemasukan/pengeluaran. Mengembalikan id koreksi (untuk Urungkan).
     */
    suspend fun adjustBalance(walletId: String, actualBalance: Long, note: String? = null): String? = db.withTransaction {
        val wallet = walletDao.get(walletId) ?: return@withTransaction null
        val diff = actualBalance - walletDao.balanceOf(walletId)
        if (diff == 0L) return@withTransaction null
        insertAdjustment(wallet, diff, note?.trim()?.takeIf { it.isNotEmpty() } ?: "Penyesuaian saldo", System.currentTimeMillis())
    }

    private suspend fun insertAdjustment(wallet: WalletEntity, diff: Long, note: String, now: Long): String {
        val id = newId()
        txDao.upsert(
            TransactionEntity(
                id = id,
                profileId = wallet.profileId,
                type = if (diff > 0) TransactionType.INCOME else TransactionType.EXPENSE,
                amount = kotlin.math.abs(diff),
                categoryId = null,
                walletId = wallet.id,
                note = note,
                transactionDate = now,
                createdAt = now,
                isAdjustment = true,
                updatedAt = now,
            )
        )
        return id
    }

    suspend fun transactionCount(walletId: String) = txDao.countByWallet(walletId)

    /** Dompet utama tidak bisa dihapus. Transaksi di dalamnya ikut dihapus. */
    suspend fun delete(walletId: String): Boolean = db.withTransaction {
        val wallet = walletDao.get(walletId) ?: return@withTransaction false
        if (wallet.isDefault) return@withTransaction false
        keepClaimsOf(db, walletId)
        txDao.softDeleteByWallet(walletId)
        walletDao.softDelete(walletId)
        true
    }
}

class CategoryRepository(private val db: AppDatabase) {
    private val dao = db.categoryDao()

    fun observeAll(profileId: String) = dao.observeAll(profileId)

    /** Simpan kategori baru/lama; mengembalikan id-nya. */
    suspend fun save(profileId: String, id: String?, name: String, type: TransactionType, icon: String, color: Long?): String {
        val existing = id?.let { dao.get(it) }
        val entity = existing?.copy(name = name, icon = icon, color = color, updatedAt = System.currentTimeMillis())
            ?: CategoryEntity(newId(), profileId, name, type, icon, color, isDefault = false, updatedAt = System.currentTimeMillis())
        dao.upsert(entity)
        return entity.id
    }

    suspend fun usageCount(id: String) = dao.usageCount(id)

    /** Soft delete: transaksi lama tetap menampilkan nama kategori ini. */
    suspend fun delete(id: String) = dao.softDelete(id)
}

class TransactionRepository(private val db: AppDatabase) {
    private val dao = db.transactionDao()

    fun observeItems(profileId: String, from: Long, to: Long) = dao.observeItems(profileId, from, to)
    fun observeRecent(profileId: String, limit: Int) = dao.observeRecent(profileId, limit)
    fun observeSummary(profileId: String, from: Long, to: Long) = dao.observeSummary(profileId, from, to)
    fun observeCategoryTotals(profileId: String, type: TransactionType, from: Long, to: Long) =
        dao.observeCategoryTotals(profileId, type, from, to)

    /** Total bunga yang pernah diterima per dompet. */
    fun observeInterestTotals(profileId: String) = dao.observeInterestTotals(profileId, TransactionType.INCOME)

    suspend fun get(id: String) = dao.get(id)
    suspend fun getTransferPair(linkId: String) = dao.getTransferPair(linkId)

    suspend fun saveTransaction(
        profileId: String,
        id: String?,
        type: TransactionType,
        amount: Long,
        categoryId: String?,
        walletId: String,
        note: String?,
        date: Long,
        receiptPath: String? = null,
        /** true = pertahankan foto lama bila [receiptPath] null; false = pakai [receiptPath] apa adanya (bisa menghapus). */
        keepReceipt: Boolean = true,
    ): String {
        val existing = id?.let { dao.get(it) }
        val txId = existing?.id ?: newId()
        dao.upsert(
            TransactionEntity(
                id = txId,
                profileId = profileId,
                type = type,
                amount = amount,
                categoryId = categoryId,
                walletId = walletId,
                note = note,
                transactionDate = date,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                receiptPath = if (keepReceipt) receiptPath ?: existing?.receiptPath else receiptPath,
            )
        )
        return txId
    }

    /** Semua transaksi aktif satu profil dalam rentang waktu (untuk ekspor dan backup). */
    suspend fun allEntities(profileId: String) = dao.allForProfile(profileId)

    /** Transfer = dua transaksi berpasangan (keluar dari asal, masuk ke tujuan) dengan link id yang sama. */
    suspend fun saveTransfer(
        profileId: String,
        linkId: String?,
        fromWalletId: String,
        toWalletId: String,
        amount: Long,
        note: String?,
        date: Long,
    ) = db.withTransaction {
        val link = linkId ?: newId()
        val pair = if (linkId != null) dao.getTransferPair(linkId) else emptyList()
        val out = pair.firstOrNull { it.transferType == TransferType.OUT }
        val inn = pair.firstOrNull { it.transferType == TransferType.IN }
        val now = System.currentTimeMillis()
        fun entity(existing: TransactionEntity?, walletId: String, dir: TransferType) = TransactionEntity(
            id = existing?.id ?: newId(),
            profileId = profileId,
            type = if (dir == TransferType.OUT) TransactionType.EXPENSE else TransactionType.INCOME,
            amount = amount,
            categoryId = null,
            walletId = walletId,
            note = note,
            transactionDate = date,
            createdAt = existing?.createdAt ?: now,
            linkedTransferId = link,
            transferType = dir,
            updatedAt = now,
        )
        dao.upsert(entity(out, fromWalletId, TransferType.OUT))
        dao.upsert(entity(inn, toWalletId, TransferType.IN))
    }

    fun observeCategoryUsage(profileId: String) = dao.observeCategoryUsage(profileId)

    suspend fun delete(id: String) {
        val tx = dao.get(id) ?: return
        if (tx.linkedTransferId != null) dao.softDeleteTransfer(tx.linkedTransferId) else dao.softDelete(id)
    }

    /** Membatalkan [delete] (dipakai tombol "Urungkan"). */
    suspend fun restore(id: String) {
        val tx = dao.get(id) ?: return
        if (tx.linkedTransferId != null) dao.restoreTransfer(tx.linkedTransferId) else dao.restore(id)
    }
}

object Flags {
    /** Terisi setelah perkenalan selesai, dilewati, atau tidak perlu (pengguna lama). */
    const val ONBOARDED = "onboarding_done"
    const val REDUCE_MOTION = "reduce_motion"
    const val AUTO_IMPORT = "auto_import_enabled"
    /** Aplikasi yang dinyalakan/dimatikan sendiri oleh pengguna untuk dibaca notifikasinya (lihat FinanceApps). */
    const val IMPORT_APPS = "auto_import_apps"
    const val DAILY_REMINDER = "daily_reminder_enabled"
    const val BUDGET_ALERTS = "budget_alerts_enabled"
    const val APP_LOCK = "app_lock_enabled"
    const val BIOMETRIC = "biometric_enabled"
    const val PIN_HASH = "pin_hash"
    /** Jumlah PIN salah dan awal jedanya (lihat PinLockout). */
    const val PIN_LOCKOUT = "pin_lockout"
    const val REMINDER_TIME = "daily_reminder_time"
    /** Rekap mingguan/bulanan, tagihan rutin, dan streak. */
    const val SMART_NOTIFS = "smart_notifs_enabled"
    /** Penanda bahwa notifikasi bawaan sudah dinyalakan sekali saat pertama dipasang. */
    const val NOTIF_DEFAULTS = "notif_defaults_v1"
    /** Tanggal gajian (1 = periode kalender) dan apakah digeser ke Jumat bila jatuh akhir pekan. */
    const val PAYDAY = "payday_day"
    const val PAYDAY_SHIFT = "payday_shift_weekend"
    /** "true" = periode dimulai sehari setelah gajian (mis. gajian 5 → periode 6–5). */
    const val PAYDAY_NEXT_DAY = "payday_period_next_day"
}

enum class ThemeMode(val label: String) { SYSTEM("Ikuti sistem"), LIGHT("Terang"), DARK("Gelap") }

/** Suasana aplikasi: tata letak sama, yang berbeda warna, ikon, dan perayaan. */
enum class AppMood(val label: String, val description: String) {
    CHEERFUL("Ceria", "Warna langit dan pastel, ikon berkarakter, perayaan singkat"),
    CALM("Tenang", "Warna netral, ikon garis, tanpa perayaan"),
}

private const val KEY_THEME = "theme_mode"
private const val KEY_MOOD = "app_mood"
private const val KEY_LAST_WALLET = "last_wallet_id"
private const val KEY_AI_CONSENT = "ai_consent"
/** Naikkan bila data yang dikirim ke AI bertambah, supaya pengguna menyetujui teks yang baru. */
private const val AI_CONSENT_VERSION = "v3"
private const val KEY_DISPLAY_NAME = "display_name"
private const val KEY_HIDE_BALANCE = "hide_balance"
private fun keyMonthlyLimit(profileId: String) = "monthly_limit_$profileId"

class SettingsRepository(db: AppDatabase) {
    private val dao = db.settingDao()

    val themeMode: Flow<ThemeMode> = dao.observe(KEY_THEME).map { v ->
        ThemeMode.entries.firstOrNull { it.name == v } ?: ThemeMode.SYSTEM
    }

    suspend fun setThemeMode(mode: ThemeMode) = dao.put(SettingEntity(KEY_THEME, mode.name))

    val appMood: Flow<AppMood> = dao.observe(KEY_MOOD).map { v ->
        AppMood.entries.firstOrNull { it.name == v } ?: AppMood.CHEERFUL
    }

    suspend fun setAppMood(mood: AppMood) = dao.put(SettingEntity(KEY_MOOD, mood.name))

    /** Dompet terakhir yang dipakai mencatat, jadi bawaan di form berikutnya. */
    suspend fun lastWalletId(): String? = dao.get(KEY_LAST_WALLET)

    suspend fun setLastWalletId(id: String) = dao.put(SettingEntity(KEY_LAST_WALLET, id))

    /** Persetujuan mengirim data seperlunya ke layanan AI (Gemini) lewat Worker AI Duitku. */
    val aiConsent: Flow<Boolean> = dao.observe(KEY_AI_CONSENT).map { it == AI_CONSENT_VERSION }

    suspend fun setAiConsent(value: Boolean) =
        dao.put(SettingEntity(KEY_AI_CONSENT, if (value) AI_CONSENT_VERSION else "false"))

    /** Nama pengguna untuk sapaan dan "nama pemilik" di kartu dompet. */
    val displayName: Flow<String> = dao.observe(KEY_DISPLAY_NAME).map { it.orEmpty() }

    suspend fun setDisplayName(name: String) = dao.put(SettingEntity(KEY_DISPLAY_NAME, name.trim()))

    /** Sembunyikan nominal saldo di seluruh aplikasi. */
    val hideBalance: Flow<Boolean> = dao.observe(KEY_HIDE_BALANCE).map { it == "true" }

    suspend fun setHideBalance(hide: Boolean) = dao.put(SettingEntity(KEY_HIDE_BALANCE, hide.toString()))

    /** Fitur yang bisa dinyalakan di Pengaturan. */
    fun flag(key: String): Flow<Boolean> = dao.observe(key).map { it == "true" }
    suspend fun flagNow(key: String): Boolean = dao.get(key) == "true"
    suspend fun setFlag(key: String, on: Boolean) = dao.put(SettingEntity(key, on.toString()))

    /** Teks bebas (mis. hash PIN, jam pengingat). */
    suspend fun text(key: String): String? = dao.get(key)
    fun observeText(key: String): Flow<String?> = dao.observe(key)
    suspend fun setText(key: String, value: String) = dao.put(SettingEntity(key, value))

    /** Periode keuangan mengikuti tanggal gajian. */
    val payCycle: Flow<PayCycle> = kotlinx.coroutines.flow.combine(
        dao.observe(Flags.PAYDAY), dao.observe(Flags.PAYDAY_SHIFT), dao.observe(Flags.PAYDAY_NEXT_DAY),
    ) { d, s, n ->
        PayCycle(d?.toIntOrNull()?.coerceIn(1, 28) ?: 1, s != "false", n == "true")
    }

    suspend fun setPayCycle(cycle: PayCycle) {
        dao.put(SettingEntity(Flags.PAYDAY, cycle.day.coerceIn(1, 28).toString()))
        dao.put(SettingEntity(Flags.PAYDAY_SHIFT, cycle.shiftWeekend.toString()))
        dao.put(SettingEntity(Flags.PAYDAY_NEXT_DAY, cycle.startNextDay.toString()))
    }

    /** Rencana alokasi gaji (mis. 50/30/20) per profil; null = belum diatur. */
    fun allocationPlan(profileId: String): Flow<AllocationPlan?> = dao.observe("alloc_plan_$profileId").map { AllocationPlan.decode(it) }
    suspend fun setAllocationPlan(profileId: String, plan: AllocationPlan?) =
        dao.put(SettingEntity("alloc_plan_$profileId", plan?.encode().orEmpty()))

    /** Kategori pengeluaran → kelompok alokasi, per profil. */
    fun bucketMap(profileId: String): Flow<Map<String, Bucket>> = dao.observe("alloc_map_$profileId").map { BucketMap.decode(it) }
    suspend fun setBucketMap(profileId: String, map: Map<String, Bucket>) =
        dao.put(SettingEntity("alloc_map_$profileId", BucketMap.encode(map)))

    /** Dompet tabungan/investasi: transfer ke dompet ini dihitung sebagai "menyisihkan". */
    fun savingsWallets(profileId: String): Flow<Set<String>> =
        dao.observe("alloc_wallets_$profileId").map { it.orEmpty().split(",").filter(String::isNotBlank).toSet() }
    suspend fun setSavingsWallets(profileId: String, ids: Set<String>) =
        dao.put(SettingEntity("alloc_wallets_$profileId", ids.joinToString(",")))

    /** Dompet investasi (saham, reksa dana, emas): aset tapi bukan dana darurat. */
    fun investmentWallets(profileId: String): Flow<Set<String>> =
        dao.observe("invest_wallets_$profileId").map { it.orEmpty().split(",").filter(String::isNotBlank).toSet() }
    suspend fun setInvestmentWallet(profileId: String, walletId: String, investment: Boolean) {
        val now = investmentWallets(profileId).first()
        dao.put(SettingEntity("invest_wallets_$profileId", (if (investment) now + walletId else now - walletId).joinToString(",")))
    }

    /** Riwayat kekayaan bersih per bulan (lihat NetWorthHistory). */
    fun netWorthHistory(profileId: String): Flow<String?> = dao.observe("networth_$profileId")
    suspend fun setNetWorthHistory(profileId: String, text: String) = dao.put(SettingEntity("networth_$profileId", text))

    /** Rekening tempat gaji masuk (mis. OctoSav); dipakai form "Catat gaji" dan auto-import. */
    fun salaryWallet(profileId: String): Flow<String?> = dao.observe("salary_wallet_$profileId").map { it?.takeIf(String::isNotBlank) }
    suspend fun setSalaryWallet(profileId: String, walletId: String?) =
        dao.put(SettingEntity("salary_wallet_$profileId", walletId.orEmpty()))

    /** Potongan admin bulanan otomatis per dompet (walletId → potongan). */
    fun adminFees(profileId: String): Flow<Map<String, AdminFee>> = dao.observe("admin_fees_$profileId").map { AdminFee.decodeAll(it) }

    /** Atur atau hapus ([fee] = null) potongan admin satu dompet. */
    suspend fun setAdminFee(profileId: String, walletId: String, fee: AdminFee?) {
        val current = AdminFee.decodeAll(dao.get("admin_fees_$profileId"))
        val next = if (fee == null) current - walletId else current + (walletId to fee)
        dao.put(SettingEntity("admin_fees_$profileId", AdminFee.encodeAll(next)))
    }

    /** Pengaturan bunga per dompet (walletId → bunga). */
    fun interestSettings(profileId: String): Flow<Map<String, InterestSetting>> =
        dao.observe("interest_$profileId").map { InterestSetting.decodeAll(it) }

    /** Atur atau hapus ([setting] = null) bunga satu dompet. */
    suspend fun setInterest(profileId: String, walletId: String, setting: InterestSetting?) {
        val current = InterestSetting.decodeAll(dao.get("interest_$profileId"))
        val next = if (setting == null) current - walletId else current + (walletId to setting)
        dao.put(SettingEntity("interest_$profileId", InterestSetting.encodeAll(next)))
    }

    /** Batas pengeluaran bulanan per profil (rupiah); 0 = belum diatur. */
    fun monthlyLimit(profileId: String): Flow<Long> = dao.observe(keyMonthlyLimit(profileId)).map { it?.toLongOrNull() ?: 0L }

    suspend fun setMonthlyLimit(profileId: String, amount: Long) =
        dao.put(SettingEntity(keyMonthlyLimit(profileId), amount.coerceAtLeast(0).toString()))
}
