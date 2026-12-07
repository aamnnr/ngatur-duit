package com.aamnnr.duitku.work

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class SchedulerTest {
    @Test
    fun reminderStillFiresTodayWhenAppOpenedJustBefore() {
        // Dulu: dibuka 19.29:30 → pengingat 19.30 hari itu terlewat (dijadwalkan besok).
        val now = LocalDateTime.of(2026, 12, 7, 19, 29, 30)
        assertEquals(LocalDateTime.of(2026, 12, 7, 19, 30), Scheduler.nextAt(LocalTime.of(19, 30), now))
    }

    @Test
    fun afterTheTimeItMovesToTomorrow() {
        val now = LocalDateTime.of(2026, 12, 7, 19, 30, 5)
        assertEquals(LocalDateTime.of(2026, 12, 8, 19, 30), Scheduler.nextAt(LocalTime.of(19, 30), now))
    }
}
