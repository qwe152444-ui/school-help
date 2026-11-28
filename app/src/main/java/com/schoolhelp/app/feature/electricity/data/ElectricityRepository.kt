package com.schoolhelp.app.feature.electricity.data

import com.schoolhelp.app.core.common.TimeUtils
import com.schoolhelp.app.core.common.OnDataChanged
import com.schoolhelp.app.core.common.DateBoundaries
import kotlinx.coroutines.flow.Flow

/**
 * 电费 Repository——数据的唯一入口：
 * UI 永远只订阅 observeLatest()/observeHistory() 读本地缓存，
 * refresh() 负责"先读缓存、按节流窗口决定要不要打一次真实请求、再把结果写回缓存"。
 *
 * 接口说明文档明确要求"不要高频轮询，建议≥30分钟一次"，所以节流窗口写死在这里，
 * 不暴露成可以被 UI 随意绕过的参数。
 *
 * [onDataChanged] 在每次成功写入新快照后调用一次——目前只用来触发桌面小组件刷新，
 * 默认空操作，不传什么都不做。
 */
class ElectricityRepository(
    private val api: ElectricityApi,
    private val dao: ElectricityDao,
    private val onDataChanged: OnDataChanged = {},
) {
    companion object {
        /** 接口说明文档的建议节流窗口：不要高频轮询学校服务器。 */
        val MIN_REFRESH_INTERVAL_MILLIS = 30 * 60 * 1000L
        /** 图表最大支持的时间范围——一次性拉够 30 天的数据，7/30 天切换不用重新查询。 */
        const val CHART_MAX_RANGE_DAYS = 30
    }

    fun observeLatest(config: DormConfig): Flow<ElectricitySnapshotEntity?> =
        dao.observeLatest(config.buildingId, config.roomId)

    fun observeHistory(config: DormConfig, limit: Int = 30): Flow<List<ElectricitySnapshotEntity>> =
        dao.observeHistory(config.buildingId, config.roomId, limit)

    /** 给图表用的数据——固定拉最近 30 天窗口内的全部快照（升序），UI 层按需要的天数再切片展示。 */
    fun observeChartHistory(config: DormConfig): Flow<List<ElectricitySnapshotEntity>> {
        val sinceMillis = DateBoundaries.startOfTodayMillis() - (CHART_MAX_RANGE_DAYS - 1) * 24 * 60 * 60 * 1000L
        return dao.observeSince(config.buildingId, config.roomId, sinceMillis)
    }

    /**
     * @param force 忽略节流窗口强制刷新（例如用户下拉刷新的主动操作），
     *              定时后台同步任务不应该传 true。
     */
    suspend fun refresh(config: DormConfig, force: Boolean = false): RefreshOutcome {
        if (!config.isConfigured) return RefreshOutcome.NotConfigured

        if (!force) {
            val latest = dao.latestOnce(config.buildingId, config.roomId)
            if (latest != null && !TimeUtils.isStale(latest.fetchedAtMillis, MIN_REFRESH_INTERVAL_MILLIS)) {
                return RefreshOutcome.SkippedTooSoon
            }
        }

        return when (val result = api.queryRoomInfo(config.buildingId, config.buildingName, config.roomId)) {
            is ElectricityApi.ApiResult.Success -> {
                val info = result.info
                val isOk = info.retCode == "0"
                val balance = if (isOk) ElectricityParser.extractBalance(info.errMsg) else null
                dao.insert(
                    ElectricitySnapshotEntity(
                        buildingId = config.buildingId,
                        buildingName = config.buildingName,
                        roomId = config.roomId,
                        balanceYuan = balance,
                        retCode = info.retCode,
                        rawMessage = info.errMsg,
                        isSuccess = isOk,
                        fetchedAtMillis = TimeUtils.nowMillis(),
                    ),
                )
                onDataChanged()
                if (isOk) RefreshOutcome.Success(balance) else RefreshOutcome.ServerError(info.errMsg)
            }

            is ElectricityApi.ApiResult.Failure -> RefreshOutcome.NetworkError(result.message)
        }
    }
}

sealed interface RefreshOutcome {
    data object NotConfigured : RefreshOutcome
    data object SkippedTooSoon : RefreshOutcome
    data class Success(val balanceYuan: Double?) : RefreshOutcome
    data class ServerError(val message: String) : RefreshOutcome
    data class NetworkError(val message: String) : RefreshOutcome
}
