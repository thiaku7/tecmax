package com.tecmax.app.ui.screens.complaints

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.Complaint
import com.tecmax.app.data.model.ComplaintCategory
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.ComplaintRepository
import com.tecmax.app.ui.theme.*
import kotlinx.coroutines.launch

// ─── Datos de las categorías ──────────────────────────────────────────────────

private data class CategoryOption(
    val value: String,
    val label: String,
    val description: String,
    val color: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private val categories = listOf(
    CategoryOption(
        value       = ComplaintCategory.URGENT,
        label       = "Urgente",
        description = "Situación que requiere atención inmediata",
        color       = Color(0xFFFF3B30),
        icon        = Icons.Default.Warning
    ),
    CategoryOption(
        value       = ComplaintCategory.IMPORTANT,
        label       = "Importante",
        description = "Problema serio que no puede esperar mucho",
        color       = Color(0xFFFF9500),
        icon        = Icons.Default.Info
    ),
    CategoryOption(
        value       = ComplaintCategory.GENERAL,
        label       = "General",
        description = "Sugerencia o queja de menor urgencia",
        color       = Color(0xFF34C759),
        icon        = Icons.Default.ChatBubble
    )
)

// ─── Pantalla de nueva denuncia ───────────────────────────────────────────────

@Composable
fun NewComplaintScreen(
    authRepository: AuthRepository,
    complaintRepository: ComplaintRepository,
    onNavigateBack: () -> Unit,
    onComplaintSent: () -> Unit
) {
    val context = LocalContext.current
    val scope   = rememberCoroutineScope()

    var schoolId         by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(ComplaintCategory.GENERAL) }
    var title            by remember { mutableStateOf("") }
    var description      by remember { mutableStateOf("") }
    var isSubmitting     by remember { mutableStateOf(false) }
    var errorMessage     by remember { mutableStateOf<String?>(null) }
    var showSuccess      by remember { mutableStateOf(false) }

    val titleError       = title.length > 80
    val descError        = description.length > 1000
    val canSubmit        = title.isNotBlank() && description.isNotBlank() && !titleError && !descError && !isSubmitting

    LaunchedEffect(Unit) {
        val user = authRepository.getCurrentUser()
        schoolId = user?.schoolId ?: ""
    }

    // ── Diálogo de éxito ────────────────────────────────────────────────────
    if (showSuccess) {
        AlertDialog(
            onDismissRequest = {},
            icon = {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF34C759).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null,
                        tint = Color(0xFF34C759), modifier = Modifier.size(38.dp))
                }
            },
            title = {
                Text("Denuncia enviada", fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            },
            text = {
                Text(
                    "Tu denuncia fue enviada de forma anónima. Podés seguir su estado en \"Mis Denuncias\".",
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = AppleGray,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = onComplaintSent,
                    colors = ButtonDefaults.buttonColors(containerColor = AppleBlue),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ver mis denuncias", fontWeight = FontWeight.SemiBold)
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
                    Text(
                        text = "Nueva Denuncia",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Tu identidad no será revelada",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Sección categoría ──────────────────────────────────────────
            SectionLabel(icon = Icons.Default.Label, text = "Categoría")
            categories.forEach { cat ->
                val isSelected = selectedCategory == cat.value
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) cat.color.copy(alpha = 0.10f) else Color.White,
                    animationSpec = tween(200), label = "catBg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isSelected) cat.color else Color.Transparent,
                    animationSpec = tween(200), label = "catBorder"
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(if (isSelected) 0.dp else 4.dp, RoundedCornerShape(16.dp),
                            ambientColor = Color.Black.copy(0.06f))
                        .clip(RoundedCornerShape(16.dp))
                        .background(bgColor)
                        .border(
                            width = if (isSelected) 2.dp else 0.dp,
                            color  = borderColor,
                            shape  = RoundedCornerShape(16.dp)
                        )
                        .clickable { selectedCategory = cat.value }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(cat.color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(cat.icon, contentDescription = null,
                            tint = cat.color, modifier = Modifier.size(24.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(cat.label, fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp, color = DeepNavy)
                        Text(cat.description, fontSize = 12.sp,
                            color = AppleGray, lineHeight = 17.sp)
                    }
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null,
                            tint = cat.color, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // ── Título ────────────────────────────────────────────────────
            SectionLabel(icon = Icons.Default.Edit, text = "Título")
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 80) title = it },
                placeholder = { Text("Ej: Situación en el patio durante el recreo", color = AppleSilver) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                isError = titleError,
                supportingText = {
                    Text("${title.length}/80", color = if (titleError) Color.Red else AppleGray,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        fontSize = 11.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = AppleBlue,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor   = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                singleLine = true
            )

            // ── Descripción ───────────────────────────────────────────────
            SectionLabel(icon = Icons.Default.Description, text = "Descripción detallada")
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 1000) description = it },
                placeholder = { Text("Describí la situación con el mayor detalle posible...", color = AppleSilver) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                shape = RoundedCornerShape(14.dp),
                isError = descError,
                supportingText = {
                    Text("${description.length}/1000", color = if (descError) Color.Red else AppleGray,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                        fontSize = 11.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor   = AppleBlue,
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor   = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                maxLines = 8
            )

            // ── Advertencia de privacidad ─────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF34C759).copy(alpha = 0.08f))
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Default.Lock, contentDescription = null,
                    tint = Color(0xFF34C759), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "No incluyas tu nombre ni datos personales en el texto para mantener el anonimato. El sistema ya lo garantiza técnicamente.",
                    fontSize = 12.sp,
                    color = Color(0xFF1B7E31),
                    lineHeight = 18.sp
                )
            }

            // ── Error ─────────────────────────────────────────────────────
            if (errorMessage != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFF3B30).copy(alpha = 0.08f))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, contentDescription = null,
                        tint = Color(0xFFFF3B30), modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(errorMessage!!, fontSize = 13.sp, color = Color(0xFFFF3B30))
                }
            }

            // ── Botón enviar ──────────────────────────────────────────────
            Button(
                onClick = {
                    scope.launch {
                        if (schoolId.isEmpty()) {
                            errorMessage = "No se pudo obtener tu escuela. Reiniciá la app."
                            return@launch
                        }
                        isSubmitting  = true
                        errorMessage  = null
                        val token = ComplaintRepository.getOrCreateAnonymousToken(context)
                        val prefs = context.getSharedPreferences("tecmax_anonymous_prefs", android.content.Context.MODE_PRIVATE)
                        val fcmToken = prefs.getString("device_fcm_token", null)

                        val complaint = Complaint(
                            schoolId       = schoolId,
                            anonymousToken = token,
                            category       = selectedCategory,
                            title          = title.trim(),
                            description    = description.trim(),
                            fcmToken       = fcmToken
                        )
                        val result = complaintRepository.submitComplaint(complaint)
                        isSubmitting = false
                        if (result.isSuccess) {
                            showSuccess = true
                        } else {
                            errorMessage = "Error al enviar: ${result.exceptionOrNull()?.message}"
                        }
                    }
                },
                enabled  = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = categoryColor(selectedCategory),
                    disabledContainerColor = AppleSilver.copy(alpha = 0.4f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color    = Color.White,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(Icons.Default.Send, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "Enviar Denuncia Anónima",
                        fontWeight = FontWeight.Bold,
                        fontSize   = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ─── Helper ───────────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = AppleBlue,
            modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = DeepNavy)
    }
}
