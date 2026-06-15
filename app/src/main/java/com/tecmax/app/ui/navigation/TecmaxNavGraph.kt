package com.tecmax.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.screens.login.LoginScreen
import com.tecmax.app.ui.screens.login.PasswordSetupScreen
import com.tecmax.app.ui.screens.main.MainScreen
import com.tecmax.app.ui.screens.splash.SplashScreen

@Composable
fun TecmaxNavGraph(
    navController: NavHostController,
    authRepository: AuthRepository,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        // Splash Screen
        composable(route = Screen.Splash.route) {
            SplashScreen(
                authRepository = authRepository,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // Login Screen
        composable(route = Screen.Login.route) {
            LoginScreen(
                authRepository = authRepository,
                onNavigateToPasswordSetup = { code, name, role, schoolId ->
                    navController.navigate(
                        Screen.PasswordSetup.createRoute(code, name, role, schoolId)
                    )
                },
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        // Password Setup Screen (First time login for students)
        composable(
            route = Screen.PasswordSetup.route,
            arguments = listOf(
                navArgument("code") { type = NavType.StringType },
                navArgument("studentName") { type = NavType.StringType },
                navArgument("role") { type = NavType.StringType },
                navArgument("schoolId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code") ?: ""
            val studentName = backStackEntry.arguments?.getString("studentName") ?: ""
            val role = backStackEntry.arguments?.getString("role") ?: ""
            val schoolId = backStackEntry.arguments?.getString("schoolId") ?: ""

            PasswordSetupScreen(
                code = code,
                studentName = studentName,
                role = role,
                schoolId = schoolId,
                authRepository = authRepository,
                onNavigateToHome = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        // Main App Container (with Bottom Nav and internal sections)
        composable(route = Screen.Home.route) {
            MainScreen(
                authRepository = authRepository,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }
    }
}
