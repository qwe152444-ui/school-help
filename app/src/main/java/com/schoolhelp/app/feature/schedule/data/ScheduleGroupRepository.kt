package com.schoolhelp.app.feature.schedule.data

import com.schoolhelp.app.core.common.OnDataChanged
import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.datastore.PrefKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 课表分组 Repository——新建/重命名/删除/切换激活分组、每个分组自己的学期开始日期。
 * 具体的删除/迁移决策逻辑在 [ScheduleGroupPolicy.kt] 里的纯函数，这里只负责接线
 * DAO 和 DataStore，不重复写判断逻辑。
 *
 * [onDataChanged] 在切换分组/改学期日期等会影响小组件展示的操作后调用一次。
 */
class ScheduleGroupRepository(
    private val dao: ScheduleGroupDao,
    private val prefs: AppPreferencesDataStore,
    private val onDataChanged: OnDataChanged = {},
) {

    fun observeGroups(): Flow<List<ScheduleGroupEntity>> = dao.observeAll()

    fun observeActiveGroupId(): Flow<Long> =
        prefs.flowOf(PrefKeys.SCHEDULE_ACTIVE_GROUP_ID).map { it ?: DEFAULT_SCHEDULE_GROUP_ID }

    suspend fun setActiveGroupId(id: Long) {
        prefs.set(PrefKeys.SCHEDULE_ACTIVE_GROUP_ID, id)
        onDataChanged()
    }

    suspend fun createGroup(name: String): Long {
        val existing = dao.allOnce()
        val group = ScheduleGroupEntity(
            name = name,
            sortOrder = ScheduleGroupNaming.nextSortOrder(existing.map { it.sortOrder }),
            createdAtMillis = System.currentTimeMillis(),
        )
        val id = dao.insert(group)
        onDataChanged()
        return id
    }

    /** 新建分组时如果用户没填名字，用这个取一个不和现有分组撞车的默认名。 */
    suspend fun suggestNewGroupName(): String {
        val existing = dao.allOnce()
        return ScheduleGroupNaming.defaultName(existing.map { it.name })
    }

    suspend fun renameGroup(id: Long, newName: String) {
        val group = dao.findById(id) ?: return
        dao.update(group.copy(name = newName))
        onDataChanged()
    }

    suspend fun setSemesterStart(groupId: Long, millis: Long) {
        val group = dao.findById(groupId) ?: return
        dao.update(group.copy(semesterStartMillis = millis))
        onDataChanged()
    }

    /**
     * 删除分组；至少保留一个，删除激活分组时自动切换到另一个剩余分组。
     * @return true 表示真的删除了；false 表示被拒绝（只剩这一个分组了）。
     */
    suspend fun deleteGroup(id: Long): Boolean {
        val all = dao.allOnce()
        val currentActive = observeActiveGroupId().first()
        val newActive = ScheduleGroupDeletionPolicy.resolveAfterDelete(
            groupIds = all.map { it.id },
            deletingId = id,
            currentActiveId = currentActive,
        ) ?: return false

        val target = all.firstOrNull { it.id == id } ?: return false
        dao.delete(target)
        if (newActive != currentActive) {
            setActiveGroupId(newActive) // 已经会调用一次 onDataChanged
        } else {
            onDataChanged()
        }
        return true
    }

    /**
     * 一次性迁移：老用户升级后，DataStore 里原来的全局学期开始日期搬进默认分组。
     * 只在默认分组还没有自己的学期开始日时才搬，不会覆盖用户在新 UI 里已经设置的值。
     * 建议在应用启动时调用一次（幂等，重复调用不会有副作用）。
     */
    suspend fun migrateLegacyGlobalSemesterStartIfNeeded() {
        val legacyMillis = prefs.flowOf(PrefKeys.SCHEDULE_SEMESTER_START_MILLIS).first()
        val defaultGroup = dao.findById(DEFAULT_SCHEDULE_GROUP_ID) ?: return
        val toWrite = LegacySemesterStartMigration.resolve(
            legacyMillis = legacyMillis,
            currentDefaultGroupSemesterStart = defaultGroup.semesterStartMillis,
        ) ?: return
        dao.update(defaultGroup.copy(semesterStartMillis = toWrite))
    }
}
