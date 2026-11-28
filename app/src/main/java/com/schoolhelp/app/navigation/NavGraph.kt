package com.schoolhelp.app.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.schoolhelp.app.di.AppContainer
import com.schoolhelp.app.di.appViewModelFactory
import com.schoolhelp.app.feature.about.ui.AboutScreen
import com.schoolhelp.app.feature.about.ui.AboutViewModel
import com.schoolhelp.app.feature.about.ui.LegalDocumentScreen
import com.schoolhelp.app.feature.about.ui.OpenSourceLicensesScreen
import com.schoolhelp.app.feature.about.data.LegalDocuments
import com.schoolhelp.app.core.designsystem.EndfieldBackgroundGrid
import com.schoolhelp.app.core.designsystem.EndfieldBottomBar
import com.schoolhelp.app.core.designsystem.EndfieldBottomBarItem
import com.schoolhelp.app.feature.campuscard.ui.CampusCardScreen
import com.schoolhelp.app.feature.electricity.ui.ElectricityScreen
import com.schoolhelp.app.feature.electricity.ui.ElectricityViewModel
import com.schoolhelp.app.feature.focus.ui.FocusScreen
import com.schoolhelp.app.feature.focus.ui.FocusViewModel
import com.schoolhelp.app.feature.home.ui.HomeScreen
import com.schoolhelp.app.feature.home.ui.HomeViewModel
import com.schoolhelp.app.feature.schedule.ui.ScheduleScreen
import com.schoolhelp.app.feature.schedule.ui.ScheduleViewModel
import com.schoolhelp.app.feature.settings.ui.SettingsScreen
import com.schoolhelp.app.feature.settings.ui.SettingsViewModel

private fun iconFor(destination: Destination): ImageVector = when (destination) {
    Destination.Home -> Icons.Filled.Home
    Destination.Electricity -> Icons.Filled.AccountBalanceWallet
    Destination.CampusCard -> Icons.Filled.CreditCard
    Destination.Schedule -> Icons.Filled.CalendarMonth
    Destination.Focus -> Icons.Filled.Timer
    Destination.Settings -> Icons.Filled.Settings
    // About/OpenSourceLicenses 不进底部导航（不在 bottomBarItems 列表里），这两个分支永远不会
    // 被真正调用到，但密封类的 when 表达式要求穷尽覆盖全部子类，所以还是要补上，不能用 else。
    Destination.About -> Icons.Filled.Info
    Destination.OpenSourceLicenses -> Icons.Filled.Article
    Destination.TermsOfService -> Icons.Filled.Article
    Destination.PrivacyPolicy -> Icons.Filled.Info
}

/** 二级页面推入动效时长——点击"关于/开源许可证/用户协议/隐私政策"这类从底部导航进入的子
 * 层级页面时，建立"从右侧滑入进入子层级，返回时向右侧滑出"的空间连续性，而不是硬切。 */
private const val PAGE_TRANSITION_MS = 220

@Composable
fun SchoolHelpNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val factory = appViewModelFactory(container)

    Scaffold(
        bottomBar = { SchoolHelpBottomBar(navController) },
    ) { innerPadding ->
        // 背景工程纹理统一在这一处绘制，覆盖全部页面，不需要每个 Screen 自己重复接入。
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        EndfieldBackgroundGrid(modifier = Modifier.fillMaxSize())
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(Destination.Home.route) {
                val vm: HomeViewModel = viewModel(factory = factory)
                HomeScreen(vm)
            }
            composable(Destination.Electricity.route) {
                val vm: ElectricityViewModel = viewModel(factory = factory)
                ElectricityScreen(vm)
            }
            composable(Destination.CampusCard.route) {
                CampusCardScreen()
            }
            composable(Destination.Schedule.route) {
                val vm: ScheduleViewModel = viewModel(factory = factory)
                ScheduleScreen(vm)
            }
            composable(Destination.Focus.route) {
                val vm: FocusViewModel = viewModel(factory = factory)
                FocusScreen(vm)
            }
            composable(Destination.Settings.route) {
                val vm: SettingsViewModel = viewModel(factory = factory)
                SettingsScreen(
                    viewModel = vm,
                    onOpenAbout = { navController.navigate(Destination.About.route) },
                )
            }
            composable(
                Destination.About.route,
                enterTransition = { slideInHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeIn(tween(PAGE_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(PAGE_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(PAGE_TRANSITION_MS)) },
                popExitTransition = { slideOutHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeOut(tween(PAGE_TRANSITION_MS)) },
            ) {
                val vm: AboutViewModel = viewModel(factory = factory)
                AboutScreen(
                    viewModel = vm,
                    currentVersionName = com.schoolhelp.app.BuildConfig.VERSION_NAME,
                    onOpenLicenses = { navController.navigate(Destination.OpenSourceLicenses.route) },
                    onOpenTermsOfService = { navController.navigate(Destination.TermsOfService.route) },
                    onOpenPrivacyPolicy = { navController.navigate(Destination.PrivacyPolicy.route) },
                )
            }
            composable(
                Destination.OpenSourceLicenses.route,
                enterTransition = { slideInHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeIn(tween(PAGE_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(PAGE_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(PAGE_TRANSITION_MS)) },
                popExitTransition = { slideOutHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeOut(tween(PAGE_TRANSITION_MS)) },
            ) {
                OpenSourceLicensesScreen()
            }
            composable(
                Destination.TermsOfService.route,
                enterTransition = { slideInHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeIn(tween(PAGE_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(PAGE_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(PAGE_TRANSITION_MS)) },
                popExitTransition = { slideOutHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeOut(tween(PAGE_TRANSITION_MS)) },
            ) {
                LegalDocumentScreen(titleCn = "用户使用协议", eyebrowEn = "ABOUT > TERMS OF SERVICE", body = LegalDocuments.termsOfService)
            }
            composable(
                Destination.PrivacyPolicy.route,
                enterTransition = { slideInHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeIn(tween(PAGE_TRANSITION_MS)) },
                exitTransition = { fadeOut(tween(PAGE_TRANSITION_MS)) },
                popEnterTransition = { fadeIn(tween(PAGE_TRANSITION_MS)) },
                popExitTransition = { slideOutHorizontally(tween(PAGE_TRANSITION_MS)) { it } + fadeOut(tween(PAGE_TRANSITION_MS)) },
            ) {
                LegalDocumentScreen(titleCn = "隐私政策", eyebrowEn = "ABOUT > PRIVACY POLICY", body = LegalDocuments.privacyPolicy)
            }
        }
        }
    }
}

@Composable
private fun SchoolHelpBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    EndfieldBottomBar(
        items = Destination.bottomBarItems.map { EndfieldBottomBarItem(it.route, it.label, iconFor(it)) },
        selectedRoute = currentRoute,
        onSelect = { route ->
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
    )
}
