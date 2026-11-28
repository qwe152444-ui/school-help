package com.schoolhelp.app.core.notification

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * 真正发出电费低余额提醒——之前只在打开电费页时显示一个黄色标记，不是严格意义上的"提醒"。
 * 后台同步任务刷新到新余额后调用这里，如果低于阈值且用户已授权通知权限，才会推送系统通知。
 */
object ElectricityNotifier {

    private const val NOTIFICATION_ID = 1001

    fun notifyLowBalance(context: Context, buildingName: String, roomId: String, balanceYuan: Double) {
        if (!hasNotificationPermission(context)) return

        val notification = NotificationCompat.Builder(context, NotificationChannels.ELECTRICITY_LOW_BALANCE)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle("宿舍电费余额偏低")
            .setContentText("$buildingName $roomId 房剩余 %.2f 元，请及时缴费".format(balanceYuan))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true // 13 以下不需要运行时权限
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }
}
