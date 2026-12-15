package com.aamnnr.duitku.ui

import com.aamnnr.duitku.ui.components.digitsFromRight
import com.aamnnr.duitku.ui.components.rollTarget
import org.junit.Assert.assertEquals
import org.junit.Test

class RollingNumberTest {
    @Test
    fun `naik berputar maju melewati nol`() {
        assertEquals(10f, rollTarget(9f, 0, up = true), 0f)
        assertEquals(12f, rollTarget(8f, 2, up = true), 0f)
        assertEquals(7f, rollTarget(3f, 7, up = true), 0f)
    }

    @Test
    fun `turun berputar mundur melewati nol`() {
        assertEquals(-1f, rollTarget(0f, 9, up = false), 0f)
        assertEquals(3f, rollTarget(7f, 3, up = false), 0f)
    }

    @Test
    fun `digit yang sama tidak berputar walau pegas belum berhenti`() {
        assertEquals(5f, rollTarget(5f, 5, up = true), 0f)
        assertEquals(5f, rollTarget(5.02f, 5, up = true), 0f)
        assertEquals(5f, rollTarget(4.97f, 5, up = false), 0f)
    }

    @Test
    fun `putaran terputus di tengah selalu berakhir di digit yang diminta`() {
        for (tenth in -150..150) for (digit in 0..9) for (up in listOf(true, false)) {
            assertEquals(digit, rollTarget(tenth / 10f, digit, up).toInt().mod(10))
        }
    }

    @Test
    fun `digit dibaca dari kanan`() {
        assertEquals(listOf(0, 0, 5, 2, 1), digitsFromRight("-Rp 12.500"))
        assertEquals(listOf(8, 6, 1), digitsFromRight("Rp 1,68 jt"))
    }
}
