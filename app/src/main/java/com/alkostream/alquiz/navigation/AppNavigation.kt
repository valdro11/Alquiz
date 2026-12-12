package com.alkostream.alquiz.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alkostream.alquiz.ui.categories.CategoriesScreen
import com.alkostream.alquiz.ui.leaderboard.LeaderboardScreen
import com.alkostream.alquiz.ui.levels.LevelsScreen
import com.alkostream.alquiz.ui.quiz.QuizScreen
import com.alkostream.alquiz.ui.summary.SummaryScreen

object Routes {
    const val CATEGORIES = "categories"
    const val LEADERBOARD = "leaderboard"
    const val LEVELS = "levels/{categoryId}"
    const val QUIZ = "quiz/{categoryId}/{level}"
    const val SUMMARY = "summary/{categoryId}/{level}"

    fun levels(categoryId: String) = "levels/$categoryId"
    fun quiz(categoryId: String, level: Int) = "quiz/$categoryId/$level"
    fun summary(categoryId: String, level: Int) = "summary/$categoryId/$level"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Routes.CATEGORIES,
        enterTransition = {
            slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(300)) + fadeIn(tween(300))
        },
        exitTransition = { fadeOut(tween(200)) },
        popEnterTransition = { fadeIn(tween(300)) },
        popExitTransition = {
            slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(300)) + fadeOut(tween(300))
        }
    ) {

        composable(Routes.CATEGORIES) {
            CategoriesScreen(
                onCategoryClick = { id -> navController.navigate(Routes.levels(id)) },
                onLeaderboardClick = { navController.navigate(Routes.LEADERBOARD) }
            )
        }

        composable(Routes.LEADERBOARD) {
            LeaderboardScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.LEVELS,
            arguments = listOf(navArgument("categoryId") { type = NavType.StringType })
        ) {
            LevelsScreen(
                onBack = { navController.popBackStack() },
                onLevelClick = { categoryId, level ->
                    navController.navigate(Routes.quiz(categoryId, level))
                }
            )
        }

        composable(
            route = Routes.QUIZ,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("level") { type = NavType.IntType }
            )
        ) {
            QuizScreen(
                onExit = { navController.popBackStack() },
                onFinished = { result ->
                    navController.navigate(Routes.summary(result.categoryId, result.level)) {
                        popUpTo(Routes.QUIZ) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Routes.SUMMARY,
            arguments = listOf(
                navArgument("categoryId") { type = NavType.StringType },
                navArgument("level") { type = NavType.IntType }
            )
        ) {
            SummaryScreen(
                onNextLevel = { categoryId, level ->
                    navController.navigate(Routes.quiz(categoryId, level)) {
                        popUpTo(Routes.LEVELS)          // mbetet vetëm Kategoritë → Nivelet → Loja
                    }
                },
                onRetry = { categoryId, level ->
                    navController.navigate(Routes.quiz(categoryId, level)) {
                        popUpTo(Routes.LEVELS)
                    }
                },
                onBackToLevels = { navController.popBackStack() }
            )
        }
    }
}