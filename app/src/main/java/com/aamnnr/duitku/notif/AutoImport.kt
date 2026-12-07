package com.aamnnr.duitku.notif

import com.aamnnr.duitku.data.repository.looksLikeSalary
import com.aamnnr.duitku.data.repository.walletMatchesSource
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.DuitkuApp
import com.aamnnr.duitku.data.local.NotificationDraftEntity
import com.aamnnr.duitku.data.repository.Flags
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.security.MessageDigest

object AutoImport {
    /** Minta sistem menyambungkan ulang pembaca notifikasi bila izin sudah diberikan. */
    fun ensureBound(context: Context) {
        if (!hasPermission(context)) return
        runCatching {
            NotificationListenerService.requestRebind(ComponentName(context, DuitkuNotificationListener::class.java))
        }
    }

    /** Apakah pengguna sudah memberi izin akses notifikasi ke Duitku. */
    fun hasPermission(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(context, DuitkuNotificationListener::class.java).flattenToString()
        return enabled.split(":").any { it == me }
    }

    /**
     * Ubah satu notifikasi menjadi draf di Inbox. Mengembalikan draf bila baru (bukan duplikat).
     * Dompet dicocokkan dari nama sumber (mis. "GoPay"), kategori dari kata kunci merchant.
     */
    suspend fun handle(c: AppContainer, pkg: String, title: String?, text: String?, postedAt: Long): NotificationDraftEntity? {
        val parsed = NotificationParser.parse(pkg, title, text) ?: return null
        val raw = listOfNotNull(title, text).joinToString(" — ").take(500)
        val pid = c.profiles.activeProfileId.first()
        val wallets = c.wallets.observeWithBalance(pid).first()
        val salaryWalletId = c.settings.salaryWallet(pid).first()
        val matches = wallets.filter { w -> walletMatchesSource(w.name, w.institution, parsed.sourceName) }
        // Pemasukan dari bank rekening gaji diarahkan ke dompet gaji (mis. notifikasi "CIMB" → dompet "OctoSav").
        val wallet = matches.firstOrNull { parsed.type == "INCOME" && it.id == salaryWalletId } ?: matches.firstOrNull()
        val categories = c.categories.observeAll(pid).first().filter { it.type.name == parsed.type }
        val postedDate = java.time.Instant.ofEpochMilli(postedAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
        val isSalary = parsed.type == "INCOME" &&
            looksLikeSalary(raw, wallet != null && wallet.id == salaryWalletId, postedDate, c.settings.payCycle.first())
        val salaryCategory = if (isSalary) categories.firstOrNull { it.name.contains("gaji", ignoreCase = true) } else null
        val category = salaryCategory?.id ?: NotificationParser.suggestCategory(raw, categories.map { it.id to it.name })
        // Satu notifikasi bisa diperbarui berkali-kali; sidik jari per menit mencegah draf ganda.
        val fingerprint = sha1("$pkg|${parsed.amount}|${parsed.type}|${parsed.counterpart}|${postedAt / 60_000}")
        val draft = NotificationDraftEntity(
            fingerprint = fingerprint,
            sourcePackage = pkg,
            sourceName = parsed.sourceName,
            rawText = raw,
            type = parsed.type,
            amount = parsed.amount,
            note = if (salaryCategory != null) "Gaji" else parsed.counterpart,
            walletId = wallet?.id,
            categoryId = category,
            confidence = if (category == null) parsed.confidence.coerceAtMost(0.55) else parsed.confidence,
            receivedAt = postedAt,
        )
        return if (c.notificationDrafts.add(draft)) draft else null
    }

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

/**
 * Membaca notifikasi dari aplikasi bank & e-wallet yang dikenal (lihat [NotificationParser.SOURCES]).
 *
 * Agar konsisten:
 * - kerja dijalankan di scope aplikasi, bukan scope service, supaya tidak ikut batal saat service dihentikan;
 * - saat (kembali) tersambung, notifikasi yang masih ada di panel ikut dibaca, jadi yang masuk selama
 *   terputus tidak hilang (sidik jari mencegah draf ganda);
 * - saat terputus, minta sistem menyambungkan ulang;
 * - notifikasi berbentuk daftar (InboxStyle) dibaca per baris, bukan hanya baris pertama.
 */
class DuitkuNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) = process(sbn)

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching { activeNotifications }.getOrNull()?.forEach(::process)
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        requestRebind(ComponentName(this, DuitkuNotificationListener::class.java))
    }

    private fun process(sbn: StatusBarNotification) {
        if (sbn.packageName !in NotificationParser.SOURCES) return
        val n = sbn.notification
        // Ringkasan grup hanya mengulang isi notifikasi anaknya.
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString()
        val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.map { it.toString() }.orEmpty()
        val app = application as DuitkuApp
        app.appScope.launch {
            if (!app.container.settings.flagNow(Flags.AUTO_IMPORT)) return@launch
            // Tiap baris daftar diperlakukan sebagai notifikasi sendiri; bila tidak ada, pakai teks utamanya.
            val texts = if (lines.isNotEmpty()) lines else listOf(text)
            texts.forEachIndexed { i, t ->
                runCatching {
                    AutoImport.handle(app.container, sbn.packageName, title, t, sbn.postTime + i)
                }.getOrNull()?.let { draft -> Notifications.draftReady(app, draft) }
            }
        }
    }
}
