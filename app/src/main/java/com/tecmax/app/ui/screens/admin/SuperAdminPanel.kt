package com.tecmax.app.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Notice
import com.tecmax.app.data.model.School
import com.tecmax.app.data.model.User
import com.tecmax.app.data.model.Subject
import com.tecmax.app.data.repository.AdminRepository
import com.tecmax.app.ui.components.AppleButton
import com.tecmax.app.ui.components.AppleTextField
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Composable
fun SuperAdminPanel(
    adminRepository: AdminRepository = remember { AdminRepository() }
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Escuelas", "Materias", "Códigos", "Usuarios", "Avisos")
    val icons = listOf(Icons.Default.Business, Icons.Default.MenuBook, Icons.Default.VpnKey, Icons.Default.People, Icons.Default.Campaign)

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = DeepNavy, tonalElevation = 8.dp) {
                tabs.forEachIndexed { index, title ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icons[index], contentDescription = null) },
                        label = { Text(title, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = AppleGold,
                            selectedTextColor = AppleGold,
                            unselectedIconColor = Color.White.copy(alpha = 0.5f),
                            unselectedTextColor = Color.White.copy(alpha = 0.5f),
                            indicatorColor = AppleGold.copy(alpha = 0.1f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(AppleLightGray)
        ) {
            when (selectedTab) {
                0 -> SchoolsSection(adminRepository)
                1 -> SubjectsManagementSection(adminRepository)
                2 -> CodesSection(adminRepository)
                3 -> UsersSection(adminRepository)
                4 -> NoticesSection(adminRepository)
            }
        }
    }
}

@Composable
fun SchoolsSection(repository: AdminRepository) {
    var schools by remember { mutableStateOf<List<School>>(emptyList()) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        repository.getSchools().collectLatest { schools = it }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AdminSectionHeader("Gestión de Escuelas") {
            IconButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, tint = AppleGold)
            }
        }
        
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(schools) { school ->
                SchoolAdminCard(school, repository)
            }
        }
    }

    if (showCreateDialog) {
        CreateSchoolDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, address, plan ->
                scope.launch {
                    repository.createSchool(School(name = name, plan = plan)).onSuccess {
                        showCreateDialog = false
                    }
                }
            }
        )
    }
}

@Composable
fun SchoolAdminCard(school: School, repository: AdminRepository) {
    val scope = rememberCoroutineScope()
    var showEditDialog by remember { mutableStateOf(false) }
    
    Card(
        modifier = Modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(20.dp)).clickable { showEditDialog = true },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(school.name, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = DeepNavy, modifier = Modifier.weight(1f))
                Switch(
                    checked = school.active,
                    onCheckedChange = { scope.launch { repository.updateSchoolStatus(school.id, it) } },
                    colors = SwitchDefaults.colors(checkedThumbColor = AppleGold, checkedTrackColor = DeepNavy)
                )
            }
            Text("Plan: ${school.plan}", color = AppleGray, fontSize = 13.sp)
            Text("Estudiantes: ${school.studentCount}", color = AppleGray, fontSize = 13.sp)
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(school.name) }
        var plan by remember { mutableStateOf(school.plan) }
        
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Editar Escuela") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppleTextField(value = name, onValueChange = { name = it }, label = "Nombre", leadingIcon = Icons.Default.Business)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Básico", "Premium").forEach { p ->
                            FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        repository.updateSchool(school.id, mapOf("name" to name, "plan" to plan))
                        showEditDialog = false
                    }
                }, colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)) {
                    Text("Actualizar", color = AppleGold)
                }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun SubjectsManagementSection(repository: AdminRepository) {
    var schools by remember { mutableStateOf<List<School>>(emptyList()) }
    var selectedSchool by remember { mutableStateOf<School?>(null) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        repository.getSchools().collectLatest { schools = it }
    }

    LaunchedEffect(selectedSchool) {
        selectedSchool?.let { school ->
            repository.getSubjectsBySchool(school.id).collectLatest { subjects = it }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AdminSectionHeader("Materias y Canales") {
            if (selectedSchool != null) {
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, tint = AppleGold)
                }
            }
        }

        // School Selector Horizontal
        LazyColumn(modifier = Modifier.fillMaxWidth().height(100.dp).background(Color.White)) {
            items(schools) { school ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedSchool = school }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selectedSchool?.id == school.id, onClick = { selectedSchool = school })
                    Text(school.name, fontWeight = FontWeight.Medium)
                }
            }
        }

        if (selectedSchool == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Selecciona una escuela para ver sus materias", color = AppleGray)
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(subjects) { subject ->
                    SubjectAdminCard(subject, repository)
                }
            }
        }
    }

    if (showAddDialog && selectedSchool != null) {
        CreateSubjectDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, teacher, grade, group ->
                scope.launch {
                    val newSubject = Subject(
                        schoolId = selectedSchool!!.id,
                        nombre = name,
                        maestro = teacher,
                        grado = grade,
                        grupo = group
                    )
                    repository.createSubject(newSubject).onSuccess { showAddDialog = false }
                }
            }
        )
    }
}

@Composable
fun SubjectAdminCard(subject: Subject, repository: AdminRepository) {
    val scope = rememberCoroutineScope()
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color(android.graphics.Color.parseColor(subject.color)).copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Book, contentDescription = null, tint = Color(android.graphics.Color.parseColor(subject.color)))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(subject.nombre, fontWeight = FontWeight.Bold)
                Text("${subject.grado} - ${subject.grupo}", fontSize = 12.sp, color = AppleGray)
            }
            IconButton(onClick = { scope.launch { repository.deleteSubject(subject.id) } }) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = AppleGray)
            }
        }
    }
}

