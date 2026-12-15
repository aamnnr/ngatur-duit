package com.aamnnr.duitku.work

import com.aamnnr.duitku.data.repository.AdminFees
import com.aamnnr.duitku.data.repository.Interests
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.salaryReminderDigest
import com.aamnnr.duitku.domain.salaryIn
import com.aamnnr.duitku.domain.SALARY_GRACE_DAYS
import com.aamnnr.duitku.domain.effectiveSpendingLimit
import com.aamnnr.duitku.domain.Bucket
import com.aamnnr.duitku.domain.BucketMap
import com.aamnnr.duitku.domain.computeAllocation
import android.content.Context
import kotlinx.coroutines.launch
import android.os.Build
import android.content.Intent
import android.content.BroadcastReceiver
import android.app.PendingIntent
import android.app.AlarmManager
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aamnnr.duitku.DuitkuApp
import com.aamnnr.duitku.data.repository.Flags
import com.aamnnr.duitku.domain.billsDueTomorrow
import com.aamnnr.duitku.domain.budgetProgress
import com.aamnnr.duitku.domain.isCashflow
import com.aamnnr.duitku.domain.midMonthDigest
import com.aamnnr.duitku.domain.monthlyDigest
import com.aamnnr.duitku.domain.streakDays
import com.aamnnr.duitku.domain.streakDigest
import com.aamnnr.duitku.domain.streakMilestones
import com.aamnnr.duitku.domain.weeklyDigest
import com.aamnnr.duitku.domain.computeStats
import com.aamnnr.duitku.notif.Notifications
import com.aamnnr.duitku.ui.formatRupiah
import kotlinx.coroutines.flow.first
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/**
 * Menjadwalkan / membatalkan pekerjaan latar sesuai pengaturan. Dipanggil saat aplikasi dibuka, saat pengaturan
 * berubah, setelah HP menyala ulang, dan setelah jam/zona waktu berubah.
 *
 * Pengingat malam dan kabar pagi memakai AlarmManager (bukan WorkManager): WorkManager ditunda Android saat HP
 * dalam mode hemat daya (Doze) atau aplikasi jarang dibuka, sehingga notifikasi bisa telat berjam-jam atau tidak
 * muncul. Alarm "allow while idle" tetap berbunyi; dengan izin alarm tepat waktu, jamnya presisi.
 */
object Scheduler {
    private const val LEGACY_REMINDER = "daily_reminder"
    private const val LEGACY_EVENING = "evening_check"
    private const val LEGACY_MORNING = "morning_digest"
    private const val BUDGET = "budget_check"
    const val ACTION_EVENING = "com.aamnnr.duitku.action.EVENING_CHECK"
    const val ACTION_MORNING = "com.aamnnr.duitku.action.MORNING_CHECK"

    /** Jam pengingat bawaan (rentang 19.00–20.00). */
    val DEFAULT_REMINDER_TIME: LocalTime = LocalTime.of(19, 30)
    private val MORNING_TIME: LocalTime = LocalTime.of(8, 0)

    suspend fun reminderTime(context: Context): LocalTime =
        (context.applicationContext as DuitkuApp).container.settings.text(Flags.REMINDER_TIME)
            ?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: DEFAULT_REMINDER_TIME

    suspend fun apply(context: Context) {
        val settings = (context.applicationContext as DuitkuApp).container.settings
        val wm = WorkManager.getInstance(context)
        // Jadwal versi lama (WorkManager) dibersihkan; kini lewat alarm.
        listOf(LEGACY_REMINDER, LEGACY_EVENING, LEGACY_MORNING).forEach(wm::cancelUniqueWork)
        val smart = settings.flagNow(Flags.SMART_NOTIFS)
        if (settings.flagNow(Flags.DAILY_REMINDER) || smart) scheduleEvening(context) else cancel(context, ACTION_EVENING)
        if (smart) scheduleMorning(context) else cancel(context, ACTION_MORNING)
        if (settings.flagNow(Flags.BUDGET_ALERTS)) {
            wm.enqueueUniquePeriodicWork(
                BUDGET, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<BudgetCheckWorker>(6, TimeUnit.HOURS).build(),
            )
        } else {
            wm.cancelUniqueWork(BUDGET)
        }
    }

