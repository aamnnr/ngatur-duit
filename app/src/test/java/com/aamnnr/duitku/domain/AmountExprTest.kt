package com.aamnnr.duitku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountExprTest {
    private fun type(vararg keys: String) = keys.fold("") { e, k -> AmountExpr.press(e, k) }

    @Test fun `mengetik dan menghitung`() {
        val e = type("2", "5", "000", "+", "8", "000")
        assertEquals("25000+8000", e)
        assertEquals(33_000, AmountExpr.value(e))
        assertEquals("25.000 + 8.000", AmountExpr.pretty(e))
        assertEquals("33000", AmountExpr.press(e, "="))
    }

    @Test fun `nol di depan dibuang`() {
        assertEquals("5", type("0", "5"))
        assertEquals("0", type("000"))
        assertEquals("25+8", type("2", "5", "+", "0", "8"))
    }

    @Test fun `tanda berurutan diganti dan tidak bisa di awal`() {
        assertEquals("", type("+"))
        assertEquals("5-", type("5", "+", "-"))
        assertEquals(5, AmountExpr.value("5-"))
    }

    @Test fun `hasil tidak pernah negatif`() {
        assertEquals(0, AmountExpr.value("5-9"))
        assertEquals("", AmountExpr.press("5-9", "="))
    }

    @Test fun `hapus kosongkan dan batas panjang`() {
        assertEquals("25", type("2", "5", "0", "⌫"))
        assertEquals("", type("2", "5", "C"))
        assertEquals("", AmountExpr.press("", "⌫"))
        val long = "9".repeat(12)
        assertEquals(long, AmountExpr.press(long, "1"))
        assertEquals(long, AmountExpr.press(long, "000"))
        assertTrue(AmountExpr.isSum("1+1"))
        assertFalse(AmountExpr.isSum("11"))
    }
}
