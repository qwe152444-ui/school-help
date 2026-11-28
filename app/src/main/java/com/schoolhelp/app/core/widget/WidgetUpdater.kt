package com.schoolhelp.app.core.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

/**
 * 请求刷新所有已添加到桌面的小组件实例——Glance 的 updateAll() 对"用户还没添加这个
 * 小组件"的情况本身就是空操作，这里额外兜底捕获异常，确保小组件刷新这个非核心的
 * 副作用永远不会导致电费查询/课程表写入这些核心数据操作失败。
 */
object WidgetUpdater {

    suspend fun requestUpdate(context: Context) {
        try {
            SchoolHelpWidget().updateAll(context)
        } catch (e: Exception) {
            // 故意静默吞掉——小组件刷新失败不应该影响任何核心数据写入流程的成功/失败状态。
        }
    }
}
