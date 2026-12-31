package com.aamnnr.duitku.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinTest {
    @Test
    fun `hash baru cocok hanya dengan PIN yang benar`() {
        val stored = PinHasher.hash("482915")
        assertTrue(PinHasher.verify("482915", stored))
        assertFalse(PinHasher.verify("482916", stored))
        assertFalse(PinHasher.needsUpgrade(stored))
        assertFalse(PinHasher.verify("482915", null))
        assertFalse(PinHasher.verify("482915", "rusak"))
    }

    @Test
    fun `PIN format lama tetap bisa dibuka lalu perlu diperbarui`() {
        val old = PinHasher.legacyHash("482915", "abcd")
        assertTrue(PinHasher.verify("482915", old))
        assertFalse(PinHasher.verify("000000", old))
        assertTrue(PinHasher.needsUpgrade(old))
    }

    @Test
    fun `PIN mudah ditebak ditolak`() {
        listOf("111111", "123456", "654321", "121212", "123123", "112233").forEach { assertTrue(it, isEasyPin(it)) }
        listOf("482915", "135790", "246813", "110295").forEach { assertFalse(it, isEasyPin(it)) }
    }

    @Test
    fun `jeda mulai di percobaan salah kelima dan makin lama`() {
        var l = PinLockout()
        repeat(4) { l = l.failed(1_000) }
        assertEquals(0, l.remaining(1_000))
        l = l.failed(1_000)
        assertEquals(30_000, l.remaining(1_000))
        assertEquals(10_000, l.remaining(21_000))
        assertEquals(0, l.remaining(31_000))
        l = l.failed(40_000)
        assertEquals(60_000, l.remaining(40_000))
        assertEquals(l, PinLockout.decode(l.encode()))
    }

    @Test
    fun `nyala ulang HP tidak menghapus jeda`() {
        val l = PinLockout(6, since = 900_000)
        assertEquals(60_000, l.afterReboot(5_000).remaining(5_000))
    }
}
