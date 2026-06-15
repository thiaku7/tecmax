package com.tecmax.app.ui.screens.attendance

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AttendanceRepository
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.theme.AppleBlue
import com.tecmax.app.ui.theme.AppleGray
import com.tecmax.app.ui.theme.AppleLightGray
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.*

@Composable
fun AttendanceScreen(
    authRepository: AuthRepository,
    attendanceRepository: AttendanceRepository = remember { AttendanceRepository() }
) {
    var userProfile by remember { mutableStateOf<User?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppleBlue)
        }
    } else {
        userProfile?.let { user ->
            if (user.schoolId == null && !user.isSuperAdmin) {
                Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
                    Text("No tienes una escuela asignada", color = AppleGray)
                }
            } else if (user.canRegisterAttendance) {
                TeacherAttendanceView(user, attendanceRepository)
            } else {
                StudentAttendanceView(user, attendanceRepository)
            }
        } ?: Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            Text("Error al cargar perfil", color = AppleGray)
        }
    }
}

@Composable
fun StudentAttendanceView(user: User, repository: AttendanceRepository) {
    var attendanceRecords by remember { mutableStateOf(mapOf<String, String>()) }
    var isLoadingHistory by remember { mutableStateOf(true) }
    
    LaunchedEffect(user.uid) {
        user.schoolId?.let { schoolId ->
            repository.getStudentAttendanceHistory(schoolId, user.uid).collectLatest {
                attendanceRecords = it
                isLoadingHistory = false
            }
        } ?: run { isLoadingHistory = false }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
            .verticalScroll(rememberScrollState())
    ) {
        AttendanceHeader("Mi Asistencia")
        
        if (isLoadingHistory) {
            Box(modifier = Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppleBlue)
            }
        } else {
            val totalDays = attendanceRecords.size.coerceAtLeast(1)
            val presentDays = attendanceRecords.filter { it.value == "presente" }.size
            val percentage = if (attendanceRecords.isEmpty()) 0f else presentDays.toFloat() / totalDays.toFloat()

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier.padding(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AnimatedAttendanceCircle(percentage)
                        Spacer(modifier = Modifier.width(24.dp))
                        Column {
                            val status = if (attendanceRecords.isEmpty()) "Sin registros" 
                                        else if (percentage > 0.9) "Excelente" 
                                        else if (percentage > 0.8) "Bueno" 
                                        else "Regular"
                            val color = if (attendanceRecords.isEmpty()) AppleGray
                                       else if (percentage > 0.9) Color(0xFF34C759) 
                                       else if (percentage > 0.8) Color(0xFFFF9500) 
                                       else Color(0xFFFF3B30)
                            
                            Text(status, color = color, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("${(percentage * 100).toInt()}% de asistencia", color = Color(0xFF0A1628), fontWeight = FontWeight.Black, fontSize = 20.sp)
                            Text("Ciclo Escolar Actual", color = AppleGray, fontSize = 11.sp)
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    AttendanceCalendar(attendanceRecords)
                }

                Text("Registro Reciente", fontWeight = FontWeight.Bold, color = Color(0xFF0A1628), modifier = Modifier.padding(start = 4.dp))
                
                if (attendanceRecords.isEmpty()) {
                    Text("No hay registros de asistencia para mostrar.", color = AppleGray, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp, bottom = 20.dp))
                } else {
                    attendanceRecords.forEach { (date, status) ->
                        HistoryItem(date, status)
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

@Composable
fun HistoryItem(date: String, status: String) {
    val statusColor = when (status) {
        "presente" -> Color(0xFF34C759)
        "ausente" -> Color(0xFFFF3B30)
        "justificada" -> Color(0xFFFFCC00)
        else -> AppleGray
    }

    Card(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(statusColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                val formattedDate = try {
                    LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM", Locale("es", "MX")))
                } catch (e: Exception) { date }
                Text(text = formattedDate, color = statusColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = "Clase General", fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
                Text(text = status.replaceFirstChar { it.uppercase() }, color = AppleGray, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                imageVector = if (status == "presente") Icons.Default.CheckCircle else Icons.Default.Cancel, 
                contentDescription = null, 
                tint = statusColor.copy(alpha = 0.5f)
            )
        }
    }
}

@Composable
fun TeacherAttendanceView(user: User, repository: AttendanceRepository) {
    val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    var students by remember { mutableStateOf<List<User>>(emptyList()) }
    var attendanceMap by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var isSaving by remember { mutableStateOf(false) }
    var isLoadingStudents by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(user.schoolId) {
        user.schoolId?.let { schoolId ->
            students = repository.getSchoolStudents(schoolId)
            isLoadingStudents = false
            repository.getAttendanceByDate(schoolId, today).collectLatest {
                attendanceMap = it
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
    ) {
        AttendanceHeader("Pase de Lista")
        
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("es", "MX"))),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0A1628)
                    )
                    Text("Escuela: ${user.schoolId}", color = AppleGray, fontSize = 13.sp)
                }
                
                Button(
                    onClick = {
                        user.schoolId?.let { schoolId ->
                            scope.launch {
                                isSaving = true
                                repository.saveAttendance(schoolId, today, attendanceMap)
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving && !isLoadingStudents,
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("Guardar", fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoadingStudents) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppleBlue)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(students) { student ->
                        val isPresent = attendanceMap[student.uid] == "presente"
                        StudentAttendanceItem(student.name, isPresent) {
                            val newStatus = if (isPresent) "ausente" else "presente"
                            attendanceMap = attendanceMap + (student.uid to newStatus)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StudentAttendanceItem(name: String, isPresent: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onToggle() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleLightGray),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF0A1628))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = name, modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = Color(0xFF0A1628))
            
            Switch(
                checked = isPresent,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = AppleBlue)
            )
        }
    }
}

@Composable
fun InasistenciaItem(date: String, subject: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFFF3B30).copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                val formattedDate = try {
                    LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM", Locale("es", "MX")))
                } catch (e: Exception) { date }
                Text(text = formattedDate, color = Color(0xFFFF3B30), fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = subject, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
                Text(text = "Falta injustificada", color = AppleGray, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.weight(1f))
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AppleGray)
        }
    }
}

