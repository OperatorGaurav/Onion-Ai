package com.onionai.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.onionai.app.OnionAIApplication
import com.onionai.app.di.AppViewModelFactory
import com.onionai.app.feature.history.HistoryScreen
import com.onionai.app.feature.history.HistoryViewModel
import com.onionai.app.feature.home.HomeViewModel
import com.onionai.app.feature.home.HomeScreen
import com.onionai.app.feature.profile.ProfileScreen
import com.onionai.app.feature.notifications.NotificationCenterScreen
import com.onionai.app.feature.notifications.NotificationViewModel
import com.onionai.app.feature.home.HomeDestinationPlaceholder
import com.onionai.app.feature.guide.GuideScreen
import com.onionai.app.feature.result.ResultScreen
import com.onionai.app.feature.result.ResultViewModel
import com.onionai.app.feature.scan.ScanPlaceholderScreen
import com.onionai.app.feature.scan.ScanViewModel
import com.onionai.app.feature.reports.ReportsScreen
import com.onionai.app.feature.reports.ReportsViewModel
import com.onionai.app.feature.settings.AppLanguageScreen
import com.onionai.app.feature.settings.SettingsScreen
import com.onionai.app.feature.settings.SettingsPreferences
import com.onionai.app.feature.settings.SettingsValues
import com.onionai.app.feature.settings.AppearanceSettingsScreen
import com.onionai.app.feature.settings.InspectionPreferencesScreen
import com.onionai.app.feature.settings.ReportPreferencesScreen
import com.onionai.app.feature.settings.DataStorageSettingsScreen
import com.onionai.app.feature.settings.PrivacyPermissionsScreen
import com.onionai.app.feature.settings.AboutOnionAIScreen
import com.onionai.app.R
import com.onionai.app.core.database.InspectionSummary
import kotlinx.coroutines.launch

