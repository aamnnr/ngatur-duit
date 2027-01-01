package com.aamnnr.duitku.notif

/** Hasil baca satu notifikasi transaksi. */
data class ParsedNotification(
    val sourceName: String,
    /** "INCOME" atau "EXPENSE". */
    val type: String,
    val amount: Long,
    /** Merchant / lawan transaksi bila terbaca, mis. "Kopi Kenangan". */
    val counterpart: String?,
    val confidence: Double,
)

/**
 * Membaca notifikasi bank & e-wallet Indonesia menjadi draf transaksi. Kotlin murni (tanpa Android)
 * agar mudah diuji. Yang dibaca hanya aplikasi keuangan yang dikenal [FinanceApps] atau dipilih pengguna.
 */
object NotificationParser {

    /** Package aplikasi keuangan → nama tampilan (juga dipakai mencocokkan nama dompet). */
    val SOURCES: Map<String, String> = mapOf(
        "com.bca" to "BCA",
        "com.bca.mybca.omni.android" to "BCA",
        "com.bcadigital.blu" to "blu",
        "id.co.bri.brimo" to "BRI",
        "id.bmri.livin" to "Mandiri",
        "id.bni.wondr" to "BNI",
        "src.com.bni" to "BNI",
        "co.id.bankbsi.superapp" to "BSI",
        "id.co.cimbniaga.mobile.android" to "CIMB",
        "com.btpn.dc" to "Jenius",
        "com.bnc.finance" to "Neo",
        "com.alloapp.yump" to "Allo",
        "id.co.bankbkemobile.digitalbank" to "Krom",
        "com.gojek.gopay" to "GoPay",
        "com.gojek.app" to "GoPay",
        "com.gojek.gopaymerchant" to "GoPay",
        "id.dana" to "DANA",
        "com.shopeepay.id" to "ShopeePay",
        "com.shopee.id" to "ShopeePay",
        "ovo.id" to "OVO",
        "com.telkom.mwallet" to "LinkAja",
    )

    private val amountRegex = Regex(
        """(?i)(?:rp\.?|idr)\s?([0-9]{1,3}(?:[.,][0-9]{3})+|[0-9]+)(?:[.,]([0-9]{2}))?(?![0-9])""",
    )

    /** Selalu ditolak: kode rahasia dan transaksi yang tidak terjadi. */
    private val rejectWords = listOf(
        "otp", "kode verifikasi", "kode rahasia", "jangan berikan", "verification code",
        "gagal", "dibatalkan", "ditolak", "tidak berhasil", "menunggu pembayaran",
        "akan jatuh tempo", "segera bayar", "tagihan anda sebesar",
    )

    /** Kata promosi: ditolak hanya bila tidak ada tanda transaksi yang benar-benar terjadi. */
    private val promoWords = listOf(
        "promo", "diskon", "voucher", "cashback hingga", "dapatkan", "hemat hingga", "gratis",
        "limit", "pinjaman", "cicilan 0", "pending", "jatuh tempo",
    )

    /** Tanda transaksi sudah terjadi (mengalahkan kata promosi di notifikasi yang sama). */
    private val doneWords = listOf(
        "berhasil", "sukses", "telah", "sudah", "dana masuk", "uang masuk", "diterima", "terkirim", "menerima", "dibayar",
        "bertambah", "masuk ke", "sudah masuk",
    )

    /** Sumber yang saldonya bertambah saat "top up berhasil"; di aplikasi bank artinya uang keluar. */
    private val eWallets = setOf("GoPay", "DANA", "ShopeePay", "OVO", "LinkAja", "AstraPay", "DOKU", "i.saku", "Sakuku", "Flip")

    /** Satu petunjuk arah uang; makin besar [weight], makin pasti. */
    private class Clue(val weight: Int, pattern: String) {
        val regex = Regex("(?i)$pattern")
    }

    private const val ACCOUNT = "(?:rekening|rek|akun|saldo|tabungan|taplus|dompet|kartu)"
    private const val MINE = "(?:anda|kamu|saya|milikmu)"

