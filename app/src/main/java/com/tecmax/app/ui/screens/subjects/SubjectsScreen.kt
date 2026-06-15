package com.tecmax.app.ui.screens.subjects

import androidx.compose.animation.*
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Subject
import com.tecmax.app.data.model.Topic
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.SubjectRepository
import com.tecmax.app.ui.components.AppleTextField
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun SubjectsScreen(
    authRepository: AuthRepository,
    subjectRepository: SubjectRepository = remember { SubjectRepository() }
) {
    var userProfile by remember { mutableStateOf<User?>(null) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var showAddDialog by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
        userProfile?.let { user ->
            if (user.isSuperAdmin) {
                subjectRepository.getSubjectsBySchool(user.schoolId ?: "GLOBAL").collectLatest {
                    subjects = it
                    isLoading = false
                }
            } else {
                // IMPORTANT: Use user.grade and user.group for filtering
                val grade = user.grade ?: ""
                val group = user.group ?: ""
                
                if (grade.isNotEmpty() && group.isNotEmpty()) {
                    subjectRepository.getSubjectsByGroup(grade, group).collectLatest {
                        subjects = it
                        isLoading = false
                    }
                } else {
                    // If student has no grade/group assigned yet, show all school subjects or empty
                    subjectRepository.getSubjectsBySchool(user.schoolId ?: "").collectLatest {
                        subjects = it
                        isLoading = false
                    }
                }
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            if (userProfile?.isSuperAdmin == true || userProfile?.role == User.ROLE_DELEGATE) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = AppleGold,
                    contentColor = DeepNavy,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Materia")
                }
            }
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppleBlue)
            }
        } else {
            Box(modifier = Modifier.padding(padding)) {
                AnimatedContent(
                    targetState = selectedSubject,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
                        } else {
                            (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
                        }
                    },
                    label = "screen_transition"
                ) { subject ->
                    if (subject == null) {
                        SubjectList(
                            subjects = subjects, 
                            user = userProfile,
                            onSubjectClick = { selectedSubject = it },
                            onDeleteSubject = { subId ->
                                scope.launch {
                                    subjectRepository.deleteSubject(subId)
                                }
                            }
                        )
                    } else {
                        SubjectDetail(subject, userProfile, subjectRepository) { selectedSubject = null }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CreateSubjectDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, teacher, grade, group ->
                scope.launch {
                    val newSubject = Subject(
                        schoolId = userProfile?.schoolId ?: "GLOBAL",
                        nombre = name,
                        maestro = teacher,
                        grado = grade,
                        grupo = group
                    )
                    subjectRepository.createSubject(newSubject).onSuccess {
                        showAddDialog = false
                    }
                }
            }
        )
    }
}

