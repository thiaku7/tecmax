package com.tecmax.app.ui.screens.complaints

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Complaint
import com.tecmax.app.data.model.ComplaintCategory
import com.tecmax.app.data.model.ComplaintStatus
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.ComplaintRepository
import com.tecmax.app.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

// ─── Colores semánticos del canal ────────────────────────────────────────────
private val ColorUrgent    = Color(0xFFFF3B30)
private val ColorImportant = Color(0xFFFF9500)
private val ColorGeneral   = Color(0xFF34C759)
private val ColorPending   = Color(0xFF8E8E93)
private val ColorReview    = Color(0xFF007AFF)
private val ColorResolved  = Color(0xFF34C759)

fun categoryColor(category: String) = when (category) {
    ComplaintCategory.URGENT    -> ColorUrgent
    ComplaintCategory.IMPORTANT -> ColorImportant
    else                        -> ColorGeneral
}

fun statusColor(status: String) = when (status) {
    ComplaintStatus.PENDING   -> ColorPending
    ComplaintStatus.IN_REVIEW -> ColorReview
    ComplaintStatus.RESOLVED  -> ColorResolved
    else                      -> ColorPending
}

fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM, HH:mm", Locale("es"))
    return sdf.format(Date(millis))
}

// ─── Pantalla principal: lista de denuncias del alumno ────────────────────────

@Composable
fun ComplaintsScreen(
    authRepository: AuthRepository,
    complaintRepository: ComplaintRepository,
    onNavigateToNew: () -> Unit,
    onNavigateToDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var schoolId     by remember { mutableStateOf("") }
    var anonToken    by remember { mutableStateOf("") }
    var complaints   by remember { mutableStateOf<List<Complaint>>(emptyList()) }
    var isLoading    by remember { mutableStateOf(true) }

    // Inicializar token anónimo y escuela
    LaunchedEffect(Unit) {
        val user = authRepository.getCurrentUser()
        schoolId  = user?.schoolId ?: ""
        anonToken = ComplaintRepository.getOrCreateAnonymousToken(context)
        isLoading = false
    }

    // Escuchar denuncias en tiempo real cuando ya tenemos el token
    LaunchedEffect(anonToken, schoolId) {
        if (anonToken.isNotEmpty() && schoolId.isNotEmpty()) {
            complaintRepository.getMyComplaints(anonToken, schoolId).collect { list ->
                complaints = list
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
    ) {
        // ── Header ─────────────────────────────────────────────────────────────
        ComplaintsHeader(onNavigateToNew)

        // ── Aviso de anonimato ─────────────────────────────────────────────────
        AnonymityBanner()

        // ── Contenido ──────────────────────────────────────────────────────────
        when {
            isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = AppleBlue)
                }
            }
            complaints.isEmpty() -> {
                EmptyComplaintsState(onNavigateToNew)
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "${complaints.size} denuncia${if (complaints.size != 1) "s" else ""}",
                            fontSize = 13.sp,
                            color = AppleGray,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    items(complaints, key = { it.id }) { complaint ->
                        AnimatedComplaintCard(
                            complaint = complaint,
                            onClick = { onNavigateToDetail(complaint.id) }
                        )
                    }
                }
            }
        }
    }
}

// ─── Header ──────────────────────────────────────────────────────────────────

@Composable
private fun ComplaintsHeader(onNew: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A1A2E), Color(0xFF16213E))
                )
            )
            .padding(top = 48.dp, bottom = 28.dp, start = 24.dp, end = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ColorGeneral)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CANAL ANÓNIMO",
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mis Denuncias",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Botón nueva denuncia
            FilledTonalButton(
                onClick = onNew,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White.copy(alpha = 0.15f),
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Nueva", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

// ─── Banner de privacidad ─────────────────────────────────────────────────────

@Composable
private fun AnonymityBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF007AFF).copy(alpha = 0.08f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Shield,
            contentDescription = null,
            tint = AppleBlue,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = "Tu identidad está protegida. Los directivos no pueden saber quién envió cada denuncia.",
            fontSize = 12.sp,
            color = AppleBlue,
            lineHeight = 17.sp
        )
    }
}

// ─── Tarjeta de denuncia ─────────────────────────────────────────────────────

@Composable
private fun AnimatedComplaintCard(
    complaint: Complaint,
    onClick: () -> Unit
) {
    val catColor    = categoryColor(complaint.category)
    val statColor   = statusColor(complaint.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.08f))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Barra lateral de categoría
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(catColor, RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp))
            )

            Column(modifier = Modifier.padding(16.dp).weight(1f)) {
                // Chips de categoría + estado
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryChip(complaint.category, catColor)
                    StatusChip(complaint.status, statColor)
                }
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = complaint.title.ifEmpty { "Sin título" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = complaint.description,
                    fontSize = 13.sp,
                    color = AppleGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = formatDate(complaint.createdAt),
                    fontSize = 11.sp,
                    color = AppleSilver
                )
            }

            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = AppleSilver,
                modifier = Modifier
                    .align(Alignment.CenterVertically)
                    .padding(end = 16.dp)
                    .size(20.dp)
            )
        }
    }
}

@Composable
fun CategoryChip(category: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = ComplaintCategory.shortLabel(category),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
fun StatusChip(status: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(color.copy(alpha = 0.10f))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = ComplaintStatus.label(status),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

// ─── Estado vacío ─────────────────────────────────────────────────────────────

@Composable
private fun EmptyComplaintsState(onNew: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(100.dp)
                    .clip(CircleShape)
                    .background(AppleBlue.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Shield,
                    contentDescription = null,
                    tint = AppleBlue.copy(alpha = 0.5f),
                    modifier = Modifier.size(52.dp)
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "Sin denuncias aún",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = DeepNavy
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Si viviste alguna situación que debería conocer la dirección, podés reportarla de forma completamente anónima.",
                fontSize = 14.sp,
                color = AppleGray,
                lineHeight = 21.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))
            Button(
                onClick = onNew,
                colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Hacer una denuncia", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
