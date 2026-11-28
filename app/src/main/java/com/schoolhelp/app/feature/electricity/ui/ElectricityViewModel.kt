package com.schoolhelp.app.feature.electricity.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.feature.electricity.data.DormConfig
import com.schoolhelp.app.feature.electricity.data.ElectricityConfigRepository
import com.schoolhelp.app.feature.electricity.data.ElectricityRepository
import com.schoolhelp.app.feature.electricity.data.ElectricitySnapshotEntity
import com.schoolhelp.app.feature.electricity.data.RefreshOutcome
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ElectricityUiState(
    val dormConfig: DormConfig = DormConfig.EMPTY,
    val latest: ElectricitySnapshotEntity? = null,
    val history: List<ElectricitySnapshotEntity> = emptyList(),
    val lowBalanceThreshold: Double = ElectricityConfigRepository.DEFAULT_LOW_BALANCE_THRESHOLD,
    val isRefreshing: Boolean = false,
    val lastMessage: String? = null,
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
        ) { latest, history ->
            ElectricityUiState(
                dormConfig = config,
                latest = latest,
                history = history,
                lowBalanceThreshold = threshold,
                isRefreshing = refreshing,
                lastMessage = message,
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
}
