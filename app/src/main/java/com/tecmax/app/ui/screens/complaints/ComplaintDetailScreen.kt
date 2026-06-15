package com.tecmax.app.ui.screens.complaints

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Complaint
import com.tecmax.app.data.model.ComplaintCategory
import com.tecmax.app.data.model.ComplaintResponse
import com.tecmax.app.data.model.ComplaintStatus
import com.tecmax.app.data.repository.ComplaintRepository
import com.tecmax.app.ui.theme.*

// ─── Detalle de una denuncia + respuestas del directivo ──────────────────────

@Composable
fun ComplaintDetailScreen(
    complaintId: String,
    complaintRepository: ComplaintRepository,
    onNavigateBack: () -> Unit
) {
    var complaint  by remember { mutableStateOf<Complaint?>(null) }
    var responses  by remember { mutableStateOf<List<ComplaintResponse>>(emptyList()) }
    var isLoading  by remember { mutableStateOf(true) }

    // Escuchar respuestas en tiempo real
    LaunchedEffect(complaintId) {
        complaintRepository.getResponsesForComplaint(complaintId).collect { list ->
            responses = list
            isLoading = false
        }
    }

    // Recuperar la denuncia desde Firestore (una sola vez)
    LaunchedEffect(complaintId) {
        com.google.firebase.Firebase.firestore
            .collection("complaints")
            .document(complaintId)
            .get()
            .addOnSuccessListener { doc ->
                complaint  = doc.toObject(Complaint::class.java)
                isLoading  = false
            }
    }

    val catColor = complaint?.let { categoryColor(it.category) } ?: AppleBlue
    val stColor  = complaint?.let { statusColor(it.status) } ?: AppleGray

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF1A1A2E), Color(0xFF16213E))
                    )
                )
                .padding(top = 48.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver",
                        tint = Color.White)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("Detalle de Denuncia", fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Solo vos podés ver esta denuncia", fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f))
                }
            }
        }

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppleBlue)
            }
            return@Column
        }

        val c = complaint
        if (c == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se pudo cargar la denuncia.", color = AppleGray)
            }
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Tarjeta de la denuncia ──────────────────────────────────────
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(8.dp, RoundedCornerShape(20.dp),
                            ambientColor = Color.Black.copy(0.08f)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    // Barra superior de color según categoría
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(catColor, catColor.copy(alpha = 0.5f))
                                )
                            )
                    )
                    Column(modifier = Modifier.padding(20.dp)) {
                        // Chips
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryChip(c.category, catColor)
                            StatusChip(c.status, stColor)
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = c.title.ifEmpty { "(Sin título)" },
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = DeepNavy
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = AppleLightGray)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = c.description,
                            fontSize = 15.sp,
                            color = AppleDarkGray,
                            lineHeight = 22.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Enviada el", fontSize = 11.sp, color = AppleSilver)
                            Text(formatDate(c.createdAt), fontSize = 11.sp,
                                color = AppleSilver, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }

            // ── Línea de tiempo del estado ──────────────────────────────────
            item {
                StatusTimeline(c.status)
            }

            // ── Respuestas ──────────────────────────────────────────────────
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Forum, contentDescription = null,
                        tint = AppleBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (responses.isEmpty()) "Sin respuestas aún"
                               else "Respuestas (${responses.size})",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepNavy
                    )
                }
            }

            if (responses.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.HourglassEmpty, contentDescription = null,
                                tint = AppleSilver, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("La dirección aún no respondió",
                                fontSize = 14.sp, color = AppleGray, textAlign = TextAlign.Center)
                            Text("Te avisaremos cuando haya una respuesta",
                                fontSize = 12.sp, color = AppleSilver, textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                items(responses) { response ->
                    ResponseBubble(response)
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

// ─── Línea de tiempo de estado ───────────────────────────────────────────────

@Composable
private fun StatusTimeline(currentStatus: String) {
    val steps = listOf(
        Triple(ComplaintStatus.PENDING,   "Recibido",    Icons.Default.Inbox),
        Triple(ComplaintStatus.IN_REVIEW, "En revisión", Icons.Default.Search),
        Triple(ComplaintStatus.RESOLVED,  "Resuelto",    Icons.Default.CheckCircle)
    )
    val currentIndex = steps.indexOfFirst { it.first == currentStatus }.coerceAtLeast(0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(4.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(0.06f)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text("Estado del seguimiento", fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold, color = DeepNavy)
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                steps.forEachIndexed { index, (_, label, icon) ->
                    val isDone   = index <= currentIndex
                    val isCurrent = index == currentIndex
                    val stepColor = when {
                        isCurrent -> AppleBlue
                        isDone    -> Color(0xFF34C759)
                        else      -> AppleSilver.copy(alpha = 0.4f)
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(stepColor.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null,
                                tint = stepColor, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium,
                            color = stepColor, textAlign = TextAlign.Center)
                    }

                    // Línea conectora (excepto en el último)
                    if (index < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .weight(0.4f)
                                .height(2.dp)
                                .align(Alignment.CenterVertically)
                                .background(
                                    if (index < currentIndex) Color(0xFF34C759).copy(0.4f)
                                    else AppleSilver.copy(0.3f),
                                    RoundedCornerShape(1.dp)
                                )
                        )
                    }
                }
            }
        }
    }
}

// ─── Burbuja de respuesta del directivo ──────────────────────────────────────

@Composable
private fun ResponseBubble(response: ComplaintResponse) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        // Avatar del directivo
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(AppleBlue, Color(0xFF0055CC))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = response.responderName.firstOrNull()?.uppercase() ?: "D",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Burbuja
        Card(
            modifier = Modifier
                .weight(1f)
                .shadow(3.dp, RoundedCornerShape(topStart = 4.dp,
                    topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                    ambientColor = Color.Black.copy(0.06f)),
            shape = RoundedCornerShape(topStart = 4.dp,
                topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = response.responderName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = AppleBlue
                    )
                    Text(
                        text = formatDate(response.respondedAt),
                        fontSize = 10.sp,
                        color = AppleSilver
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = response.responseText,
                    fontSize = 14.sp,
                    color = AppleDarkGray,
                    lineHeight = 20.sp
                )
            }
        }
    }
}
