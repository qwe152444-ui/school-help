package com.schoolhelp.app.feature.schedule.data

import java.util.concurrent.TimeUnit

/**
 * 学期周次计算——按"学期开始周一"这一天为第 1 周的周一，往后每 7 天算一周。
 * 已用等价 Python 逻辑对照验证（见会话记录），这里是正式的 Kotlin 实现。
 */
object WeekCalculator {

    /** @return 1-based 的当前周次，学期开始前统一 clamp 到第 1 周。 */
    fun computeWeekNumber(semesterStartMillis: Long, nowMillis: Long): Int {
        val diffDays = TimeUnit.MILLISECONDS.toDays(nowMillis - semesterStartMillis)
        val week = (diffDays.toDouble() / 7.0).let { Math.floor(it).toInt() } + 1
        return week.coerceAtLeast(1)
    }
}

/** 解析 CourseEntity.weeks（逗号分隔的周次列表）判断某一周是否上课。 */
fun CourseEntity.isActiveInWeek(weekNumber: Int): Boolean {
    if (weeks.isBlank()) return false
    return weeks.split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .toSet()
        .contains(weekNumber)
}