@Composable
fun AttendanceHeader(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(brush = Brush.verticalGradient(colors = listOf(Color(0xFF0A1628), Color(0xFF1C2A3D))))
            .padding(top = 48.dp, bottom = 32.dp)
            .padding(horizontal = 24.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun AnimatedAttendanceCircle(percentage: Float) {
    val animatedProgress by animateFloatAsState(
        targetValue = percentage,
        animationSpec = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
        label = "progress"
    )

    Box(contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(80.dp)) {
            drawCircle(color = AppleLightGray, style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
            drawArc(
                color = Color(0xFF34C759),
                startAngle = -90f,
                sweepAngle = 360 * animatedProgress,
                useCenter = false,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(text = "${(animatedProgress * 100).toInt()}%", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color(0xFF0A1628))
    }
}

@Composable
fun AttendanceCalendar(records: Map<String, String>) {
    val now = LocalDate.now()
    val monthName = now.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale("es", "MX"))).replaceFirstChar { it.uppercase() }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(monthName, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
            Row {
                Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = AppleBlue)
                Spacer(modifier = Modifier.width(16.dp))
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AppleBlue)
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                Text(it, fontSize = 11.sp, color = AppleGray, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        val firstDayOfMonth = now.withDayOfMonth(1)
        val daysInMonth = now.lengthOfMonth()
        val startOffset = (firstDayOfMonth.dayOfWeek.value - 1) % 7

        for (row in 0..5) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (col in 0..6) {
                    val dayNum = row * 7 + col - startOffset + 1
                    if (dayNum in 1..daysInMonth) {
                        val dateKey = now.withDayOfMonth(dayNum).format(DateTimeFormatter.ISO_LOCAL_DATE)
                        val status = records[dateKey]
                        
                        val statusColor = when (status) {
                            "presente" -> Color(0xFF34C759)
                            "ausente" -> Color(0xFFFF3B30)
                            "justificada" -> Color(0xFFFFCC00)
                            else -> Color.Transparent
                        }
                        
                        Box(
                            modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                .background(if (statusColor != Color.Transparent) statusColor.copy(alpha = 0.15f) else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 11.sp,
                                fontWeight = if (dayNum == now.dayOfMonth) FontWeight.Black else FontWeight.Medium,
                                color = if (statusColor != Color.Transparent) statusColor else Color(0xFF0A1628)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(32.dp))
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            if (row * 7 + 7 - startOffset >= daysInMonth) break
        }
    }
}