    // Bobot 6: kalimatnya menyebut sisi rekening pengguna. Bobot 3: kata kerja transaksi. Bobot 1: petunjuk lemah.
    private val incomeClues = listOf(
        Clue(6, """\bmenerima\b|\bterima\s+(?:uang|dana|transfer|saldo|kiriman|rp|idr)"""),
        Clue(6, """\bditerima\s+dari\b"""),
        Clue(6, """\bke(?:pada)?\s+(?:$ACCOUNT\b(?:(?!\bdari\b)[^.]){0,40}\b)?$MINE\b|\bke\s+${ACCOUNT}mu\b"""),
        Clue(6, """\bbertambah\b|\bdikreditkan\b|\bcredited\b|\breceived\b|\bincoming\b"""),
        Clue(6, """(?:^|\s)\+\s?(?:rp|idr)"""),
        Clue(6, """\b(?:transaksi|mutasi|dana|uang)\s+kredit\b|(?<!\bkartu\s)\bkredit\s+(?:rp|idr|sebesar|senilai)|\brefund\b|\bpengembalian dana\b"""),
        Clue(3, """\b(?:uang|dana|transfer|saldo|gaji|pembayaran)\b[^.]{0,80}\bmasuk\b|\bmasuk ke\b"""),
        Clue(3, """\bditerima\b(?!\s+(?:oleh\b|[a-z]+\b(?<!\bdi|\bke|\bpada|\bsebesar|\bsenilai|\bdengan|\brp|\bidr)))"""),
        Clue(3, """\b(?:kiriman|dapat)\s+(?:uang|dana|transfer)\b|\bcashback\s+(?:sebesar|senilai|rp|idr)"""),
        Clue(1, """\bdari\s+(?!$ACCOUNT\b)"""),
    )

    private val expenseClues = listOf(
        Clue(6, """\bdari\s+(?:$ACCOUNT\b(?:(?!\bke\b)[^.]){0,40}\b$MINE\b|${ACCOUNT}mu\b)"""),
        Clue(6, """\bberkurang\b|\bdidebit|\bdebited\b|\b(?:transaksi|mutasi)\s+debit\b|\bdebit\s+(?:rp|idr|sebesar|senilai)"""),
        Clue(6, """(?:^|\s)-\s?(?:rp|idr)"""),
        Clue(3, """\b(?:transfer|uang|dana)\s+keluar\b|\bterkirim\b|\bditerima\s+oleh\b"""),
        Clue(3, """\b(?:transfer|kirim|mengirim|dikirim)\b[^.]{0,80}?\bke(?:pada)?\s+(?!${ACCOUNT}(?:mu)?\b|$MINE\b)"""),
        Clue(3, """\b$MINE\s+(?:telah\s+|sudah\s+|berhasil\s+)?(?:bayar|membayar|mengirim|transfer|mentransfer|melakukan|membeli)\b|\btelah melakukan\b"""),
        Clue(3, """\bpembayaran\b(?!\s+(?:diterima|masuk|dari)\b)|\bdibayar(?:kan)?\b|\bpembelian\b|\btarik tunai\b|\bpenarikan\b"""),
        Clue(3, """\btransaksi\s+(?:di|pada|kartu|qris)\b|\bkartu kredit\b|\btop.?up\s+(?:pulsa|token|game|diamond|paket)"""),
        Clue(1, """\bbayar\b|\bqris\b|\bke\s+(?!$ACCOUNT|$MINE\b)"""),
    )
    private val topUp = Regex("""(?i)\btop.?up\b(?!\s+(?:pulsa|token|game|diamond|paket))|\bisi saldo\b""")

    /** [sourceName] diisi untuk aplikasi di luar [SOURCES] yang dikenali dari namanya atau dipilih pengguna. */
    fun parse(packageName: String, title: String?, text: String?, sourceName: String? = SOURCES[packageName]): ParsedNotification? {
        val source = sourceName ?: return null
        // Spasi khusus (mis. "Rp\u00A050.000") disamakan agar nominalnya terbaca.
        val full = listOfNotNull(title, text).joinToString(". ").replace(Regex("""[\s\u00A0\u202F\u2007]+"""), " ").trim()
        if (full.isEmpty()) return null
        val lower = full.lowercase()

        if (rejectWords.any { it in lower }) return null
        val done = doneWords.any { it in lower }
        if (!done && promoWords.any { it in lower }) return null
        val amount = parseAmount(full) ?: return null
        if (amount <= 0 || amount > 10_000_000_000) return null

        var income = score(full, incomeClues)
        var expense = score(full, expenseClues)
        if (topUp.containsMatchIn(full)) if (source in eWallets) income += 3 else expense += 3
        // Di aplikasi merchant, "pembayaran" adalah uang yang diterima toko.
        if ("merchant" in packageName && "pembayaran" in lower) income += 6
        // Arahnya tidak terbaca: tetap dibuat draf bila transaksinya jelas terjadi, tetapi ditandai perlu dicek.
        val unsure = income == expense
        if (unsure && income == 0 && !("berhasil" in lower || "sukses" in lower)) return null
        val type = if (income > expense) "INCOME" else "EXPENSE"

        val counterpart = counterpart(full, type)
        // Petunjuk yang hampir sama kuat di kedua arah menurunkan keyakinan.
        var confidence = when {
            unsure -> 0.3
            kotlin.math.abs(income - expense) >= 3 -> 0.9
            minOf(income, expense) == 0 -> 0.8
            else -> 0.5
        }
        if (counterpart == null) confidence -= 0.1
        return ParsedNotification(source, type, amount, counterpart, confidence.coerceIn(0.0, 1.0))
    }

