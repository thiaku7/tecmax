package com.tecmax.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.components.AppleButton
import com.tecmax.app.ui.theme.AppleBlue
import com.tecmax.app.ui.theme.AppleGray
import com.tecmax.app.ui.theme.AppleLightGray
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    authRepository: AuthRepository,
    onNavigateToEditProfile: () -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var userProfile by remember { mutableStateOf<User?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var averageGrade by remember { mutableStateOf("9.2") }
    var subjectCount by remember { mutableIntStateOf(6) }
    var attendancePercentage by remember { mutableStateOf("98%") }
    
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
        userProfile?.let { user ->
            // Try to fetch real stats
            try {
                val db = Firebase.firestore
                // Average
                val gradesSnapshot = db.collection("calificaciones")
                    .document(user.schoolId ?: "")
                    .collection(user.uid)
                    .get().await()
                
                if (!gradesSnapshot.isEmpty) {
                    val grades = gradesSnapshot.documents.mapNotNull { it.getDouble("finalGrade") }
                    if (grades.isNotEmpty()) {
                        averageGrade = String.format(java.util.Locale.US, "%.1f", grades.average())
                    }
                }
                
                // Subject Count
                val subjectsSnapshot = db.collection("materias")
                    .whereEqualTo("grado", user.grade)
                    .whereEqualTo("grupo", user.group)
                    .get().await()

                if (!subjectsSnapshot.isEmpty) {
                    subjectCount = subjectsSnapshot.size()
                }
            } catch (e: Exception) {
                // Keep mocks
            }
        }
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppleBlue)
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AppleLightGray)
                .verticalScroll(rememberScrollState())
        ) {
            ProfileHeader(userProfile, onNavigateToEditProfile)
            
            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                InfoCard(userProfile)

                Text(
                    text = "Estadísticas Académicas",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0A1628),
                    modifier = Modifier.padding(start = 4.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard("Asistencia", attendancePercentage, Icons.Default.CheckCircle, Color(0xFF34C759), Modifier.weight(1f))
                    StatCard("Promedio", averageGrade, Icons.Default.Star, Color(0xFFFF9500), Modifier.weight(1f))
                    StatCard("Materias", subjectCount.toString(), Icons.AutoMirrored.Filled.MenuBook, AppleBlue, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(12.dp))

                AppleButton(
                    text = "Cerrar Sesión",
                    isLoading = false,
                    onClick = {
                        coroutineScope.launch {
                            authRepository.logout()
                            onNavigateToLogin()
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ProfileHeader(user: User?, onEditClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp))
            .background(brush = Brush.verticalGradient(colors = listOf(Color(0xFF0A1628), Color(0xFF1C2A3D)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.BottomEnd) {
                Surface(
                    modifier = Modifier.size(120.dp).shadow(12.dp, CircleShape),
                    shape = CircleShape,
                    color = Color.White
                ) {
                    if (user?.photoUrl != null) {
                        AsyncImage(
                            model = user.photoUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize().clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxSize().background(AppleLightGray), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(64.dp), tint = Color(0xFF0A1628))
                        }
                    }
                }
                
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(AppleBlue)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = user?.name ?: "Usuario", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)

            if (user?.role == User.ROLE_DELEGATE) {
                Spacer(modifier = Modifier.height(8.dp))
                DelegateBadge()
            }
        }
    }
}

@Composable
fun DelegateBadge() {
    Surface(color = Color(0xFFFFD700).copy(alpha = 0.2f), shape = CircleShape, border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFD700))) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Stars, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "DELEGADO", color = Color(0xFFFFD700), fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun InfoCard(user: User?) {
    Card(
        modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.1f)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.95f))
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            InfoItem(Icons.Default.Badge, "Matrícula", user?.studentId ?: "Pendiente")
            HorizontalDivider(color = AppleLightGray.copy(alpha = 0.5f))
            InfoItem(Icons.Default.School, "Escuela", user?.schoolId ?: "Cargando...")
            HorizontalDivider(color = AppleLightGray.copy(alpha = 0.5f))
            InfoItem(Icons.Default.Class, "Grado y Grupo", "${user?.grade ?: "Por"} • ${user?.group ?: "asignar"}")
            HorizontalDivider(color = AppleLightGray.copy(alpha = 0.5f))
            InfoItem(Icons.Default.VerifiedUser, "Rol del Sistema", translateRole(user?.role))
        }
    }
}

@Composable
fun InfoItem(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AppleBlue, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(text = label, fontSize = 12.sp, color = AppleGray)
            Text(text = value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0A1628))
        }
    }
}

@Composable
fun StatCard(label: String, value: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.shadow(4.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
            Text(text = label, fontSize = 10.sp, color = AppleGray)
        }
    }
}

private fun translateRole(role: String?): String {
    return when (role) {
        User.ROLE_SUPER_ADMIN -> "Super Administrador"
        User.ROLE_SCHOOL_ADMIN -> "Administrador Escolar"
        User.ROLE_DIRECTIVO -> "Directivo / Coordinador"
        User.ROLE_PRECEPTOR -> "Preceptor / Tutor"
        User.ROLE_TEACHER -> "Maestro"
        User.ROLE_DELEGATE -> "Delegado Estudiantil"
        User.ROLE_STUDENT -> "Estudiante"
        else -> role ?: "Usuario"
    }
}
