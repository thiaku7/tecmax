package com.tecmax.app.ui.screens.complaints

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Complaint
import com.tecmax.app.data.model.ComplaintCategory
import com.tecmax.app.data.model.ComplaintResponse
import com.tecmax.app.data.model.ComplaintStatus
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.ComplaintRepository
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.launch

// ─── Panel de directivos: gestión de denuncias ───────────────────────────────

@Composable
fun AdminComplaintsScreen(
    authRepository: AuthRepository,
    complaintRepository: ComplaintRepository,
    onNavigateBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var schoolId         by remember { mutableStateOf("") }
    var directorName     by remember { mutableStateOf("Directivo") }
    var directorId       by remember { mutableStateOf("") }
    var complaints       by remember { mutableStateOf<List<Complaint>>(emptyList()) }
    var isLoading        by remember { mutableStateOf(true) }

    // Filtros
    var filterCategory   by remember { mutableStateOf<String?>(null) }
    var filterStatus     by remember { mutableStateOf<String?>(null) }

    // Denuncia seleccionada para el panel lateral / diálogo
    var selectedComplaint by remember { mutableStateOf<Complaint?>(null) }
    var responses         by remember { mutableStateOf<List<ComplaintResponse>>(emptyList()) }

    // Estado del diálogo de respuesta
    var showResponseDialog by remember { mutableStateOf(false) }
    var responseText       by remember { mutableStateOf("") }
    var isResponding       by remember { mutableStateOf(false) }
    var responseError      by remember { mutableStateOf<String?>(null) }

    // Cargar usuario directivo
    LaunchedEffect(Unit) {
        val user   = authRepository.getCurrentUser()
        schoolId   = user?.schoolId ?: ""
        directorName = user?.name ?: "Directivo"
        directorId = user?.uid ?: ""
    }

    // Escuchar denuncias con filtros (reactivo)
    LaunchedEffect(schoolId, filterCategory, filterStatus) {
        if (schoolId.isEmpty()) return@LaunchedEffect
        complaintRepository.getAllComplaintsForSchool(
            schoolId = schoolId,
            category = filterCategory,
            status   = filterStatus
        ).collect { list ->
            complaints = list
            isLoading  = false
        }
    }

    // Escuchar respuestas de la denuncia seleccionada
    LaunchedEffect(selectedComplaint?.id) {
        val id = selectedComplaint?.id ?: return@LaunchedEffect
        complaintRepository.getResponsesForComplaint(id).collect { list ->
            responses = list
        }
    }

    // ── Diálogo: responder denuncia ─────────────────────────────────────────
    if (showResponseDialog && selectedComplaint != null) {
        AlertDialog(
            onDismissRequest = { showResponseDialog = false; responseText = "" },
            title = { Text("Responder denuncia", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Tu respuesta será visible para el alumno, pero no sabrás quién envió la denuncia.",
                        fontSize = 13.sp, color = AppleGray, lineHeight = 18.sp
                    )
                    OutlinedTextField(
                        value        = responseText,
                        onValueChange = { responseText = it },
                        placeholder  = { Text("Escribí tu respuesta...", color = AppleSilver) },
                        modifier     = Modifier.fillMaxWidth().height(120.dp),
                        shape        = RoundedCornerShape(12.dp),
                        colors       = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AppleBlue
                        ),
                        maxLines = 6
                    )
                    if (responseError != null) {
                        Text(responseError!!, fontSize = 12.sp, color = Color(0xFFFF3B30))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            if (responseText.isBlank()) {
                                responseError = "La respuesta no puede estar vacía."
                                return@launch
                            }
                            isResponding  = true
                            responseError = null
                            val response = ComplaintResponse(
                                responseText  = responseText.trim(),
                                responderName = directorName,
                                responderId   = directorId
                            )
                            val result = complaintRepository.addResponse(
                                selectedComplaint!!.id, response
                            )
                            isResponding = false
                            if (result.isSuccess) {
                                showResponseDialog = false
                                responseText = ""
                            } else {
                                responseError = result.exceptionOrNull()?.message
                            }
                        }
                    },
                    enabled = !isResponding,
                    colors  = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                    shape   = RoundedCornerShape(10.dp)
                ) {
                    if (isResponding) CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = Color.White, strokeWidth = 2.dp
                    )
                    else Text("Enviar respuesta", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResponseDialog = false; responseText = "" }) {
                    Text("Cancelar", color = AppleGray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(20.dp)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppleLightGray)
    ) {
        // ── Header ──────────────────────────────────────────────────────────
        AdminComplaintsHeader(
            total    = complaints.size,
            pending  = complaints.count { it.status == ComplaintStatus.PENDING },
            onBack   = onNavigateBack
        )

        // ── Filtros ─────────────────────────────────────────────────────────
        FiltersRow(
            selectedCategory = filterCategory,
            selectedStatus   = filterStatus,
            onCategorySelect = { filterCategory = if (filterCategory == it) null else it },
            onStatusSelect   = { filterStatus   = if (filterStatus   == it) null else it }
        )

        // ── Lista + detalle ──────────────────────────────────────────────────
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AppleBlue)
            }
        } else if (complaints.isEmpty()) {
            EmptyAdminState(filterCategory, filterStatus)
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(complaints, key = { it.id }) { complaint ->
                    AdminComplaintCard(
                        complaint         = complaint,
                        isSelected        = selectedComplaint?.id == complaint.id,
                        responses         = if (selectedComplaint?.id == complaint.id) responses else emptyList(),
                        onSelect          = { selectedComplaint = it },
                        onChangeStatus    = { newStatus ->
                            scope.launch {
                                complaintRepository.updateComplaintStatus(complaint.id, newStatus)
                            }
                        },
                        onReply = {
                            selectedComplaint = complaint
                            showResponseDialog = true
                        }
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

// ─── Header admin ─────────────────────────────────────────────────────────────

@Composable
private fun AdminComplaintsHeader(total: Int, pending: Int, onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F2027), Color(0xFF203A43))
                )
            )
            .padding(top = 48.dp, bottom = 24.dp, start = 24.dp, end = 24.dp)
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Volver",
                        tint = Color.White)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text("Panel de Denuncias", fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, color = Color.White)
                    Text("Vista exclusiva de directivos", fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f))
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatBadge(label = "Total", value = "$total", color = AppleBlue)
                StatBadge(label = "Pendientes", value = "$pending", color = Color(0xFFFF3B30))
                StatBadge(
                    label = "Resueltos",
                    value = "${complaints_resolved(total, pending)}",
                    color = Color(0xFF34C759)
                )
            }
        }
    }
}

