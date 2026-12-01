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
import com.asisqr.ucv.ui.notifications.NotificationDetailScreen
import com.asisqr.ucv.ui.notifications.NotificationsScreen
import com.asisqr.ucv.ui.notifications.NotificationsViewModel

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Main : Screen("main")
    object CourseDetail : Screen("course_detail/{sectionId}") {
        fun createRoute(sectionId: String) = "course_detail/$sectionId"
    }
    object Notifications : Screen("notifications")
    object NotificationDetail : Screen("notification_detail/{notificationId}") {
        fun createRoute(notificationId: String) = "notification_detail/$notificationId"
    }
}

@Composable
fun NavGraph(openQrFromNotification: Boolean = false) {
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
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onLoggedOut = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Main.route) { inclusive = true }
                    }
                },
                initialOpenQr = openQrFromNotification
            )
        }
        composable(Screen.Notifications.route) {
            val notifVm: NotificationsViewModel = viewModel()
            NotificationsScreen(
                viewModel = notifVm,
                onBack = { navController.popBackStack() },
                onNavigateToDetail = { notifId ->
                    navController.navigate(Screen.NotificationDetail.createRoute(notifId))
                }
            )
        }
        composable(
            route = Screen.NotificationDetail.route,
            arguments = listOf(navArgument("notificationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val notifId = backStackEntry.arguments?.getString("notificationId") ?: ""
            val notifVm: NotificationsViewModel = viewModel()
            NotificationDetailScreen(
                notificationId = notifId,
                viewModel = notifVm,
                onBack = { navController.popBackStack() },
                onNavigateToCourseDetail = { sectionId ->
                    navController.navigate(Screen.CourseDetail.createRoute(sectionId))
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
