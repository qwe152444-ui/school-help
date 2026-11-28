package com.schoolhelp.app.core.update

/**
 * 变更日志——按用户要求只从当前版本（0.1.0）开始记录，不追溯之前未发布版本的开发过程。
 * 每发一个新版本手动在这里加一条，顺序固定为"最新版本在最前面"。
 */
data class ChangelogEntry(
    val version: String,
    val date: String,
    val highlights: List<String>,
)

object Changelog {
    val entries: List<ChangelogEntry> = listOf(
        ChangelogEntry(
            version = "0.1.0",
            date = "2026-11",
            highlights = listOf(
                "宿舍电费查询（真实接口，低余额系统通知）",
                "课程表：周视图、手动录入、JSON/ICS 导入导出、多套课表分组切换",
                "专注学习模式（本地番茄钟）",
                "档案站/蓝图两套主题，深浅模式三选一",
                "电费历史趋势图（余额折线 + 每日用电量柱状）",
                "桌面小组件（电费余额 + 今日课程）",
            ),
        ),
    )
}