private fun complaints_resolved(total: Int, pending: Int) = (total - pending).coerceAtLeast(0)

@Composable
private fun StatBadge(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, fontSize = 11.sp, color = Color.White.copy(0.7f))
        Spacer(modifier = Modifier.width(4.dp))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

// ─── Filtros ──────────────────────────────────────────────────────────────────

@Composable
private fun FiltersRow(
    selectedCategory: String?,
    selectedStatus:   String?,
    onCategorySelect: (String) -> Unit,
    onStatusSelect:   (String) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Categorías
        val cats = listOf(
            ComplaintCategory.URGENT    to "🔴 Urgente",
            ComplaintCategory.IMPORTANT to "🟡 Importante",
            ComplaintCategory.GENERAL   to "🟢 General"
        )
        items(cats) { (value, label) ->
            FilterChip(
                selected = selectedCategory == value,
                onClick  = { onCategorySelect(value) },
                label    = { Text(label, fontSize = 12.sp) },
                colors   = FilterChipDefaults.filterChipColors(
                    selectedContainerColor    = categoryColor(value).copy(alpha = 0.15f),
                    selectedLabelColor        = categoryColor(value),
                    selectedLeadingIconColor  = categoryColor(value)
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }

        // Separador visual
        item {
            Box(modifier = Modifier.width(1.dp).height(32.dp).align(Alignment.CenterVertically)
                .background(AppleSilver.copy(0.3f)))
        }

        // Estados
        val statuses = listOf(
            ComplaintStatus.PENDING   to "⏳ Pendiente",
            ComplaintStatus.IN_REVIEW to "🔍 En revisión",
            ComplaintStatus.RESOLVED  to "✅ Resuelto"
        )
        items(statuses) { (value, label) ->
            FilterChip(
                selected = selectedStatus == value,
                onClick  = { onStatusSelect(value) },
                label    = { Text(label, fontSize = 12.sp) },
                colors   = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = statusColor(value).copy(alpha = 0.12f),
                    selectedLabelColor     = statusColor(value)
                ),
                shape = RoundedCornerShape(10.dp)
            )
        }
    }
}

