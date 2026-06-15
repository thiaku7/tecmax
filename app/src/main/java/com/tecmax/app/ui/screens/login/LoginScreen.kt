package com.tecmax.app.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tecmax.app.data.model.LoginCode
import com.tecmax.app.data.repository.AuthRepository
import com.tecmax.app.ui.components.AppleButton
import com.tecmax.app.ui.components.AppleTextField
import com.tecmax.app.ui.theme.AppleBlue
import com.tecmax.app.ui.theme.AppleGray
import com.tecmax.app.ui.theme.AppleLightGray
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    authRepository: AuthRepository,
    onNavigateToPasswordSetup: (code: String, name: String, role: String, schoolId: String) -> Unit,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Código, 1: Email, 2: Administrativo
    
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(60.dp))
            
            // Minimalist Logo
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        brush = Brush.linearGradient(
                            colors = if (selectedTab == 2) 
                                listOf(Color(0xFF0A1628), Color(0xFFC9A84C))
                            else 
                                listOf(AppleBlue, AppleBlue.copy(alpha = 0.8f))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (selectedTab == 2) Icons.Default.AdminPanelSettings else Icons.Default.School,
                    contentDescription = "Logo",
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Text(
                text = "TECMAX",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = Color.Black,
                letterSpacing = 1.sp
            )
            
            Text(
                text = if (selectedTab == 2) "Acceso de Alta Seguridad" else "Gestión Escolar Inteligente",
                style = MaterialTheme.typography.bodyMedium,
                color = if (selectedTab == 2) Color(0xFFC9A84C) else AppleGray
            )

            Spacer(modifier = Modifier.height(40.dp))

            // iOS-style Segmented Control
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AppleLightGray)
                    .padding(2.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TabButton(
                    text = "Código",
                    isSelected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    text = "Email",
                    isSelected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    modifier = Modifier.weight(1f)
                )
                TabButton(
                    text = "Admin",
                    isSelected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Form Area
            when (selectedTab) {
                0 -> CodeLoginTab(
                    authRepository = authRepository,
                    onNavigateToPasswordSetup = onNavigateToPasswordSetup,
                    onNavigateToHome = onNavigateToHome
                )
                1 -> EmailLoginTab(
                    authRepository = authRepository,
                    onNavigateToHome = onNavigateToHome
                )
                2 -> AdminLoginTab(
                    authRepository = authRepository,
                    onNavigateToHome = onNavigateToHome
                )
            }
            
            Spacer(modifier = Modifier.height(32.dp))
            
            Text(
                text = "Al continuar, aceptas nuestros\nTérminos de Servicio y Privacidad",
                style = MaterialTheme.typography.labelSmall,
                color = AppleGray,
                textAlign = TextAlign.Center,
                lineHeight = 16.sp
            )
            
            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}

@Composable
fun TabButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) Color.White else Color.Transparent)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) Color.Black else AppleGray
        )
    }
}

@Composable
fun CodeLoginTab(
    authRepository: AuthRepository,
    onNavigateToPasswordSetup: (code: String, name: String, role: String, schoolId: String) -> Unit,
    onNavigateToHome: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPasswordInput by remember { mutableStateOf(false) }
    var isPasswordVisible by remember { mutableStateOf(false) }
    
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth()) {
        AppleTextField(
            value = code,
            onValueChange = {
                code = it.uppercase().trim()
                if (showPasswordInput) {
                    showPasswordInput = false
                    password = ""
                }
            },
            label = "Código de Estudiante",
            placeholder = "EST-00000",
            leadingIcon = Icons.Default.VpnKey,
            enabled = !isLoading
        )

        AnimatedVisibility(
            visible = showPasswordInput,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column {
                Spacer(modifier = Modifier.height(16.dp))
                AppleTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = "Contraseña",
                    leadingIcon = Icons.Default.Lock,
                    isPassword = true,
                    isPasswordVisible = isPasswordVisible,
                    onTogglePassword = { isPasswordVisible = !isPasswordVisible },
                    enabled = !isLoading
                )
            }
        }

        if (errorMessage != null) {
            Text(
                text = errorMessage ?: "",
                color = Color(0xFFFF3B30), // iOS Red
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        AppleButton(
            text = if (showPasswordInput) "Entrar" else "Continuar",
            isLoading = isLoading,
            onClick = {
                if (code.isBlank()) {
                    errorMessage = "Ingresa tu código"
                    return@AppleButton
                }
                
                isLoading = true
                errorMessage = null
                
                coroutineScope.launch {
                    if (!showPasswordInput) {
                        authRepository.verifyCode(code).fold(
                            onSuccess = { loginCode ->
                                isLoading = false
                                if (loginCode.used) {
                                    showPasswordInput = true
                                } else {
                                    onNavigateToPasswordSetup(code, loginCode.studentName, loginCode.role, loginCode.schoolId)
                                }
                            },
                            onFailure = { 
                                isLoading = false
                                errorMessage = it.localizedMessage 
                            }
                        )
                    } else {
                        authRepository.loginWithCode(code, password).fold(
                            onSuccess = { onNavigateToHome() },
                            onFailure = { 
                                isLoading = false
                                errorMessage = it.localizedMessage ?: "Error al iniciar sesión"
                            }
                        )
                    }
                }
            }
        )
    }
}

