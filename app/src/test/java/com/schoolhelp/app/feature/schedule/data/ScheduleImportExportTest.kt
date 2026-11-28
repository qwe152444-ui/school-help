package com.schoolhelp.app.feature.schedule.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleJsonCodecTest {

    @Test
    fun `round trips a course through our own encode and decode`() {
        val original = CourseEntity(
            name = "高等数学",
            teacher = "张老师",
            location = "教学楼A101",
            dayOfWeek = 2,
            startPeriod = 3,
            endPeriod = 4,
            weeks = "1,2,3,4,5,6,7,8",
            colorHex = "#FFFA00",
            createdAtMillis = 0,
        )

        val json = ScheduleJsonCodec.encode(listOf(original))
        val result = ScheduleJsonCodec.decode(json, nowMillis = 1000L)

        assertEquals(1, result.courses.size)
        assertNull(result.semesterStartMillis) // 自己导出的格式没有 config，不应该冒出学期日期
        val restored = result.courses[0]
        assertEquals(original.name, restored.name)
        assertEquals(original.teacher, restored.teacher)
        assertEquals(original.location, restored.location)
        assertEquals(original.dayOfWeek, restored.dayOfWeek)
        assertEquals(original.startPeriod, restored.startPeriod)
        assertEquals(original.endPeriod, restored.endPeriod)
        assertEquals(original.weeks, restored.weeks)
        assertEquals(original.colorHex, restored.colorHex)
        assertEquals(CourseSource.IMPORTED, restored.source)
    }

    @Test
    fun `decoding an empty courses array yields an empty list`() {
        val result = ScheduleJsonCodec.decode("""{"courses": []}""", nowMillis = 0L)
        assertTrue(result.courses.isEmpty())
        assertNull(result.semesterStartMillis)
    }

    /**
     * 对照"拾光课程表"真实导出文件里的一条课程（见用户提供的样本），
     * 字段名是 day/startSection/endSection/position/weeks(数组)/color(调色板索引)，
     * 和我们自己的导出格式完全不同——这正是之前导入报错 "No value for dayOfWeek" 的原因。
     */
    @Test
    fun `decodes a real shiguangschedule export course correctly`() {
        val json = """
            {
              "courses": [
                {
                  "name": "单片机原理与应用",
                  "teacher": "阚宏林",
                  "position": "X416(国际工程师学院)",
                  "day": 1,
                  "startSection": 1,
                  "endSection": 2,
                  "weeks": [1, 2, 3, 4, 5, 6, 7, 8],
                  "isCustomTime": false,
                  "customStartTime": null,
                  "customEndTime": null,
                  "color": 7,
                  "remark": null,
                  "credit": null
                }
              ],
              "config": {
                "semesterStartDate": "2026-08-31",
                "semesterTotalWeeks": 20,
                "defaultClassDuration": 45,
                "defaultBreakDuration": 10,
                "firstDayOfWeek": 1
              }
            }
        """.trimIndent()

        val result = ScheduleJsonCodec.decode(json, nowMillis = 0L)

        assertEquals(1, result.courses.size)
        val course = result.courses[0]
        assertEquals("单片机原理与应用", course.name)
        assertEquals("阚宏林", course.teacher)
        assertEquals("X416(国际工程师学院)", course.location)
        assertEquals(1, course.dayOfWeek)
        assertEquals(1, course.startPeriod)
        assertEquals(2, course.endPeriod)
        assertEquals("1,2,3,4,5,6,7,8", course.weeks)
        assertEquals(CourseSource.IMPORTED, course.source)

        // 2026-08-31 00:00:00 本地时区的 epoch 毫秒
        val expectedMillis = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA)
            .also { it.timeZone = java.util.TimeZone.getDefault() }
            .parse("2026-08-31")!!.time
        assertEquals(expectedMillis, result.semesterStartMillis)
    }

    @Test
    fun `decodes multiple shiguangschedule courses with varying weeks arrays`() {
        val json = """
            {
              "courses": [
                {"name": "课程A", "teacher": "", "position": "", "day": 2, "startSection": 1, "endSection": 2, "weeks": [1,2,3], "color": 0},
                {"name": "课程B", "teacher": "", "position": "", "day": 3, "startSection": 6, "endSection": 7, "weeks": [12], "color": 3}
              ]
            }
        """.trimIndent()

        val result = ScheduleJsonCodec.decode(json, nowMillis = 0L)

        assertEquals(2, result.courses.size)
        assertEquals("1,2,3", result.courses[0].weeks)
        assertEquals("12", result.courses[1].weeks)
        assertNull(result.semesterStartMillis) // 这次样本没带 config
    }
}

class ScheduleIcsCodecTest {

    @Test
    fun `parses a single VEVENT into a course on the correct weekday`() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            SUMMARY:高等数学
            LOCATION:教学楼A101
            DTSTART:20260302T080000
            DTEND:20260302T094000
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val courses = ScheduleIcsCodec.decode(ics, nowMillis = 0L)

        assertEquals(1, courses.size)
        assertEquals("高等数学", courses[0].name)
        assertEquals("教学楼A101", courses[0].location)
        assertEquals(1, courses[0].dayOfWeek) // 2026-03-02 是周一
    }

    @Test
    fun `skips events missing a summary or start time instead of guessing`() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            LOCATION:只有地点没有标题
            DTSTART:20260302T080000
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val courses = ScheduleIcsCodec.decode(ics, nowMillis = 0L)
        assertTrue(courses.isEmpty())
    }

    @Test
    fun `sunday date maps to weekday 7`() {
        val ics = """
            BEGIN:VCALENDAR
            BEGIN:VEVENT
            SUMMARY:周日补课
            DTSTART:20260308T090000
            END:VEVENT
            END:VCALENDAR
        """.trimIndent()

        val courses = ScheduleIcsCodec.decode(ics, nowMillis = 0L)
        assertEquals(1, courses.size)
        assertEquals(7, courses[0].dayOfWeek)
    }
}
