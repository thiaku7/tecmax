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
import androidx.compose.ui.Alignment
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

    // ── NUEVO: tres estados posibles ─────────────────────────────────────────
    var userProfile  by remember { mutableStateOf<User?>(null) }
    var profileReady by remember { mutableStateOf(false) }   // ← clave del fix

    LaunchedEffect(Unit) {
        userProfile  = authRepository.getCurrentUser()
        profileReady = true   // ← recién acá sabemos el rol real
    }

    // Mientras carga el perfil, mostramos un spinner
    if (!profileReady) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppleBlue)
        }
        return
    }

    // ── A partir de acá el perfil YA está cargado ────────────────────────────
    LaunchedEffect(userProfile) {
        val user = userProfile ?: return@LaunchedEffect
        com.google.firebase.messaging.FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->
                if (!task.isSuccessful) return@addOnCompleteListener
                val token = task.result
                android.util.Log.d("MainScreen", "Token FCM: $token")

                val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO)
                scope.launch { authRepository.updateFcmToken(user.uid, token) }

                if (!user.schoolId.isNullOrEmpty()) {
                    com.google.firebase.messaging.FirebaseMessaging.getInstance()
                        .subscribeToTopic("school_${user.schoolId}")
                }

                val context = navController.context
                val prefs = context.getSharedPreferences(
                    "tecmax_anonymous_prefs", android.content.Context.MODE_PRIVATE
                )
                prefs.edit().putString("device_fcm_token", token).apply()

                com.tecmax.app.data.service.NotificationHelper
                    .startListeningForSimulatedNotifications(
                        context        = context,
                        deviceFcmToken = token,
                        userSchoolId   = user.schoolId
                    )
            }
    }

    DisposableEffect(Unit) {
        onDispose {
            com.tecmax.app.data.service.NotificationHelper
                .stopListeningForSimulatedNotifications()
        }
    }

    val isSuperAdmin  = userProfile?.isSuperAdmin      == true
    val isDirectivo   = userProfile?.isDirectivo        == true
    val isStudentType = userProfile?.isAnyStudentType   == true
    val isDelegate    = userProfile?.isDelegate         == true

    val items = mutableListOf(
        NavigationItem("Inicio",      Screen.Home.route,       Icons.Filled.Home,          Icons.Outlined.Home),
        NavigationItem("Asistencia",  Screen.Attendance.route, Icons.Filled.CheckCircle,   Icons.Outlined.CheckCircle),
        NavigationItem("Académico",   Screen.Academic.route,   Icons.Filled.School,        Icons.Outlined.School),
        NavigationItem("Materias",    Screen.Subjects.route,   Icons.Filled.MenuBook,      Icons.Outlined.MenuBook),
        NavigationItem("Avisos",      Screen.Notices.route,    Icons.Filled.Notifications, Icons.Outlined.Notifications)
    )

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

    if (isSuperAdmin) items.add(
        NavigationItem("Admin", "admin_panel",
            Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings)
    )

    if (isDelegate) items.add(
        NavigationItem("Delegado", Screen.DelegatePanel.route,
            Icons.Filled.Assignment, Icons.Outlined.Assignment)
    )

    items.add(
        NavigationItem("Perfil", Screen.Profile.route, Icons.Filled.Person, Icons.Outlined.Person)
    )

    // ── startDestination ya es correcta porque profileReady == true ──────────
    val startDestination = when {
        isSuperAdmin -> "admin_panel"
        else         -> Screen.Home.route
    }

    Scaffold(
        bottomBar = {
            val navBackStackEntry  by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val showBottomBar = items.any { it.route == currentDestination?.route }

            if (showBottomBar) {
                NavigationBar(containerColor = Color.White, tonalElevation = 8.dp) {
                    items.forEach { item ->
                        val isSelected =
                            currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            icon = {
                                Icon(
                                    if (isSelected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.title,
                                    tint = if (isSelected) AppleBlue else Color.Gray
                                )
                            },
                            label = {
                                Text(item.title, fontSize = 10.sp,
                                    color = if (isSelected) AppleBlue else Color.Gray)
                            },
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState    = true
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
            navController    = navController,
            startDestination = startDestination,
            modifier         = Modifier.padding(innerPadding),
            enterTransition  = { fadeIn(animationSpec = tween(400)) + slideInHorizontally() },
            exitTransition   = { fadeOut(animationSpec = tween(400)) + slideOutHorizontally() }
        ) {
            composable(Screen.Home.route) {
                HomeScreen(
                    authRepository    = authRepository,
                    onNavigateToLogin = onNavigateToLogin,
                    onNavigateToSection = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState    = true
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

            composable(Screen.Complaints.route) {
                ComplaintsScreen(
                    authRepository      = authRepository,
                    complaintRepository = complaintRepository,
                    onNavigateToNew     = { navController.navigate(Screen.NewComplaint.route) },
                    onNavigateToDetail  = { id ->
                        navController.navigate(Scr
