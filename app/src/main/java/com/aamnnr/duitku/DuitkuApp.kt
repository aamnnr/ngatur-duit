package com.aamnnr.duitku

import kotlinx.coroutines.flow.first
import com.aamnnr.duitku.data.repository.Flags
import android.app.Application
import com.aamnnr.duitku.data.local.AppDatabase
import com.aamnnr.duitku.data.repository.CategoryRepository
import com.aamnnr.duitku.data.repository.DraftImporter
import com.aamnnr.duitku.data.repository.ProfileRepository
import com.aamnnr.duitku.data.repository.SettingsRepository
import com.aamnnr.duitku.data.repository.TransactionRepository
import com.aamnnr.duitku.data.repository.WalletRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Dependency injection manual: satu instance untuk seluruh aplikasi. */
class AppContainer(app: Application, scope: CoroutineScope) {
    private val db = AppDatabase.build(app)
    /** Context aplikasi untuk kode non-UI (notifikasi dari ViewModel). */
    val appContext: android.content.Context = app.applicationContext
    val profiles = ProfileRepository(db)
    val wallets = WalletRepository(db)
    val categories = CategoryRepository(db)
    val transactions = TransactionRepository(db)
    val settings = SettingsRepository(db)
    val plans = com.aamnnr.duitku.data.repository.PlanRepository(db)
    val notificationDrafts = com.aamnnr.duitku.data.repository.NotificationDraftRepository(db)
    val debts = com.aamnnr.duitku.data.repository.DebtRepository(db, transactions)
    val claims = com.aamnnr.duitku.data.repository.ClaimRepository(db)
    val database: AppDatabase get() = db
    /** Asisten AI & scan struk lewat Worker AI di Cloudflare Workers (tanpa akun, tanpa database). */
    val ai = com.aamnnr.duitku.data.remote.AiService()
    val drafts = DraftImporter(profiles, wallets, transactions, categories, settings)

    /** Dompet yang dipilih di tab Dompet (dipakai saat kartu di Beranda diketuk). */
    /** Perkenalan hanya untuk pemasangan baru: belum ada nama, dompet tambahan, atau transaksi. Pengguna lama langsung ditandai selesai. */
    suspend fun needsOnboarding(): Boolean {
        if (settings.text(Flags.ONBOARDED) != null) return false
        val wallets = wallets.observeWithBalance(profiles.activeProfileId.first()).first()
        val fresh = settings.displayName.first().isBlank() && wallets.size <= 1 && wallets.all { this.wallets.transactionCount(it.id) == 0 }
        if (!fresh) settings.setText(Flags.ONBOARDED, "1")
        return fresh
    }

    /** Bagian yang dituju dari Semua menu (nama [com.aamnnr.duitku.ui.screens.menu.MenuItem]); dibaca sekali oleh layarnya. */
    val menuFocus = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val walletSelection = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
}

class DuitkuApp : Application() {
    lateinit var container: AppContainer
        private set

    /** Scope seumur proses: kerja latar yang tidak boleh ikut batal saat service/receiver selesai. */
    val appScope = CoroutineScope(SupervisorJob())

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, appScope)
        com.aamnnr.duitku.notif.Notifications.createChannels(this)
        appScope.launch {
            container.profiles.ensureInitialized()
            enableDefaultNotifications()
            runCatching { com.aamnnr.duitku.data.backup.AutoBackup.runIfDue(this@DuitkuApp) }
            // Pastikan pembaca notifikasi bank tersambung (sistem kadang memutusnya diam-diam).
            com.aamnnr.duitku.notif.AutoImport.ensureBound(this@DuitkuApp)
            runCatching { com.aamnnr.duitku.data.repository.AdminFees.applyDue(container, this@DuitkuApp) }
            runCatching { com.aamnnr.duitku.data.repository.Interests.applyDue(container, this@DuitkuApp) }
            runCatching { com.aamnnr.duitku.data.repository.NetWorths.record(container) }
            com.aamnnr.duitku.work.Scheduler.apply(this@DuitkuApp)
            container.notificationDrafts.purgeOld()
        }
        // Periode gaji aktif untuk kode non-UI (worker, widget).
        container.settings.payCycle
            .onEach {
                com.aamnnr.duitku.domain.PayCycle.current = it
                com.aamnnr.duitku.widget.SpendingWidget.refresh(this)
            }
            .launchIn(appScope)
        // Warna widget mengikuti Suasana aplikasi.
        container.settings.appMood
            .distinctUntilChanged()
            .drop(1)
            .onEach {
                com.aamnnr.duitku.widget.DuitkuWidget.refresh(this)
                com.aamnnr.duitku.widget.SpendingWidget.refresh(this)
            }
            .launchIn(appScope)
        // Widget ikut diperbarui beberapa detik setelah data berubah.
        @OptIn(kotlinx.coroutines.FlowPreview::class)
        container.database.syncDao().observeChangeMarker()
            .debounce(3_000)
            .onEach {
                com.aamnnr.duitku.widget.DuitkuWidget.refresh(this)
                com.aamnnr.duitku.widget.SpendingWidget.refresh(this)
            }
            .launchIn(appScope)
    }

    /** Sekali saja: pengingat malam, ringkasan & tagihan, dan peringatan anggaran aktif sejak awal; tetap bisa dimatikan. */
    private suspend fun enableDefaultNotifications() {
        val s = container.settings
        if (s.text(Flags.NOTIF_DEFAULTS) != null) return
        listOf(Flags.DAILY_REMINDER, Flags.SMART_NOTIFS, Flags.BUDGET_ALERTS).forEach { s.setFlag(it, true) }
        s.setText(Flags.NOTIF_DEFAULTS, "1")
    }
}
