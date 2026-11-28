package com.schoolhelp.app.feature.electricity.data

import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.datastore.PrefKeys
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class DormConfig(
    val buildingId: String,
    val buildingName: String,
    val roomId: String,
) {
    val isConfigured: Boolean get() = buildingId.isNotBlank() && roomId.isNotBlank()

    companion object {
        val EMPTY = DormConfig("", "", "")
    }
}

/**
 * 宿舍电费配置（楼栋/房间号）与低余额提醒阈值——本地偏好的唯一入口，
 * UI 不直接碰 DataStore。
 */
class ElectricityConfigRepository(private val prefs: AppPreferencesDataStore) {

    fun observeDormConfig(): Flow<DormConfig> = combine(
        prefs.flowOf(PrefKeys.ELEC_BUILDING_ID),
        prefs.flowOf(PrefKeys.ELEC_BUILDING_NAME),
        prefs.flowOf(PrefKeys.ELEC_ROOM_ID),
    ) { buildingId, buildingName, roomId ->
        DormConfig(buildingId.orEmpty(), buildingName.orEmpty(), roomId.orEmpty())
    }

    fun observeLowBalanceThreshold(): Flow<Double> =
        prefs.flowOf(PrefKeys.ELEC_LOW_BALANCE_THRESHOLD).map { it ?: DEFAULT_LOW_BALANCE_THRESHOLD }

    /**
     * 三个字段放在同一个事务里原子写入——避免分三次独立写入期间，
     * 订阅方（设置页用来决定是否重置输入框）观察到"楼栋已更新、房间号还是旧值"这种半新半旧的中间状态。
     */
    suspend fun setDormConfig(config: DormConfig) {
        prefs.edit { mutable ->
            mutable[PrefKeys.ELEC_BUILDING_ID] = config.buildingId
            mutable[PrefKeys.ELEC_BUILDING_NAME] = config.buildingName
            mutable[PrefKeys.ELEC_ROOM_ID] = config.roomId
        }
    }

    suspend fun setLowBalanceThreshold(yuan: Double) {
        prefs.set(PrefKeys.ELEC_LOW_BALANCE_THRESHOLD, yuan)
    }

    companion object {
        const val DEFAULT_LOW_BALANCE_THRESHOLD = 20.0
    }
}
