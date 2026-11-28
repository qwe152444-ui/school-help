package com.schoolhelp.app.feature.schedule.data

/**
 * 删除课表分组的纯决策逻辑——和 Room/DataStore 完全解耦，方便没有设备也能单元测试。
 * 规则（已和用户确认）：至少保留一个分组；删除激活分组时自动切换到另一个剩余分组。
 */
object ScheduleGroupDeletionPolicy {

    /**
     * @param groupIds 删除前的全部分组 id（任意顺序，但顺序决定"切换到哪一个"时的优先级——
     *   调用方应传入按 sortOrder 排好的顺序）。
     * @param deletingId 要删除的分组 id。
     * @param currentActiveId 删除前的激活分组 id。
     * @return 删除后应该生效的激活分组 id；如果删除会导致一个分组都不剩，返回 null 表示
     *   这次删除应该被拒绝（调用方不应该真的执行删除）。
     */
    fun resolveAfterDelete(groupIds: List<Long>, deletingId: Long, currentActiveId: Long): Long? {
        if (groupIds.size <= 1) return null
        if (deletingId !in groupIds) return currentActiveId
        val remaining = groupIds.filterNot { it == deletingId }
        if (remaining.isEmpty()) return null
        return if (currentActiveId == deletingId) remaining.first() else currentActiveId
    }
}

/**
 * 旧版本"全局唯一学期开始日"（存在 DataStore 里）升级到多分组后的一次性迁移决策。
 * 只在默认分组还没有自己的学期开始日时才搬一次，避免覆盖用户在新 UI 里已经设置过的值。
 */
object LegacySemesterStartMigration {

    /** @return 需要写入默认分组的值；null 表示不需要做任何事。 */
    fun resolve(legacyMillis: Long?, currentDefaultGroupSemesterStart: Long?): Long? {
        if (legacyMillis == null) return null
        if (currentDefaultGroupSemesterStart != null) return null
        return legacyMillis
    }
}

/** 新建课表分组时的排序位置和默认名称。 */
object ScheduleGroupNaming {

    fun nextSortOrder(existingSortOrders: List<Int>): Int = (existingSortOrders.maxOrNull() ?: -1) + 1

    /** 默认名称从"课表 2"开始递增，避免和已有名称撞车（第一个分组通常叫"默认课表"）。 */
    fun defaultName(existingNames: List<String>): String {
        var index = 2
        while (existingNames.contains("课表 $index")) index++
        return "课表 $index"
    }
}
