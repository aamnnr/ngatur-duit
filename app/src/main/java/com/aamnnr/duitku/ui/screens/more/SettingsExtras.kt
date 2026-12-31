package com.aamnnr.duitku.ui.screens.more

import com.aamnnr.duitku.ui.components.Reveal
import com.aamnnr.duitku.ui.components.AppDialog
import com.aamnnr.duitku.data.backup.AutoBackup
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.BatteryChargingFull
import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.clickable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aamnnr.duitku.data.backup.BackupService
import com.aamnnr.duitku.data.repository.Flags
import com.aamnnr.duitku.notif.AutoImport
import com.aamnnr.duitku.notif.Notifications
import com.aamnnr.duitku.security.PinSetup
import com.aamnnr.duitku.security.biometricAvailable
import com.aamnnr.duitku.ui.LocalUndo
import com.aamnnr.duitku.ui.appContainer
import com.aamnnr.duitku.widget.DuitkuWidgetReceiver
import com.aamnnr.duitku.widget.SpendingWidgetReceiver
import com.aamnnr.duitku.work.Scheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/** Bagian Pengaturan untuk otomatisasi (auto-import, pengingat, peringatan, widget) serta keamanan & data. */
@Composable
internal fun AutomationAndSecurity(onOpenInsight: () -> Unit) {
    val context = LocalContext.current
    val c = appContainer()
    val scope = rememberCoroutineScope()
    val undo = LocalUndo.current
    val settings = c.settings

    val autoImport by settings.flag(Flags.AUTO_IMPORT).collectAsStateWithLifecycle(false)
    val reminder by settings.flag(Flags.DAILY_REMINDER).collectAsStateWithLifecycle(false)
    val alerts by settings.flag(Flags.BUDGET_ALERTS).collectAsStateWithLifecycle(false)
    val lock by settings.flag(Flags.APP_LOCK).collectAsStateWithLifecycle(false)
    val bio by settings.flag(Flags.BIOMETRIC).collectAsStateWithLifecycle(false)
    val reminderTime by settings.observeText(Flags.REMINDER_TIME).collectAsStateWithLifecycle(null)
    val smart by settings.flag(Flags.SMART_NOTIFS).collectAsStateWithLifecycle(false)
    val shownTime = reminderTime ?: Scheduler.DEFAULT_REMINDER_TIME.toString()

    // Izin akses notifikasi dicek ulang setiap kembali ke layar ini (setelah dari pengaturan sistem).
    var resumeTick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        resumeTick++
        onPauseOrDispose { }
    }
    val listenerGranted = remember(resumeTick) { AutoImport.hasPermission(context) }
    val canNotify = remember(resumeTick) { Notifications.canPost(context) }
    val exactAlarms = remember(resumeTick) { Scheduler.canScheduleExact(context) }
    val batteryFree = remember(resumeTick) {
        context.getSystemService(android.os.PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }

    var pinSetup by remember { mutableStateOf(false) }
    var timeDialog by remember { mutableStateOf(false) }
    var backupDialog by remember { mutableStateOf(false) }

    fun setFlag(key: String, on: Boolean) = scope.launch {
        settings.setFlag(key, on)
        Scheduler.apply(context)
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    fun ensureNotifPermission() {
        if (Build.VERSION.SDK_INT >= 33 && !Notifications.canPost(context)) {
            notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) undo.run("Backup tersimpan") {
            withContext(Dispatchers.IO) { BackupService(context, c.database).export(uri) }
        }
    }
    val autoFolder by settings.observeText(AutoBackup.KEY_FOLDER).collectAsStateWithLifecycle(null)
    val autoLast by settings.observeText(AutoBackup.KEY_LAST).collectAsStateWithLifecycle(null)
    val autoError by settings.observeText(AutoBackup.KEY_ERROR).collectAsStateWithLifecycle(null)
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) undo.run("Backup otomatis aktif") { withContext(Dispatchers.IO) { AutoBackup.setFolder(context, uri) } }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val result = runCatching { withContext(Dispatchers.IO) { BackupService(context, c.database).restore(uri) } }
            undo.run(
                result.fold(
                    { "Dipulihkan: ${it.transactions} transaksi, ${it.wallets} dompet" },
                    { "Gagal memulihkan: file bukan backup Duitku yang valid" },
                ),
            ) {}
        }
    }

    Group("Otomatis") {
        SettingRow(
            Icons.Outlined.NotificationsActive,
            "Auto-import notifikasi bank",
            value = when {
                !autoImport -> null
                listenerGranted -> "Aktif"
                else -> "Izin belum diberikan"
            },
            checked = autoImport && listenerGranted,
            onClick = {
                if (autoImport && listenerGranted) {
                    setFlag(Flags.AUTO_IMPORT, false)
                } else {
                    setFlag(Flags.AUTO_IMPORT, true)
                    ensureNotifPermission()
                    if (!listenerGranted) {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
            },
        )
        SettingRow(
            Icons.Outlined.Alarm,
            "Pengingat malam",
            value = if (reminder) "Jam $shownTime, bila belum mencatat" else null,
            checked = reminder,
            onClick = {
                if (!reminder) ensureNotifPermission()
                setFlag(Flags.DAILY_REMINDER, !reminder)
            },
        )
        Reveal(reminder) {
            SettingRow(Icons.Outlined.Alarm, "Ubah jam pengingat", value = shownTime, onClick = { timeDialog = true })
        }
        SettingRow(
            Icons.Outlined.Insights,
            "Ringkasan & tagihan",
            value = if (smart) "Rekap mingguan, tagihan, streak" else null,
            checked = smart,
            onClick = {
                if (!smart) ensureNotifPermission()
                setFlag(Flags.SMART_NOTIFS, !smart)
            },
        )
        SettingRow(
            Icons.Outlined.TrackChanges,
            "Peringatan anggaran",
            value = if (alerts) "Saat 90% & terlampaui" else null,
            checked = alerts,
            onClick = {
                if (!alerts) ensureNotifPermission()
                setFlag(Flags.BUDGET_ALERTS, !alerts)
            },
        )
        // Keandalan: tiga hal yang paling sering membuat notifikasi & deteksi pembayaran "kadang muncul kadang tidak".
        SettingRow(
            Icons.Outlined.NotificationsActive,
            "Izin notifikasi",
            value = if (canNotify) "Diizinkan" else "Belum diizinkan · ketuk",
            onClick = {
                if (Build.VERSION.SDK_INT >= 33 && !canNotify) {
                    ensureNotifPermission()
                } else {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            SettingRow(
                Icons.Outlined.Alarm,
                "Alarm tepat waktu",
                value = if (exactAlarms) "Aktif" else "Mati · pengingat bisa meleset · ketuk",
                onClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                },
            )
        }
        SettingRow(
            Icons.Outlined.BatteryChargingFull,
            "Bebas optimasi baterai",
            value = if (batteryFree) "Aktif" else "Mati · deteksi bank bisa terhenti · ketuk",
            onClick = {
                val intent = if (batteryFree) {
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                } else {
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, android.net.Uri.parse("package:${context.packageName}"))
                }
                runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            },
        )
        SettingRow(
            Icons.Outlined.NotificationsActive,
            "Kirim notifikasi uji",
            onClick = {
                val sent = Notifications.test(context)
                if (!sent) undo.run("Notifikasi belum diizinkan. Ketuk \"Izin notifikasi\" dulu.") {}
            },
        )
        fun pinWidget(receiver: Class<*>) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, receiver)
            val pinned = Build.VERSION.SDK_INT >= 26 && manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(provider, null, null)
            if (!pinned) {
                undo.run("Tahan layar utama → Widget → pilih Duitku") {}
            }
        }
        SettingRow(
            Icons.Outlined.Widgets,
            "Widget saldo & catat cepat",
            onClick = { pinWidget(DuitkuWidgetReceiver::class.java) },
        )
        SettingRow(
            Icons.Outlined.Widgets,
            "Widget pengeluaran",
            value = "Hari · Minggu · Bulan",
            onClick = { pinWidget(SpendingWidgetReceiver::class.java) },
        )
    }

    Group("Keamanan dan data") {
        SettingRow(
            Icons.Outlined.Lock,
            "Kunci dengan PIN",
            value = if (lock) "Aktif" else null,
            checked = lock,
            onClick = {
                if (lock) {
                    scope.launch {
                        settings.setFlag(Flags.APP_LOCK, false)
                        settings.setFlag(Flags.BIOMETRIC, false)
                    }
                } else {
                    pinSetup = true
                }
            },
        )
        val activity = context as? FragmentActivity
        Reveal(lock && activity != null) {
            val available = activity != null && biometricAvailable(activity)
            SettingRow(
                Icons.Outlined.Fingerprint, "Buka dengan sidik jari / wajah",
                value = if (available) null else "Belum tersedia. Daftarkan sidik jari atau wajah di Pengaturan HP",
                checked = bio && available,
                onClick = { if (available) scope.launch { settings.setFlag(Flags.BIOMETRIC, !bio) } },
            )
        }
        val autoOn = !autoFolder.isNullOrBlank()
        SettingRow(
            Icons.Outlined.Backup,
            "Backup otomatis harian",
            value = when {
                !autoOn -> "Pilih folder (di HP atau Google Drive)"
                !autoError.isNullOrBlank() -> autoError
                else -> autoLast?.toLongOrNull()?.let { "Terakhir ${backupAge(it)}" } ?: "Menunggu backup pertama"
            },
            checked = autoOn,
            onClick = {
                if (autoOn) scope.launch { AutoBackup.setFolder(context, null) } else folderPicker.launch(null)
            },
        )
        Reveal(autoOn) {
            SettingRow(Icons.Outlined.CloudUpload, "Backup sekarang", onClick = {
                undo.run("Backup selesai") { withContext(Dispatchers.IO) { AutoBackup.runNow(context) } }
            })
        }
        SettingRow(Icons.Outlined.CloudUpload, "Backup manual dan restore", value = "File JSON", onClick = { backupDialog = true })
        SettingRow(Icons.Outlined.FileDownload, "Ekspor PDF / Excel", value = "Lewat Insight", onClick = onOpenInsight)
    }

    if (pinSetup) {
        Dialog(onDismissRequest = { pinSetup = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            PinSetup(
                onDone = { hash ->
                    scope.launch {
                        settings.setText(Flags.PIN_HASH, hash)
                        settings.setFlag(Flags.APP_LOCK, true)
                    }
                    pinSetup = false
                    undo.run("PIN aktif. Duitku terkunci saat dibuka.") {}
                },
                onCancel = { pinSetup = false },
            )
        }
    }

    if (timeDialog) {
        val options = listOf("19:00", "19:30", "20:00", "21:00", "22:00")
        AppDialog(
            onDismissRequest = { timeDialog = false },
            title = { Text("Jam pengingat") },
            text = {
                Column {
                    options.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().clickable {
                                scope.launch {
                                    settings.setText(Flags.REMINDER_TIME, t)
                                    Scheduler.apply(context)
                                }
                                timeDialog = false
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = shownTime == t, onClick = null)
                            Text(t)
                        }
                    }
                    Text("Muncul hanya bila hari itu belum ada pemasukan/pengeluaran, atau ada draf menunggu di Inbox.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = { TextButton(onClick = { timeDialog = false }) { Text("Tutup") } },
        )
    }

    if (backupDialog) {
        AppDialog(
            onDismissRequest = { backupDialog = false },
            title = { Text("Backup dan restore") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup menyimpan semua profil, dompet, kategori, transaksi, anggaran, tabungan, utang, piutang, dan titipan ke satu file JSON. Simpan di Drive atau tempat aman.")
                    Text("Restore menggabungkan isi file dengan data di HP ini (berdasarkan id); data yang sudah ada tidak hilang.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    backupDialog = false
                    exportLauncher.launch("duitku-backup-${LocalDate.now()}.json")
                }) { Text("Buat backup") }
            },
            dismissButton = {
                TextButton(onClick = {
                    backupDialog = false
                    restoreLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                }) { Text("Restore") }
            },
        )
    }
}

/** "baru saja", "3 jam lalu", "2 hari lalu". */
internal fun backupAge(millis: Long): String {
    val minutes = (System.currentTimeMillis() - millis) / 60_000
    return when {
        minutes < 1 -> "baru saja"
        minutes < 60 -> "$minutes menit lalu"
        minutes < 24 * 60 -> "${minutes / 60} jam lalu"
        else -> "${minutes / (24 * 60)} hari lalu"
    }
}
