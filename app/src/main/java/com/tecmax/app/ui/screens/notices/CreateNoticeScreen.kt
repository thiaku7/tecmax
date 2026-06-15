package com.tecmax.app.ui.screens.notices

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tecmax.app.data.model.Notice
import com.tecmax.app.data.model.User
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.data.repository.NoticeRepository
import com.tecmax.app.ui.components.AppleButton
import com.tecmax.app.ui.components.AppleTextField
import com.tecmax.app.ui.theme.AppleBlue
import com.tecmax.app.ui.theme.AppleLightGray
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateNoticeScreen(
    authRepository: AuthRepository,
    noticeRepository: NoticeRepository,
    onBack: () -> Unit
) {
    var titulo by remember { mutableStateOf("") }
    var contenido by remember { mutableStateOf("") }
    var tipo by remember { mutableStateOf("Escuela") }
    var urgente by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var userProfile by remember { mutableStateOf<User?>(null) }

    LaunchedEffect(Unit) {
        userProfile = authRepository.getCurrentUser()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nuevo Aviso", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color.White)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            AppleTextField(
                value = titulo,
                onValueChange = { titulo = it },
                label = "Título del aviso",
                leadingIcon = Icons.Default.Title,
                enabled = !isSaving
            )

            Column {
                Text("Contenido", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))
                OutlinedTextField(
                    value = contenido,
                    onValueChange = { contenido = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    minLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AppleBlue,
                        unfocusedBorderColor = AppleLightGray
                    ),
                    enabled = !isSaving
                )
            }

            Text("Categoría", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Escuela", "Clase", "Comunicado").forEach { t ->
                    FilterChip(
                        text = t,
                        isSelected = tipo == t,
                        onClick = { tipo = t }
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = urgente,
                    onCheckedChange = { urgente = it },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFFFF3B30))
                )
                Text("Marcar como URGENTE", fontWeight = FontWeight.Bold, color = if (urgente) Color(0xFFFF3B30) else Color.Black)
            }

            Spacer(modifier = Modifier.height(24.dp))

            AppleButton(
                text = "Publicar Aviso",
                isLoading = isSaving,
                onClick = {
                    if (titulo.isBlank() || contenido.isBlank()) return@AppleButton
                    isSaving = true
                    scope.launch {
                        val notice = Notice(
                            titulo = titulo,
                            contenido = contenido,
                            tipo = tipo,
                            urgente = urgente,
                            autor = userProfile?.name ?: "Admin",
                            escuelaId = userProfile?.schoolId ?: "",
                            autorRole = userProfile?.role ?: ""
                        )
                        noticeRepository.saveNotice(notice).onSuccess {
                            isSaving = false
                            onBack()
                        }.onFailure {
                            isSaving = false
                        }
                    }
                }
            )
        }
    }
}
