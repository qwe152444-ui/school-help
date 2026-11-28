package com.schoolhelp.app.feature.schedule.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 纯函数单元测试——多套课表分组里"删除规则"和"旧版全局学期开始日一次性迁移"
 * 这两条业务决策，不依赖 Room/DataStore，可以在没有设备的情况下先验证逻辑。
 */
class ScheduleGroupDeletionPolicyTest {

    @Test
    fun `only one group left refuses the delete`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(1L),
            deletingId = 1L,
            currentActiveId = 1L,
        )
        assertNull(result)
    }

    @Test
    fun `deleting a non-active group keeps the active group unchanged`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(1L, 2L, 3L),
            deletingId = 2L,
            currentActiveId = 1L,
        )
        assertEquals(1L, result)
    }

    @Test
    fun `deleting the active group switches to the first remaining group`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(1L, 2L, 3L),
            deletingId = 1L,
            currentActiveId = 1L,
        )
        assertEquals(2L, result)
    }

    @Test
    fun `deleting the active group when it is in the middle still switches`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(1L, 2L, 3L),
            deletingId = 2L,
            currentActiveId = 2L,
        )
        assertEquals(1L, result)
    }

    @Test
    fun `deleting an id not present in the list is a no-op on the active id`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(1L, 2L),
            deletingId = 99L,
            currentActiveId = 1L,
        )
        assertEquals(1L, result)
    }

    @Test
    fun `two groups left deleting active one switches to the only remaining one`() {
        val result = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = listOf(5L, 7L),
            deletingId = 5L,
            currentActiveId = 5L,
        )
        assertEquals(7L, result)
    }
}

class LegacySemesterStartMigrationTest {

    @Test
    fun `no legacy value means no migration needed`() {
        val result = LegacySemesterStartMigration.resolve(
            legacyMillis = null,
            currentDefaultGroupSemesterStart = null,
        )
        assertNull(result)
    }

    @Test
    fun `legacy value present and default group empty migrates it over`() {
        val result = LegacySemesterStartMigration.resolve(
            legacyMillis = 123456L,
            currentDefaultGroupSemesterStart = null,
        )
        assertEquals(123456L, result)
    }

    @Test
    fun `default group already has a value is never overwritten`() {
        val result = LegacySemesterStartMigration.resolve(
            legacyMillis = 123456L,
            currentDefaultGroupSemesterStart = 999L,
        )
        assertNull(result)
    }

    @Test
    fun `default group already has the same value is still a no-op`() {
        val result = LegacySemesterStartMigration.resolve(
            legacyMillis = 123456L,
            currentDefaultGroupSemesterStart = 123456L,
        )
        assertNull(result)
    }
}

class ScheduleGroupNamingTest {

    @Test
    fun `first group gets sort order 0`() {
        assertEquals(0, ScheduleGroupNaming.nextSortOrder(emptyList()))
    }

    @Test
    fun `next sort order is one past the current max`() {
        assertEquals(3, ScheduleGroupNaming.nextSortOrder(listOf(0, 2, 1)))
    }

    @Test
    fun `default name has no collision suffix when unused`() {
        assertEquals("课表 2", ScheduleGroupNaming.defaultName(existingNames = listOf("默认课表")))
    }

    @Test
    fun `default name increments when the plain name is taken`() {
        assertEquals(
            "课表 3",
            ScheduleGroupNaming.defaultName(existingNames = listOf("默认课表", "课表 2")),
        )
    }
}
