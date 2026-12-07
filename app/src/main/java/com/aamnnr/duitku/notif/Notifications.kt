package com.aamnnr.duitku.notif

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aamnnr.duitku.MainActivity
import com.aamnnr.duitku.R
import com.aamnnr.duitku.data.local.NotificationDraftEntity
import com.aamnnr.duitku.ui.formatRupiah

/** Notifikasi milik Duitku: draf auto-import, pengingat malam, peringatan anggaran, ringkasan & tagihan. */
object Notifications {
    const val EXTRA_OPEN = "open"
    const val OPEN_INBOX = "inbox"
    const val OPEN_ADD = "add"
    const val OPEN_PLAN = "plan"
    const val OPEN_INSIGHT = "insight"
    const val OPEN_HOME = "home"
    /** Form pemasukan gaji yang sudah terisi perkiraan & dompet gaji. */
    const val OPEN_SALARY = "salary"
    /** Awalan target untuk gambar yang dibagikan ke Duitku: "shared_image:<uri>". */
    const val OPEN_SHARED_IMAGE = "shared_image:"

    private const val CH_DRAFTS = "drafts"
    private const val CH_REMINDER = "reminder"
    private const val CH_BUDGET = "budget"
    private const val CH_INSIGHT = "insight"

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(
            listOf(
                NotificationChannel(CH_DRAFTS, "Draf dari notifikasi bank", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Transaksi yang terbaca otomatis dan menunggu disetujui" },
                NotificationChannel(CH_REMINDER, "Pengingat mencatat", NotificationManager.IMPORTANCE_DEFAULT),
                NotificationChannel(CH_BUDGET, "Peringatan anggaran", NotificationManager.IMPORTANCE_HIGH),
                NotificationChannel(CH_INSIGHT, "Ringkasan & tagihan", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Rekap mingguan/bulanan, tagihan rutin, dan pencapaian mencatat" },
            ),
        )
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun open(context: Context, target: String, code: Int): PendingIntent =
        PendingIntent.getActivity(
            context, code,
            Intent(context, MainActivity::class.java).putExtra(EXTRA_OPEN, target)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    @Suppress("MissingPermission") // dicek lewat canPost()
    private fun post(context: Context, id: Int, builder: NotificationCompat.Builder) {
        if (!canPost(context)) return
        NotificationManagerCompat.from(context).notify(id, builder.build())
    }

    private fun base(context: Context, channel: String) = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_launcher_monochrome)
        .setColor(0xFF1C1C1E.toInt())
        .setAutoCancel(true)

    /** Notifikasi uji dari Pengaturan, untuk memastikan izin & saluran berfungsi. */
    fun test(context: Context): Boolean {
        if (!canPost(context)) return false
        post(
            context, 9001,
            base(context, CH_REMINDER)
                .setContentTitle("Notifikasi Duitku berfungsi")
                .setContentText("Pengingat dan ringkasan akan muncul seperti ini.")
                .setContentIntent(open(context, OPEN_HOME, 9)),
        )
        return true
    }

    fun draftReady(context: Context, draft: NotificationDraftEntity) {
        val sign = if (draft.type == "INCOME") "+" else "-"
        post(
            context, draft.fingerprint.hashCode(),
            base(context, CH_DRAFTS)
                .setContentTitle("Draf baru dari ${draft.sourceName}")
                .setContentText("$sign${formatRupiah(draft.amount)}${draft.note?.let { " · $it" } ?: ""} — ketuk untuk menyetujui")
                .setContentIntent(open(context, OPEN_INBOX, 1)),
        )
    }

    fun dailyReminder(context: Context, text: String) {
        post(
            context, 2001,
            base(context, CH_REMINDER)
                .setContentTitle("Sudah catat pengeluaran hari ini?")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open(context, OPEN_ADD, 2)),
        )
    }

    fun budgetAlert(context: Context, id: String, title: String, text: String) {
        post(
            context, 3000 + (id.hashCode() and 0xFFFF),
            base(context, CH_BUDGET)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open(context, OPEN_PLAN, 3)),
        )
    }

    fun draftsWaiting(context: Context, count: Int) {
        val text = "$count transaksi dari notifikasi bank menunggu disetujui. Cek sebentar sebelum tidur."
        post(
            context, 2002,
            base(context, CH_REMINDER)
                .setContentTitle("Ada $count draf di Inbox")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open(context, OPEN_INBOX, 4)),
        )
    }

    /** Rekap, tagihan, dan pencapaian. [id] membedakan notifikasi agar tidak saling menimpa. */
    fun insight(context: Context, id: String, title: String, text: String, target: String) {
        post(
            context, 4000 + (id.hashCode() and 0xFFF),
            base(context, CH_INSIGHT)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(open(context, target, 5 + (id.hashCode() and 0xFF))),
        )
    }
}