    private fun score(text: String, clues: List<Clue>): Int = clues.sumOf { if (it.regex.containsMatchIn(text)) it.weight else 0 }

    /** Angka yang didahului kata ini bukan nominal transaksi. */
    private val notAmount = Regex("""(?i)\b(?:sisa|saldo|limit|biaya|admin|fee)\b(?:(?!\bbertambah\b|\bberkurang\b|\bmasuk\b)[^.,;]){0,30}$""")

    /** Nominal transaksi yang diawali Rp/IDR, melewati sisa saldo dan biaya admin. "Rp1.500.000,00" → 1500000, "IDR 50,000.00" → 50000. */
    fun parseAmount(text: String): Long? {
        val all = amountRegex.findAll(text).toList()
        val m = all.firstOrNull { !notAmount.containsMatchIn(text.substring(0, it.range.first)) } ?: all.firstOrNull() ?: return null
        return m.groupValues[1].replace(".", "").replace(",", "").toLongOrNull()
    }

    private val counterpartPatterns = mapOf(
        "EXPENSE" to listOf(
            Regex("""(?i)\b(?:di|pada|merchant)\s+([A-Za-z0-9&'. -]{2,40}?)(?=\s+(?:berhasil|sebesar|senilai|pada|tgl|tanggal|rp|idr)|[.,!]|$)"""),
            Regex("""(?i)\bke\s+([A-Za-z0-9&'. -]{2,40}?)(?=\s+(?:berhasil|sebesar|senilai|pada|tgl|tanggal|rp|idr)|[.,!]|$)"""),
        ),
        "INCOME" to listOf(
            Regex("""(?i)\bdari\s+([A-Za-z0-9&'. -]{2,40}?)(?=\s+(?:berhasil|sebesar|senilai|pada|tgl|tanggal|rp|idr|ke|telah|sudah|masuk|diterima)|[.,!]|$)"""),
        ),
    )

    private val datePrefix = Regex("""^\d{1,2}[ /-]""")

    private fun counterpart(text: String, type: String): String? =
        counterpartPatterns[type].orEmpty().firstNotNullOfOrNull { r ->
            r.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.', '-')?.takeIf { cp ->
                cp.length >= 2 && !cp.lowercase().startsWith("rp") && cp.any { it.isLetter() } &&
                    !datePrefix.containsMatchIn(cp)
            }
        }

    /** Kata kunci merchant → kata pada nama kategori pengguna, untuk tebakan kategori. */
    private val categoryHints = listOf(
        listOf("kopi", "coffee", "resto", "food", "makan", "mcd", "kfc", "starbucks", "warung", "bakso", "kenangan", "janji jiwa", "pizza", "burger", "chatime") to listOf("makan", "minum"),
        listOf("gojek", "goride", "gocar", "grab", "maxim", "ojek", "transjakarta", "krl", "mrt", "lrt", "parkir", "pertamina", "shell", "bensin", "tol") to listOf("transport"),
        listOf("indomaret", "alfamart", "alfamidi", "supermarket", "hypermart", "superindo", "tokopedia", "shopee", "lazada", "blibli", "mart") to listOf("belanja"),
        listOf("pln", "listrik", "pdam", "bpjs", "indihome", "tagihan") to listOf("tagihan", "listrik"),
        listOf("pulsa", "paket data", "telkomsel", "xl", "indosat", "smartfren") to listOf("pulsa", "internet"),
        listOf("netflix", "spotify", "youtube", "disney", "vidio", "bioskop", "cgv", "xxi") to listOf("hiburan"),
        listOf("apotek", "klinik", "rumah sakit", "halodoc", "kimia farma") to listOf("kesehatan"),
        listOf("gaji", "salary", "payroll") to listOf("gaji"),
    )

    /** Pilih id kategori yang namanya cocok dengan petunjuk merchant; null bila tidak yakin. */
    fun suggestCategory(text: String, categories: List<Pair<String, String>>): String? {
        val lower = text.lowercase()
        for ((keywords, names) in categoryHints) {
            if (keywords.any { it in lower }) {
                categories.firstOrNull { (_, name) -> names.any { it in name.lowercase() } }?.let { return it.first }
            }
        }
        return null
    }
}
