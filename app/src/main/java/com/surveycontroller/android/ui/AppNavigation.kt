package com.surveycontroller.android.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.surveycontroller.android.ui.components.StudioBottomBar
import com.surveycontroller.android.ui.components.StudioTabItem
import com.surveycontroller.android.ui.screens.AboutScreen
import com.surveycontroller.android.ui.screens.AnswerRulesScreen
import com.surveycontroller.android.ui.screens.ConfigureScreen
import com.surveycontroller.android.ui.screens.HomeScreen
import com.surveycontroller.android.ui.screens.IpUsageScreen
import com.surveycontroller.android.ui.screens.RunScreen
import com.surveycontroller.android.ui.screens.ScanScreen
import com.surveycontroller.android.ui.screens.SettingsScreen
import top.yukonga.miuix.kmp.basic.Scaffold

object Routes {
    const val HOME = "home"
    const val CONFIGURE = "configure"
    const val RUN = "run"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
    const val SCAN = "scan"
    const val ANSWER_RULES = "answer_rules"
    const val IP_USAGE = "ip_usage"
}

@Composable
fun AppNavigation(viewModel: MainViewModel = hiltViewModel(), navigationLabelVisible: Boolean = true) {
    val navController = rememberNavController()
    val tabs = listOf(
        StudioTabItem(Routes.HOME, "工作台", Icons.Filled.Dashboard),
        StudioTabItem(Routes.SETTINGS, "设置", Icons.Filled.Settings),
        StudioTabItem(Routes.ABOUT, "关于", Icons.Filled.Info),
    )
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }
    val selectedTab = tabs.firstOrNull { tab ->
        backStack?.destination?.hierarchy?.any { it.route == tab.route } == true
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                StudioBottomBar(
                    items = tabs,
                    selectedRoute = selectedTab?.route,
                    showLabels = navigationLabelVisible,
                    onSelect = { tab ->
                        navController.navigate(tab.route) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(inner),
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    viewModel = viewModel,
                    onConfigure = { navController.navigate(Routes.CONFIGURE) },
                    onScan = { navController.navigate(Routes.SCAN) },
                )
            }
            composable(Routes.CONFIGURE) {
                ConfigureScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onRun = {
                        viewModel.startRun {
                            navController.navigate(Routes.RUN)
                        }
                    },
                    onEditRules = { navController.navigate(Routes.ANSWER_RULES) },
                )
            }
            composable(Routes.ANSWER_RULES) {
                AnswerRulesScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Routes.RUN) {
                RunScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    viewModel = viewModel,
                    onOpenIpUsage = { navController.navigate(Routes.IP_USAGE) },
                )
            }
            composable(Routes.ABOUT) { AboutScreen(viewModel = viewModel) }
            composable(Routes.IP_USAGE) { IpUsageScreen(viewModel = viewModel, onBack = { navController.popBackStack() }) }
            composable(Routes.SCAN) {
                ScanScreen(
                    onResult = { url ->
                        viewModel.setUrl(url)
                        navController.popBackStack()
                    },
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
