package com.aamnnr.duitku.ui.screens.assistant

import com.aamnnr.duitku.ui.components.ActionButton
import com.aamnnr.duitku.ui.components.AppDialog
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Persetujuan sebelum fitur AI (asisten, scan struk) dipakai; diminta ulang bila data yang dikirim bertambah. */
@Composable
fun AiConsentDialog(onAgree: () -> Unit, onCancel: () -> Unit, cancelLabel: String = "Batal") {
    AppDialog(
        onDismissRequest = onCancel,
        title = { Text("Sebelum memakai AI") },
        icon = "shield",
        text = {
            Text(
                "Yang dikirim ke Google Gemini melalui server AI Duitku (Cloudflare):\n" +
                    "• pesan atau foto struk yang kamu kirim\n" +
                    "• nama kategori, dompet, dan target tabungan\n" +
                    "• ringkasan per periode gajian (periode ini dan 3 sebelumnya): total pemasukan, " +
                    "pengeluaran per kategori, rencana alokasi, perkiraan sampai gajian, skor kesehatan\n" +
                    "• total saldo dompet harian dan total tabungan (tanpa nama rekening)\n" +
                    "• utang & cicilan: jenis, sisa, cicilan per bulan, dan rasio cicilan (tanpa nama utang)\n" +
                    "• kekayaan bersih: total aset, investasi, utang, dan riwayat 6 bulan (piutang dan titipan hanya ikut di dalam totalnya)\n\n" +
                    "Isi catatan transaksi dan saldo per dompet tidak dikirim. Semua angka dihitung di HP.\n\n" +
                    "Karena memakai layanan gratis, Google dapat memakai data ini untuk meningkatkan layanannya. " +
                    "Hindari mengirim data sensitif seperti nomor rekening atau PIN.",
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        },
        confirmButton = { ActionButton(onClick = onAgree) { Text("Setuju") } },
        dismissButton = { ActionButton(onClick = onCancel) { Text(cancelLabel) } },
    )
}