@Composable
fun AppNavHost(
    initialInspectionSummaries: List<InspectionSummary> = emptyList(),
    onReplayIntroduction: () -> Unit = {}
) {
    val navController = rememberNavController()
    val appModule = (LocalContext.current.applicationContext as OnionAIApplication).appModule
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val settingsPreferences = remember(context) { SettingsPreferences(context) }
    val settings by settingsPreferences.values.collectAsState(initial = SettingsValues())
    NavHost(navController, startDestination = OnionAIDestination.Home.route) {
        composable(OnionAIDestination.Home.route) {
            val homeViewModel: HomeViewModel = viewModel(factory = AppViewModelFactory(appModule))
            val inspections by homeViewModel.inspections.collectAsState(initial = initialInspectionSummaries)
            HomeScreen(
                onNewInspectionClick = {
                    coroutineScope.launch {
                        homeViewModel.startInspection()?.let { inspectionId ->
                            withContext(Dispatchers.Main.immediate) {
                                navController.navigate(OnionAIDestination.Scan.forInspection(inspectionId, settings.defaultFlashOn))
                            }
                        }
                    }
                },
                onHistoryClick = { navController.navigate(OnionAIDestination.History.route) },
                onReportsClick = { navController.navigate(OnionAIDestination.Reports.route) },
                onGuideClick = { navController.navigate(OnionAIDestination.Guide.route) },
                onSettingsClick = { navController.navigate(OnionAIDestination.Settings.route) },
                onProfileClick = { navController.navigate(OnionAIDestination.Profile.route) },
                onNotificationsClick = { navController.navigate(OnionAIDestination.Notifications.route) },
                onReplayIntroduction = onReplayIntroduction,
                recentInspections = inspections,
                isStartingInspection = homeViewModel.isStartingInspection,
                startErrorMessage = homeViewModel.startErrorMessage,
                onResumeInspectionClick = { inspectionId -> navController.navigate(OnionAIDestination.Scan.forInspection(inspectionId)) }
            )
        }
        composable(OnionAIDestination.Profile.route) {
            ProfileScreen(
                onHome = { navController.navigate(OnionAIDestination.Home.route) { launchSingleTop = true } },
                onReports = { navController.navigate(OnionAIDestination.Reports.route) { launchSingleTop = true } },
                onGuide = { navController.navigate(OnionAIDestination.Guide.route) { launchSingleTop = true } },
                onSettings = { navController.navigate(OnionAIDestination.Settings.route) { launchSingleTop = true } }
            )
        }
        composable(
            route = OnionAIDestination.Scan.route,
            arguments = listOf(navArgument("inspectionId") { type = NavType.StringType }, navArgument("defaultFlash") { type = NavType.BoolType; defaultValue = false })
        ) { entry ->
            val inspectionId = requireNotNull(entry.arguments?.getString("inspectionId"))
            val scanViewModel: ScanViewModel = viewModel(
                factory = AppViewModelFactory(appModule, inspectionId)
            )
            ScanPlaceholderScreen(
                viewModel = scanViewModel,
                initialFlashOn = entry.arguments?.getBoolean("defaultFlash") ?: false,
                onInspectionClosed = { navController.popBackStack(OnionAIDestination.Home.route, false) },
                onInspectionCompleted = {
                    navController.navigate(OnionAIDestination.Result.forInspection(inspectionId)) {
                        popUpTo(OnionAIDestination.Home.route)
                    }
                }
            )
        }
        composable(
            route = OnionAIDestination.Result.route,
            arguments = listOf(navArgument("inspectionId") { type = NavType.StringType })
        ) { entry ->
            val inspectionId = requireNotNull(entry.arguments?.getString("inspectionId"))
            val resultViewModel: ResultViewModel = viewModel(
                factory = AppViewModelFactory(appModule, inspectionId)
            )
            ResultScreen(
                viewModel = resultViewModel,
                onDone = { navController.popBackStack(OnionAIDestination.Home.route, false) }
            )
        }
        composable(OnionAIDestination.History.route) {
            val historyViewModel: HistoryViewModel = viewModel(factory = AppViewModelFactory(appModule))
            HistoryScreen(
                viewModel = historyViewModel,
                onNavigateToHome = { navController.navigate(OnionAIDestination.Home.route) },
                onInspectionClick = { inspectionId ->
                    navController.navigate(OnionAIDestination.Scan.forInspection(inspectionId))
                }
            )
        }
        composable(OnionAIDestination.Reports.route) {
            val reportsViewModel: ReportsViewModel = viewModel(factory = AppViewModelFactory(appModule))
            ReportsScreen(reportsViewModel,
                onHome = { navController.navigate(OnionAIDestination.Home.route) },
                onGuide = { navController.navigate(OnionAIDestination.Guide.route) },
                onSettings = { navController.navigate(OnionAIDestination.Settings.route) },
                onHistory = { navController.navigate(OnionAIDestination.History.route) },
                defaultExportFormat = settings.exportFormat,
                dateFormat = settings.dateFormat,
                reportLanguage = settings.reportLanguage)
        }
        composable(OnionAIDestination.Guide.route) {
            GuideScreen(
                onHome = { navController.navigate(OnionAIDestination.Home.route) { launchSingleTop = true } },
                onReports = { navController.navigate(OnionAIDestination.Reports.route) { launchSingleTop = true } },
                onSettings = { navController.navigate(OnionAIDestination.Settings.route) { launchSingleTop = true } }
            )
        }
        composable(OnionAIDestination.Notifications.route) {
            val notificationViewModel: NotificationViewModel = viewModel(factory = AppViewModelFactory(appModule))
            NotificationCenterScreen(
                viewModel = notificationViewModel,
                onBack = { if (!navController.popBackStack()) navController.navigate(OnionAIDestination.Home.route) },
                onHome = { navController.navigate(OnionAIDestination.Home.route) { launchSingleTop = true } },
                onReports = { navController.navigate(OnionAIDestination.Reports.route) { launchSingleTop = true } },
                onGuide = { navController.navigate(OnionAIDestination.Guide.route) { launchSingleTop = true } },
                onSettings = { navController.navigate(OnionAIDestination.Settings.route) { launchSingleTop = true } }
            )
        }
        composable(OnionAIDestination.Settings.route) {
            SettingsScreen(onCategory = { category ->
                val route = when (category) {
                    0 -> OnionAIDestination.SettingsAppearance.route
                    1 -> OnionAIDestination.SettingsLanguage.route
                    2 -> OnionAIDestination.SettingsInspection.route
                    3 -> OnionAIDestination.SettingsReports.route
                    4 -> OnionAIDestination.SettingsStorage.route
                    5 -> OnionAIDestination.SettingsPrivacy.route
                    else -> OnionAIDestination.SettingsAbout.route
                }
                navController.navigate(route)
            }, onHome = { navController.popBackStack(OnionAIDestination.Home.route, false) },
                onReports = { navController.navigate(OnionAIDestination.Reports.route) { launchSingleTop = true } },
                onGuide = { navController.navigate(OnionAIDestination.Guide.route) { launchSingleTop = true } })
        }
        composable(OnionAIDestination.SettingsAppearance.route) {
            AppearanceSettingsScreen(settings, { coroutineScope.launch { settingsPreferences.setTheme(it) } }, { coroutineScope.launch { settingsPreferences.setAnimations(it) } }, { navController.popBackStack() })
        }
        composable(OnionAIDestination.SettingsLanguage.route) {
            AppLanguageScreen(onBack = { navController.popBackStack() })
        }
        composable(OnionAIDestination.SettingsInspection.route) {
            InspectionPreferencesScreen(settings, { coroutineScope.launch { settingsPreferences.setDefaultFlashOn(it) } }, { navController.popBackStack() })
        }
        composable(OnionAIDestination.SettingsReports.route) {
            ReportPreferencesScreen(settings,
                onExportFormat = { coroutineScope.launch { settingsPreferences.setExportFormat(it) } },
                onLanguage = { coroutineScope.launch { settingsPreferences.setReportLanguage(it) } },
                onDateFormat = { coroutineScope.launch { settingsPreferences.setDateFormat(it) } },
                onBack = { navController.popBackStack() })
        }
        composable(OnionAIDestination.SettingsStorage.route) { DataStorageSettingsScreen { navController.popBackStack() } }
        composable(OnionAIDestination.SettingsPrivacy.route) { PrivacyPermissionsScreen { navController.popBackStack() } }
        composable(OnionAIDestination.SettingsAbout.route) { AboutOnionAIScreen { navController.popBackStack() } }
    }
}
