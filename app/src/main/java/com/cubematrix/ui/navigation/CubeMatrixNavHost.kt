package com.cubematrix.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cubematrix.ui.editor.EditorScreen
import com.cubematrix.ui.projects.ProjectListScreen
import com.cubematrix.ui.threviews.ThreeReviewsScreen

@Composable
fun CubeMatrixNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = Destinations.PROJECT_LIST
    ) {
        composable(Destinations.PROJECT_LIST) {
            ProjectListScreen(
                onOpenProject = { id -> navController.navigate(Destinations.editor(id)) },
                onOpenThreeReviews = { id -> navController.navigate(Destinations.threeReviews(id)) }
            )
        }
        composable(
            route = Destinations.EDITOR,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId").orEmpty()
            EditorScreen(
                projectId = projectId,
                onBack = { navController.popBackStack() },
                onOpenThreeReviews = { navController.navigate(Destinations.threeReviews(projectId)) }
            )
        }
        composable(
            route = Destinations.THREE_REVIEWS,
            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
        ) { backStackEntry ->
            val projectId = backStackEntry.arguments?.getString("projectId").orEmpty()
            ThreeReviewsScreen(
                projectId = projectId,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
