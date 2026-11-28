package com.schoolhelp.app.feature.schedule.data

import kotlinx.coroutines.flow.Flow

/** 课程表 Repository——手动录入和文件导入都经过这里落库，UI 不直接碰 DAO。 */
class ScheduleRepository(private val dao: CourseDao) {

    fun observeCourses(): Flow<List<CourseEntity>> = dao.observeAll()

    suspend fun addCourse(course: CourseEntity): Long = dao.insert(course)

    suspend fun updateCourse(course: CourseEntity) = dao.update(course)

    suspend fun deleteCourse(course: CourseEntity) = dao.delete(course)

    /** 导入前先清空上一次"文件导入"来源的课程，避免重复导入造成课表重叠；手动录入的课程不受影响。 */
    suspend fun replaceImported(courses: List<CourseEntity>) {
        dao.deleteBySource(CourseSource.IMPORTED)
        dao.insertAll(courses.map { it.copy(source = CourseSource.IMPORTED) })
    }

    suspend fun exportAllAsJson(): String = ScheduleJsonCodec.encode(dao.allOnce())
}
