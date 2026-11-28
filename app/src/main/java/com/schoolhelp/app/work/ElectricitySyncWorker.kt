package com.schoolhelp.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import com.schoolhelp.app.SchoolHelpApp
import com.schoolhelp.app.core.notification.ElectricityNotifier
import com.schoolhelp.app.feature.electricity.data.RefreshOutcome
import kotlinx.coroutines.flow.first

/**
 * 后台周期任务——按已保存的宿舍配置刷新一次余额并写入本地缓存；
 * 刷新成功且余额低于用户设置的阈值时，顺带推送一条系统通知
 * （之前这里只更新缓存，用户不打开电费页永远不会知道余额低了，不是真正的"提醒"）。
 */
class ElectricitySyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val container = (applicationContext as SchoolHelpApp).container
        return try {
            // 后台任务只取一次当前配置快照，不长期订阅 Flow
            val config = container.electricityConfigRepository.observeDormConfig().first()
            if (!config.isConfigured) return Result.success()

            val outcome = container.electricityRepository.refresh(config, force = false)
            if (outcome is RefreshOutcome.Success) {
                val balance = outcome.balanceYuan
                val threshold = container.electricityConfigRepository.observeLowBalanceThreshold().first()
                if (balance != null && balance < threshold) {
                    ElectricityNotifier.notifyLowBalance(
                        applicationContext,
                        config.buildingName,
                        config.roomId,
                        balance,
                    )
                }
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
