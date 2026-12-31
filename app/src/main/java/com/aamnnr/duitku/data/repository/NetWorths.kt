package com.aamnnr.duitku.data.repository

import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.NetWorthHistory
import com.aamnnr.duitku.domain.debtProgress
import com.aamnnr.duitku.domain.netWorth
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth

/** Simpan angka kekayaan bersih bulan berjalan (dipanggil saat aplikasi dibuka dan dari kerja harian). */
object NetWorths {
    suspend fun record(c: AppContainer, today: LocalDate = LocalDate.now()) {
        val pid = c.profiles.activeProfileId.first()
        val cycle = c.settings.payCycle.first()
        val debts = c.debts.observeDebts(pid).first()
        val payments = c.debts.observePayments(pid).first()
        val remaining = debts.sumOf { debtProgress(it, payments, cycle.periodOf(today), today).remaining }
        val nw = netWorth(
            c.wallets.observeWithBalance(pid).first(),
            c.settings.savingsWallets(pid).first(),
            c.settings.investmentWallets(pid).first(),
            remaining,
            c.claims.observeSummary(pid).first(),
        )
        val old = c.settings.netWorthHistory(pid).first()
        val updated = NetWorthHistory.encode(NetWorthHistory.record(NetWorthHistory.decode(old), YearMonth.from(today), nw.net))
        if (updated != old) c.settings.setNetWorthHistory(pid, updated)
    }
}
