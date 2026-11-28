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
    /** 用户使用协议/隐私政策——内置阅读页，不跳转外部网页。 */
    data object TermsOfService : Destination("terms", "用户使用协议", "TERMS")
    data object PrivacyPolicy : Destination("privacy", "隐私政策", "PRIVACY")

    companion object {
        val bottomBarItems = listOf(Home, Electricity, CampusCard, Schedule, Focus, Settings)
    }
}
