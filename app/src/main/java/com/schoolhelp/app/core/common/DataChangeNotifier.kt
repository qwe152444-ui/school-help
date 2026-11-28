package com.schoolhelp.app.core.common

/**
 * 通用的"数据变更后要做点什么"回调——各 Repository 在关键写操作后调用，但不关心
 * 调用方具体会做什么（目前只有桌面小组件刷新用到它，但类型本身不叫"Widget"，
 * 避免数据层反向依赖 UI 框架概念）。默认实现是空操作，不传就什么都不做。
 */
typealias OnDataChanged = suspend () -> Unit
