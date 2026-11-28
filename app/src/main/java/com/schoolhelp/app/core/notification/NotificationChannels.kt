package com.schoolhelp.app.core.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

/** 通知渠道的创建只在应用启动时做一次，之后各处直接复用渠道 ID 即可。 */
object NotificationChannels {
    const val ELECTRICITY_LOW_BALANCE = "electricity_low_balance"

    fun ensureCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            ELECTRICITY_LOW_BALANCE,
            "电费余额提醒",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "宿舍电费余额过低时提醒"
        }
        manager.createNotificationChannel(channel)
    }
}
