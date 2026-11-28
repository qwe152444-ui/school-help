package com.schoolhelp.app.feature.schedule.data

import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.datastore.PrefKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 学期开始日期配置——课程表周视图算"当前第几周"要靠这个。 */
class SemesterConfigRepository(private val prefs: AppPreferencesDataStore) {

    fun observeSemesterStartMillis(): Flow<Long?> = prefs.flowOf(PrefKeys.SCHEDULE_SEMESTER_START_MILLIS)

    suspend fun setSemesterStartMillis(millis: Long) {
        prefs.set(PrefKeys.SCHEDULE_SEMESTER_START_MILLIS, millis)
    }
}
