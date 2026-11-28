package com.schoolhelp.app.feature.schedule.data

import com.schoolhelp.app.core.common.OnDataChanged
import kotlinx.coroutines.flow.Flow

/**
 * 课程表 Repository——手动录入和文件导入都经过这里落库，UI 不直接碰 DAO。
 * 多套课表分组上线后所有方法都带 groupId，只操作当前分组内的课程，分组间互相隔离。
 *
 * [onDataChanged] 在写操作后调用一次——目前只用来触发桌面小组件刷新今日课程。
 */
class ScheduleRepository(
    private val dao: CourseDao,
    private val onDataChanged: OnDataChanged = {},
) {

    fun observeCourses(groupId: Long): Flow<List<CourseEntity>> = dao.observeByGroup(groupId)

    suspend fun addCourse(course: CourseEntity): Long {
        val id = dao.insert(course)
        onDataChanged()
        return id
    }

    suspend fun updateCourse(course: CourseEntity) {
        dao.update(course)
        onDataChanged()
    }

    suspend fun deleteCourse(course: CourseEntity) {
        dao.delete(course)
        onDataChanged()
    }

    /** 导入前先清空同一分组里上一次"文件导入"来源的课程，避免课表重叠；手动录入的课程不受影响。 */
    suspend fun replaceImported(groupId: Long, courses: List<CourseEntity>) {
        dao.deleteBySourceInGroup(groupId, CourseSource.IMPORTED)
        dao.insertAll(courses.map { it.copy(source = CourseSource.IMPORTED, groupId = groupId) })
        onDataChanged()
    }

    suspend fun exportGroupAsJson(groupId: Long): String = ScheduleJsonCodec.encode(dao.allOnceInGroup(groupId))

    /** 分组被删除时一并清空它名下的课程，避免留下孤儿数据。 */
    suspend fun deleteAllInGroup(groupId: Long) {
        dao.deleteAllInGroup(groupId)
        onDataChanged()
    }
}
