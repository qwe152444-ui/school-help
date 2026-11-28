package com.schoolhelp.app.feature.schedule.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** 迁移时写入的默认分组，老用户升级后全部课程自动挂在这个分组下，不会丢数据。 */
const val DEFAULT_SCHEDULE_GROUP_ID = 1L
const val DEFAULT_SCHEDULE_GROUP_NAME = "默认课表"

/**
 * 课表分组——支持"主修/辅修/自定义"等多套课表切换。每个分组有自己的学期开始日期，
 * 不再是全局唯一的设置（原来挂在设置页的全局学期开始日已废弃，迁移进默认分组，见
 * [LegacySemesterStartMigration]）。
 */
@Entity(tableName = "schedule_group")
data class ScheduleGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val semesterStartMillis: Long? = null,
    /** 排序位置，越小越靠前；新建分组排在已有分组之后。 */
    val sortOrder: Int = 0,
    val createdAtMillis: Long,
)

@Dao
interface ScheduleGroupDao {

    @Query("SELECT * FROM schedule_group ORDER BY sortOrder, id")
    fun observeAll(): Flow<List<ScheduleGroupEntity>>

    @Query("SELECT * FROM schedule_group ORDER BY sortOrder, id")
    suspend fun allOnce(): List<ScheduleGroupEntity>

    @Query("SELECT * FROM schedule_group WHERE id = :id")
    suspend fun findById(id: Long): ScheduleGroupEntity?

    @Insert
    suspend fun insert(group: ScheduleGroupEntity): Long

    @Update
    suspend fun update(group: ScheduleGroupEntity)

    @Delete
    suspend fun delete(group: ScheduleGroupEntity)
}
