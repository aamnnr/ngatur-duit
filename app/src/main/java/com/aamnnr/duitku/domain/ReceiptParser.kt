package com.aamnnr.duitku.domain

import java.time.LocalDate

/** Sepotong teks hasil OCR beserta letaknya di foto (piksel). */
data class OcrLine(val text: String, val left: Int, val top: Int, val bottom: Int)

data class ParsedReceipt(
    val merchant: String?,
    val total: Long?,
    /** true = tidak ada baris "Total"; [total] hanya angka terbesar yang masuk akal. */
    val guessed: Boolean,
    val date: LocalDate?,
    val items: List<Pair<String, Long>>,
)

/** Membaca struk Indonesia dari teks OCR, sepenuhnya di HP. */
object ReceiptParser {
    private val money = Regex("""(?<![\d.,])(\d{1,3}(?:[.,]\d{3})+|\d{3,8})(?:[.,]\d{2})?(?![\d.,]*\d)""")
    private val strongTotal = listOf("grand total", "total bayar", "total belanja", "total tagihan", "total pembayaran", "total harga", "total akhir", "jumlah transfer", "total transaksi")
    private val weakTotal = Regex("""\b(total|jumlah|nominal)\b""")
    private val notTotal = listOf("sub total", "subtotal", "total item", "total qty", "total diskon", "total disc", "total hemat", "total pajak", "total ppn", "total poin", "total point", "jumlah item", "jumlah barang", "total barang")
    private val payment = listOf("tunai", "cash", "kembali", "change", "debit", "kredit", "bayar", "qris", "gopay", "ovo", "dana", "shopeepay")
    private val notItem = listOf("ppn", "pajak", "tax", "service", "diskon", "disc", "hemat", "voucher", "poin", "point", "npwp", "telp", "tlp", "phone", "jl.", "jalan", "kasir", "cashier", "no.", "struk", "dpp", "pembulatan")
    private val months = listOf("jan", "feb", "mar", "apr", "mei", "jun", "jul", "agu", "sep", "okt", "nov", "des")
    private val monthAlias = mapOf("may" to 5, "aug" to 8, "oct" to 10, "dec" to 12, "ags" to 8, "agt" to 8)

    /** OCR memisahkan kolom nama dan harga; satukan lagi potongan yang tingginya sejajar. */
    fun rows(lines: List<OcrLine>): List<String> {
        val rows = mutableListOf<MutableList<OcrLine>>()
        lines.filter { it.text.isNotBlank() }.sortedBy { it.top + it.bottom }.forEach { l ->
            val center = (l.top + l.bottom) / 2
            val row = rows.lastOrNull()?.takeIf { r ->
                val first = r.first()
                kotlin.math.abs((first.top + first.bottom) / 2 - center) < minOf(first.bottom - first.top, l.bottom - l.top) * 0.6
            }
            if (row != null) row += l else rows += mutableListOf(l)
        }
        return rows.map { r -> r.sortedBy { it.left }.joinToString("  ") { it.text.trim() } }
    }

    fun parse(rows: List<String>, today: LocalDate): ParsedReceipt {
        // "Rp 25. 000" dan "25 .000" hasil OCR dirapatkan dulu.
        val clean = rows.map { it.replace(Regex("""(?<=\d)\s*([.,])\s*(?=\d{3}(?!\d))"""), "$1") }
        val lower = clean.map { it.lowercase() }
        val totalAt = totalRow(clean, lower)
        val total = totalAt?.let { amountAt(clean, it) }
        val fallback = if (total == null) guess(clean, lower) else null
        val end = totalAt ?: clean.size
        return ParsedReceipt(
            merchant = merchant(clean, lower),
            total = total ?: fallback,
            guessed = total == null && fallback != null,
            date = lower.firstNotNullOfOrNull { date(it, today) },
            items = clean.take(end).mapIndexedNotNull { i, r -> if (date(lower[i], today) != null) null else item(r, lower[i], total ?: fallback) },
        )
    }

    private fun totalRow(rows: List<String>, lower: List<String>): Int? {
        fun ok(i: Int) = notTotal.none { it in lower[i] } && amountAt(rows, i) != null
        return lower.indices.lastOrNull { i -> strongTotal.any { it in lower[i] } && ok(i) }
            ?: lower.indices.lastOrNull { i -> weakTotal.containsMatchIn(lower[i]) && ok(i) }
    }

    /** Angka di baris itu, atau di baris berikutnya bila barisnya hanya berisi angka. */
    private fun amountAt(rows: List<String>, i: Int): Long? =
        amounts(rows[i]).lastOrNull() ?: rows.getOrNull(i + 1)?.takeIf { r -> r.count(Char::isLetter) <= 3 }?.let { amounts(it).lastOrNull() }

    private fun amounts(row: String): List<Long> = money.findAll(row).mapNotNull { m ->
        m.groupValues[1].filter(Char::isDigit).toLongOrNull()?.takeIf { it in 100..99_999_999 }
    }.toList()

