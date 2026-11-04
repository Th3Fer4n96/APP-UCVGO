package com.asisqr.ucv.ui.navigation

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.asisqr.ucv.data.repository.AuthRepository
import com.asisqr.ucv.ui.auth.LoginScreen
import com.asisqr.ucv.ui.auth.LoginViewModel
import com.asisqr.ucv.ui.course.CourseDetailScreen
import com.asisqr.ucv.ui.course.CourseDetailViewModel
import com.asisqr.ucv.ui.main.MainScreen

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Main : Screen("main")
    object CourseDetail : Screen("course_detail/{sectionId}") {
        fun createRoute(sectionId: String) = "course_detail/$sectionId"
    }
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val authRepository = AuthRepository(context)
    val startDestination = if (authRepository.isLoggedIn()) Screen.Main.route else Screen.Login.route

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Login.route) {
            val loginViewModel: LoginViewModel = viewModel()
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Main.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Main.route) {
            MainScreen(
                onNavigateToCourseDetail = { sectionId ->
                    navController.navigate(Screen.CourseDetail.createRoute(sectionId))
                },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = Screen.CourseDetail.route,
            arguments = listOf(navArgument("sectionId") { type = NavType.StringType })
        ) { backStackEntry ->
            val sectionId = backStackEntry.arguments?.getString("sectionId") ?: ""
            val courseDetailViewModel = viewModel { CourseDetailViewModel(context.applicationContext as Application, sectionId) }
            CourseDetailScreen(
                viewModel = courseDetailViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
