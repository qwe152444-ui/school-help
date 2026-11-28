package com.schoolhelp.app.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 全应用唯一的一份本地偏好存储（DataStore）。
 * 各 Repository 只通过自己领域相关的 Key 读写，不互相越权访问对方的字段——
 * DataStore 本身只是存储介质，Repository 仍然是对外的唯一数据入口。
 */
private val Context.appPreferencesDataStore by preferencesDataStore(name = "schoolhelp_prefs")

object PrefKeys {
    // 宿舍电费配置——由抓包确认的真实接口字段决定（见 电费查询接口说明.md）
    val ELEC_BUILDING_ID = stringPreferencesKey("elec_building_id")
    val ELEC_BUILDING_NAME = stringPreferencesKey("elec_building_name")
    val ELEC_ROOM_ID = stringPreferencesKey("elec_room_id")
    val ELEC_LOW_BALANCE_THRESHOLD = doublePreferencesKey("elec_low_balance_threshold")

    // 课程表——旧版全局学期开始日期，多课表分组功能上线后废弃，只在升级时读一次用来
    // 迁移进默认分组（见 LegacySemesterStartMigration），新代码不要再写它。
    val SCHEDULE_SEMESTER_START_MILLIS = androidx.datastore.preferences.core.longPreferencesKey("schedule_semester_start_millis")
    /** 当前激活的课表分组 id——没有值时表示还没切换过，用默认分组。 */
    val SCHEDULE_ACTIVE_GROUP_ID = androidx.datastore.preferences.core.longPreferencesKey("schedule_active_group_id")

    // 主题
    /** 存的是 DarkModeConfig 枚举的 name（FOLLOW_SYSTEM/LIGHT/DARK），不是单纯的布尔开关。 */
    val THEME_DARK_MODE_CONFIG = stringPreferencesKey("theme_dark_mode_config")
    /** 选哪一套主题（档案站/蓝图/...）——和深色模式开关是两个独立维度，可以任意组合。 */
    val THEME_ID = stringPreferencesKey("theme_id")
}

class AppPreferencesDataStore(private val context: Context) {

    val data: Flow<Preferences> get() = context.appPreferencesDataStore.data

    fun <T> flowOf(key: Preferences.Key<T>): Flow<T?> =
        context.appPreferencesDataStore.data.map { it[key] }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.appPreferencesDataStore.edit { it[key] = value }
    }

    /** 把一次事务内的多项写入委托给调用方，避免多次独立 set() 造成"部分字段已更新、部分还是旧值"的中间态。 */
    suspend fun edit(
        transform: suspend (androidx.datastore.preferences.core.MutablePreferences) -> Unit,
    ) {
        context.appPreferencesDataStore.edit(transform)
    }

    suspend fun <T> remove(key: Preferences.Key<T>) {
        context.appPreferencesDataStore.edit { it.remove(key) }
    }
}
