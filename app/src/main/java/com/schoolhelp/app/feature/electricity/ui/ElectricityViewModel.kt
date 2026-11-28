package com.schoolhelp.app.feature.electricity.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.feature.electricity.data.DormConfig
import com.schoolhelp.app.feature.electricity.data.ElectricityConfigRepository
import com.schoolhelp.app.feature.electricity.data.ElectricityRepository
import com.schoolhelp.app.feature.electricity.data.ElectricitySnapshotEntity
import com.schoolhelp.app.feature.electricity.data.ElectricityTelemetry
import com.schoolhelp.app.feature.electricity.data.ElectricityUsageCalculator
import com.schoolhelp.app.feature.electricity.data.RefreshOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ChartRangeDays(val days: Int, val label: String) {
    WEEK(7, "7 天"),
    MONTH(30, "30 天"),
}

enum class ChartKind { TREND_LINE, DAILY_USAGE_BAR, HEAT_GRID }

data class ElectricityUiState(
    val dormConfig: DormConfig = DormConfig.EMPTY,
    val latest: ElectricitySnapshotEntity? = null,
    val history: List<ElectricitySnapshotEntity> = emptyList(),
    val lowBalanceThreshold: Double = ElectricityConfigRepository.DEFAULT_LOW_BALANCE_THRESHOLD,
    val isRefreshing: Boolean = false,
    val lastMessage: String? = null,
    val chartRange: ChartRangeDays = ChartRangeDays.WEEK,
    val selectedChartKind: ChartKind = ChartKind.TREND_LINE,
    val trendPoints: List<ElectricityUsageCalculator.BalancePoint> = emptyList(),
    val dailyUsage: List<ElectricityUsageCalculator.DailyUsage> = emptyList(),
    /** 日均消耗（元/天）——null 表示数据不够，UI 应该显示占位符而不是 0。 */
    val avgDailyUsageYuan: Double? = null,
    /** 预计还能用多少天——同样 null 表示算不出来，不编造数字。 */
    val estimatedDaysRemaining: Double? = null,
) {
    val isLowBalance: Boolean get() = (latest?.balanceYuan ?: Double.MAX_VALUE) < lowBalanceThreshold
}

@OptIn(ExperimentalCoroutinesApi::class)
class ElectricityViewModel(
    private val repository: ElectricityRepository,
    private val configRepository: ElectricityConfigRepository,
) : ViewModel() {

    private val _isRefreshing = MutableStateFlow(false)
    private val _lastMessage = MutableStateFlow<String?>(null)
    private val _chartRange = MutableStateFlow(ChartRangeDays.WEEK)
    private val _selectedChartKind = MutableStateFlow(ChartKind.TREND_LINE)

    val uiState: StateFlow<ElectricityUiState> = combine(
        configRepository.observeDormConfig(),
        configRepository.observeLowBalanceThreshold(),
        _isRefreshing,
        _lastMessage,
    ) { config, threshold, refreshing, message ->
        Triple(config, threshold, refreshing) to message
    }.flatMapLatest { (triple, message) ->
        val (config, threshold, refreshing) = triple
        combine(
            repository.observeLatest(config),
            repository.observeHistory(config),
            repository.observeChartHistory(config),
            _chartRange,
            _selectedChartKind,
        ) { latest, history, chartHistory, range, kind ->
            val successfulPoints = chartHistory
                .filter { it.isSuccess && it.balanceYuan != null }
                .map { ElectricityUsageCalculator.BalancePoint(it.fetchedAtMillis, it.balanceYuan!!) }
            val now = System.currentTimeMillis()
            val dailyUsage = ElectricityUsageCalculator.computeDailyUsage(successfulPoints, range.days, now)
            val avgDailyUsage = ElectricityTelemetry.averageDailyUsage(dailyUsage)

            ElectricityUiState(
                dormConfig = config,
                latest = latest,
                history = history,
                lowBalanceThreshold = threshold,
                isRefreshing = refreshing,
                lastMessage = message,
                chartRange = range,
                selectedChartKind = kind,
                trendPoints = ElectricityUsageCalculator.filterLastNDays(successfulPoints, range.days, now),
                dailyUsage = dailyUsage,
                avgDailyUsageYuan = avgDailyUsage,
                estimatedDaysRemaining = ElectricityTelemetry.estimatedDaysRemaining(latest?.balanceYuan, avgDailyUsage),
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ElectricityUiState())

    /** 下拉刷新等用户主动操作传 force=true，忽略 30 分钟节流窗口。 */
    fun refresh(force: Boolean = true) {
        viewModelScope.launch {
            val config = uiState.value.dormConfig
            if (!config.isConfigured) {
                _lastMessage.value = "请先在设置里填写宿舍楼栋和房间号"
                return@launch
            }
            _isRefreshing.value = true
            val outcome = repository.refresh(config, force)
            _lastMessage.value = when (outcome) {
                is RefreshOutcome.Success -> null
                RefreshOutcome.NotConfigured -> "请先在设置里填写宿舍楼栋和房间号"
                RefreshOutcome.SkippedTooSoon -> "距上次查询不足 30 分钟，已显示缓存数据"
                is RefreshOutcome.ServerError -> outcome.message
                is RefreshOutcome.NetworkError -> "网络请求失败：${outcome.message}"
            }
            _isRefreshing.value = false
        }
    }

    fun setChartRange(range: ChartRangeDays) {
        _chartRange.value = range
    }

    fun setChartKind(kind: ChartKind) {
        _selectedChartKind.value = kind
    }
}