    suspend fun scheduleEvening(context: Context) = setAlarm(context, ACTION_EVENING, reminderTime(context))

    fun scheduleMorning(context: Context) = setAlarm(context, ACTION_MORNING, MORNING_TIME)

    /** Waktu berikutnya untuk [time]: hari ini bila belum lewat, selain itu besok. */
    fun nextAt(time: LocalTime, now: LocalDateTime): LocalDateTime {
        val today = now.toLocalDate().atTime(time)
        return if (today.isAfter(now)) today else today.plusDays(1)
    }

    /** Android 12+: alarm tepat waktu butuh izin yang bisa dicabut pengguna; tanpa izin tetap jalan, sedikit meleset. */
    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun setAlarm(context: Context, action: String, time: LocalTime) {
        val am = context.getSystemService(AlarmManager::class.java)
        val at = nextAt(time, LocalDateTime.now()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = pendingIntent(context, action)
        if (canScheduleExact(context)) {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    private fun cancel(context: Context, action: String) =
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, action))

    private fun pendingIntent(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
        context,
        if (action == ACTION_EVENING) 1 else 2,
        Intent(context, ReminderAlarmReceiver::class.java).setAction(action),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Alarm pengingat berbunyi: jalankan pengecekan, lalu pasang alarm hari berikutnya. */
class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as DuitkuApp
        app.appScope.launch {
            try {
                when (intent.action) {
                    Scheduler.ACTION_EVENING -> runCatching { eveningCheck(app) }
                    Scheduler.ACTION_MORNING -> runCatching { morningCheck(app) }
                }
            } finally {
                // Pasang alarm berikutnya walau pengecekan gagal.
                runCatching {
                    val s = app.container.settings
                    when (intent.action) {
                        Scheduler.ACTION_EVENING ->
                            if (s.flagNow(Flags.DAILY_REMINDER) || s.flagNow(Flags.SMART_NOTIFS)) Scheduler.scheduleEvening(app)
                        Scheduler.ACTION_MORNING -> if (s.flagNow(Flags.SMART_NOTIFS)) Scheduler.scheduleMorning(app)
                    }
                }
                pending.finish()
            }
        }
    }
}

/** Alarm hilang saat HP menyala ulang dan bergeser saat jam/zona waktu diubah: pasang ulang. */
class SystemEventsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        val app = context.applicationContext as DuitkuApp
        app.appScope.launch {
            try {
                runCatching { Scheduler.apply(app) }
                runCatching { AdminFees.applyDue(app.container, app) }
                runCatching { Interests.applyDue(app.container, app) }
                runCatching { com.aamnnr.duitku.data.repository.NetWorths.record(app.container) }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Kirim sekali per hari per jenis, walau pengecekan sempat terjalankan dua kali. */
private suspend fun onceToday(settings: com.aamnnr.duitku.data.repository.SettingsRepository, kind: String): Boolean {
    val key = "notified_${kind}_${LocalDate.now()}"
    if (settings.text(key) != null) return false
    settings.setText(key, "1")
    return true
}

private suspend fun recentItems(c: com.aamnnr.duitku.AppContainer, days: Long): List<com.aamnnr.duitku.domain.TransactionItem> {
    val pid = c.profiles.activeProfileId.first()
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now()
    val from = today.minusDays(days).atStartOfDay(zone).toInstant().toEpochMilli()
    val to = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
    return c.transactions.observeItems(pid, from, to).first()
}

private val reminderLines = listOf(
    "Satu menit sekarang lebih mudah daripada mengingat-ingat besok.",
    "Kopi, parkir, jajan kecil: yang kecil-kecil itu yang sering lupa.",
    "Catat sekarang biar saldo di Duitku sama dengan saldo aslinya.",
    "Tekan + lalu ketik nominalnya. Tiga ketukan saja.",
    "Tidak ada pengeluaran hari ini? Hebat! Buka sebentar agar Koko tahu.",
)

/**
 * Cek malam (bawaan 19.30):
 * - hari gajian & besoknya, gaji periode ini belum dicatat → ingatkan mencatat gaji;
 * - ada draf auto-import menunggu → ingatkan untuk menyetujui;
 * - belum ada pemasukan/pengeluaran hari ini → ingatkan mencatat;
 * - sudah mencatat dan streak menyentuh angka bulat → rayakan (bila "Ringkasan & tagihan" aktif).
 */
suspend fun eveningCheck(context: Context) {
    val c = (context.applicationContext as DuitkuApp).container
    runCatching { AdminFees.applyDue(c, context) }
    runCatching { Interests.applyDue(c, context) }
    runCatching { com.aamnnr.duitku.data.repository.NetWorths.record(c) }
    // Tanpa izin notifikasi jangan memakai jatah "sekali sehari", agar besok tetap dicoba.
    if (!Notifications.canPost(context)) return
    val reminderOn = c.settings.flagNow(Flags.DAILY_REMINDER)
    val smart = c.settings.flagNow(Flags.SMART_NOTIFS)
    val items = recentItems(c, 400)
    val today = LocalDate.now()
    val zone = ZoneId.systemDefault()
    val loggedToday = items.any { it.isCashflow && java.time.Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() == today }
    val pendingDrafts = c.notificationDrafts.pendingCount.first()
    // Gaji: tanggal gajian dan sehari sesudahnya, hanya bila periode ini belum ada pemasukan gaji.
    val cycle = c.settings.payCycle.first()
    // Periode yang dibiayai gaji yang cair hari ini (gaji boleh tercatat s.d. 3 hari sebelum periode).
    val upcoming = cycle.monthOf(today.plusDays(SALARY_GRACE_DAYS))
    val range = cycle.rangeOf(upcoming)
    val dayOfPeriod = today.toEpochDay() - cycle.paydayOf(upcoming).toEpochDay()
    if (reminderOn && !cycle.isCalendar && dayOfPeriod in 0L..1L && salaryIn(items, range, zone) == 0L &&
        onceToday(c.settings, "salary")
    ) {
        val d = salaryReminderDigest(dayOfPeriod)
        Notifications.insight(context, "salary", d.title, d.text, Notifications.OPEN_SALARY)
    }
    when {
        reminderOn && pendingDrafts > 0 && onceToday(c.settings, "evening") ->
            Notifications.draftsWaiting(context, pendingDrafts)
        reminderOn && !loggedToday && onceToday(c.settings, "evening") ->
            Notifications.dailyReminder(context, reminderLines[today.dayOfYear % reminderLines.size])
        smart && loggedToday -> {
            val streak = streakDays(items, today, zone)
            if (streak in streakMilestones && onceToday(c.settings, "streak")) {
                val d = streakDigest(streak)
                Notifications.insight(context, "streak", d.title, d.text, Notifications.OPEN_HOME)
            }
        }
    }
}

/**
 * Kabar pagi (08.00), hanya bila "Ringkasan & tagihan" aktif:
 * tagihan rutin yang biasanya jatuh tempo besok, rekap mingguan (Senin), rekap periode (hari pertama periode),
 * dan kabar tengah periode.
 */
suspend fun morningCheck(context: Context) {
    val c = (context.applicationContext as DuitkuApp).container
    runCatching { AdminFees.applyDue(c, context) }
    runCatching { Interests.applyDue(c, context) }
    runCatching { com.aamnnr.duitku.data.repository.NetWorths.record(c) }
    // Tanpa izin notifikasi jangan memakai jatah "sekali sehari", agar besok tetap dicoba.
    if (!Notifications.canPost(context)) return
    if (c.settings.flagNow(Flags.SMART_NOTIFS) && onceToday(c.settings, "morning")) {
        val today = LocalDate.now()
        val items = recentItems(c, 130)
        val limit = c.settings.monthlyLimit(c.profiles.activeProfileId.first()).first()
        billsDueTomorrow(items, today).forEachIndexed { i, d ->
            Notifications.insight(context, "bill_$i", d.title, d.text, Notifications.OPEN_PLAN)
        }
        val cycle = c.settings.payCycle.first()
        val periodStart = cycle.periodOf(today).start
        val recap = when {
            today == periodStart -> monthlyDigest(items, today, limit, cycle = cycle)
            today.dayOfWeek == DayOfWeek.MONDAY -> weeklyDigest(items, today)
            today == periodStart.plusDays(14) -> midMonthDigest(items, today, limit, cycle = cycle)
            else -> null
        }
        recap?.let { Notifications.insight(context, "recap", it.title, it.text, Notifications.OPEN_INSIGHT) }
    }
}

/** Sisa jadwal WorkManager versi lama: jalankan sekali, jadwal berikutnya lewat alarm. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { eveningCheck(applicationContext) }
        Scheduler.apply(applicationContext)
        return Result.success()
    }
}

class MorningWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        runCatching { morningCheck(applicationContext) }
        Scheduler.apply(applicationContext)
        return Result.success()
    }
}

/** Memberi peringatan saat anggaran atau batas bulanan mencapai 90% dan saat terlampaui (sekali per periode). */
class BudgetCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val c = (applicationContext as DuitkuApp).container
        if (!c.settings.flagNow(Flags.BUDGET_ALERTS)) return Result.success()
        val pid = c.profiles.activeProfileId.first()
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val from = today.minusDays(40).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val items = c.transactions.observeItems(pid, from, to).first()

        suspend fun alertOnce(key: String, title: String, text: String) {
            val k = "alerted_$key"
            if (c.settings.text(k) != null) return
            Notifications.budgetAlert(applicationContext, key, title, text)
            c.settings.setText(k, System.currentTimeMillis().toString())
        }

        c.plans.observeBudgets(pid).first().forEach { b ->
            val p = budgetProgress(b, items, today)
            val level = when { p.ratio >= 1f -> 100; p.ratio >= 0.9f -> 90; else -> return@forEach }
            alertOnce(
                "${b.id}_${p.start}_$level",
                if (level == 100) "Anggaran ${b.name} terlampaui" else "Anggaran ${b.name} hampir habis",
                "Terpakai ${formatRupiah(p.spent)} dari ${formatRupiah(b.amount)}." +
                    if (level == 90) " Aman ${formatRupiah(p.safePerDay(today))} per hari sampai akhir periode." else "",
            )
        }

        val plan = c.settings.allocationPlan(pid).first()
        val range = PayCycle.current.periodOf(today)
        val base = com.aamnnr.duitku.domain.allocationBase(items, range, zone)
        // Jatah "Keinginan" dari rencana alokasi: peringatan di 90% dan saat terlampaui.
        plan?.takeIf { base > 0 }?.let { plan ->
            val cats = c.categories.observeAll(pid).first().filter { it.type == com.aamnnr.duitku.domain.TransactionType.EXPENSE }
            val stored = c.settings.bucketMap(pid).first()
            val mapping = cats.associate { it.id to (stored[it.id] ?: BucketMap.guess(it.name)) }
            val wants = computeAllocation(items, range, plan, mapping).buckets.first { it.bucket == Bucket.WANTS }
            val level = when { wants.ratio >= 1f -> 100; wants.ratio >= 0.9f -> 90; else -> 0 }
            if (level > 0 && wants.allocated > 0) {
                alertOnce(
                    "wants_${range.start}_$level",
                    if (level == 100) "Jatah keinginan habis" else "Jatah keinginan hampir habis",
                    "Terpakai ${formatRupiah(wants.used)} dari ${formatRupiah(wants.allocated)} periode ini." +
                        if (level == 100) " Tahan dulu belanja yang tidak mendesak." else "",
                )
            }
        }

        val limit = effectiveSpendingLimit(plan, base, c.settings.monthlyLimit(pid).first())
        if (limit > 0) {
            val monthStart = com.aamnnr.duitku.domain.PayCycle.current.periodOf(today).start
            val spent = computeStats(items.filter {
                java.time.Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() >= monthStart
            }, monthStart, today).expense
            val ratio = spent.toFloat() / limit
            val level = when { ratio >= 1f -> 100; ratio >= 0.9f -> 90; else -> 0 }
            if (level > 0) {
                alertOnce(
                    "limit_${monthStart}_$level",
                    if (level == 100) "Batas bulanan terlampaui" else "Batas bulanan hampir habis",
                    "Pengeluaran bulan ini ${formatRupiah(spent)} dari batas ${formatRupiah(limit)}.",
                )
            }
        }
        return Result.success()
    }
}
