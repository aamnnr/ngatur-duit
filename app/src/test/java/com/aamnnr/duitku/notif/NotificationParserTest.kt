package com.aamnnr.duitku.notif

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Contoh teks dibuat mengikuti pola umum notifikasi bank/e-wallet Indonesia.
// Ganti/tambah dengan teks asli dari HP-mu untuk memperketat parser.
class NotificationParserTest {

    @Test
    fun gopayPayment() {
        val r = NotificationParser.parse("com.gojek.gopay", "Pembayaran berhasil", "Pembayaran Rp18.000 di Kopi Kenangan berhasil.")
        assertNotNull(r)
        assertEquals("EXPENSE", r!!.type)
        assertEquals(18_000L, r.amount)
        assertEquals("Kopi Kenangan", r.counterpart)
        assertEquals("GoPay", r.sourceName)
    }

    @Test
    fun bankIncomingTransfer() {
        val r = NotificationParser.parse("id.co.bri.brimo", "Dana Masuk", "Dana masuk ke rekening Anda sebesar Rp 1.500.000,00 dari BUDI SANTOSO.")
        assertEquals("INCOME", r!!.type)
        assertEquals(1_500_000L, r.amount)
        assertEquals("BUDI SANTOSO", r.counterpart)
    }

    @Test
    fun transferOut() {
        val r = NotificationParser.parse("id.bmri.livin", "Transfer Berhasil", "Transfer ke SITI AMINAH sebesar Rp250.000 berhasil")
        assertEquals("EXPENSE", r!!.type)
        assertEquals(250_000L, r.amount)
        assertEquals("SITI AMINAH", r.counterpart)
    }

    @Test
    fun danaQris() {
        val r = NotificationParser.parse("id.dana", "DANA", "Kamu bayar Rp 32.500 pakai QRIS di Warung Bakso Pak Kumis")
        assertEquals("EXPENSE", r!!.type)
        assertEquals(32_500L, r.amount)
    }

    @Test
    fun idrWithDecimalDot() {
        assertEquals(50_000L, NotificationParser.parseAmount("Debit IDR 50,000.00 pada 20/10"))
        assertEquals(1_250_000L, NotificationParser.parseAmount("Rp1.250.000,00"))
        assertEquals(7_500L, NotificationParser.parseAmount("Rp 7500"))
    }

    @Test
    fun rejectsOtpPromoAndFailures() {
        assertNull(NotificationParser.parse("com.gojek.gopay", "Kode OTP", "Kode verifikasi 123456. Jangan berikan ke siapa pun. Transfer Rp10.000"))
        assertNull(NotificationParser.parse("com.shopeepay.id", "Promo!", "Dapatkan cashback hingga Rp50.000 untuk pembayaran QRIS"))
        assertNull(NotificationParser.parse("id.dana", "Transaksi gagal", "Pembayaran Rp20.000 gagal diproses"))
    }

    @Test
    fun ignoresUnknownAppsAndBalanceInfo() {
        assertNull(NotificationParser.parse("com.whatsapp", "Budi", "Transfer Rp100.000 ya"))
        assertNull(NotificationParser.parse("id.co.bri.brimo", "Info", "Saldo rekening Anda Rp 2.000.000"))
    }

    @Test
    fun topUpIsIncomeToWallet() {
        val r = NotificationParser.parse("ovo.id", "OVO", "Top up berhasil! Saldo OVO Cash bertambah Rp100.000")
        assertEquals("INCOME", r!!.type)
        assertEquals(100_000L, r.amount)
    }

    @Test
    fun suggestsCategoryFromMerchant() {
        val cats = listOf("c1" to "Makan & Minum", "c2" to "Transportasi", "c3" to "Belanja")
        assertEquals("c1", NotificationParser.suggestCategory("Pembayaran di Kopi Kenangan", cats))
        assertEquals("c2", NotificationParser.suggestCategory("GoRide ke kantor", cats))
        assertEquals("c3", NotificationParser.suggestCategory("Indomaret Point", cats))
        assertNull(NotificationParser.suggestCategory("Toko Sinar Jaya", cats))
    }

    @Test
    fun confidenceIsHighForClearCases() {
        val r = NotificationParser.parse("com.gojek.gopay", "Pembayaran berhasil", "Pembayaran Rp18.000 di Kopi Kenangan berhasil.")
        assertTrue(r!!.confidence >= 0.8)
    }

    @Test
    fun successfulPaymentWithPromoTextIsStillRead() {
        val r = NotificationParser.parse("id.dana", "DANA", "Pembayaran Rp45.000 di Indomaret berhasil. Dapatkan cashback di transaksi berikutnya!")
        assertEquals("EXPENSE", r!!.type)
        assertEquals(45_000L, r.amount)
    }

