package com.schoolhelp.app.core.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

class DateBoundariesTest {

    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
        timeZone = TimeZone.getDefault()
    }

    private fun millisOf(dateStr: String): Long = dateFormat.parse(dateStr)!!.time

    @Test
    fun `saturday rolls back to the monday of the same week`() {
        val saturday = millisOf("2026-11-28")
        val expectedMonday = millisOf("2026-11-23")
        assertEquals(expectedMonday, DateBoundaries.startOfThisWeekMillis(saturday))
    }

    @Test
    fun `monday stays on itself`() {
        val monday = millisOf("2026-11-23")
        assertEquals(monday, DateBoundaries.startOfThisWeekMillis(monday))
    }

    @Test
    fun `sunday rolls back to the monday that started its week`() {
        val sunday = millisOf("2026-11-29")
        val expectedMonday = millisOf("2026-11-23")
        assertEquals(expectedMonday, DateBoundaries.startOfThisWeekMillis(sunday))
    }

    @Test
    fun `monday maps to iso day 1`() {
        assertEquals(1, DateBoundaries.isoDayOfWeek(millisOf("2026-11-23")))
    }

    @Test
    fun `saturday maps to iso day 6`() {
        assertEquals(6, DateBoundaries.isoDayOfWeek(millisOf("2026-11-28")))
    }

    @Test
    fun `sunday maps to iso day 7`() {
        assertEquals(7, DateBoundaries.isoDayOfWeek(millisOf("2026-11-29")))
    }
}
