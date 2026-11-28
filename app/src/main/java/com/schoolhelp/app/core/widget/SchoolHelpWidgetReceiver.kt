package com.schoolhelp.app.core.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** 系统通过这个 Receiver 找到小组件实例——真正的渲染逻辑都在 [SchoolHelpWidget] 里。 */
class SchoolHelpWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SchoolHelpWidget()
}
