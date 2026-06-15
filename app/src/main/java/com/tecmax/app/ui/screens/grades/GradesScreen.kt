package com.tecmax.app.ui.screens.grades

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.GradeRecord
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.theme.AppleBlue
import com.tecmax.app.ui.theme.AppleGray
import com.tecmax.app.ui.theme.AppleLightGray
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.tasks.await
import java.util.Locale

@Composable
fun GradesScreen(
    authRepository: AuthRepository
) {
    var userProfile by remember { mutableStateOf<User?>(null) }
    var grades by remember { mutableStateOf<List<GradeRecord>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
        userProfile?.let { user ->
            try {
                val snapshot = Firebase.firestore.collection("calificaciones")
                    .document(user.schoolId ?: "")
                    .collection(user.uid)
                    .get().await()
                
                if (snapshot.isEmpty) {
                    grades = listOf(
                        GradeRecord("1", "Matemáticas IV", mapOf("1" to 9.5, "2" to 8.0, "3" to 10.0), 9.2),
                        GradeRecord("2", "Física II", mapOf("1" to 7.5, "2" to 6.5, "3" to 8.0), 7.3),
                        GradeRecord("3", "Historia", mapOf("1" to 5.5, "2" to 6.0, "3" to 4.5), 5.3),
                        GradeRecord("4", "Inglés", mapOf("1" to 10.0, "2" to 10.0, "3" to 9.5), 9.8)
                    )
                } else {
                    grades = snapshot.toObjects(GradeRecord::class.java)
                }
            } catch (e: Exception) {
                // Fallback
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
            GradesHeader(grades.mapNotNull { it.finalGrade }.average().let { if (it.isNaN()) 0.0 else it })

            Column(
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Evolución de Calificaciones", fontWeight = FontWeight.Bold, color = Color(0xFF0A1628), modifier = Modifier.padding(start = 4.dp))
                GradesChart(grades)

                Text("Detalle por Materia", fontWeight = FontWeight.Bold, color = Color(0xFF0A1628), modifier = Modifier.padding(start = 4.dp, top = 8.dp))
                grades.forEach { grade ->
                    GradeCard(grade)
                }
            }
        }
    }
}

@Composable
fun GradesHeader(average: Double) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(brush = Brush.verticalGradient(colors = listOf(Color(0xFF0A1628), Color(0xFF1C2A3D))))
            .padding(top = 48.dp, bottom = 40.dp)
            .padding(horizontal = 24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text("Promedio General", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
            Text(
                text = String.format(Locale.US, "%.1f", average),
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.Black,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = Color.White.copy(alpha = 0.15f),
                shape = CircleShape
            ) {
                Text(
                    "Ciclo Escolar 2024",
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun GradeCard(record: GradeRecord) {
    val isAtRisk = (record.finalGrade ?: 0.0) < 6.0
    val accentColor = if (isAtRisk) Color(0xFFFF3B30) else AppleBlue

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = record.finalGrade?.toString() ?: "-",
                    color = accentColor,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(record.subjectName, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628), fontSize = 16.sp)
                Text(
                    if (isAtRisk) "En riesgo académico" else "Rendimiento satisfactorio",
                    color = if (isAtRisk) Color(0xFFFF3B30) else AppleGray,
                    fontSize = 12.sp
                )
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AppleLightGray)
        }
    }
}

@Composable
fun GradesChart(grades: List<GradeRecord>) {
    val barValues = grades.map { (it.finalGrade ?: 0.0).toFloat() }
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animatedProgress.animateTo(1f, animationSpec = tween(1200, easing = FastOutSlowInEasing))
    }

    Card(
        modifier = Modifier.fillMaxWidth().height(200.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            val canvasWidth = size.width
            val canvasHeight = size.height
            val barWidth = if (barValues.isEmpty()) 0f else (canvasWidth / (barValues.size * 2))
            val maxGrade = 10f

            barValues.forEachIndexed { index, value ->
                val barHeight = (value / maxGrade) * canvasHeight * animatedProgress.value
                val x = (index * 2 + 0.5f) * barWidth
                val y = canvasHeight - barHeight

                drawRoundRect(
                    color = if (value < 6f) Color(0xFFFF3B30) else AppleBlue,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, barHeight),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
                )
            }
        }
    }
}
