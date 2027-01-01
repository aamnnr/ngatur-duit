package com.aamnnr.duitku.domain

/**
 * Hitungan di papan angka form catat, mis. "25000+8000". Hanya tambah dan kurang, dibaca dari kiri ke kanan.
 * Isinya selalu berupa angka tanpa pemisah; [pretty] menambahkan titik ribuan untuk ditampilkan.
 */
object AmountExpr {
    const val BACK = '⌫'
    const val CLEAR = 'C'
    const val TRIPLE_ZERO = "000"
    private const val MAX_DIGITS = 12
    private const val MAX_LENGTH = 40
    private val term = Regex("""[+-]?\d+""")

    /** Nilai hitungan; tidak pernah negatif. */
    fun value(expr: String): Long = term.findAll(expr).sumOf { it.value.toLong() }.coerceAtLeast(0)

    /** True bila ada yang perlu dihitung, jadi hitungannya ikut ditampilkan di atas nominal. */
    fun isSum(expr: String) = expr.any { it == '+' || it == '-' }

    /** Isi setelah tombol [key] ditekan: "0".."9", "000", "+", "-", "=", "C", atau "⌫". */
    fun press(expr: String, key: String): String {
        val next = when (key) {
            CLEAR.toString() -> ""
            BACK.toString() -> expr.dropLast(1)
            "=" -> value(expr).takeIf { it > 0 }?.toString().orEmpty()
            "+", "-" -> if (expr.isEmpty()) "" else expr.trimEnd('+', '-') + key
            else -> {
                val head = expr.dropLastWhile(Char::isDigit)
                // Nol di depan dibuang, jadi "0" lalu "5" menjadi "5" dan "000" di awal tidak berarti apa-apa.
                val number = (expr.takeLastWhile(Char::isDigit) + key).trimStart('0').ifEmpty { "0" }
                if (number.length > MAX_DIGITS) return expr
                head + number
            }
        }
        return if (next.length > MAX_LENGTH) expr else next
    }

    fun pretty(expr: String): String = expr
        .replace(Regex("""\d+""")) { m -> m.value.reversed().chunked(3).joinToString(".").reversed() }
        .replace("+", " + ").replace("-", " − ").trim()
}