// ─── Tarjeta expandible de denuncia (para directivo) ─────────────────────────

@Composable
private fun AdminComplaintCard(
    complaint:      Complaint,
    isSelected:     Boolean,
    responses:      List<ComplaintResponse>,
    onSelect:       (Complaint) -> Unit,
    onChangeStatus: (String) -> Unit,
    onReply:        () -> Unit
) {
    val catColor = categoryColor(complaint.category)
    val stColor  = statusColor(complaint.status)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isSelected) 12.dp else 5.dp, RoundedCornerShape(18.dp),
                ambientColor = Color.Black.copy(0.08f))
            .clickable { onSelect(complaint) },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            // Barra superior
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(catColor, catColor.copy(0.4f))
                        )
                    )
            )
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryChip(complaint.category, catColor)
                        StatusChip(complaint.status, stColor)
                    }
                    Text(formatDate(complaint.createdAt), fontSize = 10.sp, color = AppleSilver)
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = complaint.title.ifEmpty { "(Sin título)" },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepNavy,
                    maxLines = if (isSelected) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = complaint.description,
                    fontSize = 13.sp,
                    color = AppleGray,
                    maxLines = if (isSelected) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )

                // ── Sección expandida ──────────────────────────────────────
                if (isSelected) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = AppleLightGray)
                    Spacer(modifier = Modifier.height(12.dp))

                    // Respuestas previas
                    if (responses.isNotEmpty()) {
                        Text("Respuestas enviadas:", fontSize = 12.sp,
                            fontWeight = FontWeight.Medium, color = AppleGray)
                        Spacer(modifier = Modifier.height(8.dp))
                        responses.forEach { resp ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AppleSoftBlue)
                                    .padding(10.dp)
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null,
                                    tint = AppleBlue, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Column {
                                    Text(resp.responderName, fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold, color = AppleBlue)
                                    Text(resp.responseText, fontSize = 12.sp,
                                        color = AppleDarkGray, lineHeight = 17.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // Cambiar estado
                    Text("Cambiar estado:", fontSize = 12.sp,
                        fontWeight = FontWeight.Medium, color = AppleGray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusActionButton(
                            label    = "En revisión",
                            color    = AppleBlue,
                            enabled  = complaint.status != ComplaintStatus.IN_REVIEW,
                            onClick  = { onChangeStatus(ComplaintStatus.IN_REVIEW) }
                        )
                        StatusActionButton(
                            label    = "Resuelto",
                            color    = Color(0xFF34C759),
                            enabled  = complaint.status != ComplaintStatus.RESOLVED,
                            onClick  = { onChangeStatus(ComplaintStatus.RESOLVED) }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Botón responder
                    Button(
                        onClick = onReply,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                        shape  = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Reply, contentDescription = null,
                            modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Responder al alumno", fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    // Indicador de expandir
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Icon(Icons.Default.ExpandMore, contentDescription = null,
                            tint = AppleSilver, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusActionButton(
    label:   String,
    color:   Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick  = onClick,
        enabled  = enabled,
        shape    = RoundedCornerShape(10.dp),
        colors   = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border   = androidx.compose.foundation.BorderStroke(1.5.dp, if (enabled) color else AppleSilver.copy(0.4f))
    ) {
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// ─── Estado vacío ─────────────────────────────────────────────────────────────

@Composable
private fun EmptyAdminState(category: String?, status: String?) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(40.dp)
        ) {
            Icon(Icons.Default.Inbox, contentDescription = null,
                tint = AppleSilver, modifier = Modifier.size(60.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (category != null || status != null)
                    "Sin denuncias con ese filtro" else "No hay denuncias aún",
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = DeepNavy
            )
            Text(
                text = if (category != null || status != null)
                    "Probá cambiando los filtros aplicados."
                else "Cuando un alumno envíe una denuncia, aparecerá aquí.",
                fontSize = 14.sp, color = AppleGray, lineHeight = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
