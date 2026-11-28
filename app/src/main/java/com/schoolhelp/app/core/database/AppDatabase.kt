package com.schoolhelp.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.schoolhelp.app.feature.electricity.data.ElectricityDao
import com.schoolhelp.app.feature.electricity.data.ElectricitySnapshotEntity
import com.schoolhelp.app.feature.focus.data.FocusDao
import com.schoolhelp.app.feature.focus.data.FocusSessionEntity
import com.schoolhelp.app.feature.schedule.data.CourseDao
import com.schoolhelp.app.feature.schedule.data.CourseEntity

@Database(
    entities = [
        ElectricitySnapshotEntity::class,
        CourseEntity::class,
        FocusSessionEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun electricityDao(): ElectricityDao
    abstract fun courseDao(): CourseDao
    abstract fun focusDao(): FocusDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context, AppDatabase::class.java, "schoolhelp.db")
                    .build()
                    .also { instance = it }
            }
    }
}
