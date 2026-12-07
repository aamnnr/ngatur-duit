package com.aamnnr.duitku.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.aamnnr.duitku.DuitkuApp
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Backup otomatis harian ke folder pilihan pengguna (folder di HP, atau Google Drive bila muncul di pemilih folder).
 * Data tetap di HP; salinannya tersimpan di luar aplikasi (pengganti sinkron cloud versi lama).
 * Menyimpan satu file per hari ("duitku-backup-YYYY-MM-DD.json") dan menyisakan [KEEP] file terbaru.
 */
object AutoBackup {
    const val KEY_FOLDER = "auto_backup_folder"
    const val KEY_LAST = "auto_backup_last"
    const val KEY_ERROR = "auto_backup_error"
    private const val WORK = "auto_backup"
    private const val PREFIX = "duitku-backup-"
    private const val KEEP = 14
    private const val DAY_MS = 24 * 60 * 60 * 1000L

    /** Simpan folder pilihan (izin akses dipertahankan setelah HP menyala ulang) lalu langsung backup. */
    suspend fun setFolder(context: Context, tree: Uri?) {
        val settings = (context.applicationContext as DuitkuApp).container.settings
        if (tree == null) {
            settings.setText(KEY_FOLDER, "")
            WorkManager.getInstance(context).cancelUniqueWork(WORK)
            return
        }
        context.contentResolver.takePersistableUriPermission(
            tree, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
        )
        settings.setText(KEY_FOLDER, tree.toString())
        schedule(context)
        runNow(context)
    }

    fun schedule(context: Context) {
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK, ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<AutoBackupWorker>(1, TimeUnit.DAYS).build(),
        )
    }

    /** Dipanggil saat aplikasi dibuka: backup bila yang terakhir sudah lebih dari sehari (worker bisa tertunda). */
    suspend fun runIfDue(context: Context) {
        val settings = (context.applicationContext as DuitkuApp).container.settings
        if (settings.text(KEY_FOLDER).isNullOrBlank()) return
        schedule(context)
        val last = settings.text(KEY_LAST)?.toLongOrNull() ?: 0
        if (System.currentTimeMillis() - last > DAY_MS) runNow(context)
    }

    /** Tulis backup hari ini ke folder; catat waktu sukses atau pesan galatnya. */
    suspend fun runNow(context: Context): Boolean {
        val app = context.applicationContext as DuitkuApp
        val settings = app.container.settings
        val folder = settings.text(KEY_FOLDER)?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return false
        return runCatching {
            val resolver = context.contentResolver
            val dir = DocumentsContract.buildDocumentUriUsingTree(folder, DocumentsContract.getTreeDocumentId(folder))
            val name = "$PREFIX${LocalDate.now()}.json"
            val existing = children(context, folder)
            // Satu file per hari: timpa file hari ini bila sudah ada.
            existing.firstOrNull { it.second == name }?.let { DocumentsContract.deleteDocument(resolver, it.first) }
            val file = DocumentsContract.createDocument(resolver, dir, "application/json", name) ?: error("Folder tidak bisa ditulisi")
            BackupService(context, app.container.database).export(file)
            // Sisakan KEEP file terbaru.
            children(context, folder).filter { it.second.startsWith(PREFIX) }.sortedByDescending { it.second }.drop(KEEP)
                .forEach { runCatching { DocumentsContract.deleteDocument(resolver, it.first) } }
            settings.setText(KEY_LAST, System.currentTimeMillis().toString())
            settings.setText(KEY_ERROR, "")
        }.onFailure {
            settings.setText(KEY_ERROR, "Backup gagal: folder tidak bisa diakses. Pilih ulang folder di Pengaturan.")
        }.isSuccess
    }

    /** (uri, nama) setiap file di folder. */
    private fun children(context: Context, tree: Uri): List<Pair<Uri, String>> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        val out = mutableListOf<Pair<Uri, String>>()
        context.contentResolver.query(uri, cols, null, null, null)?.use { c ->
            while (c.moveToNext()) {
                out += DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0)) to (c.getString(1) ?: "")
            }
        }
        return out
    }
}

class AutoBackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        AutoBackup.runNow(applicationContext)
        return Result.success()
    }
}
