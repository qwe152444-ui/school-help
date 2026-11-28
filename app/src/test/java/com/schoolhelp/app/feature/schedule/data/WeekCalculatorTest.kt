package com.schoolhelp.app.feature.schedule.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class WeekCalculatorTest {

    private fun daysToMillis(days: Long) = TimeUnit.DAYS.toMillis(days)

    @Test
    fun `week 1 on the semester start day`() {
        val start = daysToMillis(20514)
        assertEquals(1, WeekCalculator.computeWeekNumber(start, start))
    }

    @Test
    fun `still week 1 on the last day of the first week`() {
        val start = daysToMillis(20514)
        val sixDaysLater = daysToMillis(20520)
        assertEquals(1, WeekCalculator.computeWeekNumber(start, sixDaysLater))
    }

    @Test
    fun `rolls over to week 2 on day 7`() {
        val start = daysToMillis(20514)
        val sevenDaysLater = daysToMillis(20521)
        assertEquals(2, WeekCalculator.computeWeekNumber(start, sevenDaysLater))
    }

    @Test
    fun `clamps to week 1 before the semester starts`() {
        val start = daysToMillis(20514)
        val before = daysToMillis(20504)
        assertEquals(1, WeekCalculator.computeWeekNumber(start, before))
    }

    @Test
    fun `computes week 12 about eleven weeks later`() {
        val start = daysToMillis(20514)
        val later = daysToMillis(20591)
        assertEquals(12, WeekCalculator.computeWeekNumber(start, later))
    }
}

class CourseWeeksParsingTest {

    private fun course(weeks: String) = CourseEntity(
        name = "测试课程",
        dayOfWeek = 1,
        startPeriod = 1,
        endPeriod = 2,
        weeks = weeks,
        createdAtMillis = 0,
    )

    @Test
    fun `week in list returns true`() {
        assertTrue(course("1,2,3,4,5").isActiveInWeek(3))
    }

    @Test
    fun `week not in list returns false`() {
        assertFalse(course("1,2,3,4,5").isActiveInWeek(6))
    }

    @Test
    fun `blank weeks returns false`() {
        assertFalse(course("").isActiveInWeek(1))
    }

    @Test
    fun `odd week pattern`() {
        assertTrue(course("1,3,5,7,9").isActiveInWeek(7))
    }

    @Test
    fun `non-numeric entries are ignored not crashing`() {
        assertFalse(course("abc").isActiveInWeek(1))
    }
}
