package com.tecmax.app.ui.screens.delegate

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.ClassResource
import com.tecmax.app.data.model.HomeworkReminder
import com.tecmax.app.data.model.Notice
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.DelegateRepository
import com.tecmax.app.data.repository.NoticeRepository
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DelegatePanelScreen(
    authRepository: AuthRepository,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    val delegateRepository = remember { DelegateRepository() }
    val noticeRepository = remember { NoticeRepository() }

    var userProfile by remember { mutableStateOf<User?>(null) }
    var schoolId by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Avisos, 1: Entregas, 2: Recursos

    // Listas reales de Firestore
    var noticesList by remember { mutableStateOf<List<Notice>>(emptyList()) }
    var remindersList by remember { mutableStateOf<List<HomeworkReminder>>(emptyList()) }
    var resourcesList by remember { mutableStateOf<List<ClassResource>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // Diálogos de creación
    var showNoticeDialog by remember { mutableStateOf(false) }
    var showReminderDialog by remember { mutableStateOf(false) }
    var showResourceDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
        schoolId = userProfile?.schoolId ?: ""
        grade = userProfile?.grade ?: ""
        group = userProfile?.group ?: ""
    }

    // Escuchar avisos de clase
    LaunchedEffect(schoolId, grade, group) {
        if (schoolId.isEmpty()) return@LaunchedEffect
        
        // Escuchar avisos de clase
        // Para simplificar, obtenemos los avisos generales y filtramos los de "Clase" de este grado/grupo
        // O directamente los escuchamos
        val avisosFlow = com.google.firebase.Firebase.firestore.collection("avisos")
            .whereEqualTo("escuelaId", schoolId)
            .whereEqualTo("tipo", "Clase")
            .orderBy("fecha", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error == null) {
                    val list = snapshot?.toObjects(Notice::class.java) ?: emptyList()
                    noticesList = list
                }
            }

        // Escuchar recordatorios de entrega
        val remindersJob = launch {
            delegateRepository.getHomeworkReminders(schoolId, grade, group).collect { list ->
                remindersList = list
            }
        }

        // Escuchar recursos organizativos
        val resourcesJob = launch {
            delegateRepository.getClassResources(schoolId, grade, group).collect { list ->
                resourcesList = list
            }
        }

        isLoading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel del Delegado", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (activeTab) {
                        0 -> showNoticeDialog = true
                        1 -> showReminderDialog = true
                        2 -> showResourceDialog = true
                    }
                },
                containerColor = AppleBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppleLightGray)
        ) {
            // Header del Curso
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp))
                    .background(brush = Brush.verticalGradient(colors = listOf(DeepNavy, Color(0xFF1C2A3D))))
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Column {
                    Text(
                        text = "Curso: ${grade ?: "4to"} \"${group ?: "B"}\"",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Espacio de gestión del delegado estudiantil para coordinar avisos, entregas y recursos.",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f),
                        lineHeight = 16.sp
                    )
                }
            }

            // Tabs Selector estilo iOS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Avisos", "Entregas", "Recursos").forEachIndexed { index, label ->
                    val isSelected = activeTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) AppleSoftBlue else Color.Transparent)
                            .clickable { activeTab = index }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) AppleBlue else Color.Gray
                        )
                    }
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppleBlue)
                }
            } else {
                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        0 -> AvisosTab(
                            notices = noticesList,
                            onDelete = { id ->
                                scope.launch {
                                    com.google.firebase.Firebase.firestore.collection("avisos").document(id).delete()
                                }
                            }
                        )
                        1 -> EntregasTab(
                            reminders = remindersList,
                            onDelete = { id ->
                                scope.launch { delegateRepository.deleteHomeworkReminder(id) }
                            }
                        )
                        2 -> RecursosTab(
                            resources = resourcesList,
                            onDelete = { id ->
                                scope.launch { delegateRepository.deleteClassResource(id) }
                            }
                        )
                    }
                }
            }
        }
    }

    // ── DIÁLOGO AVISO DE CLASE ────────────────────────────────────────────────
    if (showNoticeDialog) {
        var titulo by remember { mutableStateOf("") }
        var contenido by remember { mutableStateOf("") }
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showNoticeDialog = false },
            title = { Text("Publicar Aviso del Curso", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = contenido,
                        onValueChange = { contenido = it },
                        label = { Text("Contenido") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 6
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titulo.isBlank() || contenido.isBlank()) return@Button
                        isSaving = true
                        scope.launch {
                            val notice = Notice(
                                titulo = titulo.trim(),
                                contenido = contenido.trim(),
                                tipo = "Clase",
                                autor = userProfile?.name ?: "Delegado",
                                escuelaId = schoolId,
                                autorRole = User.ROLE_DELEGATE
                            )
                            noticeRepository.saveNotice(notice).onSuccess {
                                isSaving = false
                                showNoticeDialog = false
                            }.onFailure {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving && titulo.isNotBlank() && contenido.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                ) {
                    Text("Publicar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNoticeDialog = false }) { Text("Cancelar", color = Color.Gray) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // ── DIÁLOGO NUEVA ENTREGA ─────────────────────────────────────────────────
    if (showReminderDialog) {
        var materia by remember { mutableStateOf("") }
        var titulo by remember { mutableStateOf("") }
        var descripcion by remember { mutableStateOf("") }
        var diasRestantes by remember { mutableStateOf("3") }
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showReminderDialog = false },
            title = { Text("Recordatorio de Entrega", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = materia,
                        onValueChange = { materia = it },
                        label = { Text("Materia / Asignatura") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título de la entrega") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = descripcion,
                        onValueChange = { descripcion = it },
                        label = { Text("Instrucciones o detalles") },
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = diasRestantes,
                        onValueChange = { diasRestantes = it.filter { c -> c.isDigit() } },
                        label = { Text("Plazo (Días desde hoy)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (materia.isBlank() || titulo.isBlank()) return@Button
                        isSaving = true
                        scope.launch {
                            val offsetDays = diasRestantes.toIntOrNull() ?: 3
                            val dueDate = System.currentTimeMillis() + (offsetDays * 24 * 60 * 60 * 1000L)
                            
                            val reminder = HomeworkReminder(
                                schoolId = schoolId,
                                grade = grade,
                                group = group,
                                title = titulo.trim(),
                                subject = materia.trim(),
                                description = descripcion.trim(),
                                dueDate = dueDate
                            )
                            delegateRepository.saveHomeworkReminder(reminder).onSuccess {
                                isSaving = false
                                showReminderDialog = false
                            }.onFailure {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving && materia.isNotBlank() && titulo.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                ) {
                    Text("Crear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderDialog = false }) { Text("Cancelar", color = Color.Gray) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    // ── DIÁLOGO NUEVO RECURSO ─────────────────────────────────────────────────
    if (showResourceDialog) {
        var titulo by remember { mutableStateOf("") }
        var contenido by remember { mutableStateOf("") }
        var tipo by remember { mutableStateOf("Link") } // "Link" o "Texto"
        var isSaving by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showResourceDialog = false },
            title = { Text("Organizar Información", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = titulo,
                        onValueChange = { titulo = it },
                        label = { Text("Título del recurso") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp)
                    )
                    OutlinedTextField(
                        value = contenido,
                        onValueChange = { contenido = it },
                        label = { Text(if (tipo == "Link") "Enlace / URL (ej: Google Drive)" else "Información / Horarios") },
                        modifier = Modifier.fillMaxWidth().height(80.dp),
                        shape = RoundedCornerShape(10.dp)
                    )
                    
                    Text("Tipo de Recurso", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Link", "Texto").forEach { t ->
                            FilterChip(
                                selected = tipo == t,
                                onClick = { tipo = t },
                                label = { Text(t) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (titulo.isBlank() || contenido.isBlank()) return@Button
                        isSaving = true
                        scope.launch {
                            val resource = ClassResource(
                                schoolId = schoolId,
                                grade = grade,
                                group = group,
                                title = titulo.trim(),
                                content = contenido.trim(),
                                type = tipo
                            )
                            delegateRepository.saveClassResource(resource).onSuccess {
                                isSaving = false
                                showResourceDialog = false
                            }.onFailure {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving && titulo.isNotBlank() && contenido.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue)
                ) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResourceDialog = false }) { Text("Cancelar", color = Color.Gray) }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ─── TABS INTERNAS DE DISEÑO PREMIUM ─────────────────────────────────────────

@Composable
fun AvisosTab(
    notices: List<Notice>,
    onDelete: (String) -> Unit
) {
    // Si no hay avisos de clase en Firestore, mostramos mocks para prueba interactiva
    val displayList = if (notices.isEmpty()) {
        listOf(
            Notice(
                id = "mock_notice_1",
                titulo = "Reunión por camperas de egresados",
                contenido = "Chicos, mañana en el primer recreo nos juntamos en el patio del buffet para decidir el color de las camperas y definir las fechas de pago.",
                autor = "Sofía Altieri (Delegada)",
                fecha = System.currentTimeMillis() - 1000 * 60 * 60 * 3
            ),
            Notice(
                id = "mock_notice_2",
                titulo = "Traer botellas para reciclaje",
                contenido = "Recordatorio: Para el proyecto de ciencias del viernes, cada uno tiene que traer al menos 2 botellas plásticas vacías y limpias de 1.5 litros.",
                autor = "Sofía Altieri (Delegada)",
                fecha = System.currentTimeMillis() - 1000 * 60 * 60 * 24
            )
        )
    } else {
        notices
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(displayList, key = { it.id }) { notice ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFFF3B30).copy(alpha = 0.1f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Aviso del Curso", color = Color(0xFFFF3B30), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }

                        if (!notice.id.startsWith("mock_")) {
                            IconButton(onClick = { onDelete(notice.id) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(notice.titulo, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = DeepNavy)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(notice.contenido, fontSize = 13.sp, color = AppleGray, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    HorizontalDivider(color = AppleLightGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Por: ${notice.autor}", fontSize = 10.sp, color = AppleGray, fontWeight = FontWeight.Medium)
                        val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault())
                        Text(sdf.format(Date(notice.fecha)), fontSize = 10.sp, color = AppleSilver)
                    }
                }
            }
        }
    }
}

@Composable
fun EntregasTab(
    reminders: List<HomeworkReminder>,
    onDelete: (String) -> Unit
) {
    val displayList = if (reminders.isEmpty()) {
        listOf(
            HomeworkReminder(
                id = "mock_rem_1",
                subject = "Historia",
                title = "Ensayo sobre la Guerra Fría",
                description = "Presentar ensayo de 3 carillas en formato digital o manuscrito. Temas a elegir: Plan Marshall o Crisis de los Misiles.",
                dueDate = System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 2 // 2 días
            ),
            HomeworkReminder(
                id = "mock_rem_2",
                subject = "Matemáticas",
                title = "Guía de Ejercicios: Derivadas",
                description = "Completar los ejercicios del 1 al 15 del cuadernillo. Se entrega al inicio de la clase física.",
                dueDate = System.currentTimeMillis() + 1000L * 60 * 60 * 24 * 5 // 5 días
            )
        )
    } else {
        reminders
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(displayList, key = { it.id }) { reminder ->
            val daysLeft = ((reminder.dueDate - System.currentTimeMillis()) / (1000 * 60 * 60 * 24)).toInt()
            val calendarColor = when {
                daysLeft <= 1 -> Color(0xFFFF3B30) // Rojo: urgente
                daysLeft <= 3 -> Color(0xFFFF9500) // Naranja: importante
                else -> AppleBlue // Azul: general
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Badge de fecha tipo Calendario
                    Column(
                        modifier = Modifier
                            .width(60.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(calendarColor.copy(alpha = 0.1f))
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val sdfDia = SimpleDateFormat("dd", Locale.getDefault())
                        val sdfMes = SimpleDateFormat("MMM", Locale.getDefault())
                        Text(sdfDia.format(Date(reminder.dueDate)), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = calendarColor)
                        Text(sdfMes.format(Date(reminder.dueDate)).uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = calendarColor)
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(reminder.subject.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = calendarColor)
                        Text(reminder.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DeepNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (reminder.description.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(reminder.description, fontSize = 12.sp, color = AppleGray, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (daysLeft < 0) "Plazo vencido" else if (daysLeft == 0) "¡Se entrega HOY!" else "Faltan $daysLeft días",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = calendarColor
                        )
                    }

                    if (!reminder.id.startsWith("mock_")) {
                        IconButton(onClick = { onDelete(reminder.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.LightGray)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecursosTab(
    resources: List<ClassResource>,
    onDelete: (String) -> Unit
) {
    val displayList = if (resources.isEmpty()) {
        listOf(
            ClassResource(
                id = "mock_res_1",
                title = "Google Drive de Apuntes",
                content = "https://drive.google.com/drive/folders/tecmax-4to-b",
                type = "Link"
            ),
            ClassResource(
                id = "mock_res_2",
                title = "Temario Examen Trimestral Química",
                content = "Unidad 1: Tabla periódica y enlaces químicos. Unidad 2: Soluciones y pH. Fórmulas permitidas en hoja aparte.",
                type = "Texto"
            ),
            ClassResource(
                id = "mock_res_3",
                title = "Cronograma de Exámenes Junio",
                content = "https://tecmax.com/docs/examenes-junio-4b.pdf",
                type = "Link"
            )
        )
    } else {
        resources
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(displayList, key = { it.id }) { resource ->
            val icon = if (resource.type == "Link") Icons.Default.Link else Icons.Default.Description
            val iconBg = if (resource.type == "Link") AppleSoftBlue else Color(0xFFFFECE5)
            val iconColor = if (resource.type == "Link") AppleBlue else Color(0xFFFF5722)

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(iconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(resource.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = DeepNavy)
                        Spacer(modifier = Modifier.height(2.dp))
                        
                        if (resource.type == "Link") {
                            Text(
                                text = resource.content,
                                fontSize = 12.sp,
                                color = AppleBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable { /* Abrir enlace en navegador */ }
                            )
                        } else {
                            Text(
                                text = resource.content,
                                fontSize = 12.sp,
                                color = AppleGray,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    if (!resource.id.startsWith("mock_")) {
                        IconButton(onClick = { onDelete(resource.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = Color.LightGray)
                        }
                    }
                }
            }
        }
    }
}
