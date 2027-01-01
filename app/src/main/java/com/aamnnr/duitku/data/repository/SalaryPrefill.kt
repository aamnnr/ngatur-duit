package com.aamnnr.duitku.data.repository

import com.aamnnr.duitku.AppContainer
import com.aamnnr.duitku.domain.PayCycle
import com.aamnnr.duitku.domain.TransactionType
import com.aamnnr.duitku.domain.isRoutineIncome
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Isian form "Catat gaji": kategori gaji, dompet gaji, catatan bulan. Nominal diisi sendiri (gaji bersih). */
data class SalaryPrefill(val categoryId: String?, val walletId: String?, val note: String)

suspend fun salaryPrefill(c: AppContainer, today: LocalDate = LocalDate.now()): SalaryPrefill {
    val pid = c.profiles.activeProfileId.first()
    val cycle = c.settings.payCycle.first()
    val incomeCats = c.categories.observeAll(pid).first().filter { it.type == TransactionType.INCOME }
    val category = incomeCats.firstOrNull { it.name.contains("gaji", ignoreCase = true) }
        ?: incomeCats.firstOrNull { isRoutineIncome(it.name) }
    val wallets = c.wallets.observeWithBalance(pid).first()
    val walletId = c.settings.salaryWallet(pid).first()?.takeIf { id -> wallets.any { it.id == id } }
    // Gaji yang cair di awal periode adalah gaji untuk bulan sebelumnya.
    val month = cycle.monthOf(today).let { if (cycle.isCalendar) it else it.minusMonths(1) }
    val monthName = month.month.getDisplayName(TextStyle.FULL, Locale.forLanguageTag("id-ID"))
    return SalaryPrefill(
        categoryId = category?.id,
        walletId = walletId,
        note = "Gaji ${monthName.replaceFirstChar { it.uppercase() }} ${month.year}",
    )
}

/** Bank yang namanya di notifikasi berbeda dengan nama produk/rekening yang biasa dipakai sebagai nama dompet. */
private val bankAliases = mapOf(
    "CIMB" to listOf("octo", "cimb"),
    "Mandiri" to listOf("livin", "mandiri"),
    "BNI" to listOf("wondr", "bni"),
    "BRI" to listOf("brimo", "bri"),
    "BCA" to listOf("bca", "blu"),
    "BSI" to listOf("byond", "bsi"),
    "Permata" to listOf("permata"),
    "Danamon" to listOf("d-bank", "danamon"),
)

/** Apakah dompet ini kemungkinan rekening dari bank [source] (cocok nama, institusi, atau alias produk). */
fun walletMatchesSource(name: String, institution: String?, source: String): Boolean {
    val hay = "$name ${institution.orEmpty()}".lowercase()
    if (hay.contains(source.lowercase())) return true
    return bankAliases[source]?.any { hay.contains(it) } == true
}

private val salaryWords = listOf("gaji", "salary", "payroll", "upah", "thp")

/** Tanda bahwa pemasukan dari notifikasi bank adalah gaji: kata kunci, atau masuk ke dompet gaji di sekitar tanggal gajian. */
fun looksLikeSalary(text: String, intoSalaryWallet: Boolean, date: LocalDate, cycle: PayCycle): Boolean {
    val t = text.lowercase()
    if (salaryWords.any { it in t }) return true
    if (!intoSalaryWallet || cycle.isCalendar) return false
    val start = cycle.periodOf(date).start
    return date.toEpochDay() - start.toEpochDay() in 0..3
}
