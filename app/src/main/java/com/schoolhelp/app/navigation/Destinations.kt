package com.schoolhelp.app.navigation

sealed class Destination(val route: String, val label: String, val enLabel: String) {
    data object Home : Destination("home", "首页", "HOME")
    data object Electricity : Destination("electricity", "电费", "ELECTRICITY")
    data object CampusCard : Destination("campuscard", "校园卡", "CARD")
    data object Schedule : Destination("schedule", "课表", "SCHEDULE")
    data object Focus : Destination("focus", "专注", "FOCUS")
    data object Settings : Destination("settings", "设置", "SETTINGS")
    /** 关于页和开源许可证页是从设置页点进去的二级页面，不进底部导航。 */
    data object About : Destination("about", "关于", "ABOUT")
    data object OpenSourceLicenses : Destination("licenses", "开源许可证", "LICENSES")

    companion object {
        val bottomBarItems = listOf(Home, Electricity, CampusCard, Schedule, Focus, Settings)
    }
}