    /** Tanpa baris total: angka berformat ribuan terbesar, selain uang tunai dan kembalian. */
    private fun guess(rows: List<String>, lower: List<String>): Long? = rows.indices
        .filter { i -> payment.none { it in lower[i] } && notItem.none { it in lower[i] } }
        .flatMap { i -> money.findAll(rows[i]).filter { '.' in it.groupValues[1] || ',' in it.groupValues[1] }.toList() }
        .mapNotNull { it.groupValues[1].filter(Char::isDigit).toLongOrNull() }
        .maxOrNull()

    private fun merchant(rows: List<String>, lower: List<String>): String? = rows.indices.take(6).firstOrNull { i ->
        rows[i].count(Char::isLetter) >= 3 && rows[i].count(Char::isDigit) <= 3 &&
            notItem.none { it in lower[i] } && payment.none { Regex("\\b$it\\b").containsMatchIn(lower[i]) } && !weakTotal.containsMatchIn(lower[i])
    }?.let { rows[it].trim().take(40) }

    private fun item(row: String, lower: String, total: Long?): Pair<String, Long>? {
        if (notItem.any { it in lower } || notTotal.any { it in lower } || payment.any { Regex("\\b$it\\b").containsMatchIn(lower) }) return null
        val last = money.findAll(row).lastOrNull() ?: return null
        val amount = last.groupValues[1].filter(Char::isDigit).toLongOrNull() ?: return null
        // Harga ada di ujung kanan baris; angka di tengah biasanya kode barang atau alamat.
        if (last.range.last < row.trimEnd().length - 1 || amount < 100 || (total != null && amount > total)) return null
        val name = row.substring(0, last.range.first)
            .replace(Regex("""(?i)\brp\.?\s*$"""), "")
            .replace(Regex("""[\d.,\sxX@*]+$"""), "").trim()
        return if (name.count(Char::isLetter) >= 3) name.take(40) to amount else null
    }

    private fun date(row: String, today: LocalDate): LocalDate? {
        fun make(y: Int, m: Int, d: Int) = runCatching { LocalDate.of(if (y < 100) 2000 + y else y, m, d) }.getOrNull()
            // Tanggal di masa depan atau lebih dari setahun lalu hampir pasti salah baca.
            ?.takeIf { it <= today && it > today.minusYears(1) }
        Regex("""\b(20\d{2})[-/.](\d{1,2})[-/.](\d{1,2})\b""").find(row)?.destructured?.let { (y, m, d) -> make(y.toInt(), m.toInt(), d.toInt())?.let { return it } }
        Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](20\d{2}|\d{2})\b""").find(row)?.destructured?.let { (d, m, y) -> make(y.toInt(), m.toInt(), d.toInt())?.let { return it } }
        Regex("""\b(\d{1,2})[\s-]+([a-z]{3})[a-z]*[\s-]+(20\d{2}|\d{2})\b""").find(row)?.destructured?.let { (d, mon, y) ->
            val m = monthAlias[mon] ?: (months.indexOf(mon) + 1)
            if (m > 0) return make(y.toInt(), m, d.toInt())
        }
        return null
    }

    private val hints = listOf(
        listOf("makan", "minum", "jajan", "kopi") to listOf("resto", "warung", "cafe", "kafe", "kopi", "coffee", "bakso", "ayam", "nasi", "mie", "pizza", "burger", "kfc", "mcd", "bakery", "roti", "solaria", "hokben"),
        listOf("belanja", "harian", "sembako", "kebutuhan") to listOf("indomaret", "indomarco", "alfamart", "alfamidi", "sumber alfaria", "superindo", "super indo", "hypermart", "transmart", "lotte", "minimarket", "swalayan", "supermarket", "mart"),
        listOf("transport", "bensin", "bbm", "kendaraan") to listOf("pertamina", "spbu", "shell", "pertalite", "pertamax", "parkir", "tol", "bengkel"),
        listOf("kesehatan", "obat") to listOf("apotek", "apotik", "farma", "klinik", "guardian", "watson", "rumah sakit"),
        listOf("tagihan", "listrik") to listOf("pln", "token listrik", "pdam", "indihome", "telkom"),
    )

    /** Tebak kategori pengeluaran dari nama toko lalu isi struk; null bila tidak yakin. [categories] = id → nama. */
    fun guessCategory(merchant: String?, rows: List<String>, categories: List<Pair<String, String>>): String? {
        fun find(text: String): String? = hints.firstNotNullOfOrNull { (names, words) ->
            if (words.none { Regex("\\b${Regex.escape(it)}").containsMatchIn(text) }) null
            else names.firstNotNullOfOrNull { n -> categories.firstOrNull { it.second.contains(n, true) }?.first }
        }
        return merchant?.lowercase()?.let(::find) ?: find(rows.joinToString("\n").lowercase())
    }
}
