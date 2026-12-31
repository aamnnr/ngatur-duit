package com.aamnnr.duitku.domain

import java.time.YearMonth

/**
 * Kekayaan bersih = semua aset (saldo dompet harian + tabungan + investasi) − sisa utang.
 * Investasi dipisah karena tidak bisa langsung dicairkan dan nilainya naik turun, jadi tidak dihitung dana darurat.
 */
data class NetWorth(
    /** Dompet harian (selain tabungan & investasi). */
    val everyday: Long,
    /** Dompet tabungan yang bisa segera dicairkan. */
    val savings: Long,
    /** Dompet investasi (saham, reksa dana, emas, dsb.). */
    val investments: Long,
    val debts: Long,
    /** Uangmu yang masih di orang lain. */
    val receivables: Long = 0,
    /** Uang orang lain yang masih di dompetmu; bukan asetmu. */
    val held: Long = 0,
) {
    val assets: Long get() = everyday + savings + investments + receivables - held
    val net: Long get() = assets - debts

    /** Aset likuid = harian + tabungan (dipakai untuk dana darurat). */
    val liquid: Long get() = everyday + savings - held

    /** Rasio utang terhadap aset dalam persen; null bila tidak ada aset. */
    val debtToAssetPercent: Int? get() = if (assets > 0) ((debts * 100) / assets).toInt() else if (debts > 0) 999 else null

    val level: String get() = when {
        debts <= 0 -> "Tanpa utang"
        net < 0 -> "Utang melebihi aset"
        (debtToAssetPercent ?: 0) <= 50 -> "Sehat"
        else -> "Utang besar"
    }
}

fun netWorth(
    wallets: List<WalletWithBalance>,
    savingsWallets: Set<String>,
    investmentWallets: Set<String>,
    debtRemaining: Long,
    claims: ClaimSummary = ClaimSummary(),
): NetWorth {
    // Saldo negatif (mis. kartu kredit yang dicatat sebagai dompet) tetap dihitung apa adanya.
    val inv = wallets.filter { it.id in investmentWallets }.sumOf { it.balance }
    val sav = wallets.filter { it.id in savingsWallets && it.id !in investmentWallets }.sumOf { it.balance }
    val daily = wallets.filter { it.id !in savingsWallets && it.id !in investmentWallets }.sumOf { it.balance }
    return NetWorth(daily, sav, inv, debtRemaining, claims.receivable, claims.held)
}

/** Riwayat kekayaan bersih per bulan, disimpan sebagai "2026-11=12500000;2026-12=13000000". */
object NetWorthHistory {
    const val KEEP_MONTHS = 24

    fun decode(text: String?): Map<YearMonth, Long> =
        text.orEmpty().split(';').mapNotNull { part ->
            val (k, v) = part.split('=').takeIf { it.size == 2 } ?: return@mapNotNull null
            runCatching { YearMonth.parse(k) to v.toLong() }.getOrNull()
        }.toMap()

    fun encode(history: Map<YearMonth, Long>): String =
        history.entries.sortedBy { it.key }.takeLast(KEEP_MONTHS).joinToString(";") { "${it.key}=${it.value}" }

    /** Nilai bulan [month] selalu ditimpa dengan angka terbaru; bulan lalu tidak berubah lagi. */
    fun record(history: Map<YearMonth, Long>, month: YearMonth, net: Long): Map<YearMonth, Long> = history + (month to net)

    /** Perubahan dibanding akhir bulan sebelumnya yang tercatat; null bila belum ada. */
    fun change(history: Map<YearMonth, Long>, month: YearMonth, net: Long): Long? =
        history.filterKeys { it < month }.maxByOrNull { it.key }?.let { net - it.value }
}
