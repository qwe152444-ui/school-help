package com.schoolhelp.app.feature.electricity.data

import kotlin.math.ceil

/**
 * 热力网格（Contribution Grid）的4阶强调色深浅分级——按用电量相对当天展示范围内
 * 最大值的比例分四档（0=无/极低，1-3=逐级升高），纯函数不碰 Canvas，方便单测覆盖
 * 边界（0用电量、最大值本身是0导致的除零风险）。
 */
object ElectricityHeatLevel {

    /** @return 0..3 的分级，0 表示没有用电或数据缺失，3 表示展示范围内用电最高的那一档。 */
    fun classify(usageYuan: Double, maxUsageYuan: Double): Int {
        if (maxUsageYuan <= 0.0 || usageYuan <= 0.0) return 0
        val ratio = usageYuan / maxUsageYuan
        return ceil(ratio * 3).toInt().coerceIn(1, 3)
    }
}
