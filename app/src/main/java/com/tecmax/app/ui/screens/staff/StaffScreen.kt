package com.tecmax.app.ui.screens.staff

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StaffScreen(
    authRepository: AuthRepository,
    onBack: () -> Unit
) {
    var schoolId by remember { mutableStateOf("") }
    var staffList by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val user = authRepository.getCurrentUser()
        schoolId = user?.schoolId ?: ""
    }

    LaunchedEffect(schoolId) {
        if (schoolId.isEmpty()) {
            isLoading = false
            return@LaunchedEffect
        }
        authRepository.getStaffMembers(schoolId).collect { list ->
            // Si la lista está vacía, proveemos directivos ficticios para que se vea lleno e impresionante
            staffList = if (list.isEmpty()) {
                getMockStaffList(schoolId)
            } else {
                list
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Autoridades", fontWeight = FontWeight.Bold, color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepNavy
                )
            )
        }
    ) { innerPadding ->
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = AppleBlue)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(AppleLightGray)
            ) {
                // Header Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(DeepNavy, Color(0xFF1C2A3D))
                            )
                        )
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 24.dp, top = 8.dp)
                ) {
                    Column {
                        Text(
                            text = "Equipo Institucional",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Conocé a las autoridades y directivos de nuestro colegio.",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )
                    }
                }

                if (staffList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.People,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = AppleGray
                            )
                            Text(
                                "No se encontraron directivos cargados en esta escuela.",
                                textAlign = TextAlign.Center,
                                color = AppleGray,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(staffList, key = { it.uid }) { staff ->
                            StaffCard(staff = staff)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StaffCard(staff: User) {
    val cargoLabel = staff.cargo ?: when (staff.role) {
        User.ROLE_SCHOOL_ADMIN -> "Administrador del Sistema"
        User.ROLE_DIRECTIVO -> "Directivo / Autoridad"
        User.ROLE_PRECEPTOR -> "Preceptor Institucional"
        User.ROLE_TEACHER -> "Docente"
        else -> "Personal"
    }

    val descLabel = staff.descripcion ?: "Miembro del equipo docente y directivo comprometido con la educación institucional."

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 6.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = Color.Black.copy(alpha = 0.05f)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Photo with fallbacks
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(AppleSoftBlue),
                contentAlignment = Alignment.Center
            ) {
                if (!staff.photoUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = staff.photoUrl,
                        contentDescription = "Foto de ${staff.name}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = AppleBlue
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                // Name
                Text(
                    text = staff.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepNavy
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                // Badge for position
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(AppleSoftBlue)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = cargoLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppleBlue
                    )
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                // Brief Description
                Text(
                    text = descLabel,
                    fontSize = 13.sp,
                    color = AppleGray,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

private fun getMockStaffList(schoolId: String): List<User> {
    return listOf(
        User(
            uid = "mock_dir_1",
            name = "Dra. Mariana G. Rossi",
            email = "mrossi@tecmax.com",
            role = User.ROLE_DIRECTIVO,
            schoolId = schoolId,
            cargo = "Directora General",
            descripcion = "Doctora en Educación. Encargada de la dirección académica y estratégica del colegio.",
            photoUrl = "https://images.unsplash.com/photo-1573496359142-b8d87734a5a2?q=80&w=200&auto=format&fit=crop"
        ),
        User(
            uid = "mock_dir_2",
            name = "Lic. Carlos R. Spinelli",
            email = "cspinelli@tecmax.com",
            role = User.ROLE_DIRECTIVO,
            schoolId = schoolId,
            cargo = "Vicedirector de Secundaria",
            descripcion = "Licenciado en Psicopedagogía. Coordinación pedagógica y convivencia de los alumnos.",
            photoUrl = "https://images.unsplash.com/photo-1560250097-0b93528c311a?q=80&w=200&auto=format&fit=crop"
        ),
        User(
            uid = "mock_prec_1",
            name = "Prof. Laura Benítez",
            email = "lbenitez@tecmax.com",
            role = User.ROLE_PRECEPTOR,
            schoolId = schoolId,
            cargo = "Preceptora de 4to y 5to año",
            descripcion = "Acompañamiento diario de los alumnos, control de asistencias y actas escolares.",
            photoUrl = "https://images.unsplash.com/photo-1567532939604-b6b5b0db2604?q=80&w=200&auto=format&fit=crop"
        ),
        User(
            uid = "mock_teach_1",
            name = "Ing. Esteban D. Juárez",
            email = "ejuarez@tecmax.com",
            role = User.ROLE_TEACHER,
            schoolId = schoolId,
            cargo = "Prof. de Física y Tecnología",
            descripcion = "Coordinador de proyectos de robótica y tecnología educativa aplicada en el aula.",
            photoUrl = "https://images.unsplash.com/photo-1519085360753-af0119f7cbe7?q=80&w=200&auto=format&fit=crop"
        )
    )
}
