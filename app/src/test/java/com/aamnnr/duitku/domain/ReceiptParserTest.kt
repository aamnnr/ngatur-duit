package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReceiptParserTest {
    private val today = LocalDate.of(2026, 12, 31)
    private fun parse(text: String) = ReceiptParser.parse(text.trimIndent().lines(), today)

    @Test
    fun `struk minimarket`() {
        val r = parse(
            """
            INDOMARET
            JL. RAYA BOGOR NO. 12
            28.12.26-19:05  2.1.40  123456/BUDI/01
            INDOMIE GORENG   5  3,100  15,500
            AQUA 600ML  1  4,000  4,000
            TOTAL ITEM  6
            HARGA JUAL :  19,500
            TOTAL :  19,500
            TUNAI :  50,000
            KEMBALI :  30,500
            PPN  1,932
            """,
        )
        assertEquals("INDOMARET", r.merchant)
        assertEquals(19_500L, r.total)
        assertEquals(LocalDate.of(2026, 12, 28), r.date)
        assertEquals("INDOMIE GORENG" to 15_500L, r.items[0])
        assertEquals("AQUA 600ML" to 4_000L, r.items[1])
    }

    @Test
    fun `restoran memakai grand total, bukan subtotal atau total diskon`() {
        val r = parse(
            """
            Warung Bu Sri
            Tanggal 30 Des 2026
            Nasi Ayam  Rp 25.000
            Es Teh  Rp 5.000
            Subtotal  30.000
            Total Diskon  3.000
            Pajak 10%  2.700
            Grand Total  Rp 29. 700
            QRIS  29.700
            """,
        )
        assertEquals(29_700L, r.total)
        assertEquals(LocalDate.of(2026, 12, 30), r.date)
        assertEquals(listOf("Nasi Ayam" to 25_000L, "Es Teh" to 5_000L), r.items)
    }

    @Test
    fun `desimal sen diabaikan dan angka total boleh di baris bawahnya`() {
        assertEquals(125_000L, parse("Toko Maju\nTotal Bayar\nRp 125.000,00").total)
        assertEquals(1_250_000L, parse("Toko Maju\nTOTAL 1.250.000").total)
    }

    @Test
    fun `tanpa baris total memakai angka terbesar selain uang tunai`() {
        val r = parse("Kedai Kopi\nLatte  32.000\nRoti  18.000\nTunai  100.000")
        assertEquals(32_000L, r.total)
        assertTrue(r.guessed)
    }

    @Test
    fun `bukan struk dan tanggal masa depan`() {
        val r = parse("Selamat pagi\nsemoga harimu menyenangkan\n12/05/2031")
        assertNull(r.total)
        assertNull(r.date)
    }

    @Test
    fun `kolom nama dan harga yang terpisah disatukan`() {
        val rows = ReceiptParser.rows(listOf(
            OcrLine("Nasi Goreng", 10, 100, 120), OcrLine("Total", 10, 140, 160), OcrLine("22.000", 300, 102, 122), OcrLine("22.000", 300, 141, 161),
        ))
        assertEquals(listOf("Nasi Goreng  22.000", "Total  22.000"), rows)
    }

    @Test
    fun `kategori ditebak dari nama toko`() {
        val cats = listOf("m" to "Makanan & Minuman", "t" to "Transportasi", "b" to "Belanja")
        assertEquals("t", ReceiptParser.guessCategory("SPBU Pertamina 34", emptyList(), cats))
        assertEquals("b", ReceiptParser.guessCategory("INDOMARET", listOf("ROTI"), cats))
        assertNull(ReceiptParser.guessCategory("Toko Maju", listOf("Paku"), cats))
    }
}
