package com.tecmax.app.ui.screens.main

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.ComplaintRepository
import com.tecmax.app.ui.navigation.Screen
import com.tecmax.app.ui.screens.academic.AcademicScreen
import com.tecmax.app.ui.screens.admin.SuperAdminPanel
import com.tecmax.app.ui.screens.attendance.AttendanceScreen
import com.tecmax.app.ui.screens.complaints.AdminComplaintsScreen
import com.tecmax.app.ui.screens.complaints.ComplaintDetailScreen
import com.tecmax.app.ui.screens.complaints.ComplaintsScreen
import com.tecmax.app.ui.screens.complaints.NewComplaintScreen
import com.tecmax.app.ui.screens.grades.GradesScreen
import com.tecmax.app.ui.screens.home.HomeScreen
import com.tecmax.app.ui.screens.notices.NoticesScreen
import com.tecmax.app.ui.screens.profile.EditProfileScreen
import com.tecmax.app.ui.screens.profile.ProfileScreen
import com.tecmax.app.ui.screens.subjects.SubjectsScreen
import com.tecmax.app.ui.theme.AppleBlue

@Composable
fun MainScreen(
    authRepository: AuthRepository,
    onNavigateToLogin: () -> Unit
) {
    val navController       = rememberNavController()
    val complaintRepository = remember { ComplaintRepository() }
    var userProfile by remember { mutableStateOf<User?>(null) }

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
    }

    LaunchedEffect(userProfile) {
        val user = userProfile
        if (user != null) {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val token = task.result
                    android.util.Log.d("MainScreen", "Token FCM registrado para el usuario: $token")
                    
                    // 1. Guardar token en Firestore
                    val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
                    scope.launch {
                        authRepository.updateFcmToken(user.uid, token)
                    }

                    // 2. Suscribirse al tema de la escuela para recibir avisos
                    if (!user.schoolId.isNullOrEmpty()) {
                        com.google.firebase.messaging.FirebaseMessaging.getInstance()
                            .subscribeToTopic("school_${user.schoolId}")
                            .addOnCompleteListener { subTask ->
                                if (subTask.isSuccessful) {
                                    android.util.Log.d("MainScreen", "Suscrito al tema de la escuela: school_${user.schoolId}")
                                }
                            }
                    }

                    // 3. Guardar token FCM localmente en SharedPreferences para denuncias anónimas
                    val context = navController.context
                    val prefs = context.getSharedPreferences("tecmax_anonymous_prefs", android.content.Context.MODE_PRIVATE)
                    prefs.edit().putString("device_fcm_token", token).apply()

                    // 4. Iniciar simulación de notificaciones locales para este dispositivo
                    com.tecmax.app.data.service.NotificationHelper.startListeningForSimulatedNotifications(
                        context = context,
                        deviceFcmToken = token,
                        userSchoolId = user.schoolId
                    )
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            android.util.Log.d("MainScreen", "Disposing MainScreen, parando simulador de notificaciones")
            com.tecmax.app.data.service.NotificationHelper.stopListeningForSimulatedNotifications()
        }
    }

    val isSuperAdmin  = userProfile?.isSuperAdmin == true
    val isDirectivo   = userProfile?.isDirectivo  == true
    val isStudentType = userProfile?.isAnyStudentType == true

    val items = mutableListOf(
        NavigationItem("Inicio", Screen.Home.route, Icons.Filled.Home, Icons.Outlined.Home),
        NavigationItem("Asistencia", Screen.Attendance.route, Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle),
        NavigationItem("Académico", Screen.Academic.route, Icons.Filled.School, Icons.Outlined.School),
        NavigationItem("Materias", Screen.Subjects.route, Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
        NavigationItem("Avisos", Screen.Notices.route, Icons.Filled.Notifications, Icons.Outlined.Notifications)
    )

    // Canal de denuncias: alumnos/delegados ven sus denuncias; directivos ven el panel
    when {
        isStudentType -> items.add(
            NavigationItem("Denuncias", Screen.Complaints.route,
                Icons.Filled.Shield, Icons.Outlined.Shield)
        )
        isDirectivo -> items.add(
            NavigationItem("Denuncias", Screen.AdminComplaints.route,
                Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
        )
    }

    if (isSuperAdmin) {
        items.add(NavigationItem("Admin", "admin_panel",
            Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings))
    }

    val isDelegate = userProfile?.isDelegate == true
    if (isDelegate) {
        items.add(
            NavigationItem("Delegado", Screen.DelegatePanel.route,
                Icons.Filled.Assignment, Icons.Outlined.Assignment)
        )
    }

    items.add(NavigationItem("Perfil", Screen.Profile.route, Icons.Filled.Person, Icons.Outlined.Person))

    Scaffold(
        bottomBar = {
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            
            val showBottomBar = items.any { it.route == currentDestination?.route }

            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    items.forEach { item ->
                        val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        
                        NavigationBarItem(
                            icon = { 
                                Icon(
                                    if (isSelected) item.selectedIcon else item.unselectedIcon, 
                                    contentDescription = item.title,
                                    tint = if (isSelected) AppleBlue else Color.Gray
                                ) 
                            },
                            label = { 
                                Text(
                                    item.title, 
                                    fontSize = 10.sp,
                                    color = if (isSelected) AppleBlue else Color.Gray
                                ) 
                            },
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = AppleBlue.copy(alpha = 0.1f)
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (isSuperAdmin) "admin_panel" else Screen.Home.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(400)) + slideInHorizontally() },
            exitTransition = { fadeOut(animationSpec = tween(400)) + slideOutHorizontally() }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    authRepository = authRepository,
                    onNavigateToLogin = onNavigateToLogin,
                    onNavigateToSection = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable(Screen.Attendance.route) { 
                AttendanceScreen(authRepository = authRepository) 
            }
            composable(Screen.Subjects.route) {
                SubjectsScreen(authRepository = authRepository)
            }
            composable(Screen.Academic.route) {
                GradesScreen(authRepository = authRepository)
            }
            composable(Screen.Notices.route) {
                NoticesScreen(authRepository = authRepository)
            }

            // ── Canal anónimo de denuncias (alumno) ──────────────────────────
            composable(Screen.Complaints.route) {
                ComplaintsScreen(
                    authRepository      = authRepository,
                    complaintRepository = complaintRepository,
                    onNavigateToNew     = { navController.navigate(Screen.NewComplaint.route) },
                    onNavigateToDetail  = { id ->
                        navController.navigate(Screen.ComplaintDetail.createRoute(id))
                    }
                )
            }
            composable(Screen.NewComplaint.route) {
                NewComplaintScreen(
                    authRepository      = authRepository,
                    complaintRepository = complaintRepository,
                    onNavigateBack      = { navController.popBackStack() },
                    onComplaintSent     = {
                        navController.navigate(Screen.Complaints.route) {
                            popUpTo(Screen.Complaints.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route     = Screen.ComplaintDetail.route,
                arguments = listOf(navArgument("complaintId") { type = NavType.StringType })
            ) { backStack ->
                val complaintId = backStack.arguments?.getString("complaintId") ?: ""
                ComplaintDetailScreen(
                    complaintId         = complaintId,
                    complaintRepository = complaintRepository,
                    onNavigateBack      = { navController.popBackStack() }
                )
            }

            // ── Panel de directivos ──────────────────────────────────────────
            composable(Screen.AdminComplaints.route) {
                AdminComplaintsScreen(
                    authRepository      = authRepository,
                    complaintRepository = complaintRepository,
                    onNavigateBack      = { navController.popBackStack() }
                )
            }

            // Admin Panel
            composable("admin_panel") {
                SuperAdminPanel()
            }

            // Profile Navigation Group
            composable(Screen.Profile.route) {
                ProfileScreen(
                    authRepository          = authRepository,
                    onNavigateToEditProfile = { navController.navigate("edit_profile") },
                    onNavigateToLogin       = onNavigateToLogin
                )
            }
            composable(Screen.Staff.route) {
                com.tecmax.app.ui.screens.staff.StaffScreen(
                    authRepository = authRepository,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.DelegatePanel.route) {
                com.tecmax.app.ui.screens.delegate.DelegatePanelScreen(
                    authRepository = authRepository,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
            composable("edit_profile") {
                EditProfileScreen(
                    authRepository = authRepository,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}

data class NavigationItem(
    val title: String,
    val route: String,
    val selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
    val unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector
)
