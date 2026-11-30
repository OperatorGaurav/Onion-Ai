package com.onionai.app.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.onionai.app.feature.home.HomeDestinationPlaceholder
import com.onionai.app.feature.result.ResultPlaceholderScreen
import com.onionai.app.feature.scan.ScanPlaceholderScreen
import com.onionai.app.feature.scan.ScanViewModel
import com.onionai.app.feature.reports.ReportsScreen
import com.onionai.app.feature.reports.ReportsViewModel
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
    NavHost(navController, startDestination = OnionAIDestination.Home.route) {
        composable(OnionAIDestination.Home.route) {
            val homeViewModel: HomeViewModel = viewModel(factory = AppViewModelFactory(appModule))
            val inspections by homeViewModel.inspections.collectAsState(initial = initialInspectionSummaries)
            HomeScreen(
                onNewInspectionClick = {
                    coroutineScope.launch {
                        homeViewModel.startInspection()?.let { inspectionId ->
                            withContext(Dispatchers.Main.immediate) {
                                navController.navigate(OnionAIDestination.Scan.forInspection(inspectionId))
                            }
                        }
                    }
                },
                onHistoryClick = { navController.navigate(OnionAIDestination.History.route) },
                onReportsClick = { navController.navigate(OnionAIDestination.Reports.route) },
                onGuideClick = { navController.navigate(OnionAIDestination.Guide.route) },
                onSettingsClick = { navController.navigate(OnionAIDestination.Settings.route) },
                onReplayIntroduction = onReplayIntroduction,
                recentInspections = inspections,
                isStartingInspection = homeViewModel.isStartingInspection,
                startErrorMessage = homeViewModel.startErrorMessage,
                onResumeInspectionClick = { inspectionId -> navController.navigate(OnionAIDestination.Scan.forInspection(inspectionId)) }
            )
        }
        composable(
            route = OnionAIDestination.Scan.route,
            arguments = listOf(navArgument("inspectionId") { type = NavType.StringType })
        ) { entry ->
            val inspectionId = requireNotNull(entry.arguments?.getString("inspectionId"))
            val scanViewModel: ScanViewModel = viewModel(
                factory = AppViewModelFactory(appModule, inspectionId)
            )
            ScanPlaceholderScreen(
                viewModel = scanViewModel,
                onInspectionClosed = { navController.popBackStack(OnionAIDestination.Home.route, false) }
            )
        }
        composable(OnionAIDestination.Result.route) {
            ResultPlaceholderScreen()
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
                onHistory = { navController.navigate(OnionAIDestination.History.route) })
        }
        composable(OnionAIDestination.Guide.route) {
            HomeDestinationPlaceholder(
                title = "Guide & Help", message = "Guidance and help content is not available yet.", selected = "Guide & Help",
                onHome = { navController.navigate(OnionAIDestination.Home.route) }, onReports = { navController.navigate(OnionAIDestination.Reports.route) },
                onGuide = {}, onSettings = { navController.navigate(OnionAIDestination.Settings.route) }
            )
        }
        composable(OnionAIDestination.Settings.route) {
            HomeDestinationPlaceholder(
                title = "Settings", message = "Settings are not available yet.", selected = "Settings",
                onHome = { navController.navigate(OnionAIDestination.Home.route) }, onReports = { navController.navigate(OnionAIDestination.Reports.route) },
                onGuide = { navController.navigate(OnionAIDestination.Guide.route) }, onSettings = {}
            )
        }
    }
}
