package com.tecmax.app.ui.screens.notices

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tecmax.app.data.model.Notice
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.NoticeRepository
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun NoticesScreen(
    authRepository: AuthRepository,
    noticeRepository: NoticeRepository = remember { NoticeRepository() }
) {
    var userProfile by remember { mutableStateOf<User?>(null) }
    var notices by remember { mutableStateOf<List<Notice>>(emptyList()) }
    var selectedNotice by remember { mutableStateOf<Notice?>(null) }
    var selectedFilter by remember { mutableStateOf("Todos") }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val timeoutJob = launch {
            kotlinx.coroutines.delay(5000)
            if (isLoading) {
                isLoading = false
                if (notices.isEmpty()) {
                    // No error, just empty or timeout
                }
            }
        }

        try {
            userProfile = authRepository.getCurrentUser()
            val schoolId = userProfile?.schoolId
            if (schoolId != null) {
                noticeRepository.getNotices(schoolId).collectLatest {
                    notices = it
                    isLoading = false
                    timeoutJob.cancel()
                }
            } else {
                isLoading = false
                timeoutJob.cancel()
            }
        } catch (e: Exception) {
            errorMessage = "Error al cargar avisos. Verifica tu conexión"
            isLoading = false
            timeoutJob.cancel()
        }
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = DeepNavy)
        }
    } else if (errorMessage != null) {
        ErrorState(message = errorMessage!!) {
            // Retry logic could go here
            isLoading = true
            errorMessage = null
            // Trigger LaunchedEffect again or use a key
        }
    } else {
        AnimatedContent(
            targetState = selectedNotice,
            transitionSpec = {
                if (targetState != null) {
                    (slideInHorizontally { it } + fadeIn()).togetherWith(slideOutHorizontally { -it } + fadeOut())
                } else {
                    (slideInHorizontally { -it } + fadeIn()).togetherWith(slideOutHorizontally { it } + fadeOut())
                }
            },
            label = "notices_transition"
        ) { notice ->
            if (notice == null) {
                NoticesFeed(
                    notices = notices,
                    selectedFilter = selectedFilter,
                    onFilterChange = { selectedFilter = it },
                    onNoticeClick = { selectedNotice = it }
                )
            } else {
                NoticeDetail(notice = notice, onBack = { selectedNotice = null })
            }
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
            Icon(Icons.Default.WifiOff, contentDescription = null, tint = Color(0xFFFF3B30), modifier = Modifier.size(64.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(message, textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = DeepNavy, fontWeight = FontWeight.Medium)
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = DeepNavy),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Reintentar")
            }
        }
    }
}

@Composable
fun EmptyState() {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsNone,
            contentDescription = null,
            tint = SilverGray,
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "No hay avisos por el momento",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DeepNavy
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Te avisaremos cuando haya novedades importantes para ti.",
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            color = SilverGray,
            fontSize = 14.sp
        )
    }
}

@Composable
fun NoticesFeed(
    notices: List<Notice>,
    selectedFilter: String,
    onFilterChange: (String) -> Unit,
    onNoticeClick: (Notice) -> Unit
) {
    val filters = listOf("Todos", "Urgentes", "Escuela", "Clase")
    val filteredNotices = when (selectedFilter) {
        "Urgentes" -> notices.filter { it.urgente }
        "Todos" -> notices
        else -> notices.filter { it.tipo == selectedFilter }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                .background(brush = Brush.verticalGradient(colors = listOf(DeepNavy, Color(0xFF1C2A3D))))
                .padding(top = 48.dp, bottom = 24.dp)
                .padding(horizontal = 24.dp)
        ) {
            Text("Avisos y Noticias", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color.White)
        }

        if (notices.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filters) { filter ->
                    FilterChip(
                        text = filter,
                        isSelected = selectedFilter == filter,
                        onClick = { onFilterChange(filter) }
                    )
                }
            }
        }

        if (filteredNotices.isEmpty()) {
            EmptyState()
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.background(AppleLightGray)
            ) {
                items(filteredNotices) { notice ->
                    NoticeCard(notice) { onNoticeClick(notice) }
                }
            }
        }
    }
}

@Composable
fun FilterChip(text: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) AppleBlue else Color.White,
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = if (isSelected) Color.White else DeepNavy,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun NoticeCard(notice: Notice, onClick: () -> Unit) {
    val typeColor = when {
        notice.urgente -> Color(0xFFFF3B30)
        notice.tipo == "Comunicado" -> Color(0xFFFF9500)
        notice.tipo == "Clase" -> AppleBlue
        else -> Color(0xFF34C759)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
            .clickable { onClick() },
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            // Indicador de tipo lateral
            Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(typeColor))
            
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = notice.tipo.uppercase(),
                        color = typeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp
                    )
                    if (notice.urgente) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.Default.PriorityHigh, contentDescription = null, tint = Color(0xFFFF3B30), modifier = Modifier.size(12.dp))
                    }
                }
                
                Spacer(modifier = Modifier.height(4.dp))
                
                Text(
                    text = notice.titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = DeepNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = notice.contenido,
                    fontSize = 13.sp,
                    color = AppleGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(AppleLightGray), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(14.dp), tint = DeepNavy)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = notice.autor, fontSize = 11.sp, color = DeepNavy, fontWeight = FontWeight.Medium)
                    Spacer(modifier = Modifier.weight(1f))
                    val date = Instant.ofEpochMilli(notice.fecha).atZone(ZoneId.systemDefault()).toLocalDate()
                    Text(text = date.format(DateTimeFormatter.ofPattern("d MMM")), fontSize = 11.sp, color = AppleGray)
                }
            }
        }
    }
}

@Composable
fun NoticeDetail(notice: Notice, onBack: () -> Unit) {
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", tint = Color(0xFF0A1628))
                    }
                    Text("Detalle del Aviso", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White)
                .padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val color = if (notice.urgente) Color(0xFFFF3B30) else AppleBlue
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(color.copy(alpha = 0.1f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(notice.tipo, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.width(12.dp))
                val date = Instant.ofEpochMilli(notice.fecha).atZone(ZoneId.systemDefault()).toLocalDate()
                Text(date.format(DateTimeFormatter.ofPattern("dd MMMM, yyyy")), color = AppleGray, fontSize = 12.sp)
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(notice.titulo, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Color(0xFF0A1628))
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(AppleLightGray), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(notice.autor, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0A1628))
                    Text(if (notice.urgente) "Prioridad Alta" else "Comunicado Oficial", fontSize = 11.sp, color = AppleGray)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            if (notice.imageUrl != null) {
                AsyncImage(
                    model = notice.imageUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(20.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(24.dp))
            }
            
            Text(
                notice.contenido,
                style = MaterialTheme.typography.bodyLarge,
                lineHeight = 26.sp,
                color = Color(0xFF1C2A3D)
            )
            
            Spacer(modifier = Modifier.weight(1f))
            
            Button(
                onClick = { /* Share logic */ },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AppleLightGray, contentColor = Color(0xFF0A1628))
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Compartir aviso", fontWeight = FontWeight.Bold)
            }
        }
    }
}