@Composable
fun EmailLoginTab(
    authRepository: AuthRepository,
    onNavigateToHome: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = Modifier.fillMaxWidth()) {
        AppleTextField(
            value = email,
            onValueChange = { email = it },
            label = "Correo Electrónico",
            placeholder = "nombre@escuela.com",
            leadingIcon = Icons.Default.Email,
            enabled = !isLoading
        )

        Spacer(modifier = Modifier.height(16.dp))

        AppleTextField(
            value = password,
            onValueChange = { password = it },
            label = "Contraseña",
            leadingIcon = Icons.Default.Lock,
            isPassword = true,
            isPasswordVisible = isPasswordVisible,
            onTogglePassword = { isPasswordVisible = !isPasswordVisible },
            enabled = !isLoading
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage ?: "",
                color = Color(0xFFFF3B30),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        AppleButton(
            text = "Iniciar Sesión",
            isLoading = isLoading,
            onClick = {
                if (email.isBlank() || password.isBlank()) {
                    errorMessage = "Completa todos los campos"
                    return@AppleButton
                }
                isLoading = true
                coroutineScope.launch {
                    authRepository.loginWithEmail(email, password).fold(
                        onSuccess = { onNavigateToHome() },
                        onFailure = { 
                            isLoading = false
                            errorMessage = it.localizedMessage ?: "Error al iniciar sesión"
                        }
                    )
                }
            }
        )
    }
}

@Composable
fun AdminLoginTab(
    authRepository: AuthRepository,
    onNavigateToHome: () -> Unit
) {
    var secretCode by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    
    var attempts by remember { mutableIntStateOf(0) }
    var lockoutTime by remember { mutableStateOf<Long?>(null) }
    
    val coroutineScope = rememberCoroutineScope()

    val currentTime = System.currentTimeMillis()
    val isLocked = lockoutTime != null && (currentTime - lockoutTime!! < 5 * 60 * 1000)
    val remainingMinutes = if (isLocked) 5 - (currentTime - lockoutTime!!) / 60000 else 0

    Column(modifier = Modifier.fillMaxWidth()) {
        AppleTextField(
            value = secretCode,
            onValueChange = { secretCode = it.trim() },
            label = "Código Maestro",
            placeholder = "TXM-XXXX-XXXX",
            leadingIcon = Icons.Default.Security,
            enabled = !isLoading && !isLocked,
            isPassword = true
        )

        if (isLocked) {
            Text(
                text = "Demasiados intentos. Bloqueado por $remainingMinutes min.",
                color = Color(0xFFFF3B30),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 12.dp, start = 4.dp),
                fontWeight = FontWeight.Bold
            )
        } else if (errorMessage != null) {
            Text(
                text = errorMessage ?: "",
                color = Color(0xFFFF3B30),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(top = 12.dp, start = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        AppleButton(
            text = "Verificar Acceso",
            isLoading = isLoading,
            enabled = !isLocked,
            onClick = {
                if (secretCode.isBlank()) {
                    errorMessage = "Ingresa el código secreto"
                    return@AppleButton
                }
                
                isLoading = true
                errorMessage = null
                
                coroutineScope.launch {
                    authRepository.loginAsSuperAdmin(secretCode).fold(
                        onSuccess = { 
                            attempts = 0
                            onNavigateToHome() 
                        },
                        onFailure = { 
                            isLoading = false
                            attempts++
                            if (attempts >= 3) {
                                lockoutTime = System.currentTimeMillis()
                                errorMessage = "Acceso bloqueado"
                            } else {
                                errorMessage = "Código inválido (${3 - attempts} intentos restantes)"
                            }
                        }
                    )
                }
            }
        )
    }
}

@Composable
fun Icon(
    imageVector: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.material3.Icon(
        imageVector = imageVector,
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier
    )
}
