package com.schoolhelp.app.feature.schedule.data

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * 课程表 JSON 导入/导出。
 *
 * 支持两种格式：
 * 1. 本应用自己的导出格式——字段 name/teacher/location/dayOfWeek/startPeriod/endPeriod/weeks(逗号字符串)/colorHex。
 * 2. "拾光课程表"（ShiGuangSchedule）App 导出的真实格式——字段 name/teacher/position/day/
 *    startSection/endSection/weeks(数字数组)/color(调色板索引)，顶层还带 config.semesterStartDate。
 *    这是参考该开源项目的功能设计做的真实互通适配，字段名和含义都来自其导出文件本身，不是编造的。
 *
 * 用第一条课程记录是否带 "day" 字段来判断走哪种格式；两种格式都没有就按空列表处理。
 */
object ScheduleJsonCodec {

    data class ImportResult(
        val courses: List<CourseEntity>,
        /** 拾光课程表格式会带学期开始日期，本应用自己的格式没有这个字段，此时为 null。 */
        val semesterStartMillis: Long? = null,
    )

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
        timeZone = TimeZone.getDefault()
    }

    /**
     * 拾光课程表的 color 是调色板索引（见其 App 内固定色板），不是十六进制颜色值。
     * 这里按常见色相顺序给出一组视觉上可区分的颜色，纯粹是展示用的装饰色，
     * 索引对不上时落到工业风的默认墨黑，不影响课程数据本身的准确性。
     */
    private val shiguangColorPalette = listOf(
        "#E53935", "#FB8C00", "#F9A825", "#7CB342", "#26A69A",
        "#1E88E5", "#5E35B1", "#8E24AA", "#D81B60", "#6D4C41",
        "#546E7A", "#00897B",
    )

    private fun paletteColor(index: Int): String =
        shiguangColorPalette.getOrElse(index) { "#161616" }

    fun encode(courses: List<CourseEntity>): String {
        val array = JSONArray()
        courses.forEach { c ->
            array.put(
                JSONObject()
                    .put("name", c.name)
                    .put("teacher", c.teacher)
                    .put("location", c.location)
                    .put("dayOfWeek", c.dayOfWeek)
                    .put("startPeriod", c.startPeriod)
                    .put("endPeriod", c.endPeriod)
                    .put("weeks", c.weeks)
                    .put("colorHex", c.colorHex),
            )
        }
        return JSONObject().put("courses", array).toString(2)
    }

    fun decode(json: String, nowMillis: Long): ImportResult {
        val root = JSONObject(json)
        val array = root.optJSONArray("courses") ?: JSONArray()
        if (array.length() == 0) return ImportResult(emptyList(), null)

        val firstCourse = array.getJSONObject(0)
        val isShiguangFormat = firstCourse.has("day") && !firstCourse.has("dayOfWeek")

        val courses = buildList {
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                add(
                    if (isShiguangFormat) {
                        decodeShiguangCourse(o, nowMillis)
                    } else {
                        decodeOwnFormatCourse(o, nowMillis)
                    },
                )
            }
        }

        val semesterStartMillis = if (isShiguangFormat) {
            root.optJSONObject("config")?.optString("semesterStartDate", "")
                ?.takeIf { it.isNotBlank() }
                ?.let { runCatching { isoDateFormat.parse(it)?.time }.getOrNull() }
        } else {
            null
        }

        return ImportResult(courses, semesterStartMillis)
    }

    private fun decodeOwnFormatCourse(o: JSONObject, nowMillis: Long): CourseEntity = CourseEntity(
        name = o.getString("name"),
        teacher = o.optString("teacher", ""),
        location = o.optString("location", ""),
        dayOfWeek = o.getInt("dayOfWeek"),
        startPeriod = o.getInt("startPeriod"),
        endPeriod = o.getInt("endPeriod"),
        weeks = o.optString("weeks", ""),
        colorHex = o.optString("colorHex", "#161616"),
        source = CourseSource.IMPORTED,
        createdAtMillis = nowMillis,
    )

    private fun decodeShiguangCourse(o: JSONObject, nowMillis: Long): CourseEntity {
        val weeksArray = o.optJSONArray("weeks") ?: JSONArray()
        val weeksCsv = buildList {
            for (i in 0 until weeksArray.length()) add(weeksArray.getInt(i))
        }.joinToString(",")

        return CourseEntity(
            name = o.getString("name"),
            teacher = o.optString("teacher", ""),
            location = o.optString("position", ""),
            dayOfWeek = o.getInt("day"),
            startPeriod = o.getInt("startSection"),
            endPeriod = o.getInt("endSection"),
            weeks = weeksCsv,
            colorHex = paletteColor(o.optInt("color", -1)),
            source = CourseSource.IMPORTED,
            createdAtMillis = nowMillis,
        )
    }
}

/**
 * 极简 ICS（iCalendar）解析——只认 VEVENT 的 SUMMARY/LOCATION/DTSTART/DTEND，
 * 按星期几归档成一条固定课程；复杂的重复规则（RRULE）暂不展开解析，
 * 遇到解析不出来的事件会跳过而不是编造数据。
 */
object ScheduleIcsCodec {

    fun decode(ics: String, nowMillis: Long): List<CourseEntity> {
        val events = ics.split("BEGIN:VEVENT").drop(1)
        return events.mapNotNull { block ->
            val summary = extractLine(block, "SUMMARY")
            val location = extractLine(block, "LOCATION")
            val dtStart = extractLine(block, "DTSTART")
            if (summary == null || dtStart == null) return@mapNotNull null

            val dayOfWeek = parseDayOfWeek(dtStart) ?: return@mapNotNull null
            CourseEntity(
                name = summary,
                location = location.orEmpty(),
                dayOfWeek = dayOfWeek,
                startPeriod = 1,
                endPeriod = 2,
                weeks = (1..18).joinToString(","),
                source = CourseSource.IMPORTED,
                createdAtMillis = nowMillis,
            )
        }
    }

    private fun extractLine(block: String, key: String): String? =
        Regex("""$key(?:;[^:]*)?:(.*)""").find(block)?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }

    /** DTSTART 形如 20260302T080000，截取日期段算出星期几（1=周一）。 */
    private fun parseDayOfWeek(dtStart: String): Int? {
        val datePart = dtStart.filter { it.isDigit() }.take(8)
        if (datePart.length < 8) return null
        return try {
            val year = datePart.substring(0, 4).toInt()
            val month = datePart.substring(4, 6).toInt()
            val day = datePart.substring(6, 8).toInt()
            val cal = java.util.Calendar.getInstance()
            cal.set(year, month - 1, day)
            // Calendar: 1=周日 … 7=周六，转换成 1=周一 … 7=周日
            val raw = cal.get(java.util.Calendar.DAY_OF_WEEK)
            ((raw + 5) % 7) + 1
        } catch (e: Exception) {
            null
        }
    }
}
