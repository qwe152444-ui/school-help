package com.schoolhelp.app

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import com.schoolhelp.app.core.notification.NotificationChannels
import androidx.work.WorkManager
import com.schoolhelp.app.di.AppContainer
import com.schoolhelp.app.work.ElectricitySyncWorker
import java.util.concurrent.TimeUnit

class SchoolHelpApp : Application() {

    lateinit var container: AppContainer
    /** 只用于启动时的一次性迁移等轻量任务，不承载长期业务逻辑。 */
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NotificationChannels.ensureCreated(this)
        schedulePeriodicElectricitySync()
        applicationScope.launch {
            container.scheduleGroupRepository.migrateLegacyGlobalSemesterStartIfNeeded()
        }
    }

    /**
     * 后台定时刷新电费余额——远高于接口说明文档要求的 30 分钟节流窗口，
     * 避免给学校服务器增加不必要的压力。
     */
    private fun schedulePeriodicElectricitySync() {
        val request = PeriodicWorkRequestBuilder<ElectricitySyncWorker>(6, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "electricity_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }
}
