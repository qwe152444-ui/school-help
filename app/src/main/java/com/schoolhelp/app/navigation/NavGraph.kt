package com.schoolhelp.app.navigation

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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.schoolhelp.app.feature.about.ui.OpenSourceLicensesScreen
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
}

@Composable
fun SchoolHelpNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val factory = appViewModelFactory(container)

    Scaffold(
        bottomBar = { SchoolHelpBottomBar(navController) },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Home.route,
            modifier = Modifier.padding(innerPadding),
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
            composable(Destination.About.route) {
                val vm: AboutViewModel = viewModel(factory = factory)
                AboutScreen(
                    viewModel = vm,
                    currentVersionName = com.schoolhelp.app.BuildConfig.VERSION_NAME,
                    onOpenLicenses = { navController.navigate(Destination.OpenSourceLicenses.route) },
                )
            }
            composable(Destination.OpenSourceLicenses.route) {
                OpenSourceLicensesScreen()
            }
        }
    }
}

@Composable
private fun SchoolHelpBottomBar(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    NavigationBar {
        Destination.bottomBarItems.forEach { destination ->
            NavigationBarItem(
                selected = currentRoute == destination.route,
                onClick = {
                    navController.navigate(destination.route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Icon(iconFor(destination), contentDescription = destination.label) },
                label = { Text(destination.label) },
            )
        }
    }
}