    @Test
    fun purePromoWithoutTransactionIsIgnored() {
        assertNull(NotificationParser.parse("id.dana", "Promo DANA", "Dapatkan cashback hingga Rp50.000 untuk pembayaran QRIS hari ini!"))
    }

    /** Arah uang untuk [text] dari sebuah aplikasi bank. */
    private fun typeOf(text: String, pkg: String = "id.bni.wondr", title: String? = null) = NotificationParser.parse(pkg, title, text)?.type

    @Test
    fun moneyArrivingInMyAccountIsIncome() {
        listOf(
            "Uang senilai Rp500.000 telah masuk ke Taplus kamu",
            "Rp500.000 berhasil ditransfer ke rekening BNI kamu",
            "Transfer Rp500.000 dari BUDI SANTOSO ke rekening Anda berhasil",
            "Transfer ke rekening Anda sebesar Rp500.000 telah diterima dari BUDI",
            "Kamu menerima transfer Rp500.000 dari BUDI SANTOSO",
            "Dana dari rekening BCA BUDI sebesar Rp500.000 sudah masuk ke rekening BNI Anda",
            "BUDI mengirim uang Rp500.000 ke kamu",
            "Transaksi kredit Rp500.000 pada rekening 123xxx berhasil",
            "Pembayaran Rp500.000 diterima dari BUDI",
            "+Rp500.000 BUDI SANTOSO",
        ).forEach { assertEquals(it, "INCOME", typeOf(it)) }
    }

    @Test
    fun moneyLeavingMyAccountIsExpense() {
        listOf(
            "Transfer Rp500.000 ke BUDI dari rekening Anda berhasil",
            "Transfer ke rekening BCA 123 a.n. BUDI sebesar Rp500.000 dari rekening Anda berhasil",
            "Anda telah melakukan transfer Rp500.000 ke BUDI",
            "Transaksi kartu kredit Rp500.000 di TOKOPEDIA berhasil",
            "Transaksi debit Rp500.000 pada rekening 123xxx berhasil",
            "Top up GoPay Rp500.000 berhasil",
            "Pembayaran Rp500.000 telah diterima oleh PLN",
            "QRIS Rp500.000 di Warung Bu Tini berhasil",
            "Uangmu Rp500.000 sudah diterima BUDI. Transfer terkirim",
        ).forEach { assertEquals(it, "EXPENSE", typeOf(it)) }
    }

    @Test
    fun topUpDirectionDependsOnTheApp() {
        assertEquals("INCOME", typeOf("Top up Rp100.000 berhasil", "com.gojek.gopay"))
        assertEquals("EXPENSE", typeOf("Top up Rp100.000 berhasil", "com.bca"))
    }

    @Test
    fun unclearDirectionStillBecomesALowConfidenceDraft() {
        val r = NotificationParser.parse("id.bni.wondr", null, "Transaksi Rp75.000 berhasil")
        assertNotNull(r)
        assertTrue(r!!.confidence < 0.6)
    }

    @Test
    fun balanceAndFeesAreNotTheAmount() {
        assertEquals(50_000L, NotificationParser.parseAmount("Saldo Anda Rp2.000.000. Dana masuk Rp50.000"))
        assertEquals(50_000L, NotificationParser.parseAmount("Biaya admin Rp2.500, transfer Rp50.000"))
        assertEquals(100_000L, NotificationParser.parseAmount("Saldo OVO Cash bertambah Rp100.000"))
        assertEquals(50_000L, NotificationParser.parse("id.bni.wondr", null, "Dana masuk Rp\u00A050.000 dari BUDI")!!.amount)
    }

    @Test
    fun appsAreRecognisedByNameOrUserChoice() {
        assertEquals("BNI", FinanceApps.sourceFor("paket.baru.bni", "wondr by BNI", emptyMap()))
        assertEquals("SeaBank", FinanceApps.sourceFor("x.y", "SeaBank", emptyMap()))
        assertEquals("blu", FinanceApps.sourceFor("x.y", "blu by BCA Digital", emptyMap()))
        listOf("WhatsApp", "Jagoan Kuis", "Dana Pensiun", "Flip Master").forEach { assertNull(it, FinanceApps.sourceFor("x.y", it, emptyMap())) }
        assertEquals("Bank Desa", FinanceApps.sourceFor("x.y", "Bank Desa", mapOf("x.y" to true)))
        assertNull(FinanceApps.sourceFor("com.bca", "BCA mobile", mapOf("com.bca" to false)))
        val choices = mapOf("a.b" to true, "c.d" to false)
        assertEquals(choices, FinanceApps.decode(FinanceApps.encode(choices)))
    }
}
