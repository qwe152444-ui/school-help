package com.schoolhelp.app.core.common

import java.util.Calendar

/** 时间边界计算——统一放这里，避免各 ViewModel 各写一套 Calendar 逻辑。 */
object DateBoundaries {

    fun startOfTodayMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    /** 本周周一 00:00（ISO 周，周一为一周开始）。 */
    fun startOfThisWeekMillis(nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = startOfTodayMillis(nowMillis)
        val rawDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Calendar: 1=周日...7=周六
        val isoDayOfWeek = ((rawDayOfWeek + 5) % 7) + 1 // 转换成 1=周一...7=周日
        cal.add(Calendar.DAY_OF_MONTH, -(isoDayOfWeek - 1))
        return cal.timeInMillis
    }

    /** ISO 星期几（1=周一 … 7=周日），统一放这里避免各处各写一套 Calendar 转换。 */
    fun isoDayOfWeek(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance()
        cal.timeInMillis = nowMillis
        val rawDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Calendar: 1=周日...7=周六
        return ((rawDayOfWeek + 5) % 7) + 1
    }
}
