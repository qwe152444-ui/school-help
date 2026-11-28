package com.schoolhelp.app.core.common

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object TimeUtils {
    private val displayFormat = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
    private val dateOnlyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)

    fun nowMillis(): Long = System.currentTimeMillis()

    fun formatForDisplay(epochMillis: Long): String = displayFormat.format(Date(epochMillis))

    fun formatDateOnly(epochMillis: Long): String = dateOnlyFormat.format(Date(epochMillis))

    /** 判断距离上次查询是否已经超过给定的最短间隔（毫秒），用于节流对学校接口的请求频率。 */
    fun isStale(lastFetchedAt: Long, minIntervalMillis: Long): Boolean =
        nowMillis() - lastFetchedAt >= minIntervalMillis
}
