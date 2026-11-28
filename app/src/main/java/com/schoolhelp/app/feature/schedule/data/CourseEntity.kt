package com.schoolhelp.app.feature.schedule.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * 课程数据——参考"拾光课程表"的功能设计自行实现（周课表 + 起始周一/周日可配置），
 * 不直接引入其 Compose Multiplatform 源码。支持手动录入和文件导入两种来源，
 * [source] 字段只是标记来源，不影响展示逻辑。
 *
 * [groupId] 指向所属的课表分组（见 [ScheduleGroupEntity]）——多套课表切换功能引入，
 * 老数据库升级后全部课程通过迁移挂在 [DEFAULT_SCHEDULE_GROUP_ID] 下，不会丢数据。
 */
@Entity(tableName = "course")
data class CourseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val teacher: String = "",
    val location: String = "",
    /** 1 = 周一 … 7 = 周日 */
    val dayOfWeek: Int,
    /** 第几节开始（对应 periods 表，从 1 计） */
    val startPeriod: Int,
    val endPeriod: Int,
    /** 逗号分隔的周次列表，例如 "1,2,3,4,5,6,7,8" */
    val weeks: String,
    val colorHex: String = "#161616",
    val source: CourseSource = CourseSource.MANUAL,
    val createdAtMillis: Long,
    val groupId: Long = DEFAULT_SCHEDULE_GROUP_ID,
)

enum class CourseSource { MANUAL, IMPORTED }

@Dao
interface CourseDao {

    @Query("SELECT * FROM course WHERE groupId = :groupId ORDER BY dayOfWeek, startPeriod")
    fun observeByGroup(groupId: Long): Flow<List<CourseEntity>>

    @Insert
    suspend fun insert(course: CourseEntity): Long

    @Insert
    suspend fun insertAll(courses: List<CourseEntity>)

    @Update
    suspend fun update(course: CourseEntity)

    @Delete
    suspend fun delete(course: CourseEntity)

    @Query("DELETE FROM course WHERE groupId = :groupId AND source = :source")
    suspend fun deleteBySourceInGroup(groupId: Long, source: CourseSource)

    @Query("SELECT * FROM course WHERE groupId = :groupId")
    suspend fun allOnceInGroup(groupId: Long): List<CourseEntity>

    @Query("DELETE FROM course WHERE groupId = :groupId")
    suspend fun deleteAllInGroup(groupId: Long)
}
