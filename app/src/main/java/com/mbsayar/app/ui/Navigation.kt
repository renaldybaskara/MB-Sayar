package com.mbsayar.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mbsayar.app.AppContainer
import com.mbsayar.app.ui.about.AboutScreen
import com.mbsayar.app.ui.create.CreateMeasurementScreen
import com.mbsayar.app.ui.create.CreateMeasurementViewModel
import com.mbsayar.app.ui.detail.MeasurementDetailScreen
import com.mbsayar.app.ui.detail.MeasurementDetailViewModel
import com.mbsayar.app.ui.list.MeasurementListScreen
import com.mbsayar.app.ui.list.MeasurementListViewModel

private const val ROUTE_LIST = "list"
private const val ROUTE_CREATE = "create"
private const val ROUTE_DETAIL = "detail/{id}"
private const val ROUTE_ABOUT = "about"

@Composable
fun MbSayarNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ROUTE_LIST) {
        composable(ROUTE_LIST) {
            MeasurementListScreen(
                viewModel = MeasurementListViewModel(container.repository),
                onAddClick = { navController.navigate(ROUTE_CREATE) },
                onMeasurementClick = { id -> navController.navigate("detail/$id") },
                onAboutClick = { navController.navigate(ROUTE_ABOUT) }
            )
        }
        composable(ROUTE_CREATE) {
            CreateMeasurementScreen(
                viewModel = CreateMeasurementViewModel(container.repository),
                onSaved = { navController.popBackStack() }
            )
        }
        composable(
            ROUTE_DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.LongType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getLong("id") ?: return@composable
            MeasurementDetailScreen(
                viewModel = MeasurementDetailViewModel(measurementId = id, repository = container.repository),
                onDeleted = { navController.popBackStack() }
            )
        }
        composable(ROUTE_ABOUT) {
            AboutScreen()
        }
    }
}
