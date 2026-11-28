package com.schoolhelp.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.schoolhelp.app.feature.electricity.data.ElectricityDao
import com.schoolhelp.app.feature.electricity.data.ElectricitySnapshotEntity
import com.schoolhelp.app.feature.focus.data.FocusDao
import com.schoolhelp.app.feature.focus.data.FocusSessionEntity
import com.schoolhelp.app.feature.schedule.data.CourseDao
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.DEFAULT_SCHEDULE_GROUP_NAME
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupDao
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupEntity

/**
 * v1 -> v2：引入课表分组（多套课表切换）。
 * - 新建 schedule_group 表，插入 id=1 的默认分组（原来挂在 DataStore 里的全局学期开始日
 *   不在这里搬，Room 迁移接触不到 DataStore，由 [com.schoolhelp.app.feature.schedule.data.ScheduleGroupRepository]
 *   在应用层用 [com.schoolhelp.app.feature.schedule.data.LegacySemesterStartMigration] 做一次性迁移）。
 * - course 表加 groupId 列，默认值 1，老数据全部自动挂到默认分组下，不会丢数据。
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `schedule_group` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`semesterStartMillis` INTEGER, " +
                "`sortOrder` INTEGER NOT NULL, " +
                "`createdAtMillis` INTEGER NOT NULL)",
        )
        db.execSQL(
            "INSERT INTO `schedule_group` (`id`, `name`, `semesterStartMillis`, `sortOrder`, `createdAtMillis`) " +
                "VALUES (1, '$DEFAULT_SCHEDULE_GROUP_NAME', NULL, 0, 0)",
        )
        db.execSQL("ALTER TABLE `course` ADD COLUMN `groupId` INTEGER NOT NULL DEFAULT 1")
    }
}

@Database(
    entities = [
        ElectricitySnapshotEntity::class,
        CourseEntity::class,
        ScheduleGroupEntity::class,
        FocusSessionEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun electricityDao(): ElectricityDao
    abstract fun courseDao(): CourseDao
    abstract fun scheduleGroupDao(): ScheduleGroupDao
    abstract fun focusDao(): FocusDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "schoolhelp.db")
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
    }
}