@Composable
fun SubjectList(
    subjects: List<Subject>, 
    user: User?,
    onSubjectClick: (Subject) -> Unit,
    onDeleteSubject: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(brush = Brush.verticalGradient(colors = listOf(DeepNavy, Color(0xFF1C2A3D))))
                .padding(top = 48.dp, bottom = 32.dp)
                .padding(horizontal = 24.dp)
        ) {
            Text("Materias y Canales", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }

        if (subjects.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay materias registradas", color = AppleGray)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(subjects) { subject ->
                    SubjectCard(
                        subject = subject, 
                        canDelete = user?.isSuperAdmin == true || user?.role == User.ROLE_DELEGATE,
                        onClick = { onSubjectClick(subject) },
                        onDelete = { onDeleteSubject(subject.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun SubjectCard(
    subject: Subject, 
    canDelete: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val accentColor = try { Color(android.graphics.Color.parseColor(subject.color)) } catch (e: Exception) { AppleBlue }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.1f))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.1f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.MenuBook, contentDescription = null, tint = accentColor, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(subject.nombre, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = DeepNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subject.maestro, color = AppleGray, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = accentColor.copy(alpha = 0.6f), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(subject.horario, color = accentColor.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }
            
            if (canDelete) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Eliminar", tint = Color.Red.copy(alpha = 0.6f))
                }
            } else {
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = AppleLightGray)
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar Materia") },
            text = { Text("¿Estás seguro de que deseas eliminar '${subject.nombre}'? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(
                    onClick = { 
                        onDelete()
                        showDeleteDialog = false 
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun SubjectDetail(
    subject: Subject, 
    user: User?, 
    repository: SubjectRepository, 
    onBack: () -> Unit
) {
    var topics by remember { mutableStateOf<List<Topic>>(emptyList()) }
    var showAddTopicDialog by remember { mutableStateOf(false) }
    val accentColor = try { Color(android.graphics.Color.parseColor(subject.color)) } catch (e: Exception) { AppleBlue }
    val scope = rememberCoroutineScope()

    LaunchedEffect(subject.id) {
        repository.getTopicsBySubject(subject.id).collectLatest {
            topics = it
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(top = 48.dp, bottom = 16.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = DeepNavy)
                    }
                    Text(subject.nombre, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = DeepNavy)
                }
            }
        },
        floatingActionButton = {
            if (user?.role == User.ROLE_DELEGATE || user?.isSuperAdmin == true) {
                FloatingActionButton(
                    onClick = { showAddTopicDialog = true },
                    containerColor = accentColor,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier.padding(bottom = 16.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Agregar Tema")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppleLightGray)
                .verticalScroll(rememberScrollState())
        ) {
            // Summary Card
            Card(
                modifier = Modifier.padding(20.dp).fillMaxWidth().shadow(4.dp, RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(modifier = Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Maestro", fontSize = 12.sp, color = AppleGray)
                        Text(subject.maestro, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DeepNavy)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Grado y Grupo", fontSize = 12.sp, color = AppleGray)
                        Text("${subject.grado} - ${subject.grupo}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = accentColor)
                    }
                    Box(
                        modifier = Modifier.size(60.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = accentColor, modifier = Modifier.size(32.dp))
                    }
                }
            }

            // Timeline Section
            Text(
                "Historial de Temas", 
                style = MaterialTheme.typography.titleMedium, 
                fontWeight = FontWeight.Bold, 
                color = DeepNavy, 
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
            )

            if (topics.isEmpty()) {
                Box(modifier = Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.History, contentDescription = null, tint = AppleGray.copy(alpha = 0.3f), modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("No hay temas registrados aún", color = AppleGray)
                    }
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                    topics.forEachIndexed { index, topic ->
                        TimelineItem(
                            topic = topic, 
                            isLast = index == topics.size - 1, 
                            color = accentColor,
                            canDelete = user?.role == User.ROLE_DELEGATE || user?.isSuperAdmin == true,
                            onDelete = {
                                scope.launch {
                                    repository.deleteTopic(subject.id, topic.id)
                                }
                            }
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    if (showAddTopicDialog) {
        AddTopicDialog(
            onDismiss = { showAddTopicDialog = false },
            onSave = { name, desc ->
                scope.launch {
                    val newTopic = Topic(nombre = name, descripcion = desc, agregadoPor = user?.uid ?: "")
                    repository.saveTopic(subject.id, newTopic).onSuccess {
                        showAddTopicDialog = false
                    }
                }
            },
            accentColor = accentColor
        )
    }
}

@Composable
fun CreateSubjectDialog(onDismiss: () -> Unit, onSave: (String, String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }
    var grade by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Materia / Canal", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleTextField(value = name, onValueChange = { name = it }, label = "Nombre de Materia", leadingIcon = Icons.Default.Book)
                AppleTextField(value = teacher, onValueChange = { teacher = it }, label = "Maestro", leadingIcon = Icons.Default.Person)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppleTextField(value = grade, onValueChange = { grade = it }, label = "Grado", leadingIcon = Icons.Default.Grade, modifier = Modifier.weight(1f))
                    AppleTextField(value = group, onValueChange = { group = it }, label = "Grupo", leadingIcon = Icons.Default.Group, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, teacher, grade, group) }, colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)) {
                Text("Crear", color = AppleGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun TimelineItem(
    topic: Topic, 
    isLast: Boolean, 
    color: Color,
    canDelete: Boolean = false,
    onDelete: () -> Unit = {}
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(color.copy(alpha = 0.2f))
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.padding(bottom = 24.dp).weight(1f)) {
            val date = Instant.ofEpochMilli(topic.fecha).atZone(ZoneId.systemDefault()).toLocalDate()
            Text(
                date.format(DateTimeFormatter.ofPattern("dd MMMM, yyyy")),
                fontSize = 11.sp,
                color = AppleGray,
                fontWeight = FontWeight.Medium
            )
            Text(topic.nombre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DeepNavy)
            if (topic.descripcion.isNotEmpty()) {
                Text(topic.descripcion, fontSize = 13.sp, color = AppleGray, lineHeight = 18.sp)
            }
        }
        
        if (canDelete) {
            IconButton(
                onClick = { showDeleteDialog = true },
                modifier = Modifier.align(Alignment.CenterVertically)
            ) {
                Icon(Icons.Default.Delete, contentDescription = "Eliminar", tint = AppleGray.copy(alpha = 0.5f), modifier = Modifier.size(20.dp))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar Tema") },
            text = { Text("¿Deseas eliminar el registro del tema '${topic.nombre}'?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun AddTopicDialog(onDismiss: () -> Unit, onSave: (String, String) -> Unit, accentColor: Color) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nuevo Tema Visto", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = "Nombre del tema",
                    leadingIcon = Icons.Default.Book
                )
                AppleTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = "Descripción breve",
                    leadingIcon = Icons.Default.Description
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, desc) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("Guardar", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar", color = AppleGray) }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(24.dp)
    )
}