@Composable
fun CodesSection(repository: AdminRepository) {
    var schools by remember { mutableStateOf<List<School>>(emptyList()) }
    var selectedSchool by remember { mutableStateOf<School?>(null) }
    var quantity by remember { mutableStateOf("10") }
    var selectedRole by remember { mutableStateOf("student") }
    var generatedCodes by remember { mutableStateOf<List<String>>(emptyList()) }
    var isGenerating by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        repository.getSchools().collectLatest { schools = it }
    }

    Column(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionHeader("Generación de Códigos") {}
        
        Text("Seleccionar Escuela", fontWeight = FontWeight.Bold)
        LazyColumn(modifier = Modifier.height(120.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp))) {
            items(schools) { school ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { selectedSchool = school }.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(selected = selectedSchool?.id == school.id, onClick = { selectedSchool = school })
                    Text(school.name)
                }
            }
        }

        AppleTextField(value = quantity, onValueChange = { quantity = it }, label = "Cantidad", leadingIcon = Icons.Default.Numbers)
        
        Text("Rol", fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("student", "teacher", "delegate", "preceptor").forEach { role ->
                FilterChip(
                    selected = selectedRole == role,
                    onClick = { selectedRole = role },
                    label = { Text(role.replaceFirstChar { it.uppercase() }) }
                )
            }
        }

        AppleButton(
            text = "Generar Códigos",
            isLoading = isGenerating,
            enabled = selectedSchool != null,
            onClick = {
                isGenerating = true
                scope.launch {
                    repository.generateBatchCodes(selectedSchool!!.id, selectedRole, quantity.toIntOrNull() ?: 1).onSuccess {
                        generatedCodes = it
                        isGenerating = false
                    }
                }
            }
        )

        if (generatedCodes.isNotEmpty()) {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp)) {
                items(generatedCodes) { code ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(code, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                        IconButton(onClick = { /* Copy */ }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UsersSection(repository: AdminRepository) {
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var filterRole by remember { mutableStateOf<String?>(null) }
    
    LaunchedEffect(filterRole) {
        repository.getUsers(role = filterRole).collectLatest { users = it }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        AdminSectionHeader("Gestión de Usuarios") {}
        
        Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null, "student", "teacher", "directivo").forEach { role ->
                FilterChip(
                    selected = filterRole == role,
                    onClick = { filterRole = role },
                    label = { Text(role?.replaceFirstChar { it.uppercase() } ?: "Todos") }
                )
            }
        }

        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(users) { user ->
                UserAdminCard(user, repository)
            }
        }
    }
}

@Composable
fun UserAdminCard(user: User, repository: AdminRepository) {
    val scope = rememberCoroutineScope()
    var showRoleDialog by remember { mutableStateOf(false) }
    
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(AppleLightGray), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Person, contentDescription = null)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(user.name, fontWeight = FontWeight.Bold)
                Text(user.role, color = AppleBlue, fontSize = 12.sp, modifier = Modifier.clickable { showRoleDialog = true })
            }
            Row {
                IconButton(onClick = { scope.launch { repository.updateUserStatus(user.uid, !user.active) } }) {
                    Icon(if (user.active) Icons.Default.Block else Icons.Default.CheckCircle, contentDescription = null, tint = if (user.active) Color.Red else Color.Green)
                }
                IconButton(onClick = { scope.launch { repository.deleteUser(user.uid) } }) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = AppleGray)
                }
            }
        }
    }

    if (showRoleDialog) {
        AlertDialog(
            onDismissRequest = { showRoleDialog = false },
            title = { Text("Cambiar Rol") },
            text = {
                Column {
                    listOf("student", "delegate", "teacher", "preceptor", "directivo").forEach { role ->
                        TextButton(onClick = {
                            scope.launch {
                                repository.updateUserRole(user.uid, role)
                                showRoleDialog = false
                            }
                        }) { Text(role.replaceFirstChar { it.uppercase() }) }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun NoticesSection(repository: AdminRepository) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        AdminSectionHeader("Avisos Globales") {}
        
        AppleTextField(value = title, onValueChange = { title = it }, label = "Título del Aviso", leadingIcon = Icons.Default.Title)
        AppleTextField(value = content, onValueChange = { content = it }, label = "Contenido", leadingIcon = Icons.Default.Description)
        
        Spacer(modifier = Modifier.height(20.dp))
        
        AppleButton(
            text = "Publicar a todas las escuelas",
            isLoading = isSending,
            onClick = {
                isSending = true
                scope.launch {
                    repository.sendGlobalNotice(title, content, "Super Admin").onSuccess {
                        title = ""
                        content = ""
                        isSending = false
                    }
                }
            }
        )
    }
}

@Composable
fun AdminSectionHeader(title: String, actions: @Composable () -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().background(DeepNavy).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
        actions()
    }
}

@Composable
fun CreateSchoolDialog(onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var plan by remember { mutableStateOf("Básico") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Escuela", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleTextField(value = name, onValueChange = { name = it }, label = "Nombre", leadingIcon = Icons.Default.Business)
                AppleTextField(value = address, onValueChange = { address = it }, label = "Dirección", leadingIcon = Icons.Default.LocationOn)
                Text("Plan", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Básico", "Premium").forEach { p ->
                        FilterChip(selected = plan == p, onClick = { plan = p }, label = { Text(p) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, address, plan) }, colors = ButtonDefaults.buttonColors(containerColor = DeepNavy)) {
                Text("Guardar", color = AppleGold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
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
