package com.example.campusreserve

import com.example.campusreserve.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun `extractCardDateParts parses ISO date accurately`() {
        val parts = DateUtils.extractCardDateParts("2024-06-10")
        assertEquals("JUNE", parts.monthUpper)
        assertEquals("10", parts.day)
        assertEquals("2024", parts.year)
    }

    @Test
    fun `formatIso formats zero-based month to 1-based padded date`() {
        val iso = DateUtils.formatIso(year = 2026, monthZeroBased = 10, dayOfMonth = 5)
        assertEquals("2026-11-05", iso)
    }

    @Test
    fun `toEventMillis computes end time after start time`() {
        val (start, end) = DateUtils.toEventMillis("2026-11-28", "8:00 AM - 10:00 AM")
        assertTrue(end > start)
        assertEquals(2 * 60 * 60 * 1000L, end - start)
    }
}
